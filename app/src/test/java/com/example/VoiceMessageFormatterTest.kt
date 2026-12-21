package com.example

import com.example.voice.VoiceAnnouncementDeduplicator
import com.example.voice.VoiceAssistantSettings
import com.example.voice.VoiceLanguage
import com.example.voice.VoiceMessageFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceMessageFormatterTest {

    @Test
    fun formatsTurkishAndEnglishSetCompletionWithOptionalRepsAndTransition() {
        val trSettings = VoiceAssistantSettings(
            language = VoiceLanguage.TR,
            announceSetCompleted = true,
            announceRemainingSets = true,
            announceReps = true,
            announceExerciseTransition = true
        )
        val midCue = VoiceMessageFormatter.setCompletedCue(
            settings = trSettings,
            exerciseName = "Bench Press",
            completedSets = 2,
            remainingSets = 1,
            repsCompleted = 10,
            nextExerciseName = "Incline Press"
        )
        assertEquals("2. set tamamlandı, 10 tekrar. 1 set kaldı.", midCue)

        val transitionCue = VoiceMessageFormatter.setCompletedCue(
            settings = trSettings,
            exerciseName = "Bench Press",
            completedSets = 3,
            remainingSets = 0,
            repsCompleted = 8,
            nextExerciseName = "Incline Press"
        )
        assertEquals("3. set tamamlandı, 8 tekrar. Bench Press tamamlandı. Sıradaki egzersiz: Incline Press.", transitionCue)

        val enSettings = trSettings.copy(language = VoiceLanguage.EN, announceReps = false)
        val enMid = VoiceMessageFormatter.setCompletedCue(
            settings = enSettings,
            exerciseName = "Squat",
            completedSets = 1,
            remainingSets = 2,
            repsCompleted = 5,
            nextExerciseName = "Leg Press"
        )
        assertEquals("Set 1 completed. 2 sets remaining.", enMid)
    }

    @Test
    fun respectsIndividualTogglesAndZeroValues() {
        val quiet = VoiceAssistantSettings(
            announceSetCompleted = false,
            announceRemainingSets = false,
            announceReps = false,
            announceExerciseTransition = false
        )
        assertEquals(
            "",
            VoiceMessageFormatter.setCompletedCue(quiet, "Squat", 1, 2, 10, "Lunge")
        )
        assertEquals("", VoiceMessageFormatter.workoutCompleted(3, 0, VoiceLanguage.TR))
        assertEquals("", VoiceMessageFormatter.restStarted(0, VoiceLanguage.EN))
    }

    @Test
    fun countdownTicksThrottleProperly() {
        assertTrue(VoiceMessageFormatter.shouldAnnounceCountdownTick(60, 10))
        assertTrue(VoiceMessageFormatter.shouldAnnounceCountdownTick(60, 5))
        assertTrue(VoiceMessageFormatter.shouldAnnounceCountdownTick(60, 3))
        assertTrue(VoiceMessageFormatter.shouldAnnounceCountdownTick(60, 2))
        assertTrue(VoiceMessageFormatter.shouldAnnounceCountdownTick(60, 1))
        assertFalse(VoiceMessageFormatter.shouldAnnounceCountdownTick(60, 42))
        assertFalse(VoiceMessageFormatter.shouldAnnounceCountdownTick(12, 10))
    }

    @Test
    fun deduplicatorPreventsDuplicateAndExcessiveCues() {
        val dedup = VoiceAnnouncementDeduplicator(minGapMs = 1000L, duplicateWindowMs = 2500L)
        assertTrue(dedup.shouldAllow("set_1", nowMs = 1000L))
        assertFalse(dedup.shouldAllow("set_1", nowMs = 2200L)) // duplicate inside window
        assertFalse(dedup.shouldAllow("set_2", nowMs = 1500L)) // too soon after previous
        assertTrue(dedup.shouldAllow("set_2", nowMs = 2600L)) // past minGapMs
        assertTrue(dedup.shouldAllow("tick_3", nowMs = 2700L, bypassGap = true))
    }

    @Test
    fun silentOrDisabledDisablesSpeaking() {
        assertFalse(VoiceAssistantSettings(enabled = false).canSpeakNow)
        assertFalse(VoiceAssistantSettings(silentMode = true).canSpeakNow)
        assertFalse(VoiceAssistantSettings(volume = 0f).canSpeakNow)
        assertTrue(VoiceAssistantSettings().canSpeakNow)
    }
}
