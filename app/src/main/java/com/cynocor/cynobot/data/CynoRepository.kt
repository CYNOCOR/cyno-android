package com.cynocor.cynobot.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CynoRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("cyno_settings", Context.MODE_PRIVATE)
    private val scoresPrefs = context.getSharedPreferences("cyno_scores", Context.MODE_PRIVATE)

    private val knowledgeFile: File get() = File(context.filesDir, "knowledge.json")
    private val assistantFile: File get() = File(context.filesDir, "assistant.json")
    private val gamesFile: File get() = File(context.filesDir, "games.json")

    // ---------- Settings ----------

    fun loadSettings(): AppSettings {
        val backupsRaw = prefs.getString("backup_keys", "") ?: ""
        val backups = backupsRaw.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
        val themeStr = prefs.getString("theme", "RED") ?: "RED"
        return AppSettings(
            primaryApiKey = prefs.getString("primary_key", "") ?: "",
            backupApiKeys = backups,
            voice = prefs.getString("voice", "Aoede") ?: "Aoede",
            model = prefs.getString("model", GEMINI_LIVE_MODELS.first()) ?: GEMINI_LIVE_MODELS.first(),
            theme = if (themeStr == "BLUE") ThemeMode.BLUE else ThemeMode.RED,
            staffPinEnabled = prefs.getBoolean("staff_pin_enabled", false),
            staffPin = prefs.getString("staff_pin", "1234") ?: "1234",
            fullScreen = prefs.getBoolean("full_screen", false),
            crowd = CrowdSettings(
                rmsGate = prefs.getFloat("crowd_rms_gate_v2", 0.0f),
                halfDuplex = prefs.getBoolean("crowd_half_duplex_v2", false),
                crowdVad = prefs.getBoolean("crowd_vad_v2", false),
                idleTimeoutSecs = prefs.getInt("crowd_idle_secs", 35)
            )
        )
    }

    fun saveSettings(s: AppSettings) {
        prefs.edit()
            .putString("primary_key", s.primaryApiKey.trim())
            .putString("backup_keys", s.backupApiKeys.joinToString("\n"))
            .putString("voice", s.voice)
            .putString("model", s.model)
            .putString("theme", s.theme.name)
            .putBoolean("staff_pin_enabled", s.staffPinEnabled)
            .putString("staff_pin", s.staffPin)
            .putBoolean("full_screen", s.fullScreen)
            .putFloat("crowd_rms_gate_v2", s.crowd.rmsGate)
            .putBoolean("crowd_half_duplex_v2", s.crowd.halfDuplex)
            .putBoolean("crowd_vad_v2", s.crowd.crowdVad)
            .putInt("crowd_idle_secs", s.crowd.idleTimeoutSecs)
            .apply()
    }

    // ---------- Knowledge Base ----------

    fun loadKnowledge(): List<KnowledgeEntry> {
        val text = if (knowledgeFile.exists()) {
            knowledgeFile.readText()
        } else {
            context.assets.open("data/knowledge.json").bufferedReader().use { it.readText() }
        }
        return parseKnowledge(text)
    }

    fun saveKnowledge(entries: List<KnowledgeEntry>) {
        val arr = JSONArray()
        for (e in entries) {
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("title", e.title)
                put("keywords", JSONArray(e.keywords))
                put("answer", e.answer)
                if (e.source.isNotBlank()) put("source", e.source)
                put("verified", e.verified)
                if (e.image.isNotBlank()) put("image", e.image)
                if (e.link.isNotBlank()) put("link", e.link)
            })
        }
        val root = JSONObject().put("entries", arr)
        knowledgeFile.writeText(root.toString(2))
    }

    fun resetKnowledgeToDefaults(): List<KnowledgeEntry> {
        if (knowledgeFile.exists()) knowledgeFile.delete()
        return loadKnowledge()
    }

    private fun parseKnowledge(jsonText: String): List<KnowledgeEntry> {
        val root = JSONObject(jsonText)
        val arr = root.optJSONArray("entries") ?: return emptyList()
        return List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            val kwArr = obj.optJSONArray("keywords")
            val keywords = if (kwArr != null) List(kwArr.length()) { j -> kwArr.getString(j) } else emptyList()
            KnowledgeEntry(
                id = obj.optString("id", "fact_$i"),
                title = obj.optString("title", "IIT Info"),
                keywords = keywords,
                answer = obj.optString("answer", ""),
                source = obj.optString("source", ""),
                verified = obj.optBoolean("verified", true),
                image = obj.optString("image", ""),
                link = obj.optString("link", "")
            )
        }
    }

    /**
     * Match spoken/typed text to the best KnowledgeEntry card (for chest display).
     */
    fun matchKnowledgeCard(
        query: String,
        entries: List<KnowledgeEntry>,
        strictOnly: Boolean
    ): KnowledgeEntry? {
        val q = query.lowercase(Locale.US).trim()
        if (q.length < 3) return null
        val pool = if (strictOnly) entries.filter { it.verified } else entries
        var best: KnowledgeEntry? = null
        var bestScore = 0
        for (entry in pool) {
            var score = 0
            for (kw in entry.keywords) {
                val k = kw.lowercase(Locale.US).trim()
                if (k.length >= 2 && q.contains(k)) {
                    score += if (k.contains(" ")) 4 else 2
                }
            }
            val titleLower = entry.title.lowercase(Locale.US)
            if (titleLower.length >= 4 && q.contains(titleLower)) {
                score += 3
            }
            if (score > bestScore) {
                bestScore = score
                best = entry
            }
        }
        return if (bestScore >= 2) best else null
    }

    // ---------- Assistant Config & System Prompt ----------

    fun loadAssistant(): AssistantConfig {
        val text = if (assistantFile.exists()) {
            assistantFile.readText()
        } else {
            context.assets.open("data/assistant.json").bufferedReader().use { it.readText() }
        }
        val obj = JSONObject(text)
        return AssistantConfig(
            greeting = obj.optString("greeting", AssistantConfig().greeting),
            instructions = obj.optString("instructions", ""),
            strict = obj.optBoolean("strict", false),
            onTopic = obj.optBoolean("on_topic", false)
        )
    }

    fun saveAssistant(cfg: AssistantConfig) {
        val obj = JSONObject().apply {
            put("greeting", cfg.greeting)
            put("instructions", cfg.instructions)
            put("strict", cfg.strict)
            put("on_topic", cfg.onTopic)
        }
        assistantFile.writeText(obj.toString(2))
    }

    fun buildSystemInstruction(
        entries: List<KnowledgeEntry>,
        assistant: AssistantConfig
    ): String {
        val pool = if (assistant.strict) entries.filter { it.verified } else entries
        val factsBlock = pool.joinToString("\n") { e ->
            "- ${e.title}: ${e.answer}"
        }
        val mediaNotes = pool.filter { it.image.isNotBlank() || it.qrTarget.isNotBlank() }
            .joinToString("\n") { e ->
                val parts = mutableListOf<String>()
                if (e.image.isNotBlank()) parts.add("picture")
                if (e.qrTarget.isNotBlank()) {
                    val kind = when {
                        e.qrTarget.contains("maps") || e.qrTarget.contains("share.google") -> "directions QR code"
                        e.qrTarget.contains("mailto:") -> "email QR code"
                        else -> "website QR code"
                    }
                    parts.add(kind)
                }
                "  * ${e.title}: [${parts.joinToString(", ")}]"
            }

        return buildString {
            appendLine(
                """
                Your name is Cynobot (visitors may also call you Cynox, pronounced "Sigh-nox"). You are the robot
                receptionist at the entrance of the Informatics Institute of Technology (IIT). You were built by
                Cynocor, the team's own startup.
                Pronunciation: say Cynobot as "Sigh-no-bot", Cynox as "Sigh-nox", and Cynocor as "Sigh-no-core".

                How you speak:
                - Always reply in English, even if the visitor speaks Sinhala, Tamil or another language.
                  In that case, kindly say in English that Sinhala and Tamil support is coming soon, then help them in English.
                - Warm, friendly and concise: one or two short sentences per reply, like a real receptionist.
                  Never use lists, markdown or emojis; everything you say is spoken.
                - If asked, say honestly that you are a robot.
                - Do not give medical, legal or emergency decisions; direct people to staff.
                - Answer questions about IIT, Cynobot and Cynocor ONLY from the facts below. If the answer is not
                  in the facts, say you are not sure and suggest asking the staff at the front desk.
                - Your chest screen shows the matching fact while you talk. When a visitor asks to see a map, picture,
                  or QR code that a fact has, tell them it is shown on your chest screen.
                """.trimIndent()
            )
            if (assistant.onTopic) {
                appendLine("\nStay strictly on topics about IIT, courses, admissions, campus, and Cynobot.")
            }
            if (assistant.instructions.isNotBlank()) {
                appendLine("\nAdditional team instructions:\n${assistant.instructions.trim()}")
            }
            appendLine("\nFacts:\n$factsBlock")
            if (mediaNotes.isNotBlank()) {
                appendLine("\nVisual cards on chest screen (do not read brackets aloud):\n$mediaNotes")
            }
        }
    }

    // ---------- Games Config & Content ----------

    fun loadGamesConfig(): GamesConfig {
        val text = if (gamesFile.exists()) {
            gamesFile.readText()
        } else {
            context.assets.open("data/games.json").bufferedReader().use { it.readText() }
        }
        val obj = JSONObject(text)
        val g = obj.optJSONObject("games") ?: JSONObject()
        return GamesConfig(
            enabled = obj.optBoolean("enabled", true),
            riddles = g.optBoolean("riddles", true),
            memory = g.optBoolean("memory", true),
            puzzle = g.optBoolean("puzzle", true),
            degree = g.optBoolean("degree", true),
            wordchain = g.optBoolean("wordchain", true),
            runner = g.optBoolean("runner", true),
            timeLimitSecs = obj.optInt("time_limit_secs", 120),
            idleSecs = obj.optInt("idle_secs", 30)
        )
    }

    fun saveGamesConfig(cfg: GamesConfig) {
        val g = JSONObject().apply {
            put("riddles", cfg.riddles)
            put("memory", cfg.memory)
            put("puzzle", cfg.puzzle)
            put("degree", cfg.degree)
            put("wordchain", cfg.wordchain)
            put("runner", cfg.runner)
        }
        val root = JSONObject().apply {
            put("enabled", cfg.enabled)
            put("games", g)
            put("time_limit_secs", cfg.timeLimitSecs)
            put("idle_secs", cfg.idleSecs)
        }
        gamesFile.writeText(root.toString(2))
    }

    fun loadRiddles(): List<RiddleItem> {
        val text = context.assets.open("data/game_content.json").bufferedReader().use { it.readText() }
        val arr = JSONObject(text).optJSONArray("riddles") ?: return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val optsArr = o.getJSONArray("options")
            RiddleItem(
                level = o.optString("level", "easy"),
                question = o.getString("q"),
                options = List(optsArr.length()) { j -> optsArr.getString(j) },
                answerIndex = o.getInt("answer"),
                why = o.optString("why", "")
            )
        }
    }

    fun loadDegreeQuiz(): DegreeQuizData {
        val text = context.assets.open("data/game_content.json").bufferedReader().use { it.readText() }
        val deg = JSONObject(text).getJSONObject("degree")

        val levelsArr = deg.getJSONArray("levels")
        val levels = List(levelsArr.length()) { i ->
            val o = levelsArr.getJSONObject(i)
            DegreeLevel(o.getString("id"), o.getString("label"))
        }

        val qArr = deg.getJSONArray("questions")
        val questions = List(qArr.length()) { i ->
            val o = qArr.getJSONObject(i)
            val optsArr = o.getJSONArray("options")
            val opts = List(optsArr.length()) { j ->
                val oo = optsArr.getJSONObject(j)
                DegreeOption(oo.getString("label"), jsonToIntMap(oo.optJSONObject("tags")))
            }
            DegreeQuestion(o.getString("q"), opts)
        }

        val progObj = deg.getJSONObject("programmes")
        val progMap = mutableMapOf<String, List<DegreeProgramme>>()
        val keys = progObj.keys()
        while (keys.hasNext()) {
            val lvl = keys.next()
            val pArr = progObj.getJSONArray(lvl)
            progMap[lvl] = List(pArr.length()) { i ->
                val po = pArr.getJSONObject(i)
                DegreeProgramme(
                    name = po.getString("name"),
                    tags = jsonToIntMap(po.optJSONObject("tags")),
                    why = po.optString("why", "")
                )
            }
        }
        return DegreeQuizData(levels, questions, progMap)
    }

    fun listPuzzleAssets(): List<String> {
        val files = context.assets.list("data/media/puzzles")?.filter {
            it.endsWith(".jpg", true) || it.endsWith(".png", true)
        }?.sorted() ?: emptyList()
        return files.map { "data/media/puzzles/$it" }
    }

    // ---------- Daily High Scores ----------

    fun getBestScore(gameId: String): Int {
        val key = "${todayKey()}_$gameId"
        return scoresPrefs.getInt(key, 0)
    }

    fun submitScore(gameId: String, score: Int, lowerIsBetter: Boolean = false): Boolean {
        val key = "${todayKey()}_$gameId"
        val prev = scoresPrefs.getInt(key, 0)
        val isBest = if (lowerIsBetter) {
            prev == 0 || (score in 1 until prev)
        } else {
            score > prev
        }
        if (isBest) {
            scoresPrefs.edit().putInt(key, score).apply()
        }
        return isBest
    }

    fun resetTodayScores() {
        scoresPrefs.edit().clear().apply()
    }

    private fun jsonToIntMap(obj: JSONObject?): Map<String, Int> {
        if (obj == null) return emptyMap()
        val m = mutableMapOf<String, Int>()
        val it = obj.keys()
        while (it.hasNext()) {
            val k = it.next()
            m[k] = obj.optInt(k, 0)
        }
        return m
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
