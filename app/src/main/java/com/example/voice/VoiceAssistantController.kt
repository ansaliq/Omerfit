package com.example.voice

import android.content.Context
import kotlinx.coroutines.flow.StateFlow

/**
 * Coordinates user preferences, anti-spam throttling, and [VoiceWorkoutService]
 * synchronized strictly with real workout tracking & rest timer events.
 */
class VoiceAssistantController(
    context: Context
) {
    private val appContext = context.applicationContext
    private val store = VoiceSettingsStore(appContext)
    private val deduplicator = VoiceAnnouncementDeduplicator()

    val settings: StateFlow<VoiceAssistantSettings> = store.settings
    val status: StateFlow<VoiceRuntimeStatus> = VoiceWorkoutBridge.status

    private var lastAnnouncedExerciseId: String = ""

    fun updateSettings(transform: (VoiceAssistantSettings) -> VoiceAssistantSettings) {
        val prev = store.settings.value
        store.update(transform)
        val next = store.settings.value
        if (!next.enabled && status.value.runState != VoiceRunState.STOPPED) {
            stop()
        } else if (next.silentMode && !prev.silentMode && status.value.runState == VoiceRunState.ACTIVE) {
            VoiceWorkoutService.updateMetadata(appContext, status.value.activeExerciseName, "Sessiz mod açık")
        }
    }

    fun toggleSilentMode() {
        updateSettings { it.copy(silentMode = !it.silentMode) }
    }

    fun start(currentExerciseName: String = "", currentExerciseSets: Int = 0) {
        val s = settings.value
        if (!s.enabled) {
            updateSettings { it.copy(enabled = true, silentMode = false) }
        }
        val activeSettings = settings.value
        deduplicator.reset()
        val welcome = if (activeSettings.canSpeakNow) {
            if (currentExerciseName.isNotBlank() && activeSettings.announceExerciseStart) {
                "${VoiceMessageFormatter.assistantStarted(activeSettings.language)} " +
                    VoiceMessageFormatter.exerciseStarted(currentExerciseName, currentExerciseSets, activeSettings.language)
            } else {
                VoiceMessageFormatter.assistantStarted(activeSettings.language)
            }
        } else ""
        VoiceWorkoutService.startSession(appContext, activeSettings, currentExerciseName, welcome)
    }

    fun pause() {
        if (status.value.runState == VoiceRunState.ACTIVE) {
            VoiceWorkoutService.sendSimpleAction(appContext, VoiceWorkoutService.ACTION_PAUSE)
        }
    }

    fun resume() {
        if (status.value.runState == VoiceRunState.PAUSED) {
            VoiceWorkoutService.sendSimpleAction(appContext, VoiceWorkoutService.ACTION_RESUME)
        } else if (status.value.runState == VoiceRunState.STOPPED) {
            start()
        }
    }

    fun stop() {
        deduplicator.reset()
        lastAnnouncedExerciseId = ""
        if (status.value.runState != VoiceRunState.STOPPED) {
            VoiceWorkoutService.sendSimpleAction(appContext, VoiceWorkoutService.ACTION_STOP)
        }
    }

    fun previewVoice() {
        val s = settings.value
        val sample = VoiceMessageFormatter.samplePreview(s.language)
        VoiceWorkoutService.speakCue(
            context = appContext,
            text = sample,
            settings = s.copy(enabled = true, silentMode = false),
            flush = true,
            isPreview = true
        )
    }

    fun onExerciseStarted(exerciseId: String, exerciseName: String, totalSets: Int) {
        val s = settings.value
        if (status.value.runState != VoiceRunState.ACTIVE || !s.canSpeakNow || !s.announceExerciseStart) return
        if (exerciseId.isNotBlank() && exerciseId == lastAnnouncedExerciseId) return
        val key = "ex_start_$exerciseId"
        if (!deduplicator.shouldAllow(key, System.currentTimeMillis())) return
        lastAnnouncedExerciseId = exerciseId
        val text = VoiceMessageFormatter.exerciseStarted(exerciseName, totalSets, s.language)
        VoiceWorkoutService.speakCue(
            context = appContext,
            text = text,
            settings = s,
            flush = false,
            exerciseName = exerciseName,
            detail = "Aktif: $exerciseName"
        )
    }

    fun onSetCompleted(
        exerciseLocalId: String,
        exerciseName: String,
        completedSets: Int,
        remainingSets: Int,
        repsCompleted: Int?,
        nextExerciseId: String?,
        nextExerciseName: String?
    ) {
        val s = settings.value
        if (status.value.runState != VoiceRunState.ACTIVE || !s.canSpeakNow) return
        val text = VoiceMessageFormatter.setCompletedCue(
            settings = s,
            exerciseName = exerciseName,
            completedSets = completedSets,
            remainingSets = remainingSets,
            repsCompleted = repsCompleted,
            nextExerciseName = nextExerciseName
        )
        if (text.isBlank()) return
        val key = "set_${exerciseLocalId}_$completedSets"
        if (!deduplicator.shouldAllow(key, System.currentTimeMillis(), bypassGap = true)) return

        val metaExercise = if (remainingSets == 0 && !nextExerciseName.isNullOrBlank()) nextExerciseName else exerciseName
        if (remainingSets == 0 && !nextExerciseId.isNullOrBlank()) {
            lastAnnouncedExerciseId = nextExerciseId
        }
        VoiceWorkoutService.speakCue(
            context = appContext,
            text = text,
            settings = s,
            flush = false,
            exerciseName = metaExercise,
            detail = "$exerciseName: $completedSets tamamlandı · $remainingSets kaldı"
        )
    }

    fun onRestStarted(totalSeconds: Int, exerciseLabel: String) {
        val s = settings.value
        if (status.value.runState != VoiceRunState.ACTIVE || !s.canSpeakNow || !s.announceRestStart) return
        val text = VoiceMessageFormatter.restStarted(totalSeconds, s.language)
        if (text.isBlank()) return
        if (!deduplicator.shouldAllow("rest_start_$totalSeconds", System.currentTimeMillis())) return
        VoiceWorkoutService.speakCue(
            context = appContext,
            text = text,
            settings = s,
            flush = false,
            exerciseName = exerciseLabel,
            detail = "Dinlenme: $totalSeconds sn"
        )
    }

    fun onRestCountdownTick(totalSeconds: Int, remainingSeconds: Int, exerciseLabel: String) {
        val s = settings.value
        if (status.value.runState != VoiceRunState.ACTIVE || !s.canSpeakNow || !s.announceCountdownWarnings) return
        if (!VoiceMessageFormatter.shouldAnnounceCountdownTick(totalSeconds, remainingSeconds)) return
        val text = VoiceMessageFormatter.countdownWarning(remainingSeconds, s.language)
        if (text.isBlank()) return
        val bypass = remainingSeconds <= 5
        if (!deduplicator.shouldAllow("tick_$remainingSeconds", System.currentTimeMillis(), bypassGap = bypass)) return
        VoiceWorkoutService.speakCue(
            context = appContext,
            text = text,
            settings = s,
            flush = remainingSeconds <= 3,
            exerciseName = exerciseLabel,
            detail = "Kalan dinlenme: $remainingSeconds sn"
        )
    }

    fun onRestFinished(nextExerciseName: String?) {
        val s = settings.value
        if (status.value.runState != VoiceRunState.ACTIVE || !s.canSpeakNow || !s.announceRestEnd) return
        val text = VoiceMessageFormatter.restFinished(nextExerciseName, s.language)
        if (!deduplicator.shouldAllow("rest_end", System.currentTimeMillis(), bypassGap = true)) return
        VoiceWorkoutService.speakCue(
            context = appContext,
            text = text,
            settings = s,
            flush = true,
            exerciseName = nextExerciseName.orEmpty(),
            detail = "Dinlenme bitti"
        )
    }

    fun onWorkoutCompleted(totalExercises: Int, completedSets: Int) {
        val s = settings.value
        if (status.value.runState != VoiceRunState.ACTIVE || !s.canSpeakNow || !s.announceWorkoutCompleted) return
        if (completedSets <= 0) return
        val text = VoiceMessageFormatter.workoutCompleted(totalExercises, completedSets, s.language)
        if (text.isBlank()) return
        VoiceWorkoutService.speakCue(
            context = appContext,
            text = text,
            settings = s,
            flush = true,
            detail = "Antrenman tamamlandı!"
        )
    }
}
