package com.example

import com.example.data.analysis.ComparisonStatus
import com.example.data.analysis.InsightCategory
import com.example.data.analysis.PerformanceComparisonEngine
import com.example.data.model.ExerciseSet
import com.example.data.model.LoggedExercise
import com.example.data.model.WorkoutSession
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class PerformanceComparisonEngineTest {

    private val dayMs = 24L * 3600L * 1000L

    private fun workout(
        id: String,
        daysAgo: Int,
        nowMs: Long,
        durationSeconds: Long = 3600L,
        exercises: List<LoggedExercise>
    ): WorkoutSession {
        val ts = Timestamp(Date(nowMs - daysAgo * dayMs))
        return WorkoutSession(
            id = id,
            title = "Seans $id",
            durationSeconds = durationSeconds,
            exercises = exercises,
            completedAt = ts,
            createdAt = ts,
            updatedAt = ts
        )
    }

    private fun ex(id: String, name: String, group: String, weight: Double, reps: Int, sets: Int = 3): LoggedExercise {
        return LoggedExercise(
            exerciseId = id,
            exerciseName = name,
            muscleGroup = group,
            sets = (1..sets).map { ExerciseSet(setNumber = it.toLong(), weightKg = weight, reps = reps.toLong(), completed = true) }
        )
    }

    @Test
    fun emptyDataReturnsZeroAndInsufficientInsight() {
        val now = 1_766_260_000_000L
        val snap = PerformanceComparisonEngine.calculate(emptyList(), now)

        assertFalse(snap.hasAnyWorkouts)
        assertFalse(snap.hasSufficientComparisonData)
        assertEquals(0, snap.totalCompletedWorkouts)
        assertTrue(snap.topFiveImprovements.isEmpty())
        assertTrue(snap.plateauExercises.isEmpty())
        assertEquals(InsightCategory.DATA_QUALITY, snap.insights.first().category)
        assertNull(snap.weeklyComparison.volumeDeltaPercent)
    }

    @Test
    fun twoIdenticalSessionsNeverFlaggedAsPlateau() {
        val now = 1_766_260_000_000L
        val w1 = workout("w1", 5, now, exercises = listOf(ex("bench_press", "Bench Press", "CHEST", 60.0, 10)))
        val w2 = workout("w2", 1, now, exercises = listOf(ex("bench_press", "Bench Press", "CHEST", 60.0, 10)))

        val snap = PerformanceComparisonEngine.calculate(listOf(w1, w2), now)
        val bench = snap.exerciseComparisons.first { it.canonicalKey == "bench_press" }

        assertEquals(2, bench.sessionCount)
        assertEquals(ComparisonStatus.STABLE, bench.status)
        assertTrue(snap.plateauExercises.isEmpty())
    }

    @Test
    fun threeUnchangedSessionsFlaggedAsPlateau() {
        val now = 1_766_260_000_000L
        val w1 = workout("w1", 10, now, exercises = listOf(ex("barbell_row", "Barbell Row", "BACK", 70.0, 8)))
        val w2 = workout("w2", 5, now, exercises = listOf(ex("barbell_row", "Barbell Row", "BACK", 70.0, 8)))
        val w3 = workout("w3", 1, now, exercises = listOf(ex("barbell_row", "Barbell Row", "BACK", 70.0, 8)))

        val snap = PerformanceComparisonEngine.calculate(listOf(w1, w2, w3), now)
        val row = snap.exerciseComparisons.first { it.canonicalKey == "barbell_row" }

        assertEquals(3, row.sessionCount)
        assertEquals(ComparisonStatus.PLATEAU, row.status)
        assertEquals(1, snap.plateauExercises.size)
    }

    @Test
    fun separatesVolumeFromEstimatedStrengthAndRanksTopFive() {
        val now = 1_766_260_000_000L
        // Bench: went up in weight (estimated 1RM up), but fewer sets so volume dropped!
        val w1 = workout(
            "w1", 6, now,
            exercises = listOf(
                ex("bench_press", "Bench Press", "CHEST", 60.0, 10, sets = 4), // vol=2400, 1RM=80
                ex("back_squat", "Squat", "LEGS", 100.0, 5, sets = 3),
                ex("overhead_press", "OHP", "SHOULDERS", 40.0, 8, sets = 3),
                ex("barbell_curl", "Curl", "BICEPS", 25.0, 10, sets = 3),
                ex("triceps_pushdown", "Pushdown", "TRICEPS", 30.0, 10, sets = 3),
                ex("lat_pulldown", "Pulldown", "BACK", 50.0, 10, sets = 3)
            )
        )
        val w2 = workout(
            "w2", 1, now,
            exercises = listOf(
                ex("bench_press", "Bench Press", "CHEST", 80.0, 5, sets = 2), // vol=800 (-66%), 1RM=93.3 (+16.7%)
                ex("back_squat", "Squat", "LEGS", 110.0, 5, sets = 3), // +10%
                ex("overhead_press", "OHP", "SHOULDERS", 45.0, 8, sets = 3), // +12.5%
                ex("barbell_curl", "Curl", "BICEPS", 27.5, 10, sets = 3), // +10%
                ex("triceps_pushdown", "Pushdown", "TRICEPS", 35.0, 10, sets = 3), // +16.7%
                ex("lat_pulldown", "Pulldown", "BACK", 52.5, 10, sets = 3) // +5%
            )
        )

        val snap = PerformanceComparisonEngine.calculate(listOf(w1, w2), now)
        val bench = snap.exerciseComparisons.first { it.canonicalKey == "bench_press" }

        assertEquals(ComparisonStatus.IMPROVING, bench.status)
        assertTrue((bench.volumeDeltaKg ?: 0.0) < 0.0) // Volume dropped separately
        assertTrue((bench.strengthDeltaKg ?: 0.0) > 10.0) // Estimated 1RM rose separately
        assertEquals(5, snap.topFiveImprovements.size)
        assertEquals("Set: 4→2 · Tekrar: 40→10", bench.structureChangeNote)
    }
}
