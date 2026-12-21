package com.example.data.analysis

import com.example.data.model.BadgeCatalog
import com.example.data.model.BadgeDefinition
import com.example.data.model.BadgeDisplayItem
import com.example.data.model.MuscleGroup
import com.example.data.model.PersonalRecord
import com.example.data.model.UnlockedBadgeRecord
import com.example.data.model.WorkoutSession
import com.google.firebase.Timestamp
import java.util.Calendar
import java.util.Date

data class BadgeEvaluationResult(
    val displayItems: List<BadgeDisplayItem>,
    val newlyQualified: List<Pair<BadgeDefinition, BadgeQualificationMeta>>,
    val unlockedCount: Int,
    val totalCount: Int,
    val currentDayStreak: Int,
    val bestDayStreak: Int,
    val uniqueWorkoutCount: Int
)

data class BadgeQualificationMeta(
    val progressCurrent: Int,
    val triggerWorkoutId: String,
    val qualifiedAt: Timestamp
)

object BadgeEngine {

    private val coreSevenMuscles = setOf(
        MuscleGroup.CHEST,
        MuscleGroup.BACK,
        MuscleGroup.SHOULDERS,
        MuscleGroup.BICEPS,
        MuscleGroup.TRICEPS,
        MuscleGroup.LEGS,
        MuscleGroup.ABS
    )

    /**
     * Deduplicates completed workouts strictly by unique ID (or stable timestamp+title fallback)
     * and skips empty/incomplete sessions so the same workout is never counted twice.
     */
    fun deduplicateValidWorkouts(workouts: List<WorkoutSession>): List<WorkoutSession> {
        val seenKeys = mutableSetOf<String>()
        val result = mutableListOf<WorkoutSession>()
        workouts
            .sortedBy { (it.completedAt ?: it.createdAt)?.toDate()?.time ?: 0L }
            .forEach { w ->
                val hasCompletedSets = w.exercises.any { ex -> ex.sets.any { it.completed } } || w.totalSets > 0L
                val ts = w.completedAt ?: w.createdAt ?: return@forEach
                if (!hasCompletedSets) return@forEach
                val uniqueKey = w.id.takeIf { it.isNotBlank() }
                    ?: "${ts.seconds}_${w.title.trim().lowercase()}_${w.durationSeconds}"
                if (seenKeys.add(uniqueKey)) {
                    result.add(w)
                }
            }
        return result
    }

