package com.cynocor.cynobot.ui.control

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cynocor.cynobot.data.GEMINI_LIVE_MODELS
import com.cynocor.cynobot.data.GEMINI_VOICES
import com.cynocor.cynobot.data.KnowledgeEntry
import com.cynocor.cynobot.data.ThemeMode
import com.cynocor.cynobot.data.VoiceStatus
import com.cynocor.cynobot.ui.CynoUiState
import com.cynocor.cynobot.ui.CynoViewModel
import com.cynocor.cynobot.ui.theme.LocalCynoPalette

private val CONTROL_TABS = listOf("Overview", "Settings", "Crowd", "Knowledge", "Games", "Logs")

@Composable
fun ControlScreen(
    state: CynoUiState,
    vm: CynoViewModel,
    onRequestMicAndStartVoice: () -> Unit,
    onRequestMicAndMonitor: (Boolean) -> Unit,
    onBackToChest: () -> Unit
) {
    val palette = LocalCynoPalette.current
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.bg1, palette.bg2, palette.bg3)))
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToChest) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Chest", tint = palette.text)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Cyno Control", color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text("Standalone Mobile Brain · ${state.settings.voice}", color = palette.muted, fontSize = 12.sp)
            }
            Surface(
                onClick = onBackToChest,
                shape = RoundedCornerShape(999.dp),
                color = palette.accent.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, palette.accent)
            ) {
                Text(
                    "Chest View",
                    color = palette.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Tabs
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = palette.accent,
            edgePadding = 12.dp
        ) {
            CONTROL_TABS.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            title,
                            color = if (selectedTab == idx) palette.accent else palette.muted,
                            fontWeight = if (selectedTab == idx) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        // Tab Content
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            when (selectedTab) {
                0 -> OverviewTab(state, vm, onRequestMicAndStartVoice)
                1 -> SettingsTab(state, vm)
                2 -> CrowdTab(state, vm, onRequestMicAndMonitor)
                3 -> KnowledgeTab(state, vm)
                4 -> GamesControlTab(state, vm)
                5 -> LogsTab(state)
            }
        }
    }
}

