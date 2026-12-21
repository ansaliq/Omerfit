package com.example.voice

enum class VoiceLanguage(val code: String, val localeTag: String, val labelTr: String) {
    TR("TR", "tr-TR", "Türkçe"),
    EN("EN", "en-US", "English");

    companion object {
        fun fromCode(raw: String?): VoiceLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: TR
    }
}

enum class VoiceRunState {
    STOPPED,
    ACTIVE,
    PAUSED
}

data class VoiceAssistantSettings(
    val enabled: Boolean = true,
    val silentMode: Boolean = false,
    val language: VoiceLanguage = VoiceLanguage.TR,
    val speechRate: Float = 1.0f,
    val volume: Float = 1.0f,
    val announceExerciseStart: Boolean = true,
    val announceExerciseTransition: Boolean = true,
    val announceSetCompleted: Boolean = true,
    val announceRemainingSets: Boolean = true,
    val announceRestStart: Boolean = true,
    val announceRestEnd: Boolean = true,
    val announceCountdownWarnings: Boolean = true,
    val announceReps: Boolean = false,
    val announceWorkoutCompleted: Boolean = true
) {
    val canSpeakNow: Boolean
        get() = enabled && !silentMode && volume > 0.01f
}

data class VoiceRuntimeStatus(
    val runState: VoiceRunState = VoiceRunState.STOPPED,
    val ttsReady: Boolean = false,
    val lastAnnouncement: String = "",
    val activeExerciseName: String = "",
    val statusDetail: String = "",
    val warningMessage: String? = null,
    val audioInterrupted: Boolean = false
)