    fun evaluate(
        rawWorkouts: List<WorkoutSession>,
        rawRecords: List<PersonalRecord>,
        weeklyGoalDays: Int,
        existingUnlocked: List<UnlockedBadgeRecord>,
        nowMillis: Long = System.currentTimeMillis()
    ): BadgeEvaluationResult {
        val workouts = deduplicateValidWorkouts(rawWorkouts)
        val existingById = existingUnlocked.associateBy { it.badgeId.ifBlank { it.id } }
        val safeWeeklyGoal = weeklyGoalDays.coerceIn(1, 7)

        // Unique PRs by exerciseId
        val validPrs = rawRecords
            .filter { it.exerciseId.isNotBlank() && (it.maxWeightKg > 0.0 || it.maxTotalReps > 0L) }
            .distinctBy { it.exerciseId.lowercase() }

        val totalWorkouts = workouts.size
        val latestWorkout = workouts.lastOrNull()
        val latestWorkoutId = latestWorkout?.id.orEmpty()
        val fallbackTs = latestWorkout?.let { it.completedAt ?: it.createdAt } ?: Timestamp(nowMillis / 1000L, 0)

        // Weekly bucket counts (ISO-like Monday-start week key)
        val weekCounts = mutableMapOf<String, Int>()
        val weekLatestTs = mutableMapOf<String, Timestamp>()
        val distinctDaysEpochDay = sortedSetOf<Long>()
        val distinctMusclesAllTime = mutableSetOf<MuscleGroup>()
        val muscleSessionsLast30d = mutableMapOf<MuscleGroup, MutableSet<String>>()
        val thirtyDaysAgoMillis = nowMillis - (30L * 24L * 3600L * 1000L)

        workouts.forEach { w ->
            val ts = w.completedAt ?: w.createdAt ?: return@forEach
            val d = ts.toDate()
            val wk = weekBucketKey(d)
            weekCounts[wk] = (weekCounts[wk] ?: 0) + 1
            weekLatestTs[wk] = ts
            distinctDaysEpochDay.add(epochDay(d))

            val sessionMuscles = extractCoreMuscles(w)
            distinctMusclesAllTime.addAll(sessionMuscles)
            if (d.time >= thirtyDaysAgoMillis) {
                val wkOrDay = dayKey(d)
                sessionMuscles.forEach { mg ->
                    muscleSessionsLast30d.getOrPut(mg) { mutableSetOf() }.add(wkOrDay)
                }
            }
        }

        val completedGoalWeeksCount = weekCounts.values.count { it >= safeWeeklyGoal }
        val balancedMusclesLast30dCount = muscleSessionsLast30d.values.count { it.size >= 2 }

        // Day streaks (best & current)
        val (bestDayStreak, currentDayStreak) = computeDayStreaks(distinctDaysEpochDay.toList(), epochDay(Date(nowMillis)))

        // Consecutive active calendar weeks
        val bestConsecutiveWeeks = computeBestConsecutiveWeeks(weekCounts.keys.toList())

        val prCount = validPrs.size
        val latestPrTs = validPrs.maxByOrNull { (it.achievedAt ?: it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L }
            ?.let { it.achievedAt ?: it.updatedAt ?: it.createdAt } ?: fallbackTs

        val displayItems = mutableListOf<BadgeDisplayItem>()
        val newlyQualified = mutableListOf<Pair<BadgeDefinition, BadgeQualificationMeta>>()

        BadgeCatalog.allBadges.forEach { def ->
            val existing = existingById[def.id]
            val (progressRaw, qualifiedTs, triggerId) = when (def.id) {
                "first_workout" -> Triple(totalWorkouts, nthWorkoutTs(workouts, 1) ?: fallbackTs, nthWorkoutId(workouts, 1))
                "workouts_10" -> Triple(totalWorkouts, nthWorkoutTs(workouts, 10) ?: fallbackTs, nthWorkoutId(workouts, 10))
                "workouts_25" -> Triple(totalWorkouts, nthWorkoutTs(workouts, 25) ?: fallbackTs, nthWorkoutId(workouts, 25))
                "workouts_50" -> Triple(totalWorkouts, nthWorkoutTs(workouts, 50) ?: fallbackTs, nthWorkoutId(workouts, 50))
                "workouts_100" -> Triple(totalWorkouts, nthWorkoutTs(workouts, 100) ?: fallbackTs, nthWorkoutId(workouts, 100))
                "weekly_goal_first" -> Triple(completedGoalWeeksCount, fallbackTs, latestWorkoutId)
                "weekly_goal_4_weeks" -> Triple(completedGoalWeeksCount, fallbackTs, latestWorkoutId)
                "muscle_3_groups" -> Triple(distinctMusclesAllTime.size, fallbackTs, latestWorkoutId)
                "muscle_6_groups" -> Triple(distinctMusclesAllTime.size, fallbackTs, latestWorkoutId)
                "muscle_all_7_groups" -> Triple(distinctMusclesAllTime.size, fallbackTs, latestWorkoutId)
                "muscle_balanced_month" -> Triple(balancedMusclesLast30dCount, fallbackTs, latestWorkoutId)
                "pr_first" -> Triple(prCount, latestPrTs, latestWorkoutId)
                "pr_5" -> Triple(prCount, latestPrTs, latestWorkoutId)
                "pr_15" -> Triple(prCount, latestPrTs, latestWorkoutId)
                "streak_3_days" -> Triple(bestDayStreak, fallbackTs, latestWorkoutId)
                "streak_7_days" -> Triple(bestDayStreak, fallbackTs, latestWorkoutId)
                "active_weeks_4" -> Triple(bestConsecutiveWeeks, fallbackTs, latestWorkoutId)
                else -> Triple(0, fallbackTs, "")
            }

            val isNowQualified = progressRaw >= def.targetValue
            val isUnlocked = existing != null || isNowQualified
            val finalUnlockedAt = existing?.unlockedAt ?: if (isNowQualified) qualifiedTs else null

            if (existing == null && isNowQualified) {
                newlyQualified.add(
                    def to BadgeQualificationMeta(
                        progressCurrent = progressRaw.coerceAtMost(def.targetValue),
                        triggerWorkoutId = triggerId,
                        qualifiedAt = qualifiedTs
                    )
                )
            }

            displayItems.add(
                BadgeDisplayItem(
                    definition = def,
                    isUnlocked = isUnlocked,
                    progressCurrent = if (isUnlocked) def.targetValue else progressRaw.coerceIn(0, def.targetValue),
                    progressTarget = def.targetValue,
                    unlockedAt = finalUnlockedAt
                )
            )
        }

        return BadgeEvaluationResult(
            displayItems = displayItems,
            newlyQualified = newlyQualified,
            unlockedCount = displayItems.count { it.isUnlocked },
            totalCount = displayItems.size,
            currentDayStreak = currentDayStreak,
            bestDayStreak = bestDayStreak,
            uniqueWorkoutCount = totalWorkouts
        )
    }

    private fun extractCoreMuscles(w: WorkoutSession): Set<MuscleGroup> {
        val out = mutableSetOf<MuscleGroup>()
        w.muscleGroups.forEach { raw ->
            val mg = MuscleGroup.fromKey(raw)
            if (mg in coreSevenMuscles) out.add(mg)
        }
        w.exercises.forEach { ex ->
            if (ex.sets.any { it.completed }) {
                val mg = MuscleGroup.fromKey(ex.muscleGroup)
                if (mg in coreSevenMuscles) out.add(mg)
            }
        }
        return out
    }

    private fun nthWorkoutTs(workouts: List<WorkoutSession>, n: Int): Timestamp? =
        workouts.getOrNull(n - 1)?.let { it.completedAt ?: it.createdAt }

    private fun nthWorkoutId(workouts: List<WorkoutSession>, n: Int): String =
        workouts.getOrNull(n - 1)?.id.orEmpty()

    private fun epochDay(date: Date): Long {
        val cal = Calendar.getInstance().apply {
            time = date
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis / (24L * 3600L * 1000L)
    }

    private fun dayKey(date: Date): String {
        val cal = Calendar.getInstance().apply { time = date }
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH) + 1}-${cal.get(Calendar.DAY_OF_MONTH)}"
    }