@Composable
private fun OverviewTab(
    state: CynoUiState,
    vm: CynoViewModel,
    onStartVoice: () -> Unit
) {
    val palette = LocalCynoPalette.current
    val isLive = state.voiceStatus != VoiceStatus.STANDBY && state.voiceStatus != VoiceStatus.ERROR

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ControlCard("Voice Brain Status") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = state.voiceStatus.name,
                        color = palette.accent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Voice: ${state.settings.voice} · ${state.knowledge.size} IIT facts",
                        color = palette.muted,
                        fontSize = 12.sp
                    )
                }
                Button(
                    onClick = { if (isLive) vm.stopVoiceSession() else onStartVoice() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLive) Color(0xFFD93838) else palette.accent
                    )
                ) {
                    Text(if (isLive) "Stop Voice" else "Start Voice")
                }
            }
        }

        ControlCard("Chest Theme") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ThemeChip("Cynobot Red", state.settings.theme == ThemeMode.RED) {
                    vm.updateSettings { it.copy(theme = ThemeMode.RED) }
                }
                ThemeChip("Cynobot Blue", state.settings.theme == ThemeMode.BLUE) {
                    vm.updateSettings { it.copy(theme = ThemeMode.BLUE) }
                }
            }
        }

        ControlCard("Gemini API Key Pool (${state.keyStatuses.size})") {
            if (state.keyStatuses.isEmpty()) {
                Text(
                    "No API key configured yet. Go to the Settings tab and paste your Google Gemini API key from aistudio.google.com/apikey.",
                    color = Color(0xFFFFCC4D),
                    fontSize = 13.sp
                )
            } else {
                state.keyStatuses.forEach { k ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = (if (k.isPrimary) "Primary " else "Backup #${k.index} ") + k.hint,
                                color = palette.text,
                                fontSize = 14.sp,
                                fontWeight = if (k.isActive) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Text(
                                text = "Today: ${k.sessionsToday} sessions · ${k.turnsToday} turns",
                                color = palette.muted,
                                fontSize = 11.sp
                            )
                        }
                        val statusText = when {
                            k.onCooldown -> "Cooldown ${k.cooldownRemainingSecs}s"
                            k.isActive -> "ACTIVE"
                            else -> "Ready"
                        }
                        Text(
                            text = statusText,
                            color = when {
                                k.onCooldown -> Color(0xFFFFCC4D)
                                k.isActive -> Color(0xFF4ADE80)
                                else -> palette.muted
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { vm.resetKeyCooldowns() }) {
                    Text("Reset Key Cooldowns", color = palette.text)
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(state: CynoUiState, vm: CynoViewModel) {
    val palette = LocalCynoPalette.current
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ControlCard("Gemini API Keys (Auto-Failover)") {
            OutlinedTextField(
                value = primaryKey,
                onValueChange = { primaryKey = it },
                label = { Text("Primary Gemini API Key") },
                singleLine = true,
                visualTransformation = if (showKeys) VisualTransformation.None else PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = backupKeys,
                onValueChange = { backupKeys = it },
                label = { Text("Backup API Keys (one per line)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { showKeys = !showKeys }) {
                    Text(if (showKeys) "Hide Key" else "Show Key", color = palette.muted)
                }
                Button(
                    onClick = {
                        vm.updateSettings {
                            it.copy(
                                primaryApiKey = primaryKey.trim(),
                                backupApiKeys = backupKeys.lines().map { l -> l.trim() }.filter { l -> l.isNotEmpty() },
                                voice = selectedVoice,
                                model = model.trim().ifEmpty { GEMINI_LIVE_MODELS.first() }
                            )
                        }
                        vm.showToast("API & Voice settings saved")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Save Keys & Voice") }
            }
        }

        ControlCard("HD Voice (30 Google Gemini Voices)") {
            val currentLabel = GEMINI_VOICES.firstOrNull { it.value == selectedVoice }?.label ?: selectedVoice
            Box {
                OutlinedButton(
                    onClick = { voiceDropdown = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(currentLabel, color = palette.text)
                }
                DropdownMenu(
                    expanded = voiceDropdown,
                    onDismissRequest = { voiceDropdown = false },
                    modifier = Modifier.background(palette.bg2)
                ) {
                    GEMINI_VOICES.forEach { v ->
                        DropdownMenuItem(
                            text = { Text(v.label, color = palette.text, fontSize = 13.sp) },
                            onClick = {
                                selectedVoice = v.value
                                voiceDropdown = false
                                vm.updateSettings { it.copy(voice = v.value) }
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("Gemini Live Model", color = palette.muted, fontSize = 12.sp)
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GEMINI_LIVE_MODELS.forEachIndexed { i, m ->
                    val short = when (i) {
                        0 -> "3.1 Live"
                        1 -> "2.5 Audio"
                        else -> "2.0 Live"
                    }
                    Surface(
                        onClick = {
                            model = m
                            vm.updateSettings { it.copy(model = m) }
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (model == m) palette.accent.copy(alpha = 0.28f) else palette.glass,
                        border = BorderStroke(1.dp, palette.glassEdge)
                    ) {
                        Text(short, color = palette.text, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                }
            }
        }

        ControlCard("Assistant Persona & Rules") {
            OutlinedTextField(
                value = greeting,
                onValueChange = { greeting = it },
                label = { Text("Welcome Greeting Prompt") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("Custom Team Instructions") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            ToggleRow("Strict Verified Facts Only", strict) { strict = it }
            ToggleRow("Keep Strictly On-Topic (IIT Only)", onTopic) { onTopic = it }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    vm.updateAssistant(
                        state.assistant.copy(
                            greeting = greeting,
                            instructions = instructions,
                            strict = strict,
                            onTopic = onTopic
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save Assistant Rules") }
        }
    }
}

@Composable
private fun CrowdTab(
    state: CynoUiState,
    vm: CynoViewModel,
    onRequestMicAndMonitor: (Boolean) -> Unit
) {
    val palette = LocalCynoPalette.current
    val crowd = state.settings.crowd
    var pinInput by remember(state.settings.staffPin) { mutableStateOf(state.settings.staffPin) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ControlCard("Live Mic Level vs. Crowd Gate") {
            val levelNorm = (state.micLevel / 0.15f).coerceIn(0f, 1f)
            val gateNorm = (crowd.rmsGate / 0.15f).coerceIn(0f, 1f)
            val passesGate = state.micLevel >= crowd.rmsGate

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (passesGate && state.micLevel > 0.002f) "Voice Detected (Above Gate)" else "Ambient Noise (Below Gate)",
                    color = if (passesGate && state.micLevel > 0.002f) Color(0xFF4ADE80) else palette.muted,
                    fontSize = 12.sp
                )
                OutlinedButton(
                    onClick = { onRequestMicAndMonitor(!state.micMonitorActive) }
                ) {
                    Text(if (state.micMonitorActive) "Stop Meter" else "Test Mic", color = palette.text, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Meter bar with gate threshold marker
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.bg3)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(levelNorm)
                        .fillMaxHeight()
                        .background(if (passesGate) Color(0xFF38BDF8) else palette.accent.copy(alpha = 0.6f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(gateNorm.coerceAtLeast(0.01f))
                        .fillMaxHeight(),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(Color.White)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text("Crowd Noise Gate: ${(crowd.rmsGate * 1000).toInt()} mRMS", color = palette.text, fontSize = 13.sp)
            Slider(
                value = crowd.rmsGate,
                onValueChange = { v ->
                    vm.updateSettings { it.copy(crowd = it.crowd.copy(rmsGate = v)) }
                },
                valueRange = 0f..0.12f,
                colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
            )
        }

        ControlCard("Crowd Filtering & Idle Timeout") {
            ToggleRow("Half-Duplex (Block Interruptions While Speaking)", crowd.halfDuplex) { v ->
                vm.updateSettings { it.copy(crowd = it.crowd.copy(halfDuplex = v)) }
            }
            ToggleRow("Crowd-Tuned Gemini VAD (Low Start Sensitivity)", crowd.crowdVad) { v ->
                vm.updateSettings { it.copy(crowd = it.crowd.copy(crowdVad = v)) }
            }
            Spacer(Modifier.height(8.dp))
            Text("Standby Idle Timeout: ${crowd.idleTimeoutSecs}s", color = palette.text, fontSize = 13.sp)
            Slider(
                value = crowd.idleTimeoutSecs.toFloat(),
                onValueChange = { v ->
                    vm.updateSettings { it.copy(crowd = it.crowd.copy(idleTimeoutSecs = v.toInt())) }
                },
                valueRange = 10f..120f,
                colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
            )
        }

        ControlCard("Staff PIN Lock (For Cyno Control)") {
            ToggleRow("Require PIN to open Cyno Control", state.settings.staffPinEnabled) { v ->
                vm.updateSettings { it.copy(staffPinEnabled = v) }
            }
            if (state.settings.staffPinEnabled) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it },
                        label = { Text("Staff PIN") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (pinInput.length >= 4) {
                                vm.updateSettings { it.copy(staffPin = pinInput) }
                                vm.showToast("Staff PIN updated")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                    ) { Text("Save") }
                }
            }
        }
    }
}

@Composable
private fun KnowledgeTab(state: CynoUiState, vm: CynoViewModel) {
    val palette = LocalCynoPalette.current
    var search by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<KnowledgeEntry?>(null) }

    val filtered = remember(state.knowledge, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) state.knowledge
        else state.knowledge.filter {
            it.title.lowercase().contains(q) || it.answer.lowercase().contains(q) || it.keywords.any { k -> k.lowercase().contains(q) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search ${state.knowledge.size} IIT facts…") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    editing = KnowledgeEntry(
                        id = "custom_${System.currentTimeMillis()}",
                        title = "",
                        keywords = emptyList(),
                        answer = "",
                        verified = true
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add")
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.panel,
                    border = BorderStroke(1.dp, palette.glassEdge),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.title,
                                color = palette.text,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { editing = item }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = palette.accent)
                            }
                            IconButton(onClick = { vm.deleteKnowledgeEntry(item.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFFFF6B6B))
                            }
                        }
                        Text(item.answer, color = palette.muted, fontSize = 12.sp, maxLines = 3)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { vm.resetKnowledgeDefaults() },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Restore Default IIT Knowledge Base", color = palette.text) }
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
            containerColor = palette.bg2,
            title = { Text("Edit IIT Fact", color = palette.text) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = keywords, onValueChange = { keywords = it }, label = { Text("Keywords (comma-separated)") })
                    OutlinedTextField(value = answer, onValueChange = { answer = it }, label = { Text("Answer") }, minLines = 3)
                    OutlinedTextField(value = link, onValueChange = { link = it }, label = { Text("QR Link (optional)") }, singleLine = true)
                    ToggleRow("Verified Fact", verified) { verified = it }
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
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editing = null }) { Text("Cancel", color = palette.muted) }
            }
        )
    }
}

@Composable
private fun GamesControlTab(state: CynoUiState, vm: CynoViewModel) {
    val palette = LocalCynoPalette.current
    val g = state.gamesConfig

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ControlCard("Chest Games Visibility") {
            ToggleRow("Enable Games on Chest Screen", g.enabled) { vm.updateGamesConfig(g.copy(enabled = it)) }
            ToggleRow("Word Chain (204k Dict)", g.wordchain) { vm.updateGamesConfig(g.copy(wordchain = it)) }
            ToggleRow("Brain Riddles", g.riddles) { vm.updateGamesConfig(g.copy(riddles = it)) }
            ToggleRow("Memory Match", g.memory) { vm.updateGamesConfig(g.copy(memory = it)) }
            ToggleRow("Picture Puzzle", g.puzzle) { vm.updateGamesConfig(g.copy(puzzle = it)) }
            ToggleRow("Find Your Degree Quiz", g.degree) { vm.updateGamesConfig(g.copy(degree = it)) }
            ToggleRow("Cyno Run Arcade", g.runner) { vm.updateGamesConfig(g.copy(runner = it)) }
        }

        ControlCard("Today's High Scores") {
            state.highScores.forEach { (id, score) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(id.replaceFirstChar { it.uppercase() }, color = palette.text, fontSize = 14.sp)
                    Text(if (score > 0) "$score" else "—", color = palette.accent, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { vm.resetHighScores() }) {
                Text("Reset Daily Scores", color = palette.text)
            }
        }
    }
}

@Composable
private fun LogsTab(state: CynoUiState) {
    val palette = LocalCynoPalette.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.panel)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(state.logs.reversed()) { log ->
            val col = when (log.level) {
                "ERROR" -> Color(0xFFFF6B6B)
                "WARN" -> Color(0xFFFFCC4D)
                else -> palette.text
            }
            Text(
                text = "[${log.timestamp}] ${log.level}: ${log.message}",
                color = col,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun ControlCard(title: String, content: @Composable () -> Unit) {
    val palette = LocalCynoPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.panel,
        border = BorderStroke(1.dp, palette.glassEdge),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalCynoPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = palette.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = palette.accent)
        )
    }
}

@Composable
private fun ThemeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalCynoPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) palette.accent.copy(alpha = 0.28f) else palette.glass,
        border = BorderStroke(1.dp, if (selected) palette.accent else palette.glassEdge)
    ) {
        Text(label, color = palette.text, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
    }
}
