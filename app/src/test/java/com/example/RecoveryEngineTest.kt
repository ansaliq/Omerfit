package com.example

import com.example.data.analysis.RecoveryEngine
import com.example.data.model.DailyReadinessEntry
import com.example.data.model.ExerciseSet
import com.example.data.model.LoggedExercise
import com.example.data.model.RecoveryMuscleGroup
import com.example.data.model.RecoveryStatus
import com.example.data.model.WorkoutSession
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class RecoveryEngineTest {

    private val hourMs = 3600L * 1000L

    @Test
    fun emptyDataNeverInventsSleepOrReadinessScores() {
        val now = 1_766_260_000_000L
        val snap = RecoveryEngine.calculate(emptyList(), emptyList(), now)

        assertEquals(10, snap.muscleItems.size)
        assertFalse(snap.hasAnyWorkouts)
        assertFalse(snap.hasAnySleepLogs)
        assertNull(snap.readiness.readinessScore)
        assertNull(snap.weeklyReport.averageSleepHours7d)
        assertEquals(0, snap.weeklyReport.loggedSleepNights7d)
        assertEquals(7, snap.weeklyReport.restDays7d)
    }

    @Test
    fun recentHeavySessionMarksMuscleHighFatigueAndTracksSoreness() {
        val now = 1_766_260_000_000L
        val ts = Timestamp(Date(now - (8L * hourMs))) // 8 hours ago
        val legWorkout = WorkoutSession(
            id = "w_legs",
            title = "Bacak Günü",
            exercises = listOf(
                LoggedExercise(
                    exerciseId = "back_squat",
                    exerciseName = "Squat",
                    muscleGroup = "LEGS",
                    sets = (1..10).map { ExerciseSet(setNumber = it.toLong(), weightKg = 100.0, reps = 8L, completed = true) }
                )
            ),
            completedAt = ts,
            createdAt = ts,
            updatedAt = ts
        )
        val todayKey = RecoveryEngine.todayKey(now)
        val readinessLog = DailyReadinessEntry(
            id = todayKey,
            dateKey = todayKey,
            sleepHours = 5.0,
            fatigueLevel = 4L,
            sorenessLevel = 4L,
            energyLevel = 2L,
            soreMuscles = listOf(RecoveryMuscleGroup.LEGS.name)
        )

        val snap = RecoveryEngine.calculate(listOf(legWorkout), listOf(readinessLog), now)
        val legs = snap.muscleItems.first { it.group == RecoveryMuscleGroup.LEGS }

        assertEquals(RecoveryStatus.HIGH_FATIGUE, legs.status)
        assertTrue(legs.userMarkedSore)
        assertEquals(10, legs.recentDirectSets7d)
        assertNotNull(snap.readiness.readinessScore)
        assertTrue(snap.readiness.readinessScore!! < 50)
        assertEquals(5.0, snap.weeklyReport.averageSleepHours7d!!, 0.01)
    }
}
