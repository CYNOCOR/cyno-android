package com.cynocor.cynobot.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cynocor.cynobot.data.AppSettings
import com.cynocor.cynobot.data.AssistantConfig
import com.cynocor.cynobot.data.CrowdSettings
import com.cynocor.cynobot.data.CynoRepository
import com.cynocor.cynobot.data.DegreeQuizData
import com.cynocor.cynobot.data.GamesConfig
import com.cynocor.cynobot.data.KeyPool
import com.cynocor.cynobot.data.KeyStatusItem
import com.cynocor.cynobot.data.KnowledgeEntry
import com.cynocor.cynobot.data.LogLine
import com.cynocor.cynobot.data.RiddleItem
import com.cynocor.cynobot.data.ThemeMode
import com.cynocor.cynobot.data.VoiceStatus
import com.cynocor.cynobot.data.WordChainEngine
import com.cynocor.cynobot.voice.AudioEngine
import com.cynocor.cynobot.voice.GeminiLiveClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppScreen { CHEST, GAMES, CONTROL }

data class CynoUiState(
    val screen: AppScreen = AppScreen.CHEST,
    val activeGameId: String? = null,
    val voiceStatus: VoiceStatus = VoiceStatus.STANDBY,
    val muted: Boolean = false,
    val micLevel: Float = 0f,
    val speakerLevel: Float = 0f,
    val micMonitorActive: Boolean = false,
    val userCaption: String = "",
    val botCaption: String = "",
    val activeCard: KnowledgeEntry? = null,
    val toastMessage: String? = null,
    val settings: AppSettings = AppSettings(),
    val assistant: AssistantConfig = AssistantConfig(),
    val knowledge: List<KnowledgeEntry> = emptyList(),
    val gamesConfig: GamesConfig = GamesConfig(),
    val keyStatuses: List<KeyStatusItem> = emptyList(),
    val logs: List<LogLine> = emptyList(),
    val highScores: Map<String, Int> = emptyMap(),
    val wordChainDictReady: Boolean = false
)

class CynoViewModel(app: Application) : AndroidViewModel(app) {

    val repo = CynoRepository(app)
    val keyPool = KeyPool(app)
    val wordChainEngine = WordChainEngine(app)

    val riddles: List<RiddleItem> by lazy { repo.loadRiddles() }
    val degreeQuiz: DegreeQuizData by lazy { repo.loadDegreeQuiz() }
    val puzzleAssets: List<String> by lazy { repo.listPuzzleAssets() }

    private val _ui = MutableStateFlow(CynoUiState())
    val ui: StateFlow<CynoUiState> = _ui.asStateFlow()

    private var activeKeyIndex: Int = -1
    private var lastActivityMs: Long = System.currentTimeMillis()
    private var idleWatchdogJob: Job? = null
    private var toastJob: Job? = null
    private var botTurnBuffer = StringBuilder()
    private var userTurnBuffer = StringBuilder()
    private var pendingTextAfterConnect: String? = null

    private val audioEngine = AudioEngine(
        scope = viewModelScope,
        onMicLevel = { lvl -> _ui.update { it.copy(micLevel = lvl) } },
        onSpeakerLevel = { lvl -> _ui.update { it.copy(speakerLevel = lvl) } }
    )