    private fun weekBucketKey(date: Date): String {
        val cal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
            time = date
        }
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        var year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        if (month == Calendar.JANUARY && week >= 52) year -= 1
        if (month == Calendar.DECEMBER && week == 1) year += 1
        return String.format(java.util.Locale.US, "%04d-W%02d", year, week)
    }

    private fun computeDayStreaks(sortedDays: List<Long>, todayEpochDay: Long): Pair<Int, Int> {
        if (sortedDays.isEmpty()) return 0 to 0
        var best = 1
        var run = 1
        for (i in 1 until sortedDays.size) {
            if (sortedDays[i] == sortedDays[i - 1] + 1L) {
                run++
                if (run > best) best = run
            } else {
                run = 1
            }
        }
        val last = sortedDays.last()
        val current = if (todayEpochDay - last <= 1L) {
            var cur = 1
            for (i in sortedDays.size - 2 downTo 0) {
                if (sortedDays[i + 1] - sortedDays[i] == 1L) cur++ else break
            }
            cur
        } else 0
        return best to current
    }

    private fun computeBestConsecutiveWeeks(weekKeys: List<String>): Int {
        if (weekKeys.isEmpty()) return 0
        val weekIndices = weekKeys.mapNotNull { key ->
            val parts = key.split("-W")
            if (parts.size != 2) return@mapNotNull null
            val y = parts[0].toIntOrNull() ?: return@mapNotNull null
            val w = parts[1].toIntOrNull() ?: return@mapNotNull null
            val cal = Calendar.getInstance().apply {
                clear()
                firstDayOfWeek = Calendar.MONDAY
                minimalDaysInFirstWeek = 4
                set(Calendar.YEAR, y)
                set(Calendar.WEEK_OF_YEAR, w)
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            }
            cal.timeInMillis / (7L * 24L * 3600L * 1000L)
        }.distinct().sorted()

        if (weekIndices.isEmpty()) return 0
        var best = 1
        var run = 1
        for (i in 1 until weekIndices.size) {
            if (weekIndices[i] - weekIndices[i - 1] == 1L) {
                run++
                if (run > best) best = run
            } else {
                run = 1
            }
        }
        return best
    }
}
