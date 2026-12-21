package com.example.data.analysis

import com.example.core.GymFormatters
import com.example.data.model.ProgressionActionType
import com.example.data.model.ProgressionSuggestion
import com.example.data.model.SmartProgram
import com.example.data.model.WorkoutSession
import kotlin.math.roundToInt

/**
 * Deterministic progression analysis engine grounded solely in completed Firestore workouts.
 * Never modifies program weights automatically; produces reviewable suggestions requiring user approval.
 */
object ProgramProgressionEngine {

    fun computeSuggestions(
        program: SmartProgram?,
        completedWorkouts: List<WorkoutSession>,
        dismissedKeys: Set<String> = emptySet()
    ): List<ProgressionSuggestion> {
        if (program == null || completedWorkouts.isEmpty()) return emptyList()

        // Group completed exercise entries oldest -> newest
        data class SessionPerf(
            val timeMs: Long,
            val completedSets: Int,
            val maxWeightKg: Double,
            val minReps: Int,
            val avgReps: Double,
            val totalVolumeKg: Double
        )

        val historyByKey = mutableMapOf<String, MutableList<SessionPerf>>()
        val sortedWorkouts = completedWorkouts.sortedBy { (it.completedAt ?: it.createdAt)?.toDate()?.time ?: 0L }

        for (w in sortedWorkouts) {
            val t = (w.completedAt ?: w.createdAt)?.toDate()?.time ?: continue
            for (ex in w.exercises) {
                val done = ex.sets.filter { it.completed }
                if (done.isEmpty()) continue
                val perf = SessionPerf(
                    timeMs = t,
                    completedSets = done.size,
                    maxWeightKg = done.maxOfOrNull { it.weightKg } ?: 0.0,
                    minReps = done.minOfOrNull { it.reps.toInt() } ?: 0,
                    avgReps = done.map { it.reps.toDouble() }.average(),
                    totalVolumeKg = done.sumOf { it.weightKg * it.reps.toDouble() }
                )
                val idKey = ex.exerciseId.trim().lowercase()
                val nameKey = ex.exerciseName.trim().lowercase()
                if (idKey.isNotEmpty()) historyByKey.getOrPut(idKey) { mutableListOf() }.add(perf)
                if (nameKey.isNotEmpty() && nameKey != idKey) historyByKey.getOrPut(nameKey) { mutableListOf() }.add(perf)
            }
        }

        val suggestions = mutableListOf<ProgressionSuggestion>()
        for (day in program.days) {
            if (day.isRestDay) continue
            for (item in day.exercises) {
                val idKey = item.exerciseId.trim().lowercase()
                val nameKey = item.exerciseName.trim().lowercase()
                val history = (historyByKey[idKey] ?: historyByKey[nameKey]).orEmpty()
                if (history.isEmpty()) continue

                val latest = history.last()
                val (minTargetReps, maxTargetReps) = parseRepRange(item.repRange)
                val targetSets = item.sets.toInt().coerceAtLeast(1)

                val key = "${program.id}_${day.dayIndex}_${item.id}_${latest.timeMs}"
                if (key in dismissedKeys) continue

                // Repeated decline check (last 3 sessions or last 2 sessions with clear drop)
                if (history.size >= 3) {
                    val last3 = history.takeLast(3)
                    val decliningTwice = last3[2].totalVolumeKg < last3[1].totalVolumeKg * 0.94 &&
                        last3[1].totalVolumeKg < last3[0].totalVolumeKg * 0.96
                    if (decliningTwice) {
                        suggestions.add(
                            ProgressionSuggestion(
                                key = key,
                                dayIndex = day.dayIndex.toInt(),
                                dayTitle = day.title,
                                exerciseItemId = item.id,
                                exerciseId = item.exerciseId,
                                exerciseName = item.exerciseName,
                                actionType = ProgressionActionType.DELOAD_REVIEW,
                                currentWeightKg = latest.maxWeightKg.takeIf { it > 0.0 } ?: item.suggestedWeightKg,
                                suggestedWeightKg = null,
                                currentRepRange = item.repRange,
                                reasonTr = "Son 3 seansta toplam hacimde üst üste düşüş görüldü. Ağırlık artırmak yerine toparlanma süresini, uyku düzenini ve set hacmini gözden geçirin."
                            )
                        )
                        continue
                    }
                }

                // Comfortable completion check -> small safe weight increment (+2.5% to +5%)
                val completedTargetSets = latest.completedSets >= targetSets
                val hitTopRepComfortably = latest.minReps >= maxTargetReps || latest.avgReps >= maxTargetReps.toDouble()
                val baseWeight = latest.maxWeightKg.takeIf { it > 0.0 } ?: item.suggestedWeightKg ?: 0.0
                val alreadyHigher = item.suggestedWeightKg != null && baseWeight > 0.0 && item.suggestedWeightKg >= baseWeight + 1.0

                if (completedTargetSets && hitTopRepComfortably && baseWeight > 0.0 && !alreadyHigher) {
                    val bumpKg = computeSafeIncrementKg(baseWeight)
                    val nextWeightKg = baseWeight + bumpKg
                    suggestions.add(
                        ProgressionSuggestion(
                            key = key,
                            dayIndex = day.dayIndex.toInt(),
                            dayTitle = day.title,
                            exerciseItemId = item.id,
                            exerciseId = item.exerciseId,
                            exerciseName = item.exerciseName,
                            actionType = ProgressionActionType.INCREASE_WEIGHT,
                            currentWeightKg = baseWeight,
                            suggestedWeightKg = nextWeightKg,
                            currentRepRange = item.repRange,
                            reasonTr = "Son seansta $targetSets setin tamamı hedef tekrar aralığının (${item.repRange}) üst sınırında tamamlandı. Onaylarsanız +${formatKg(bumpKg)} kg artış uygulanır."
                        )
                    )
                } else if (completedTargetSets && latest.avgReps >= minTargetReps && latest.avgReps < maxTargetReps && baseWeight > 0.0) {
                    suggestions.add(
                        ProgressionSuggestion(
                            key = key,
                            dayIndex = day.dayIndex.toInt(),
                            dayTitle = day.title,
                            exerciseItemId = item.id,
                            exerciseId = item.exerciseId,
                            exerciseName = item.exerciseName,
                            actionType = ProgressionActionType.INCREASE_REPS,
                            currentWeightKg = baseWeight,
                            suggestedWeightKg = baseWeight,
                            currentRepRange = item.repRange,
                            reasonTr = "Mevcut ${formatKg(baseWeight)} kg ile formunuzu koruyarak her sette +1 tekrar hedefleyin; ${maxTargetReps} tekrara ulaştığınızda ağırlık artışı önerilecektir."
                        )
                    )
                }
            }
        }
        return suggestions.sortedBy {
            when (it.actionType) {
                ProgressionActionType.DELOAD_REVIEW -> 0
                ProgressionActionType.INCREASE_WEIGHT -> 1
                ProgressionActionType.INCREASE_REPS -> 2
                ProgressionActionType.HOLD -> 3
            }
        }
    }

    private fun computeSafeIncrementKg(currentKg: Double): Double {
        return when {
            currentKg < 25.0 -> 1.25
            currentKg < 60.0 -> 2.5
            else -> ((currentKg * 0.035) / 2.5).roundToInt().coerceAtLeast(1) * 2.5
        }
    }

    private fun parseRepRange(repRange: String): Pair<Int, Int> {
        val nums = Regex("\\d+").findAll(repRange).map { it.value.toInt() }.toList()
        return when {
            nums.size >= 2 -> nums[0].coerceAtLeast(1) to nums[1].coerceAtLeast(nums[0])
            nums.size == 1 -> nums[0].coerceAtLeast(1) to nums[0].coerceAtLeast(1)
            else -> 8 to 12
        }
    }

    private fun formatKg(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString()
        else String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}