    private val geminiClient: GeminiLiveClient = GeminiLiveClient(
        onSetupComplete = {
            log("INFO", "Gemini Live connected (${_ui.value.settings.voice})")
            lastActivityMs = System.currentTimeMillis()
            if (activeKeyIndex >= 0) {
                keyPool.recordSession(activeKeyIndex)
                refreshKeyStatuses()
            }
            audioEngine.startPlayback()
            audioEngine.startCapture { pcm ->
                if (_ui.value.voiceStatus == VoiceStatus.LISTENING || _ui.value.voiceStatus == VoiceStatus.SPEAKING || _ui.value.voiceStatus == VoiceStatus.THINKING) {
                    geminiClient.sendPcmAudio(pcm)
                }
            }
            _ui.update { it.copy(voiceStatus = VoiceStatus.LISTENING) }
            startIdleWatchdog()

            val pending = pendingTextAfterConnect
            pendingTextAfterConnect = null
            if (!pending.isNullOrBlank()) {
                sendTextQuestion(pending)
            } else {
                // Trigger Cynobot's welcome greeting
                val greetPrompt = _ui.value.assistant.greeting.trim()
                if (greetPrompt.isNotEmpty()) {
                    geminiClient.sendTextPrompt(greetPrompt)
                }
            }
        },
        onAudioChunk = { pcm ->
            lastActivityMs = System.currentTimeMillis()
            audioEngine.botSpeaking = true
            audioEngine.enqueueAudio(pcm)
            if (_ui.value.voiceStatus != VoiceStatus.SPEAKING) {
                _ui.update { it.copy(voiceStatus = VoiceStatus.SPEAKING) }
            }
        },
        onUserTranscript = { chunk ->
            lastActivityMs = System.currentTimeMillis()
            userTurnBuffer.append(chunk)
            val fullUser = userTurnBuffer.toString().trim()
            _ui.update { it.copy(userCaption = fullUser) }
            // Match IIT knowledge card on user's question
            val matched = repo.matchKnowledgeCard(fullUser, _ui.value.knowledge, _ui.value.assistant.strict)
            if (matched != null) {
                _ui.update { it.copy(activeCard = matched) }
            }
        },
        onBotTranscript = { chunk ->
            lastActivityMs = System.currentTimeMillis()
            botTurnBuffer.append(chunk)
            val fullBot = botTurnBuffer.toString().trim()
            _ui.update { it.copy(botCaption = fullBot) }
            if (_ui.value.activeCard == null) {
                val matched = repo.matchKnowledgeCard(fullBot, _ui.value.knowledge, _ui.value.assistant.strict)
                if (matched != null) {
                    _ui.update { it.copy(activeCard = matched) }
                }
            }
        },
        onTurnComplete = {
            lastActivityMs = System.currentTimeMillis()
            audioEngine.botSpeaking = false
            if (activeKeyIndex >= 0) {
                keyPool.recordTurn(activeKeyIndex)
                refreshKeyStatuses()
            }
            userTurnBuffer.clear()
            botTurnBuffer.clear()
            if (_ui.value.voiceStatus != VoiceStatus.STANDBY) {
                _ui.update { it.copy(voiceStatus = VoiceStatus.LISTENING) }
            }
        },
        onInterrupted = {
            audioEngine.flushPlayback()
            audioEngine.botSpeaking = false
            botTurnBuffer.clear()
            _ui.update { it.copy(voiceStatus = VoiceStatus.LISTENING) }
        },
        onQuotaError = { reason ->
            log("WARN", "API key #${activeKeyIndex + 1} quota hit: $reason")
            val switched = if (activeKeyIndex >= 0) keyPool.markQuotaExceeded(activeKeyIndex) else false
            refreshKeyStatuses()
            if (switched) {
                showToast("Quota hit — switching to backup API key…")
                log("INFO", "Auto-failing over to next healthy Gemini API key")
                viewModelScope.launch {
                    delay(400)
                    startVoiceSession()
                }
            } else {
                stopVoiceSession()
                _ui.update { it.copy(voiceStatus = VoiceStatus.ERROR) }
                showToast("All Gemini API keys hit quota. Add a backup key in Cyno Control.")
            }
        },
        onError = { msg ->
            log("ERROR", msg)
            stopVoiceSession()
            _ui.update { it.copy(voiceStatus = VoiceStatus.ERROR) }
            showToast(msg)
        },
        onClosed = { reason ->
            log("INFO", "Session ended: $reason")
            stopVoiceSession()
        }
    )

    init {
        loadAllData()
        viewModelScope.launch(Dispatchers.IO) {
            wordChainEngine.preloadDictionary()
            _ui.update { it.copy(wordChainDictReady = true) }
            log("INFO", "Word Chain dictionary ready")
        }
    }

    private fun loadAllData() {
        val settings = repo.loadSettings()
        val knowledge = repo.loadKnowledge()
        val assistant = repo.loadAssistant()
        val games = repo.loadGamesConfig()
        keyPool.configure(settings.primaryApiKey, settings.backupApiKeys)
        applyCrowdToAudio(settings.crowd)
        _ui.update {
            it.copy(
                settings = settings,
                knowledge = knowledge,
                assistant = assistant,
                gamesConfig = games,
                keyStatuses = keyPool.snapshot(),
                highScores = loadScoresMap()
            )
        }
        log("INFO", "Cynobot Android initialized (${knowledge.size} IIT facts loaded)")
    }

