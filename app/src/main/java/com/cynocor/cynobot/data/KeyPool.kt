package com.cynocor.cynobot.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Multi-key Gemini API failover pool with 429 cooldown and daily usage tracking.
 * Mirrors cyno/keys.py on Android.
 */
class KeyPool(context: Context) {
    private val prefs = context.getSharedPreferences("cyno_key_pool", Context.MODE_PRIVATE)
    private val cooldownUntil = mutableMapOf<Int, Long>()
    private var activeIndex = 0
    private var allKeys: List<String> = emptyList()

    companion object {
        private const val COOLDOWN_MS = 5 * 60 * 1000L // 5 minutes
    }

    fun configure(primary: String, backups: List<String>) {
        val cleaned = buildList {
            if (primary.trim().isNotEmpty()) add(primary.trim())
            backups.map { it.trim() }.filter { it.isNotEmpty() }.forEach { k ->
                if (!contains(k)) add(k)
            }
        }
        allKeys = cleaned
        if (activeIndex >= allKeys.size) activeIndex = 0
    }

    fun hasAnyKey(): Boolean = allKeys.isNotEmpty()

    fun currentKey(): Pair<Int, String>? {
        if (allKeys.isEmpty()) return null
        val now = System.currentTimeMillis()
        // Try starting from activeIndex
        for (offset in allKeys.indices) {
            val idx = (activeIndex + offset) % allKeys.size
            val until = cooldownUntil[idx] ?: 0L
            if (now >= until) {
                activeIndex = idx
                return idx to allKeys[idx]
            }
        }
        // All keys on cooldown — return the one whose cooldown expires earliest
        val bestIdx = allKeys.indices.minByOrNull { cooldownUntil[it] ?: 0L } ?: 0
        activeIndex = bestIdx
        return bestIdx to allKeys[bestIdx]
    }

    fun markQuotaExceeded(index: Int): Boolean {
        cooldownUntil[index] = System.currentTimeMillis() + COOLDOWN_MS
        val next = allKeys.indices.firstOrNull { it != index && System.currentTimeMillis() >= (cooldownUntil[it] ?: 0L) }
        return if (next != null) {
            activeIndex = next
            true
        } else {
            false
        }
    }

    fun resetCooldowns() {
        cooldownUntil.clear()
        activeIndex = 0
    }

    fun recordSession(index: Int) {
        val day = todayKey()
        val k = "s_${day}_$index"
        prefs.edit().putInt(k, prefs.getInt(k, 0) + 1).apply()
    }

    fun recordTurn(index: Int) {
        val day = todayKey()
        val k = "t_${day}_$index"
        prefs.edit().putInt(k, prefs.getInt(k, 0) + 1).apply()
    }

    fun snapshot(): List<KeyStatusItem> {
        val now = System.currentTimeMillis()
        val day = todayKey()
        return allKeys.mapIndexed { idx, key ->
            val until = cooldownUntil[idx] ?: 0L
            val rem = ((until - now).coerceAtLeast(0L)) / 1000L
            KeyStatusItem(
                index = idx,
                hint = maskKey(key),
                isPrimary = idx == 0,
                isActive = idx == activeIndex,
                onCooldown = rem > 0,
                cooldownRemainingSecs = rem,
                sessionsToday = prefs.getInt("s_${day}_$idx", 0),
                turnsToday = prefs.getInt("t_${day}_$idx", 0)
            )
        }
    }

    private fun maskKey(key: String): String {
        if (key.length <= 10) return "••••"
        return "${key.take(6)}…${key.takeLast(4)}"
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
