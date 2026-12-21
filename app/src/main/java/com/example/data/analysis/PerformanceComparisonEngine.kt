package com.example.data.analysis

import com.example.data.model.MuscleGroup
import com.example.data.model.WorkoutSession
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

enum class ComparisonStatus(val labelTr: String) {
    IMPROVING("Gelişiyor"),
    PLATEAU("Plato (3+ Seans)"),
    DECLINING("Düşüşte"),
    STABLE("Dengede"),
    INSUFFICIENT_DATA("Yetersiz Veri")
}

enum class InsightCategory {
    IMPROVING,
    OBSERVATION,
    MUSCLE_VOLUME,
    CONSISTENCY,
    DATA_QUALITY
}

data class PerformanceInsight(
    val id: String,
    val category: InsightCategory,
    val title: String,
    val description: String
)

data class PeriodMetrics(
    val workouts: Int,
    val completedSets: Int,
    val totalReps: Int,
    val totalVolumeKg: Double,
    val avgDurationSeconds: Long
)

data class WeeklyComparisonSummary(
    val currentWeek: PeriodMetrics,
    val previousWeek: PeriodMetrics,
    val currentWeekLabel: String,
    val previousWeekLabel: String
) {
    val workoutsDelta: Int get() = currentWeek.workouts - previousWeek.workouts
    val setsDelta: Int get() = currentWeek.completedSets - previousWeek.completedSets
    val repsDelta: Int get() = currentWeek.totalReps - previousWeek.totalReps
    val volumeDeltaKg: Double get() = currentWeek.totalVolumeKg - previousWeek.totalVolumeKg
    val avgDurationDeltaSeconds: Long get() = currentWeek.avgDurationSeconds - previousWeek.avgDurationSeconds

    val volumeDeltaPercent: Double?
        get() = if (previousWeek.totalVolumeKg > 0.0) {
            ((currentWeek.totalVolumeKg - previousWeek.totalVolumeKg) / previousWeek.totalVolumeKg) * 100.0
        } else null

    val setsDeltaPercent: Double?
        get() = if (previousWeek.completedSets > 0) {
            ((currentWeek.completedSets - previousWeek.completedSets).toDouble() / previousWeek.completedSets.toDouble()) * 100.0
        } else null

    val repsDeltaPercent: Double?
        get() = if (previousWeek.totalReps > 0) {
            ((currentWeek.totalReps - previousWeek.totalReps).toDouble() / previousWeek.totalReps.toDouble()) * 100.0
        } else null
}

data class ComparisonTimeBucket(
    val key: String,
    val label: String,
    val detailLabel: String,
    val workouts: Int,
    val completedSets: Int,
    val totalReps: Int,
    val volumeKg: Double,
    val avgDurationSeconds: Long,
    val isCurrent: Boolean
)

data class ExerciseSessionMetrics(
    val workoutId: String,
    val workoutTitle: String,
    val date: Date,
    val dateLabel: String,
    val bestWeightKg: Double,
    val repsAtBestWeight: Int,
    val completedSets: Int,
    val totalReps: Int,
    val volumeKg: Double,
    val estimatedOneRepMaxKg: Double,
    val setSummaryPairs: List<Pair<Double, Int>>
)

data class ExerciseComparisonItem(
    val canonicalKey: String,
    val exerciseName: String,
    val muscleGroup: MuscleGroup,
    val sessionCount: Int,
    val status: ComparisonStatus,
    val previousSession: ExerciseSessionMetrics?,
    val latestSession: ExerciseSessionMetrics,
    val history: List<ExerciseSessionMetrics>,
    val weightDeltaKg: Double?,
    val repsDelta: Int?,
    val setsDelta: Int?,
    val volumeDeltaKg: Double?,
    val volumeDeltaPercent: Double?,
    val strengthDeltaKg: Double?,
    val strengthDeltaPercent: Double?,
    val improvementScorePercent: Double?,
    val structureChangeNote: String?,
    val plateauSummaryTr: String?
) {
    val hasPreviousComparison: Boolean get() = previousSession != null && sessionCount >= 2
    val isBodyweightOnly: Boolean get() = latestSession.bestWeightKg <= 0.0 && (previousSession?.bestWeightKg ?: 0.0) <= 0.0
}

