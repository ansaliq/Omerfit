package com.example

import com.example.data.analysis.FrequencyTimeFilter
import com.example.data.analysis.FrequencyWarningType
import com.example.data.analysis.MuscleFrequencyEngine
import com.example.data.model.AnatomicalMuscle
import com.example.data.model.ExerciseSet
import com.example.data.model.LoggedExercise
import com.example.data.model.WorkoutSession
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class MuscleFrequencyEngineTest {

    private val dayMs = 24L * 3600L * 1000L

    private fun workoutAt(
        id: String,
        daysAgo: Int,
        nowMs: Long,
        exercises: List<LoggedExercise>
    ): WorkoutSession {
        val ts = Timestamp(Date(nowMs - (daysAgo * dayMs)))
        return WorkoutSession(
            id = id,
            title = "Test $id",
            exercises = exercises,
            completedAt = ts,
            createdAt = ts,
            updatedAt = ts
        )
    }

    @Test
    fun emptyWorkoutsProduceZeroStatsAndNoWarnings() {
        val now = 1_766_260_000_000L
        val snap = MuscleFrequencyEngine.calculate(emptyList(), FrequencyTimeFilter.DAYS_30, now)

        assertEquals(0, snap.totalWorkoutsInPeriod)
        assertEquals(0, snap.totalCompletedSetsInPeriod)
        assertEquals(15, snap.statsByMuscle.size)
        assertEquals(15, snap.untrainedCount)
        assertTrue(snap.warnings.isEmpty())
        snap.orderedStats.forEach {
            assertEquals(0, it.totalCompletedSets)
            assertNull(it.averageDaysBetweenSessions)
        }
    }

    @Test
    fun countsCompletedSetsOnlyAndSeparatesDirectVsIndirectVolume() {
        val now = 1_766_260_000_000L
        // Bench press: primary = CHEST, secondary = FRONT_SHOULDERS, TRICEPS
        val bench = LoggedExercise(
            exerciseId = "bench_press",
            exerciseName = "Bench Press",
            muscleGroup = "CHEST",
            sets = listOf(
                ExerciseSet(setNumber = 1, weightKg = 80.0, reps = 10, completed = true),
                ExerciseSet(setNumber = 2, weightKg = 80.0, reps = 8, completed = true),
                ExerciseSet(setNumber = 3, weightKg = 100.0, reps = 5, completed = false) // must be ignored!
            )
        )
        val w = workoutAt("w1", daysAgo = 1, nowMs = now, exercises = listOf(bench))
        val snap = MuscleFrequencyEngine.calculate(listOf(w), FrequencyTimeFilter.DAYS_7, now)

        val chest = snap.statsByMuscle[AnatomicalMuscle.CHEST]!!
        assertEquals(1, chest.trainingDaysCount)
        assertEquals(2, chest.directSets)
        assertEquals(0, chest.secondarySets)
        assertEquals(18, chest.directReps)
        assertEquals(1440.0, chest.directVolumeKg, 0.01)
        assertEquals(0.0, chest.indirectVolumeKg, 0.01)

        val triceps = snap.statsByMuscle[AnatomicalMuscle.TRICEPS]!!
        assertEquals(0, triceps.directSets)
        assertEquals(2, triceps.secondarySets)
        assertEquals(18, triceps.secondaryReps)
        assertEquals(0.0, triceps.directVolumeKg, 0.01)
        assertEquals(1440.0, triceps.indirectVolumeKg, 0.01)

        assertEquals(2, snap.totalCompletedSetsInPeriod)
    }

    @Test
    fun averageGapAndBackToBackRecoveryWarningWorkAccurately() {
        val now = 1_766_260_000_000L
        val bench = LoggedExercise(
            exerciseId = "bench_press",
            exerciseName = "Bench Press",
            muscleGroup = "CHEST",
            sets = listOf(
                ExerciseSet(setNumber = 1, weightKg = 60.0, reps = 10, completed = true)
            )
        )
        val w1 = workoutAt("w1", daysAgo = 5, nowMs = now, exercises = listOf(bench))
        val w2 = workoutAt("w2", daysAgo = 4, nowMs = now, exercises = listOf(bench)) // consecutive day
        val w3 = workoutAt("w3", daysAgo = 1, nowMs = now, exercises = listOf(bench)) // +3 days

        val snap = MuscleFrequencyEngine.calculate(listOf(w1, w2, w3), FrequencyTimeFilter.DAYS_14, now)
        val chest = snap.statsByMuscle[AnatomicalMuscle.CHEST]!!

        assertEquals(3, chest.trainingDaysCount)
        assertNotNull(chest.averageDaysBetweenSessions)
        assertEquals(2.0, chest.averageDaysBetweenSessions!!, 0.05) // (1 + 3) / 2 = 2.0

        val recoveryWarning = snap.warnings.firstOrNull {
            it.type == FrequencyWarningType.INSUFFICIENT_RECOVERY && it.muscle == AnatomicalMuscle.CHEST
        }
        assertNotNull(recoveryWarning)
        assertTrue(recoveryWarning!!.message.contains("aşırı yüklenme anlamına gelmez"))
    }
}
