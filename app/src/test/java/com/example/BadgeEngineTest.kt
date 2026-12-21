package com.example

import com.example.data.analysis.BadgeEngine
import com.example.data.model.ExerciseSet
import com.example.data.model.LoggedExercise
import com.example.data.model.MuscleGroup
import com.example.data.model.PersonalRecord
import com.example.data.model.UnlockedBadgeRecord
import com.example.data.model.WorkoutSession
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class BadgeEngineTest {

    private fun workoutOn(
        id: String,
        year: Int,
        monthZeroBased: Int,
        day: Int,
        muscles: List<MuscleGroup> = listOf(MuscleGroup.CHEST),
        completedSets: Int = 3
    ): WorkoutSession {
        val cal = Calendar.getInstance().apply {
            set(year, monthZeroBased, day, 18, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val ts = Timestamp(Date(cal.timeInMillis))
        val exercises = muscles.mapIndexed { idx, mg ->
            LoggedExercise(
                exerciseId = "ex_${mg.name}_$idx",
                exerciseName = mg.displayNameTr,
                muscleGroup = mg.name,
                sets = List(completedSets) { sIdx ->
                    ExerciseSet(
                        setNumber = (sIdx + 1).toLong(),
                        weightKg = 60.0,
                        reps = 10L,
                        completed = true
                    )
                }
            )
        }
        return WorkoutSession(
            id = id,
            title = "Antrenman $id",
            muscleGroups = muscles.map { it.name },
            exercises = exercises,
            totalSets = (muscles.size * completedSets).toLong(),
            completedAt = ts,
            createdAt = ts
        )
    }

    private fun pr(exerciseId: String, weight: Double = 80.0): PersonalRecord =
        PersonalRecord(
            id = exerciseId,
            exerciseId = exerciseId,
            exerciseName = exerciseId,
            muscleGroup = MuscleGroup.CHEST.name,
            maxWeightKg = weight,
            maxTotalReps = 30L,
            achievedAt = Timestamp(Date(1700000000_000L))
        )

    @Test
    fun deduplicatesDuplicateWorkoutIdsAndSkipsEmptySessions() {
        val w1 = workoutOn("dup_1", 2026, Calendar.DECEMBER, 1)
        val w1Duplicate = workoutOn("dup_1", 2026, Calendar.DECEMBER, 1)
        val emptySession = workoutOn("empty_1", 2026, Calendar.DECEMBER, 2, completedSets = 0)
            .copy(exercises = emptyList(), totalSets = 0L)

        val eval = BadgeEngine.evaluate(
            rawWorkouts = listOf(w1, w1Duplicate, emptySession),
            rawRecords = emptyList(),
            weeklyGoalDays = 3,
            existingUnlocked = emptyList(),
            nowMillis = w1.completedAt!!.toDate().time
        )

        assertEquals(1, eval.uniqueWorkoutCount)
        assertTrue(eval.displayItems.first { it.definition.id == "first_workout" }.isUnlocked)
        assertEquals(1, eval.displayItems.first { it.definition.id == "workouts_10" }.progressCurrent)
    }

    @Test
    fun unlocksAllWorkoutCountMilestonesAtExactThresholds() {
        val workouts = (1..100).map { i ->
            val cal = Calendar.getInstance().apply {
                set(2026, Calendar.JANUARY, 1, 12, 0, 0)
                add(Calendar.DAY_OF_YEAR, i)
            }
            workoutOn("w_$i", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
        }
        val nowMs = workouts.last().completedAt!!.toDate().time
        val eval = BadgeEngine.evaluate(
            rawWorkouts = workouts,
            rawRecords = emptyList(),
            weeklyGoalDays = 4,
            existingUnlocked = emptyList(),
            nowMillis = nowMs
        )

        listOf("first_workout", "workouts_10", "workouts_25", "workouts_50", "workouts_100").forEach { id ->
            assertTrue("Expected $id unlocked", eval.displayItems.first { it.definition.id == id }.isUnlocked)
        }
    }

    @Test
    fun unlocksWeeklyGoalMuscleBalancePrAndStreakBadges() {
        // 4 consecutive weeks with 2 workouts per week + all 7 core muscle groups trained >= 2 times in last 30 days
        val core = listOf(
            MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.SHOULDERS,
            MuscleGroup.BICEPS, MuscleGroup.TRICEPS, MuscleGroup.LEGS, MuscleGroup.ABS
        )
        val calBase = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 23, 18, 0, 0) // Monday
            set(Calendar.MILLISECOND, 0)
        }
        val workouts = mutableListOf<WorkoutSession>()
        // 4 consecutive weeks, 2 workouts/week (plus a 7-day run in week 4)
        for (wk in 0 until 4) {
            val d1 = (calBase.clone() as Calendar).apply { add(Calendar.WEEK_OF_YEAR, wk) }
            val d2 = (calBase.clone() as Calendar).apply { add(Calendar.WEEK_OF_YEAR, wk); add(Calendar.DAY_OF_YEAR, 1) }
            workouts.add(workoutOn("wk${wk}_a", d1.get(Calendar.YEAR), d1.get(Calendar.MONTH), d1.get(Calendar.DAY_OF_MONTH), muscles = core))
            workouts.add(workoutOn("wk${wk}_b", d2.get(Calendar.YEAR), d2.get(Calendar.MONTH), d2.get(Calendar.DAY_OF_MONTH), muscles = core))
        }
        // Add 5 more consecutive days for a 7-day streak
        for (extra in 2..6) {
            val d = (calBase.clone() as Calendar).apply {
                add(Calendar.WEEK_OF_YEAR, 3)
                add(Calendar.DAY_OF_YEAR, extra)
            }
            workouts.add(workoutOn("streak_$extra", d.get(Calendar.YEAR), d.get(Calendar.MONTH), d.get(Calendar.DAY_OF_MONTH), muscles = listOf(MuscleGroup.CHEST)))
        }

        val nowMs = workouts.maxOf { it.completedAt!!.toDate().time }
        val prs = (1..15).map { pr("bench_$it", weight = 50.0 + it) }

        val eval = BadgeEngine.evaluate(
            rawWorkouts = workouts,
            rawRecords = prs,
            weeklyGoalDays = 2,
            existingUnlocked = emptyList(),
            nowMillis = nowMs
        )

        assertTrue(eval.displayItems.first { it.definition.id == "weekly_goal_first" }.isUnlocked)
        assertTrue(eval.displayItems.first { it.definition.id == "weekly_goal_4_weeks" }.isUnlocked)
        assertTrue(eval.displayItems.first { it.definition.id == "muscle_3_groups" }.isUnlocked)
        assertTrue(eval.displayItems.first { it.definition.id == "muscle_6_groups" }.isUnlocked)
        assertTrue(eval.displayItems.first { it.definition.id == "muscle_all_7_groups" }.isUnlocked)
        assertTrue(eval.displayItems.first { it.definition.id == "muscle_balanced_month" }.isUnlocked)
        assertTrue(eval.displayItems.first { it.definition.id == "pr_first" }.isUnlocked)
        assertTrue(eval.displayItems.first { it.definition.id == "pr_5" }.isUnlocked)
        assertTrue(eval.displayItems.first { it.definition.id == "pr_15" }.isUnlocked)
        assertTrue(eval.displayItems.first { it.definition.id == "streak_3_days" }.isUnlocked)
        assertTrue(eval.displayItems.first { it.definition.id == "streak_7_days" }.isUnlocked)
        assertTrue(eval.displayItems.first { it.definition.id == "active_weeks_4" }.isUnlocked)
        assertEquals(7, eval.currentDayStreak)
        assertEquals(7, eval.bestDayStreak)
    }

    @Test
    fun excludesAlreadyUnlockedBadgesFromNewlyQualified() {
        val w1 = workoutOn("w_one", 2026, Calendar.DECEMBER, 10)
        val existing = listOf(
            UnlockedBadgeRecord(
                id = "first_workout",
                userId = "u1",
                badgeId = "first_workout",
                progressCurrent = 1L,
                progressTarget = 1L,
                unlockedAt = w1.completedAt
            )
        )
        val eval = BadgeEngine.evaluate(
            rawWorkouts = listOf(w1),
            rawRecords = emptyList(),
            weeklyGoalDays = 4,
            existingUnlocked = existing,
            nowMillis = w1.completedAt!!.toDate().time
        )
        assertFalse(eval.newlyQualified.any { it.first.id == "first_workout" })
        assertTrue(eval.displayItems.first { it.definition.id == "first_workout" }.isUnlocked)
    }
}