data class MuscleGroupPerformanceComparison(
    val muscleGroup: MuscleGroup,
    val currentWeekVolumeKg: Double,
    val previousWeekVolumeKg: Double,
    val currentWeekSets: Int,
    val previousWeekSets: Int,
    val currentWeekSessions: Int,
    val previousWeekSessions: Int,
    val currentMonthVolumeKg: Double,
    val previousMonthVolumeKg: Double,
    val currentMonthSets: Int,
    val previousMonthSets: Int
) {
    val weekVolumeDeltaKg: Double get() = currentWeekVolumeKg - previousWeekVolumeKg
    val weekVolumeDeltaPercent: Double?
        get() = if (previousWeekVolumeKg > 0.0) ((currentWeekVolumeKg - previousWeekVolumeKg) / previousWeekVolumeKg) * 100.0 else null

    val monthVolumeDeltaKg: Double get() = currentMonthVolumeKg - previousMonthVolumeKg
    val monthVolumeDeltaPercent: Double?
        get() = if (previousMonthVolumeKg > 0.0) ((currentMonthVolumeKg - previousMonthVolumeKg) / previousMonthVolumeKg) * 100.0 else null
}

data class PerformanceComparisonSnapshot(
    val totalCompletedWorkouts: Int,
    val totalComparableExercises: Int,
    val weeklyComparison: WeeklyComparisonSummary,
    val weeklyBuckets: List<ComparisonTimeBucket>,
    val monthlyBuckets: List<ComparisonTimeBucket>,
    val exerciseComparisons: List<ExerciseComparisonItem>,
    val topFiveImprovements: List<ExerciseComparisonItem>,
    val plateauExercises: List<ExerciseComparisonItem>,
    val decliningExercises: List<ExerciseComparisonItem>,
    val muscleGroupComparisons: List<MuscleGroupPerformanceComparison>,
    val insights: List<PerformanceInsight>,
    val hasAnyWorkouts: Boolean,
    val hasSufficientComparisonData: Boolean
)

object PerformanceComparisonEngine {

    private const val DAY_MILLIS = 24L * 3600L * 1000L
    private const val PLATEAU_BAND_PERCENT = 2.5
    private val trLocale = Locale.forLanguageTag("tr-TR")

