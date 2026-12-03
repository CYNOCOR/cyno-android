package com.cynocor.cynobot.data

data class VoiceOption(
    val value: String,
    val label: String
)

val GEMINI_VOICES: List<VoiceOption> = listOf(
    VoiceOption("Aoede", "Aoede — Breezy, natural (Female)"),
    VoiceOption("Sulafat", "Sulafat — Warm, welcoming (Female)"),
    VoiceOption("Zephyr", "Zephyr — Bright, clear (Female)"),
    VoiceOption("Puck", "Puck — Upbeat, lively (Male)"),
    VoiceOption("Achird", "Achird — Friendly (Male)"),
    VoiceOption("Kore", "Kore — Firm, confident (Female)"),
    VoiceOption("Charon", "Charon — Informative (Male)"),
    VoiceOption("Fenrir", "Fenrir — Excitable, expressive (Male)"),
    VoiceOption("Leda", "Leda — Youthful (Female)"),
    VoiceOption("Orus", "Orus — Firm (Male)"),
    VoiceOption("Callirrhoe", "Callirrhoe — Easy-going (Female)"),
    VoiceOption("Autonoe", "Autonoe — Bright (Female)"),
    VoiceOption("Enceladus", "Enceladus — Breathy (Male)"),
    VoiceOption("Iapetus", "Iapetus — Clear (Male)"),
    VoiceOption("Umbriel", "Umbriel — Easy-going (Male)"),
    VoiceOption("Algieba", "Algieba — Smooth (Male)"),
    VoiceOption("Despina", "Despina — Smooth (Female)"),
    VoiceOption("Erinome", "Erinome — Clear (Female)"),
    VoiceOption("Algenib", "Algenib — Gravelly (Male)"),
    VoiceOption("Rasalgethi", "Rasalgethi — Informative narrator (Male)"),
    VoiceOption("Laomedeia", "Laomedeia — Upbeat (Female)"),
    VoiceOption("Achernar", "Achernar — Soft (Female)"),
    VoiceOption("Alnilam", "Alnilam — Confident (Male)"),
    VoiceOption("Schedar", "Schedar — Even, steady (Male)"),
    VoiceOption("Gacrux", "Gacrux — Mature (Female)"),
    VoiceOption("Pulcherrima", "Pulcherrima — Forward (Male)"),
    VoiceOption("Zubenelgenubi", "Zubenelgenubi — Casual (Male)"),
    VoiceOption("Vindemiatrix", "Vindemiatrix — Gentle (Female)"),
    VoiceOption("Sadachbia", "Sadachbia — Lively (Male)"),
    VoiceOption("Sadaltager", "Sadaltager — Knowledgeable (Male)")
)

val GEMINI_LIVE_MODELS: List<String> = listOf(
    "models/gemini-3.1-flash-live-preview",
    "models/gemini-2.5-flash-native-audio-preview-09-2025",
    "models/gemini-2.0-flash-live-001"
)

data class KnowledgeEntry(
    val id: String,
    val title: String,
    val keywords: List<String>,
    val answer: String,
    val source: String = "",
    val verified: Boolean = true,
    val image: String = "",
    val link: String = ""
) {
    val qrTarget: String
        get() = link.ifBlank {
            source.split(";").firstOrNull()?.trim().orEmpty()
        }
}

data class AssistantConfig(
    val greeting: String = "A visitor just walked up. Welcome them to IIT, say this is Cynobot, and ask how you can help in one short sentence.",
    val instructions: String = "",
    val strict: Boolean = false,
    val onTopic: Boolean = false
)

data class GamesConfig(
    val enabled: Boolean = true,
    val riddles: Boolean = true,
    val memory: Boolean = true,
    val puzzle: Boolean = true,
    val degree: Boolean = true,
    val wordchain: Boolean = true,
    val runner: Boolean = true,
    val timeLimitSecs: Int = 120,
    val idleSecs: Int = 30
)

data class CrowdSettings(
    val rmsGate: Float = 0.0f,         // 0.0 (off by default on phone) to 0.12 normalized RMS threshold
    val halfDuplex: Boolean = false,   // Optional: block mic while Cynobot is speaking (for echoey halls)
    val crowdVad: Boolean = false,     // Optional: Gemini START_SENSITIVITY_LOW for noisy crowds
    val idleTimeoutSecs: Int = 35
)

enum class ThemeMode { RED, BLUE }

enum class VoiceStatus {
    STANDBY,
    CONNECTING,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

data class AppSettings(
    val primaryApiKey: String = "",
    val backupApiKeys: List<String> = emptyList(),
    val voice: String = "Aoede",
    val model: String = "models/gemini-3.1-flash-live-preview",
    val theme: ThemeMode = ThemeMode.RED,
    val staffPinEnabled: Boolean = false,
    val staffPin: String = "1234",
    val fullScreen: Boolean = false,
    val crowd: CrowdSettings = CrowdSettings()
)

data class RiddleItem(
    val level: String,
    val question: String,
    val options: List<String>,
    val answerIndex: Int,
    val why: String
)

data class DegreeLevel(val id: String, val label: String)
data class DegreeOption(val label: String, val tags: Map<String, Int>)
data class DegreeQuestion(val question: String, val options: List<DegreeOption>)
data class DegreeProgramme(val name: String, val tags: Map<String, Int>, val why: String)

data class DegreeQuizData(
    val levels: List<DegreeLevel>,
    val questions: List<DegreeQuestion>,
    val programmesByLevel: Map<String, List<DegreeProgramme>>
)

data class KeyStatusItem(
    val index: Int,
    val hint: String,
    val isPrimary: Boolean,
    val isActive: Boolean,
    val onCooldown: Boolean,
    val cooldownRemainingSecs: Long,
    val sessionsToday: Int,
    val turnsToday: Int
)

data class LogLine(
    val timestamp: String,
    val level: String,
    val message: String
)
