package com.cynocor.cynobot.ui.control

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cynocor.cynobot.data.GEMINI_LIVE_MODELS
import com.cynocor.cynobot.data.GEMINI_VOICES
import com.cynocor.cynobot.data.KnowledgeEntry
import com.cynocor.cynobot.data.ThemeMode
import com.cynocor.cynobot.data.VoiceStatus
import com.cynocor.cynobot.ui.CynoUiState
import com.cynocor.cynobot.ui.CynoViewModel
import com.cynocor.cynobot.ui.chest.AssetImage
import com.cynocor.cynobot.ui.theme.AppleLight
import com.cynocor.cynobot.ui.theme.EaseOutQuint
import com.cynocor.cynobot.ui.theme.pressScale

private val CONTROL_TABS = listOf("Overview", "Settings", "Controls", "Knowledge", "Games", "Logs")

private val AppleLightColorScheme = lightColorScheme(
    primary = AppleLight.Accent,
    onPrimary = Color.White,
    background = AppleLight.Bg,
    onBackground = AppleLight.Ink,
    surface = AppleLight.Surface,
    onSurface = AppleLight.Ink,
    surfaceVariant = AppleLight.Fill,
    onSurfaceVariant = AppleLight.Ink2
)

@Composable
fun ControlScreen(
    state: CynoUiState,
    vm: CynoViewModel,
    onRequestMicAndStartVoice: () -> Unit,
    onRequestMicAndMonitor: (Boolean) -> Unit,
    onBackToChest: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val isLive = state.voiceStatus != VoiceStatus.STANDBY && state.voiceStatus != VoiceStatus.ERROR

    MaterialTheme(colorScheme = AppleLightColorScheme) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppleLight.Bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // ---- Apple-style White Top Bar (mirrors PC Cyno Control sidebar brand) ----
            Surface(
                color = AppleLight.Surface,
                shadowElevation = 0.dp
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AssetImage(
                                assetPath = "data/media/cynocor-wolf-black.png",
                                contentDescription = "Cyno Control",
                                modifier = Modifier.size(26.dp)
                            )
                            Column {
                                Text(
                                    text = "Cyno Control",
                                    color = AppleLight.Ink,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.2).sp
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (isLive) AppleLight.Accent else AppleLight.Ink3)
                                    )
                                    Text(
                                        text = when (state.voiceStatus) {
                                            VoiceStatus.STANDBY -> "Standby · ${state.settings.voice}"
                                            VoiceStatus.LISTENING -> "Listening · ${state.settings.voice}"
                                            VoiceStatus.SPEAKING -> "Speaking · ${state.settings.voice}"
                                            VoiceStatus.CONNECTING -> "Connecting…"
                                            VoiceStatus.THINKING -> "Thinking…"
                                            VoiceStatus.ERROR -> "Offline"
                                        },
                                        color = AppleLight.Ink2,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        // Pill "Chest" button
                        Surface(
                            onClick = onBackToChest,
                            shape = RoundedCornerShape(999.dp),
                            color = AppleLight.Accent,
                            modifier = Modifier.pressScale(0.95f)
                        ) {
                            Text(
                                text = "Chest",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                            )
                        }
                    }

                    // ---- Clean Apple Pill Tab Strip ----
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CONTROL_TABS.forEachIndexed { idx, title ->
                            val active = selectedTab == idx
                            Surface(
                                onClick = { selectedTab = idx },
                                shape = RoundedCornerShape(9.dp),
                                color = if (active) AppleLight.FillStrong else Color.Transparent,
                                modifier = Modifier.pressScale(0.96f)
                            ) {
                                Text(
                                    text = title,
                                    color = if (active) AppleLight.Ink else AppleLight.Ink2,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = AppleLight.Hairline)
                }
            }

            // ---- Animated Tab Content ----
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn(tween(220, easing = EaseOutQuint)) + slideInVertically(tween(240, easing = EaseOutQuint)) { 10 })
                        .togetherWith(fadeOut(tween(140)))
                },
                modifier = Modifier.fillMaxSize(),
                label = "control_tab"
            ) { tab ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    when (tab) {
                        0 -> OverviewTab(state, vm, onRequestMicAndStartVoice, onBackToChest)
                        1 -> SettingsTab(state, vm)
                        2 -> ControlsTab(state, vm, onRequestMicAndMonitor)
                        3 -> KnowledgeTab(state, vm)
                        4 -> GamesControlTab(state, vm)
                        5 -> LogsTab(state)
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewTab(
    state: CynoUiState,
    vm: CynoViewModel,
    onStartVoice: () -> Unit,
    onBackToChest: () -> Unit
) {
    val isLive = state.voiceStatus != VoiceStatus.STANDBY && state.voiceStatus != VoiceStatus.ERROR
    val totalTurns = state.keyStatuses.sumOf { it.turnsToday }
    val totalSessions = state.keyStatuses.sumOf { it.sessionsToday }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ---- Apple Hero Card (matches control-overview.png) ----
        AppleCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = when (state.voiceStatus) {
                        VoiceStatus.STANDBY -> "Cyno is in standby"
                        VoiceStatus.CONNECTING -> "Connecting to Gemini…"
                        VoiceStatus.LISTENING -> "Cyno is listening"
                        VoiceStatus.THINKING -> "Cyno is thinking"
                        VoiceStatus.SPEAKING -> "Cyno is speaking"
                        VoiceStatus.ERROR -> "Cyno is offline"
                    },
                    color = AppleLight.Ink,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = if (state.keyStatuses.isEmpty())
                        "Add a Gemini API key in Settings to start voice conversations."
                    else
                        "Tap Start Cyno or switch to Chest to talk with visitors.",
                    color = AppleLight.Ink2,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ApplePrimaryButton(
                        label = if (isLive) "Stop Cyno" else "Start Cyno",
                        color = if (isLive) AppleLight.Red else AppleLight.Accent,
                        onClick = { if (isLive) vm.stopVoiceSession() else onStartVoice() }
                    )
                    AppleSecondaryButton(label = "Open Chest", onClick = onBackToChest)
                }
            }
        }

        // ---- 2x2 Portrait Stat Tiles (matches PC 4-col tiles, mobile-scaled) ----
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile("Brain", state.voiceStatus.name.lowercase().replaceFirstChar { it.uppercase() }, state.settings.voice, Modifier.weight(1f))
                StatTile("Turns today", "$totalTurns", "$totalSessions sessions", Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile("IIT Facts", "${state.knowledge.size}", if (state.assistant.strict) "Verified only" else "All active", Modifier.weight(1f))
                StatTile("API Keys", "${state.keyStatuses.count { !it.onCooldown }}/${state.keyStatuses.size}", "Healthy keys", Modifier.weight(1f))
            }
        }

        // ---- Live Conversation Card ----
        if (state.userCaption.isNotBlank() || state.botCaption.isNotBlank()) {
            SectionHeader("Live conversation")
            AppleCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.userCaption.isNotBlank()) {
                        Column {
                            Text("Visitor", color = AppleLight.Ink2, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            Text(state.userCaption, color = AppleLight.Ink, fontSize = 14.sp)
                        }
                    }
                    if (state.botCaption.isNotBlank()) {
                        Column {
                            Text("Cyno", color = AppleLight.Ink2, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            Text(state.botCaption, color = AppleLight.Ink, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        // ---- Services & Key Pool ----
        SectionHeader("Services · Gemini Live")
        AppleCard {
            if (state.keyStatuses.isEmpty()) {
                Row(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "No API keys saved yet. Open the Settings tab to add your Gemini API key.",
                        color = AppleLight.Orange,
                        fontSize = 13.sp
                    )
                }
            } else {
                state.keyStatuses.forEachIndexed { idx, k ->
                    if (idx > 0) Hairline()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Key #${k.index + 1} ${k.hint}" + if (k.isPrimary) " · Primary" else "",
                                color = AppleLight.Ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${k.sessionsToday} sessions · ${k.turnsToday} turns today",
                                color = AppleLight.Ink2,
                                fontSize = 12.sp
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            k.onCooldown -> AppleLight.Orange
                                            k.isActive -> AppleLight.Accent
                                            else -> AppleLight.Green
                                        }
                                    )
                            )
                            Text(
                                text = when {
                                    k.onCooldown -> "Cooldown ${k.cooldownRemainingSecs}s"
                                    k.isActive -> "Active"
                                    else -> "Ready"
                                },
                                color = AppleLight.Ink2,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                Hairline()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    AppleSecondaryButton("Reset cooldowns") { vm.resetKeyCooldowns() }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SettingsTab(state: CynoUiState, vm: CynoViewModel) {
    var primaryKey by remember(state.settings.primaryApiKey) { mutableStateOf(state.settings.primaryApiKey) }
    var backupKeys by remember(state.settings.backupApiKeys) { mutableStateOf(state.settings.backupApiKeys.joinToString("\n")) }
    var showKeys by remember { mutableStateOf(false) }
    var selectedVoice by remember(state.settings.voice) { mutableStateOf(state.settings.voice) }
    var voiceDropdown by remember { mutableStateOf(false) }
    var model by remember(state.settings.model) { mutableStateOf(state.settings.model) }

    var greeting by remember(state.assistant.greeting) { mutableStateOf(state.assistant.greeting) }
    var instructions by remember(state.assistant.instructions) { mutableStateOf(state.assistant.instructions) }
    var strict by remember(state.assistant.strict) { mutableStateOf(state.assistant.strict) }
    var onTopic by remember(state.assistant.onTopic) { mutableStateOf(state.assistant.onTopic) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text("Settings", color = AppleLight.Ink, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp)
            Text("Saved locally on this device. Applied immediately.", color = AppleLight.Ink2, fontSize = 13.sp)
        }

        SectionHeader("Online · Gemini")
        AppleCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text("API key (Primary · Key #1)", color = AppleLight.Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text("Free from aistudio.google.com/apikey", color = AppleLight.Ink2, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    AppleInput(
                        value = primaryKey,
                        onValueChange = { primaryKey = it },
                        placeholder = "Paste Gemini API key",
                        password = !showKeys
                    )
                }

                Hairline()

                Column {
                    Text("Backup API keys (auto-failover)", color = AppleLight.Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text("One key per line — switches automatically on 429 quota", color = AppleLight.Ink2, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    AppleInput(
                        value = backupKeys,
                        onValueChange = { backupKeys = it },
                        placeholder = "Paste backup key(s)",
                        singleLine = false,
                        minLines = 2
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppleSecondaryButton(if (showKeys) "Hide" else "Show") { showKeys = !showKeys }
                    ApplePrimaryButton("Save Keys & Voice") {
                        vm.updateSettings {
                            it.copy(
                                primaryApiKey = primaryKey.trim(),
                                backupApiKeys = backupKeys.lines().map { l -> l.trim() }.filter { l -> l.isNotEmpty() },
                                voice = selectedVoice,
                                model = model.trim().ifEmpty { GEMINI_LIVE_MODELS.first() }
                            )
                        }
                        vm.showToast("API & Voice settings saved")
                    }
                }
            }

            Hairline()

            // Voice Picker Row
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Voice (30 Google HD Voices)", color = AppleLight.Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(6.dp))
                val currentLabel = GEMINI_VOICES.firstOrNull { it.value == selectedVoice }?.label ?: selectedVoice
                Box {
                    Surface(
                        onClick = { voiceDropdown = true },
                        shape = RoundedCornerShape(10.dp),
                        color = AppleLight.Fill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScale(0.98f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(currentLabel, color = AppleLight.Ink, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = AppleLight.Ink2)
                        }
                    }
                    DropdownMenu(
                        expanded = voiceDropdown,
                        onDismissRequest = { voiceDropdown = false },
                        modifier = Modifier.background(AppleLight.Surface)
                    ) {
                        GEMINI_VOICES.forEach { v ->
                            DropdownMenuItem(
                                text = { Text(v.label, color = AppleLight.Ink, fontSize = 13.sp) },
                                onClick = {
                                    selectedVoice = v.value
                                    voiceDropdown = false
                                    vm.updateSettings { it.copy(voice = v.value) }
                                }
                            )
                        }
                    }
                }
            }

            Hairline()

            // Model Row
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Model", color = AppleLight.Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                AppleInput(value = model, onValueChange = { model = it }, placeholder = GEMINI_LIVE_MODELS.first())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GEMINI_LIVE_MODELS.forEachIndexed { i, m ->
                        val short = when (i) {
                            0 -> "3.1 Live"
                            1 -> "2.5 Audio"
                            else -> "2.0 Live"
                        }
                        val active = model == m
                        Surface(
                            onClick = {
                                model = m
                                vm.updateSettings { it.copy(model = m) }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) AppleLight.Accent else AppleLight.Fill,
                            modifier = Modifier.pressScale(0.95f)
                        ) {
                            Text(
                                short,
                                color = if (active) Color.White else AppleLight.Ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        SectionHeader("Assistant · Persona & Rules")
        AppleCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Welcome greeting prompt", color = AppleLight.Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                AppleInput(value = greeting, onValueChange = { greeting = it }, placeholder = "Greeting prompt", singleLine = false, minLines = 2)

                Text("Custom team instructions", color = AppleLight.Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                AppleInput(value = instructions, onValueChange = { instructions = it }, placeholder = "Optional extra instructions", singleLine = false, minLines = 2)
            }
            Hairline()
            AppleSwitchRow("Strict verified facts only", "Only answer using confirmed IIT facts", strict) { strict = it }
            Hairline()
            AppleSwitchRow("Stay strictly on-topic", "Keep replies focused on IIT & Cynobot", onTopic) { onTopic = it }
            Hairline()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.End
            ) {
                ApplePrimaryButton("Save Assistant Rules") {
                    vm.updateAssistant(
                        state.assistant.copy(
                            greeting = greeting,
                            instructions = instructions,
                            strict = strict,
                            onTopic = onTopic
                        )
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ControlsTab(
    state: CynoUiState,
    vm: CynoViewModel,
    onRequestMicAndMonitor: (Boolean) -> Unit
) {
    val crowd = state.settings.crowd
    var pinInput by remember(state.settings.staffPin) { mutableStateOf(state.settings.staffPin) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text("Controls", color = AppleLight.Ink, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp)
            Text("Display, full screen, crowd noise filter and staff lock.", color = AppleLight.Ink2, fontSize = 13.sp)
        }

        SectionHeader("Display & Chest Screen")
        AppleCard {
            AppleSwitchRow(
                title = "Full screen mode",
                subtitle = "Hide Android status & navigation bars on the Chest screen",
                checked = state.settings.fullScreen
            ) { enabled ->
                vm.updateSettings { it.copy(fullScreen = enabled) }
            }
            Hairline()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Chest glow color", color = AppleLight.Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text("Neon Red or Blue theme", color = AppleLight.Ink2, fontSize = 12.sp)
                }
                // Apple-style segmented control
                Surface(shape = RoundedCornerShape(9.dp), color = AppleLight.Fill) {
                    Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        SegmentPill("Red", state.settings.theme == ThemeMode.RED) {
                            vm.updateSettings { it.copy(theme = ThemeMode.RED) }
                        }
                        SegmentPill("Blue", state.settings.theme == ThemeMode.BLUE) {
                            vm.updateSettings { it.copy(theme = ThemeMode.BLUE) }
                        }
                    }
                }
            }
        }

        SectionHeader("Crowd noise filter")
        AppleCard {
            Column(modifier = Modifier.padding(16.dp)) {
                val levelNorm = (state.micLevel / 0.15f).coerceIn(0f, 1f)
                val gateNorm = (crowd.rmsGate / 0.15f).coerceIn(0f, 1f)
                val passesGate = state.micLevel >= crowd.rmsGate && state.micLevel > 0.002f

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Live mic level vs. gate", color = AppleLight.Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            text = if (passesGate) "Voice passes gate" else "Ambient noise blocked",
                            color = if (passesGate) AppleLight.Accent else AppleLight.Ink2,
                            fontSize = 12.sp
                        )
                    }
                    AppleSecondaryButton(if (state.micMonitorActive) "Stop meter" else "Test mic") {
                        onRequestMicAndMonitor(!state.micMonitorActive)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(AppleLight.Fill)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(levelNorm)
                            .fillMaxHeight()
                            .background(if (passesGate) AppleLight.Accent else AppleLight.Ink3)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(gateNorm.coerceAtLeast(0.01f))
                            .fillMaxHeight(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .fillMaxHeight()
                                .background(AppleLight.Ink)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Crowd noise gate · ${(crowd.rmsGate * 1000).toInt()} mRMS", color = AppleLight.Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Slider(
                    value = crowd.rmsGate,
                    onValueChange = { v -> vm.updateSettings { it.copy(crowd = it.crowd.copy(rmsGate = v)) } },
                    valueRange = 0f..0.12f,
                    colors = SliderDefaults.colors(thumbColor = AppleLight.Accent, activeTrackColor = AppleLight.Accent)
                )
            }
            Hairline()
            AppleSwitchRow("Block interruptions while speaking", "Half-duplex mode for loud or echoey halls", crowd.halfDuplex) { v ->
                vm.updateSettings { it.copy(crowd = it.crowd.copy(halfDuplex = v)) }
            }
            Hairline()
            AppleSwitchRow("Crowd-tuned Gemini VAD", "Lower start sensitivity to ignore background chatter", crowd.crowdVad) { v ->
                vm.updateSettings { it.copy(crowd = it.crowd.copy(crowdVad = v)) }
            }
            Hairline()
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Standby idle timeout · ${crowd.idleTimeoutSecs}s", color = AppleLight.Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Slider(
                    value = crowd.idleTimeoutSecs.toFloat(),
                    onValueChange = { v -> vm.updateSettings { it.copy(crowd = it.crowd.copy(idleTimeoutSecs = v.toInt())) } },
                    valueRange = 10f..120f,
                    colors = SliderDefaults.colors(thumbColor = AppleLight.Accent, activeTrackColor = AppleLight.Accent)
                )
            }
        }

        SectionHeader("Staff lock")
        AppleCard {
            AppleSwitchRow("Require PIN for Cyno Control", "Prevents visitors from opening Settings", state.settings.staffPinEnabled) { v ->
                vm.updateSettings { it.copy(staffPinEnabled = v) }
            }
            if (state.settings.staffPinEnabled) {
                Hairline()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        AppleInput(value = pinInput, onValueChange = { pinInput = it }, placeholder = "4+ digit PIN")
                    }
                    ApplePrimaryButton("Save PIN") {
                        if (pinInput.length >= 4) {
                            vm.updateSettings { it.copy(staffPin = pinInput) }
                            vm.showToast("Staff PIN updated")
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun KnowledgeTab(state: CynoUiState, vm: CynoViewModel) {
    var search by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<KnowledgeEntry?>(null) }

    val filtered = remember(state.knowledge, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) state.knowledge
        else state.knowledge.filter {
            it.title.lowercase().contains(q) || it.answer.lowercase().contains(q) || it.keywords.any { k -> k.lowercase().contains(q) }
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                AppleInput(value = search, onValueChange = { search = it }, placeholder = "Search ${state.knowledge.size} IIT facts…")
            }
            Surface(
                onClick = {
                    editing = KnowledgeEntry(
                        id = "custom_${System.currentTimeMillis()}",
                        title = "",
                        keywords = emptyList(),
                        answer = "",
                        verified = true
                    )
                },
                shape = RoundedCornerShape(10.dp),
                color = AppleLight.Accent,
                modifier = Modifier
                    .size(44.dp)
                    .pressScale(0.93f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add", tint = Color.White)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { item ->
                AppleCard {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.title,
                                color = AppleLight.Ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { editing = item }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = AppleLight.Accent, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { vm.deleteKnowledgeEntry(item.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = AppleLight.Red, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(item.answer, color = AppleLight.Ink2, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        AppleSecondaryButton("Restore default IIT facts", modifier = Modifier.fillMaxWidth()) {
            vm.resetKnowledgeDefaults()
        }
    }

    if (editing != null) {
        val current = editing!!
        var title by remember(current.id) { mutableStateOf(current.title) }
        var keywords by remember(current.id) { mutableStateOf(current.keywords.joinToString(", ")) }
        var answer by remember(current.id) { mutableStateOf(current.answer) }
        var link by remember(current.id) { mutableStateOf(current.link) }
        var verified by remember(current.id) { mutableStateOf(current.verified) }

        AlertDialog(
            onDismissRequest = { editing = null },
            containerColor = AppleLight.Surface,
            title = { Text("Edit IIT Fact", color = AppleLight.Ink, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppleInput(value = title, onValueChange = { title = it }, placeholder = "Title")
                    AppleInput(value = keywords, onValueChange = { keywords = it }, placeholder = "Keywords (comma-separated)")
                    AppleInput(value = answer, onValueChange = { answer = it }, placeholder = "Answer", singleLine = false, minLines = 3)
                    AppleInput(value = link, onValueChange = { link = it }, placeholder = "QR Link (optional)")
                    AppleSwitchRow("Verified fact", null, verified) { verified = it }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() && answer.isNotBlank()) {
                            vm.upsertKnowledgeEntry(
                                current.copy(
                                    title = title.trim(),
                                    keywords = keywords.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                    answer = answer.trim(),
                                    link = link.trim(),
                                    verified = verified
                                )
                            )
                            editing = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppleLight.Accent)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editing = null }) { Text("Cancel", color = AppleLight.Ink2) }
            }
        )
    }
}

@Composable
private fun GamesControlTab(state: CynoUiState, vm: CynoViewModel) {
    val g = state.gamesConfig

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader("Chest games")
        AppleCard {
            AppleSwitchRow("Enable games on Chest screen", null, g.enabled) { vm.updateGamesConfig(g.copy(enabled = it)) }
            Hairline()
            AppleSwitchRow("Word Chain (204k dict)", null, g.wordchain) { vm.updateGamesConfig(g.copy(wordchain = it)) }
            Hairline()
            AppleSwitchRow("Brain Riddles", null, g.riddles) { vm.updateGamesConfig(g.copy(riddles = it)) }
            Hairline()
            AppleSwitchRow("Memory Match", null, g.memory) { vm.updateGamesConfig(g.copy(memory = it)) }
            Hairline()
            AppleSwitchRow("Picture Puzzle", null, g.puzzle) { vm.updateGamesConfig(g.copy(puzzle = it)) }
            Hairline()
            AppleSwitchRow("Find Your Degree quiz", null, g.degree) { vm.updateGamesConfig(g.copy(degree = it)) }
            Hairline()
            AppleSwitchRow("Cyno Run arcade", null, g.runner) { vm.updateGamesConfig(g.copy(runner = it)) }
        }

        SectionHeader("Today's high scores")
        AppleCard {
            state.highScores.entries.forEachIndexed { idx, (id, score) ->
                if (idx > 0) Hairline()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(id.replaceFirstChar { it.uppercase() }, color = AppleLight.Ink, fontSize = 14.sp)
                    Text(if (score > 0) "$score" else "—", color = AppleLight.Accent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
            Hairline()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.End
            ) {
                AppleSecondaryButton("Reset daily scores") { vm.resetHighScores() }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun LogsTab(state: CynoUiState) {
    AppleCard(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            items(state.logs.reversed()) { log ->
                val col = when (log.level) {
                    "ERROR" -> AppleLight.Red
                    "WARN" -> AppleLight.Orange
                    else -> AppleLight.Ink
                }
                Text(
                    text = "[${log.timestamp}] ${log.level} · ${log.message}",
                    color = col,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

// ---------- Apple Design Language Reusable Components ----------

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        color = AppleLight.Ink2,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 12.dp, bottom = 2.dp)
    )
}

@Composable
private fun AppleCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AppleLight.Surface,
        border = BorderStroke(0.5.dp, AppleLight.Hairline),
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(content = content)
    }
}

@Composable
private fun Hairline() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = AppleLight.Hairline,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun StatTile(label: String, value: String, note: String, modifier: Modifier = Modifier) {
    AppleCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, color = AppleLight.Ink2, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            Text(value, color = AppleLight.Ink, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(note, color = AppleLight.Ink3, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ApplePrimaryButton(
    label: String,
    color: Color = AppleLight.Accent,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = color,
        modifier = Modifier.pressScale(0.96f)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun AppleSecondaryButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = AppleLight.Fill,
        modifier = modifier.pressScale(0.96f)
    ) {
        Text(
            text = label,
            color = AppleLight.Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun SegmentPill(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(7.dp),
        color = if (active) AppleLight.Surface else Color.Transparent,
        shadowElevation = if (active) 1.dp else 0.dp,
        modifier = Modifier.pressScale(0.95f)
    ) {
        Text(
            text = label,
            color = if (active) AppleLight.Ink else AppleLight.Ink2,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun AppleSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = AppleLight.Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = AppleLight.Ink2, fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AppleLight.Green,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = AppleLight.FillStrong,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun AppleInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    password: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = AppleLight.Ink3, fontSize = 14.sp) },
        singleLine = singleLine,
        minLines = minLines,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = AppleLight.Ink,
            unfocusedTextColor = AppleLight.Ink,
            focusedContainerColor = AppleLight.Fill,
            unfocusedContainerColor = AppleLight.Fill,
            focusedBorderColor = AppleLight.Accent,
            unfocusedBorderColor = Color.Transparent,
            cursorColor = AppleLight.Accent
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