    fun calculate(
        workouts: List<WorkoutSession>,
        nowMillis: Long = System.currentTimeMillis()
    ): PerformanceComparisonSnapshot {
        val shortDateFmt = SimpleDateFormat("dd MMM", trLocale)
        val monthShortFmt = SimpleDateFormat("MMM", trLocale)
        val monthFullFmt = SimpleDateFormat("MMMM yyyy", trLocale)

        val validWorkouts = workouts.mapNotNull { w ->
            val date = (w.completedAt ?: w.createdAt)?.toDate() ?: return@mapNotNull null
            val hasCompleted = w.exercises.any { ex -> ex.sets.any { it.completed } }
            if (!hasCompleted) return@mapNotNull null
            w to date
        }.sortedBy { it.second.time }

        val currentWeekStart = startOfWeekMillis(nowMillis)
        val previousWeekStart = currentWeekStart - (7L * DAY_MILLIS)
        val currentWeekEnd = currentWeekStart + (7L * DAY_MILLIS) - 1L
        val previousWeekEnd = currentWeekStart - 1L

        val currentWeekWorkouts = validWorkouts.filter { (_, d) -> d.time in currentWeekStart..currentWeekEnd }
        val previousWeekWorkouts = validWorkouts.filter { (_, d) -> d.time in previousWeekStart..previousWeekEnd }

        val weeklyComparison = WeeklyComparisonSummary(
            currentWeek = aggregatePeriod(currentWeekWorkouts),
            previousWeek = aggregatePeriod(previousWeekWorkouts),
            currentWeekLabel = "${shortDateFmt.format(Date(currentWeekStart))} - ${shortDateFmt.format(Date(currentWeekEnd))}",
            previousWeekLabel = "${shortDateFmt.format(Date(previousWeekStart))} - ${shortDateFmt.format(Date(previousWeekEnd))}"
        )

        // Last 6 weekly buckets
        val weeklyBuckets = (5 downTo 0).map { offset ->
            val start = currentWeekStart - (offset * 7L * DAY_MILLIS)
            val end = start + (7L * DAY_MILLIS) - 1L
            val inBucket = validWorkouts.filter { (_, d) -> d.time in start..end }
            val metrics = aggregatePeriod(inBucket)
            ComparisonTimeBucket(
                key = "w_$start",
                label = if (offset == 0) "Bu Hf" else shortDateFmt.format(Date(start)).substringBefore(" "),
                detailLabel = "${shortDateFmt.format(Date(start))} - ${shortDateFmt.format(Date(end))}",
                workouts = metrics.workouts,
                completedSets = metrics.completedSets,
                totalReps = metrics.totalReps,
                volumeKg = metrics.totalVolumeKg,
                avgDurationSeconds = metrics.avgDurationSeconds,
                isCurrent = offset == 0
            )
        }

        // Last 6 calendar month buckets
        val monthlyBuckets = (5 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MONTH, -offset)
            }
            val start = cal.timeInMillis
            cal.add(Calendar.MONTH, 1)
            val end = cal.timeInMillis - 1L
            val inBucket = validWorkouts.filter { (_, d) -> d.time in start..end }
            val metrics = aggregatePeriod(inBucket)
            val startDate = Date(start)
            ComparisonTimeBucket(
                key = "m_$start",
                label = monthShortFmt.format(startDate).replaceFirstChar { it.uppercase(trLocale) },
                detailLabel = monthFullFmt.format(startDate).replaceFirstChar { it.uppercase(trLocale) },
                workouts = metrics.workouts,
                completedSets = metrics.completedSets,
                totalReps = metrics.totalReps,
                volumeKg = metrics.totalVolumeKg,
                avgDurationSeconds = metrics.avgDurationSeconds,
                isCurrent = offset == 0
            )
        }

        // Group equivalent exercises across completed workouts
        val sessionsByExercise = mutableMapOf<String, MutableList<ExerciseSessionMetrics>>()
        val nameByExercise = mutableMapOf<String, String>()
        val groupByExercise = mutableMapOf<String, MuscleGroup>()

        validWorkouts.forEach { (workout, date) ->
            val workoutId = workout.id.ifBlank { "${date.time}_${workout.title.hashCode()}" }
            // Merge duplicate entries of the same canonical exercise within the same workout session
            val mergedInWorkout = mutableMapOf<String, MutableList<Pair<Double, Int>>>()
            workout.exercises.forEach { exercise ->
                val completedSets = exercise.sets.filter { it.completed }
                if (completedSets.isEmpty()) return@forEach
                val key = normalizeExerciseKey(exercise.exerciseId, exercise.exerciseName)
                nameByExercise.putIfAbsent(key, exercise.exerciseName.ifBlank { "Egzersiz" })
                groupByExercise.putIfAbsent(key, MuscleGroup.fromKey(exercise.muscleGroup))
                val targetList = mergedInWorkout.getOrPut(key) { mutableListOf() }
                completedSets.forEach { s ->
                    targetList.add(s.weightKg.coerceAtLeast(0.0) to s.reps.toInt().coerceAtLeast(0))
                }
            }
            mergedInWorkout.forEach { (key, pairs) ->
                val bestPair = pairs.maxWithOrNull(
                    compareBy<Pair<Double, Int>> { it.first }.thenBy { it.second }
                ) ?: (0.0 to 0)
                val totalReps = pairs.sumOf { it.second }
                val totalVolume = pairs.sumOf { it.first * it.second.toDouble() }
                val best1Rm = pairs.maxOfOrNull { (w, r) -> estimateOneRepMaxKg(w, r) } ?: 0.0

                sessionsByExercise.getOrPut(key) { mutableListOf() }.add(
                    ExerciseSessionMetrics(
                        workoutId = workoutId,
                        workoutTitle = workout.title.ifBlank { "Antrenman" },
                        date = date,
                        dateLabel = shortDateFmt.format(date),
                        bestWeightKg = bestPair.first,
                        repsAtBestWeight = bestPair.second,
                        completedSets = pairs.size,
                        totalReps = totalReps,
                        volumeKg = totalVolume,
                        estimatedOneRepMaxKg = best1Rm,
                        setSummaryPairs = pairs
                    )
                )
            }
        }

        val exerciseComparisons = sessionsByExercise.entries.map { (key, rawSessions) ->
            val sorted = rawSessions.sortedBy { it.date.time }
            val latest = sorted.last()
            val previous = if (sorted.size >= 2) sorted[sorted.size - 2] else null
            buildExerciseComparison(
                canonicalKey = key,
                name = nameByExercise[key] ?: "Egzersiz",
                muscleGroup = groupByExercise[key] ?: MuscleGroup.CHEST,
                sortedHistory = sorted,
                previous = previous,
                latest = latest
            )
        }.sortedWith(
            compareBy<ExerciseComparisonItem> { statusPriority(it.status) }
                .thenByDescending { abs(it.improvementScorePercent ?: 0.0) }
                .thenByDescending { it.sessionCount }
                .thenBy { it.exerciseName }
        )

        val topFiveImprovements = exerciseComparisons
            .filter { it.status == ComparisonStatus.IMPROVING && (it.improvementScorePercent ?: 0.0) > 0.0 }
            .sortedByDescending { it.improvementScorePercent ?: 0.0 }
            .take(5)

        val plateauExercises = exerciseComparisons
            .filter { it.status == ComparisonStatus.PLATEAU }
            .sortedByDescending { it.sessionCount }

        val decliningExercises = exerciseComparisons
            .filter { it.status == ComparisonStatus.DECLINING }
            .sortedBy { it.improvementScorePercent ?: 0.0 }

        // Muscle Group Performance Comparisons (Week vs Prev Week, and 30d vs Prev 30d)
        val thirtyDaysAgo = startOfDayMillis(nowMillis) - (29L * DAY_MILLIS)
        val sixtyDaysAgo = thirtyDaysAgo - (30L * DAY_MILLIS)
        val muscleComparisons = buildMuscleComparisons(
            validWorkouts = validWorkouts,
            currentWeekStart = currentWeekStart,
            currentWeekEnd = currentWeekEnd,
            previousWeekStart = previousWeekStart,
            previousWeekEnd = previousWeekEnd,
            currentMonthStart = thirtyDaysAgo,
            previousMonthStart = sixtyDaysAgo,
            nowMillis = nowMillis
        )

        val insights = generateInsights(
            weeklyComparison = weeklyComparison,
            exerciseComparisons = exerciseComparisons,
            topFiveImprovements = topFiveImprovements,
            plateauExercises = plateauExercises,
            decliningExercises = decliningExercises,
            muscleComparisons = muscleComparisons,
            totalWorkouts = validWorkouts.size
        )

        return PerformanceComparisonSnapshot(
            totalCompletedWorkouts = validWorkouts.size,
            totalComparableExercises = exerciseComparisons.count { it.hasPreviousComparison },
            weeklyComparison = weeklyComparison,
            weeklyBuckets = weeklyBuckets,
            monthlyBuckets = monthlyBuckets,
            exerciseComparisons = exerciseComparisons,
            topFiveImprovements = topFiveImprovements,
            plateauExercises = plateauExercises,
            decliningExercises = decliningExercises,
            muscleGroupComparisons = muscleComparisons,
            insights = insights,
            hasAnyWorkouts = validWorkouts.isNotEmpty(),
            hasSufficientComparisonData = validWorkouts.size >= 2 && exerciseComparisons.any { it.hasPreviousComparison }
        )
    }

    private fun buildExerciseComparison(
        canonicalKey: String,
        name: String,
        muscleGroup: MuscleGroup,
        sortedHistory: List<ExerciseSessionMetrics>,
        previous: ExerciseSessionMetrics?,
        latest: ExerciseSessionMetrics
    ): ExerciseComparisonItem {
        if (previous == null) {
            return ExerciseComparisonItem(
                canonicalKey = canonicalKey,
                exerciseName = name,
                muscleGroup = muscleGroup,
                sessionCount = sortedHistory.size,
                status = ComparisonStatus.INSUFFICIENT_DATA,
                previousSession = null,
                latestSession = latest,
                history = sortedHistory,
                weightDeltaKg = null,
                repsDelta = null,
                setsDelta = null,
                volumeDeltaKg = null,
                volumeDeltaPercent = null,
                strengthDeltaKg = null,
                strengthDeltaPercent = null,
                improvementScorePercent = null,
                structureChangeNote = null,
                plateauSummaryTr = null
            )
        }

        val weightDelta = latest.bestWeightKg - previous.bestWeightKg
        val repsDelta = latest.totalReps - previous.totalReps
        val setsDelta = latest.completedSets - previous.completedSets
        val volDelta = latest.volumeKg - previous.volumeKg
        val volPct = if (previous.volumeKg > 0.0) (volDelta / previous.volumeKg) * 100.0 else null

        val isBodyweight = latest.bestWeightKg <= 0.0 && previous.bestWeightKg <= 0.0
        val strengthDelta = if (!isBodyweight) latest.estimatedOneRepMaxKg - previous.estimatedOneRepMaxKg else null
        val strengthPct = if (!isBodyweight && previous.estimatedOneRepMaxKg > 0.0) {
            ((latest.estimatedOneRepMaxKg - previous.estimatedOneRepMaxKg) / previous.estimatedOneRepMaxKg) * 100.0
        } else null

        // Improvement score: prioritizes estimated strength progression (distinct from volume)
        // For bodyweight lifts with zero external load, uses total reps progression
        val scorePct: Double = when {
            isBodyweight && previous.totalReps > 0 ->
                ((latest.totalReps - previous.totalReps).toDouble() / previous.totalReps.toDouble()) * 100.0
            strengthPct != null -> {
                // Use pure strength gain, adjusted modestly if volume also rose on equivalent work
                val volBonus = if (volPct != null && volPct > 0.0) (volPct * 0.15).coerceAtMost(6.0) else 0.0
                if (strengthPct > 0.5) strengthPct + volBonus
                else if (strengthPct < -0.5) strengthPct
                else (volPct ?: 0.0) * 0.5
            }
            volPct != null -> volPct
            else -> 0.0
        }

        val structureNote = buildStructureChangeNote(previous, latest)

        // Plateau strictly requires >= 3 sessions! Never classify as stalled from only 2 workouts.
        val isPlateau = if (sortedHistory.size >= 3) {
            val recent3 = sortedHistory.takeLast(3)
            isUnchangedAcrossSessions(recent3, isBodyweight)
        } else {
            false
        }

        val status = when {
            isPlateau -> ComparisonStatus.PLATEAU
            !isBodyweight && (strengthPct ?: 0.0) >= 1.5 -> ComparisonStatus.IMPROVING
            isBodyweight && repsDelta >= 2 -> ComparisonStatus.IMPROVING
            (strengthPct ?: 0.0) >= -0.5 && (volPct ?: 0.0) >= 5.0 -> ComparisonStatus.IMPROVING
            !isBodyweight && (strengthPct ?: 0.0) <= -3.0 -> ComparisonStatus.DECLINING
            isBodyweight && previous.totalReps > 0 && (repsDelta.toDouble() / previous.totalReps) <= -0.10 -> ComparisonStatus.DECLINING
            (volPct ?: 0.0) <= -10.0 && (strengthPct ?: 0.0) <= 0.0 -> ComparisonStatus.DECLINING
            else -> ComparisonStatus.STABLE
        }

        val plateauNote = if (isPlateau) {
            val lastCount = minOf(sortedHistory.size, 4)
            "Son $lastCount seansta tahmini güç ve hacim ±%${formatOneDecimal(PLATEAU_BAND_PERCENT)} aralığında sabit kaldı."
        } else null

        return ExerciseComparisonItem(
            canonicalKey = canonicalKey,
            exerciseName = name,
            muscleGroup = muscleGroup,
            sessionCount = sortedHistory.size,
            status = status,
            previousSession = previous,
            latestSession = latest,
            history = sortedHistory,
            weightDeltaKg = if (isBodyweight) null else weightDelta,
            repsDelta = repsDelta,
            setsDelta = setsDelta,
            volumeDeltaKg = volDelta,
            volumeDeltaPercent = volPct,
            strengthDeltaKg = strengthDelta,
            strengthDeltaPercent = strengthPct,
            improvementScorePercent = scorePct,
            structureChangeNote = structureNote,
            plateauSummaryTr = plateauNote
        )
    }

    private fun isUnchangedAcrossSessions(recent: List<ExerciseSessionMetrics>, isBodyweight: Boolean): Boolean {
        if (recent.size < 3) return false
        return if (isBodyweight) {
            val minReps = recent.minOf { it.totalReps }
            val maxReps = recent.maxOf { it.totalReps }
            if (maxReps == 0) false else ((maxReps - minReps).toDouble() / maxReps.toDouble()) * 100.0 <= 5.0
        } else {
            val min1Rm = recent.minOf { it.estimatedOneRepMaxKg }
            val max1Rm = recent.maxOf { it.estimatedOneRepMaxKg }
            val spread1Rm = if (max1Rm > 0.0) ((max1Rm - min1Rm) / max1Rm) * 100.0 else 0.0

            val minVol = recent.minOf { it.volumeKg }
            val maxVol = recent.maxOf { it.volumeKg }
            val spreadVol = if (maxVol > 0.0) ((maxVol - minVol) / maxVol) * 100.0 else 0.0

            spread1Rm <= PLATEAU_BAND_PERCENT && spreadVol <= 6.0 && max1Rm > 0.0
        }
    }

    private fun buildStructureChangeNote(prev: ExerciseSessionMetrics, latest: ExerciseSessionMetrics): String? {
        val parts = mutableListOf<String>()
        if (prev.completedSets != latest.completedSets) {
            parts.add("Set: ${prev.completedSets}→${latest.completedSets}")
        }
        if (prev.totalReps != latest.totalReps) {
            parts.add("Tekrar: ${prev.totalReps}→${latest.totalReps}")
        }
        return if (parts.isEmpty()) null else parts.joinToString(" · ")
    }

    private fun buildMuscleComparisons(
        validWorkouts: List<Pair<WorkoutSession, Date>>,
        currentWeekStart: Long,
        currentWeekEnd: Long,
        previousWeekStart: Long,
        previousWeekEnd: Long,
        currentMonthStart: Long,
        previousMonthStart: Long,
        nowMillis: Long
    ): List<MuscleGroupPerformanceComparison> {
        return MuscleGroup.entries.map { mg ->
            var cwVol = 0.0; var pwVol = 0.0
            var cwSets = 0; var pwSets = 0
            val cwSess = mutableSetOf<String>(); val pwSess = mutableSetOf<String>()
            var cmVol = 0.0; var pmVol = 0.0
            var cmSets = 0; var pmSets = 0

            validWorkouts.forEach { (w, d) ->
                val t = d.time
                val wId = w.id.ifBlank { "${t}_${w.title.hashCode()}" }
                w.exercises.forEach { ex ->
                    if (MuscleGroup.fromKey(ex.muscleGroup) != mg) return@forEach
                    val completed = ex.sets.filter { it.completed }
                    if (completed.isEmpty()) return@forEach
                    val vol = completed.sumOf { it.weightKg.coerceAtLeast(0.0) * it.reps.toDouble() }
                    val sets = completed.size

                    if (t in currentWeekStart..currentWeekEnd) {
                        cwVol += vol; cwSets += sets; cwSess.add(wId)
                    } else if (t in previousWeekStart..previousWeekEnd) {
                        pwVol += vol; pwSets += sets; pwSess.add(wId)
                    }

                    if (t in currentMonthStart..nowMillis) {
                        cmVol += vol; cmSets += sets
                    } else if (t in previousMonthStart until currentMonthStart) {
                        pmVol += vol; pmSets += sets
                    }
                }
            }

            MuscleGroupPerformanceComparison(
                muscleGroup = mg,
                currentWeekVolumeKg = cwVol,
                previousWeekVolumeKg = pwVol,
                currentWeekSets = cwSets,
                previousWeekSets = pwSets,
                currentWeekSessions = cwSess.size,
                previousWeekSessions = pwSess.size,
                currentMonthVolumeKg = cmVol,
                previousMonthVolumeKg = pmVol,
                currentMonthSets = cmSets,
                previousMonthSets = pmSets
            )
        }.sortedByDescending { max(it.currentWeekVolumeKg, it.previousWeekVolumeKg) + (it.currentMonthVolumeKg * 0.1) }
    }

    private fun generateInsights(
        weeklyComparison: WeeklyComparisonSummary,
        exerciseComparisons: List<ExerciseComparisonItem>,
        topFiveImprovements: List<ExerciseComparisonItem>,
        plateauExercises: List<ExerciseComparisonItem>,
        decliningExercises: List<ExerciseComparisonItem>,
        muscleComparisons: List<MuscleGroupPerformanceComparison>,
        totalWorkouts: Int
    ): List<PerformanceInsight> {
        val insights = mutableListOf<PerformanceInsight>()

        if (totalWorkouts < 2 || exerciseComparisons.none { it.hasPreviousComparison }) {
            insights.add(
                PerformanceInsight(
                    id = "insufficient_overall",
                    category = InsightCategory.DATA_QUALITY,
                    title = "Karşılaştırma İçin Daha Fazla Veri Gerekli",
                    description = "Güvenilir performans ve güç karşılaştırması için aynı egzersizlerde en az 2, plato tespiti için ise en az 3 tamamlanmış antrenman kaydı gerekir."
                )
            )
            return insights
        }

        // 1. Improving exercises
        if (topFiveImprovements.isNotEmpty()) {
            val topNames = topFiveImprovements.take(3).joinToString(", ") { it.exerciseName }
            val leader = topFiveImprovements.first()
            val leaderMetric = leader.strengthDeltaPercent?.let {
                "tahmini güçte +%${formatOneDecimal(it)}"
            } ?: leader.volumeDeltaPercent?.let {
                "hacimde +%${formatOneDecimal(it)}"
            } ?: "belirgin artış"
            insights.add(
                PerformanceInsight(
                    id = "improving_list",
                    category = InsightCategory.IMPROVING,
                    title = "${topFiveImprovements.size} Egzersizde Ölçülebilir Gelişim",
                    description = "Öne çıkan hareketler: $topNames. Lider egzersiz ${leader.exerciseName} ($leaderMetric)."
                )
            )
        }

        // 2. Exercises needing observation (plateaus >= 3 sessions or declining)
        if (plateauExercises.isNotEmpty() || decliningExercises.isNotEmpty()) {
            val parts = mutableListOf<String>()
            if (plateauExercises.isNotEmpty()) {
                parts.add("3+ seansta yatay seyredenler: ${plateauExercises.take(3).joinToString(", ") { it.exerciseName }}")
            }
            if (decliningExercises.isNotEmpty()) {
                parts.add("son seansta düşüş gözlenenler: ${decliningExercises.take(2).joinToString(", ") { it.exerciseName }}")
            }
            insights.add(
                PerformanceInsight(
                    id = "observation_needed",
                    category = InsightCategory.OBSERVATION,
                    title = "Gözlem Gerektiren Egzersizler",
                    description = "${parts.joinToString(". ")}. Sadece 2 kayıt bulunan egzersizler plato olarak işaretlenmez."
                )
            )
        }

        // 3. Muscle groups with increased training volume (current week vs prev week)
        val increasedMuscles = muscleComparisons
            .filter { it.currentWeekVolumeKg > it.previousWeekVolumeKg && it.currentWeekVolumeKg > 0.0 }
            .sortedByDescending { it.weekVolumeDeltaKg }
        if (increasedMuscles.isNotEmpty()) {
            val listText = increasedMuscles.take(3).joinToString(", ") { mg ->
                val pct = mg.weekVolumeDeltaPercent
                if (pct != null) "${mg.muscleGroup.displayNameTr} (+%${formatOneDecimal(pct)})"
                else "${mg.muscleGroup.displayNameTr} (bu hafta yeni)"
            }
            insights.add(
                PerformanceInsight(
                    id = "muscle_volume_up",
                    category = InsightCategory.MUSCLE_VOLUME,
                    title = "Hacmi Artan Kas Grupları",
                    description = "Önceki haftaya göre antrenman hacmi artan bölgeler: $listText."
                )
            )
        }

        // 4. Training consistency change
        val cw = weeklyComparison.currentWeek.workouts
        val pw = weeklyComparison.previousWeek.workouts
        val consistencyText = when {
            cw > pw -> "Bu hafta önceki haftaya göre ${cw - pw} antrenman daha fazla yaptınız ($pw → $cw)."
            cw < pw && pw > 0 -> "Bu hafta henüz $cw antrenman tamamlandı (önceki hafta: $pw). Haftanın kalan günlerini değerlendirebilirsiniz."
            cw == pw && cw > 0 -> "Antrenman tutarlılığınız önceki haftayla aynı seviyede korundu ($cw antrenman)."
            else -> "Bu hafta henüz tamamlanmış antrenman kaydı bulunmuyor."
        }
        insights.add(
            PerformanceInsight(
                id = "consistency_summary",
                category = InsightCategory.CONSISTENCY,
                title = "Antrenman Tutarlılığı",
                description = consistencyText
            )
        )

        return insights
    }

    private fun aggregatePeriod(items: List<Pair<WorkoutSession, Date>>): PeriodMetrics {
        var totalSets = 0
        var totalReps = 0
        var totalVol = 0.0
        var totalDuration = 0L

        items.forEach { (w, _) ->
            totalDuration += w.durationSeconds.coerceAtLeast(0L)
            w.exercises.forEach { ex ->
                ex.sets.filter { it.completed }.forEach { s ->
                    totalSets += 1
                    totalReps += s.reps.toInt().coerceAtLeast(0)
                    totalVol += s.weightKg.coerceAtLeast(0.0) * s.reps.toDouble()
                }
            }
        }
        val avgDur = if (items.isNotEmpty()) totalDuration / items.size.toLong() else 0L
        return PeriodMetrics(
            workouts = items.size,
            completedSets = totalSets,
            totalReps = totalReps,
            totalVolumeKg = totalVol,
            avgDurationSeconds = avgDur
        )
    }

    fun estimateOneRepMaxKg(weightKg: Double, reps: Int): Double {
        if (weightKg <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return weightKg
        val cappedReps = reps.coerceAtMost(30)
        return weightKg * (1.0 + (cappedReps.toDouble() / 30.0))
    }

    fun normalizeExerciseKey(exerciseId: String, exerciseName: String): String {
        val cleanId = exerciseId.trim().lowercase(Locale.US)
        if (cleanId.isNotBlank() && !cleanId.startsWith("custom_temp_")) {
            return cleanId
        }
        return exerciseName
            .trim()
            .lowercase(trLocale)
            .replace(Regex("[^a-z0-9çğıöşü]+"), "_")
            .trim('_')
            .ifBlank { "unknown_exercise" }
    }

    private fun statusPriority(status: ComparisonStatus): Int = when (status) {
        ComparisonStatus.IMPROVING -> 0
        ComparisonStatus.PLATEAU -> 1
        ComparisonStatus.DECLINING -> 2
        ComparisonStatus.STABLE -> 3
        ComparisonStatus.INSUFFICIENT_DATA -> 4
    }

    private fun startOfDayMillis(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun startOfWeekMillis(millis: Long): Long = Calendar.getInstance().apply {
        firstDayOfWeek = Calendar.MONDAY
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        val dow = get(Calendar.DAY_OF_WEEK)
        val diffFromMonday = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
        add(Calendar.DAY_OF_YEAR, -diffFromMonday)
    }.timeInMillis

    fun formatOneDecimal(value: Double): String = String.format(trLocale, "%.1f", value)

    fun formatSignedPercent(value: Double?): String {
        if (value == null) return "—"
        val prefix = if (value > 0.0) "+" else ""
        return "$prefix%${formatOneDecimal(value)}"
    }

    fun formatDurationShortTr(seconds: Long): String {
        if (seconds <= 0L) return "0 dk"
        val mins = (seconds / 60L).toInt()
        val hours = mins / 60
        val rem = mins % 60
        return if (hours > 0) "${hours}sa ${rem}dk" else "${mins} dk"
    }

    fun daysBetween(older: Date, newer: Date): Long =
        max(0L, TimeUnit.MILLISECONDS.toDays(startOfDayMillis(newer.time) - startOfDayMillis(older.time)))
}