    private fun loadScoresMap(): Map<String, Int> = mapOf(
        "riddles" to repo.getBestScore("riddles"),
        "memory" to repo.getBestScore("memory"),
        "puzzle" to repo.getBestScore("puzzle"),
        "wordchain" to repo.getBestScore("wordchain"),
        "runner" to repo.getBestScore("runner")
    )

    // ---------- Navigation ----------

    fun openScreen(screen: AppScreen) {
        if (screen != AppScreen.CONTROL && _ui.value.micMonitorActive) {
            setMicMonitor(false)
        }
        _ui.update { it.copy(screen = screen, activeGameId = if (screen == AppScreen.GAMES) it.activeGameId else null) }
    }

    fun openGame(gameId: String?) {
        _ui.update { it.copy(screen = AppScreen.GAMES, activeGameId = gameId) }
    }

    // ---------- Voice Session ----------

    fun startVoiceSession(initialQuestion: String? = null) {
        if (!keyPool.hasAnyKey()) {
            showToast("Add your Gemini API key in Cyno Control → Settings first")
            openScreen(AppScreen.CONTROL)
            return
        }
        val picked = keyPool.currentKey() ?: return
        activeKeyIndex = picked.first
        val apiKey = picked.second

        if (_ui.value.micMonitorActive) {
            audioEngine.stopCapture()
            _ui.update { it.copy(micMonitorActive = false) }
        }

        pendingTextAfterConnect = initialQuestion
        userTurnBuffer.clear()
        botTurnBuffer.clear()

        val s = _ui.value.settings
        val sysPrompt = repo.buildSystemInstruction(_ui.value.knowledge, _ui.value.assistant)

        _ui.update {
            it.copy(
                voiceStatus = VoiceStatus.CONNECTING,
                userCaption = initialQuestion.orEmpty(),
                botCaption = "",
                muted = false
            )
        }
        audioEngine.muted = false
        applyCrowdToAudio(s.crowd)

        log("INFO", "Connecting to Gemini Live (${s.model}, voice=${s.voice}, key #${activeKeyIndex + 1})…")
        geminiClient.connect(
            apiKey = apiKey,
            model = s.model,
            voiceName = s.voice,
            systemInstruction = sysPrompt,
            crowdVad = s.crowd.crowdVad
        )
    }

    fun stopVoiceSession() {
        idleWatchdogJob?.cancel()
        idleWatchdogJob = null
        geminiClient.disconnect()
        audioEngine.releaseAll()
        audioEngine.botSpeaking = false
        _ui.update {
            it.copy(
                voiceStatus = VoiceStatus.STANDBY,
                micLevel = 0f,
                speakerLevel = 0f,
                muted = false
            )
        }
    }

    fun toggleMute() {
        val next = !_ui.value.muted
        audioEngine.muted = next
        _ui.update { it.copy(muted = next) }
    }

    fun sendTextQuestion(question: String) {
        val q = question.trim()
        if (q.isEmpty()) return

        // Show matching IIT card immediately even while Gemini replies
        val matched = repo.matchKnowledgeCard(q, _ui.value.knowledge, _ui.value.assistant.strict)
        _ui.update { it.copy(userCaption = q, activeCard = matched ?: it.activeCard) }

        if (_ui.value.voiceStatus == VoiceStatus.STANDBY || _ui.value.voiceStatus == VoiceStatus.ERROR) {
            startVoiceSession(initialQuestion = q)
            return
        }
        lastActivityMs = System.currentTimeMillis()
        botTurnBuffer.clear()
        _ui.update { it.copy(voiceStatus = VoiceStatus.THINKING) }
        geminiClient.sendTextPrompt(q)
    }

    fun showQuickCard(factId: String) {
        val entry = _ui.value.knowledge.firstOrNull { it.id == factId } ?: return
        _ui.update { it.copy(activeCard = entry) }
    }

    fun dismissCard() {
        _ui.update { it.copy(activeCard = null) }
    }

