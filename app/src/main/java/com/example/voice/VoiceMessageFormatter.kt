package com.example.voice

/**
 * Pure Kotlin formatter & anti-spam deduplicator for spoken workout prompts.
 * Strictly formats only real recorded workout values; never fabricates data.
 */
object VoiceMessageFormatter {

    fun assistantStarted(language: VoiceLanguage): String = when (language) {
        VoiceLanguage.TR -> "Sesli antrenman asistanı başlatıldı."
        VoiceLanguage.EN -> "Voice workout assistant started."
    }

    fun exerciseStarted(exerciseName: String, totalSets: Int, language: VoiceLanguage): String {
        val cleanName = exerciseName.trim()
        if (cleanName.isEmpty()) return ""
        return when (language) {
            VoiceLanguage.TR ->
                if (totalSets > 0) "Yeni egzersiz: $cleanName. Toplam $totalSets set."
                else "Yeni egzersiz: $cleanName."
            VoiceLanguage.EN ->
                if (totalSets > 0) "Next exercise: $cleanName. $totalSets sets total."
                else "Next exercise: $cleanName."
        }
    }

    fun setCompletedCue(
        settings: VoiceAssistantSettings,
        exerciseName: String,
        completedSets: Int,
        remainingSets: Int,
        repsCompleted: Int?,
        nextExerciseName: String?
    ): String {
        val parts = mutableListOf<String>()
        val isTr = settings.language == VoiceLanguage.TR

        if (settings.announceSetCompleted && completedSets > 0) {
            val base = if (isTr) {
                "$completedSets. set tamamlandı"
            } else {
                "Set $completedSets completed"
            }
            val withReps = if (settings.announceReps && repsCompleted != null && repsCompleted > 0) {
                if (isTr) "$base, $repsCompleted tekrar" else "$base, $repsCompleted reps"
            } else base
            parts.add("$withReps.")
        } else if (settings.announceReps && repsCompleted != null && repsCompleted > 0) {
            parts.add(if (isTr) "$repsCompleted tekrar kaydedildi." else "$repsCompleted reps logged.")
        }

        if (remainingSets > 0) {
            if (settings.announceRemainingSets) {
                parts.add(
                    if (isTr) "$remainingSets set kaldı."
                    else "$remainingSets ${if (remainingSets == 1) "set" else "sets"} remaining."
                )
            }
        } else if (settings.announceExerciseTransition) {
            val nextClean = nextExerciseName?.trim().orEmpty()
            val doneName = exerciseName.trim()
            if (nextClean.isNotEmpty()) {
                parts.add(
                    if (isTr) "$doneName tamamlandı. Sıradaki egzersiz: $nextClean."
                    else "$doneName finished. Up next: $nextClean."
                )
            } else if (doneName.isNotEmpty()) {
                parts.add(
                    if (isTr) "$doneName tamamlandı."
                    else "$doneName finished."
                )
            }
        }

        return parts.joinToString(" ").trim()
    }

    fun restStarted(seconds: Int, language: VoiceLanguage): String {
        if (seconds <= 0) return ""
        return when (language) {
            VoiceLanguage.TR -> "Dinlenme başladı: $seconds saniye."
            VoiceLanguage.EN -> "Rest started: $seconds seconds."
        }
    }

    fun countdownWarning(secondsRemaining: Int, language: VoiceLanguage): String = when (language) {
        VoiceLanguage.TR -> when {
            secondsRemaining >= 10 -> "$secondsRemaining saniye kaldı."
            secondsRemaining == 5 -> "5 saniye kaldı, hazırlanın."
            secondsRemaining in 1..3 -> "$secondsRemaining"
            else -> ""
        }
        VoiceLanguage.EN -> when {
            secondsRemaining >= 10 -> "$secondsRemaining seconds remaining."
            secondsRemaining == 5 -> "5 seconds left, get ready."
            secondsRemaining in 1..3 -> "$secondsRemaining"
            else -> ""
        }
    }

    fun shouldAnnounceCountdownTick(totalSeconds: Int, remainingSeconds: Int): Boolean {
        return when (remainingSeconds) {
            10 -> totalSeconds >= 15
            5 -> totalSeconds >= 10
            3, 2, 1 -> totalSeconds >= 5
            else -> false
        }
    }

    fun restFinished(nextExerciseName: String?, language: VoiceLanguage): String {
        val cleanNext = nextExerciseName?.trim().orEmpty()
        return when (language) {
            VoiceLanguage.TR ->
                if (cleanNext.isNotEmpty()) "Dinlenme bitti. $cleanNext için hazır olun."
                else "Dinlenme bitti. Sonraki sete başlayabilirsiniz."
            VoiceLanguage.EN ->
                if (cleanNext.isNotEmpty()) "Rest is over. Get ready for $cleanNext."
                else "Rest is over. Begin your next set."
        }
    }

    fun workoutCompleted(
        totalExercises: Int,
        completedSets: Int,
        language: VoiceLanguage
    ): String {
        if (completedSets <= 0) return ""
        return when (language) {
            VoiceLanguage.TR ->
                "Tebrikler, antrenman tamamlandı ve kaydedildi. $totalExercises egzersizde toplam $completedSets set tamamladınız."
            VoiceLanguage.EN ->
                "Congratulations, workout completed and saved. You finished $completedSets sets across $totalExercises exercises."
        }
    }

    fun samplePreview(language: VoiceLanguage): String = when (language) {
        VoiceLanguage.TR -> "Sesli antrenman asistanı hazır. 3, 2, 1, sonraki sete başlayabilirsiniz."
        VoiceLanguage.EN -> "Voice workout assistant is ready. 3, 2, 1, begin your next set."
    }
}

/**
 * Prevents excessive or duplicated announcements during rapid workout edits.
 */
class VoiceAnnouncementDeduplicator(
    private val minGapMs: Long = 1000L,
    private val duplicateWindowMs: Long = 2500L
) {
    private var lastKey: String = ""
    private var lastKeyTimeMs: Long = 0L
    private var lastAnyTimeMs: Long = 0L

    fun shouldAllow(key: String, nowMs: Long, bypassGap: Boolean = false): Boolean {
        if (key == lastKey && (nowMs - lastKeyTimeMs) < duplicateWindowMs) {
            return false
        }
        if (!bypassGap && (nowMs - lastAnyTimeMs) < minGapMs) {
            return false
        }
        lastKey = key
        lastKeyTimeMs = nowMs
        lastAnyTimeMs = nowMs
        return true
    }

    fun reset() {
        lastKey = ""
        lastKeyTimeMs = 0L
        lastAnyTimeMs = 0L
    }
}
