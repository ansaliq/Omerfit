package com.example.voice

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class VoiceSettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<VoiceAssistantSettings> = _settings.asStateFlow()

    fun update(transform: (VoiceAssistantSettings) -> VoiceAssistantSettings) {
        val next = transform(_settings.value).let { s ->
            s.copy(
                speechRate = s.speechRate.coerceIn(0.6f, 1.5f),
                volume = s.volume.coerceIn(0f, 1f)
            )
        }
        _settings.value = next
        save(next)
    }

    private fun load(): VoiceAssistantSettings = VoiceAssistantSettings(
        enabled = prefs.getBoolean(KEY_ENABLED, true),
        silentMode = prefs.getBoolean(KEY_SILENT, false),
        language = VoiceLanguage.fromCode(prefs.getString(KEY_LANGUAGE, VoiceLanguage.TR.code)),
        speechRate = prefs.getFloat(KEY_RATE, 1.0f).coerceIn(0.6f, 1.5f),
        volume = prefs.getFloat(KEY_VOLUME, 1.0f).coerceIn(0f, 1f),
        announceExerciseStart = prefs.getBoolean(KEY_EX_START, true),
        announceExerciseTransition = prefs.getBoolean(KEY_EX_TRANSITION, true),
        announceSetCompleted = prefs.getBoolean(KEY_SET_DONE, true),
        announceRemainingSets = prefs.getBoolean(KEY_SET_REMAINING, true),
        announceRestStart = prefs.getBoolean(KEY_REST_START, true),
        announceRestEnd = prefs.getBoolean(KEY_REST_END, true),
        announceCountdownWarnings = prefs.getBoolean(KEY_COUNTDOWN, true),
        announceReps = prefs.getBoolean(KEY_REPS, false),
        announceWorkoutCompleted = prefs.getBoolean(KEY_WORKOUT_DONE, true)
    )

    private fun save(s: VoiceAssistantSettings) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, s.enabled)
            .putBoolean(KEY_SILENT, s.silentMode)
            .putString(KEY_LANGUAGE, s.language.code)
            .putFloat(KEY_RATE, s.speechRate)
            .putFloat(KEY_VOLUME, s.volume)
            .putBoolean(KEY_EX_START, s.announceExerciseStart)
            .putBoolean(KEY_EX_TRANSITION, s.announceExerciseTransition)
            .putBoolean(KEY_SET_DONE, s.announceSetCompleted)
            .putBoolean(KEY_SET_REMAINING, s.announceRemainingSets)
            .putBoolean(KEY_REST_START, s.announceRestStart)
            .putBoolean(KEY_REST_END, s.announceRestEnd)
            .putBoolean(KEY_COUNTDOWN, s.announceCountdownWarnings)
            .putBoolean(KEY_REPS, s.announceReps)
            .putBoolean(KEY_WORKOUT_DONE, s.announceWorkoutCompleted)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "gym_tracker_voice_assistant"
        const val KEY_ENABLED = "enabled"
        const val KEY_SILENT = "silent_mode"
        const val KEY_LANGUAGE = "language"
        const val KEY_RATE = "speech_rate"
        const val KEY_VOLUME = "volume"
        const val KEY_EX_START = "announce_exercise_start"
        const val KEY_EX_TRANSITION = "announce_exercise_transition"
        const val KEY_SET_DONE = "announce_set_completed"
        const val KEY_SET_REMAINING = "announce_remaining_sets"
        const val KEY_REST_START = "announce_rest_start"
        const val KEY_REST_END = "announce_rest_end"
        const val KEY_COUNTDOWN = "announce_countdown"
        const val KEY_REPS = "announce_reps"
        const val KEY_WORKOUT_DONE = "announce_workout_completed"
    }
}