    private fun startIdleWatchdog() {
        idleWatchdogJob?.cancel()
        idleWatchdogJob = viewModelScope.launch {
            while (true) {
                delay(2000)
                val status = _ui.value.voiceStatus
                if (status == VoiceStatus.STANDBY || status == VoiceStatus.ERROR) break
                val timeoutMs = _ui.value.settings.crowd.idleTimeoutSecs * 1000L
                if (timeoutMs > 0 && status == VoiceStatus.LISTENING && System.currentTimeMillis() - lastActivityMs > timeoutMs) {
                    log("INFO", "Idle timeout (${_ui.value.settings.crowd.idleTimeoutSecs}s) reached — returning to Standby")
                    stopVoiceSession()
                    showToast("Returned to standby after inactivity")
                    break
                }
            }
        }
    }

    // ---------- Cyno Control Updates ----------

    fun setMicMonitor(enabled: Boolean) {
        if (_ui.value.voiceStatus != VoiceStatus.STANDBY && _ui.value.voiceStatus != VoiceStatus.ERROR) {
            _ui.update { it.copy(micMonitorActive = false) }
            return
        }
        if (enabled) {
            audioEngine.startCapture(onPcmChunk = null)
            _ui.update { it.copy(micMonitorActive = true) }
        } else {
            audioEngine.stopCapture()
            _ui.update { it.copy(micMonitorActive = false, micLevel = 0f) }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_ui.value.settings)
        repo.saveSettings(updated)
        keyPool.configure(updated.primaryApiKey, updated.backupApiKeys)
        applyCrowdToAudio(updated.crowd)
        _ui.update {
            it.copy(
                settings = updated,
                keyStatuses = keyPool.snapshot()
            )
        }
    }

    fun toggleTheme() {
        updateSettings {
            it.copy(theme = if (it.theme == ThemeMode.RED) ThemeMode.BLUE else ThemeMode.RED)
        }
    }

    fun resetKeyCooldowns() {
        keyPool.resetCooldowns()
        refreshKeyStatuses()
        showToast("API key cooldowns cleared")
        log("INFO", "API key cooldowns reset")
    }

    private fun refreshKeyStatuses() {
        _ui.update { it.copy(keyStatuses = keyPool.snapshot()) }
    }

    fun updateAssistant(cfg: AssistantConfig) {
        repo.saveAssistant(cfg)
        _ui.update { it.copy(assistant = cfg) }
        showToast("Assistant settings saved")
    }

    fun upsertKnowledgeEntry(entry: KnowledgeEntry) {
        val list = _ui.value.knowledge.toMutableList()
        val idx = list.indexOfFirst { it.id == entry.id }
        if (idx >= 0) list[idx] = entry else list.add(0, entry)
        repo.saveKnowledge(list)
        _ui.update { it.copy(knowledge = list) }
        showToast("Saved \"${entry.title}\"")
    }

    fun deleteKnowledgeEntry(id: String) {
        val list = _ui.value.knowledge.filterNot { it.id == id }
        repo.saveKnowledge(list)
        _ui.update { it.copy(knowledge = list) }
        showToast("Fact removed")
    }

    fun resetKnowledgeDefaults() {
        val defaults = repo.resetKnowledgeToDefaults()
        _ui.update { it.copy(knowledge = defaults) }
        showToast("Restored ${defaults.size} default IIT facts")
    }

    fun updateGamesConfig(cfg: GamesConfig) {
        repo.saveGamesConfig(cfg)
        _ui.update { it.copy(gamesConfig = cfg) }
    }

    fun recordGameScore(gameId: String, score: Int, lowerIsBetter: Boolean = false): Boolean {
        val isBest = repo.submitScore(gameId, score, lowerIsBetter)
        _ui.update { it.copy(highScores = loadScoresMap()) }
        if (isBest) showToast("New daily best in ${gameId.replaceFirstChar { it.uppercase() }}!")
        return isBest
    }

    fun resetHighScores() {
        repo.resetTodayScores()
        _ui.update { it.copy(highScores = loadScoresMap()) }
        showToast("Daily high scores reset")
    }

    private fun applyCrowdToAudio(crowd: CrowdSettings) {
        audioEngine.rmsGate = crowd.rmsGate
        audioEngine.halfDuplex = crowd.halfDuplex
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _ui.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(3200)
            _ui.update { it.copy(toastMessage = null) }
        }
    }

    fun log(level: String, message: String) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        _ui.update { state ->
            val next = (state.logs + LogLine(ts, level, message)).takeLast(200)
            state.copy(logs = next)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopVoiceSession()
    }
}
