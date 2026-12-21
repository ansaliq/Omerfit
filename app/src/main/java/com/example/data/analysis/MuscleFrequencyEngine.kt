package com.example.data.analysis

import com.example.data.model.AnatomicalMuscle
import com.example.data.model.MuscleMappingEngine
import com.example.data.model.WorkoutSession
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

enum class FrequencyTimeFilter(val labelTr: String, val days: Int?) {
    DAYS_7("Son 7 Gün", 7),
    DAYS_14("Son 14 Gün", 14),
    DAYS_30("Son 30 Gün", 30),
    DAYS_90("Son 90 Gün", 90),
    DAYS_180("Son 6 Ay", 180),
    ALL_TIME("Tüm Zamanlar", null)
}

enum class FrequencyLevel(val labelTr: String) {
    FREQUENT("Sık Çalışıldı"),
    MODERATE("Orta Sıklık"),
    UNTRAINED("Çalışılmadı")
}

enum class FrequencyWarningType(val labelTr: String) {
    VERY_FREQUENT("Yüksek Sıklık"),
    INSUFFICIENT_RECOVERY("Kısa Toparlanma Arası"),
    NOT_TRAINED_RECENTLY("Uzun Süredir Çalışılmadı"),
    LARGE_FREQUENCY_GAP("Büyük Sıklık Farkı")
}

enum class FrequencyWarningSeverity {
    INFO,
    CAUTION,
    ATTENTION
}

data class FrequencyWarning(
    val id: String,
    val type: FrequencyWarningType,
    val severity: FrequencyWarningSeverity,
    val title: String,
    val message: String,
    val muscle: AnatomicalMuscle? = null
)

data class ExerciseSessionEntry(
    val workoutId: String,
    val workoutTitle: String,
    val date: Date,
    val dateKey: String,
    val isDirect: Boolean,
    val completedSets: Int,
    val totalReps: Int,
    val maxWeightKg: Double,
    val volumeKg: Double,
    val setDetails: List<Pair<Double, Int>>
)

data class MuscleExerciseWeightPoint(
    val dateLabel: String,
    val timestampMillis: Long,
    val maxWeightKg: Double,
    val volumeKg: Double,
    val totalReps: Int
)

data class MuscleExerciseFrequencyDetail(
    val exerciseId: String,
    val exerciseName: String,
    val hasDirectInvolvement: Boolean,
    val hasSecondaryInvolvement: Boolean,
    val directSets: Int,
    val secondarySets: Int,
    val directReps: Int,
    val secondaryReps: Int,
    val directVolumeKg: Double,
    val indirectVolumeKg: Double,
    val workoutDates: List<Date>,
    val sessions: List<ExerciseSessionEntry>,
    val weightProgression: List<MuscleExerciseWeightPoint>
) {
    val totalSets: Int get() = directSets + secondarySets
    val totalReps: Int get() = directReps + secondaryReps
    val involvementLabelTr: String
        get() = when {
            hasDirectInvolvement && hasSecondaryInvolvement -> "Doğrudan & İkincil"
            hasDirectInvolvement -> "Doğrudan"
            else -> "İkincil"
        }
}

data class MuscleWeeklyHistoryPoint(
    val weekStartMillis: Long,
    val weekLabel: String,
    val trainingDays: Int,
    val directSets: Int,
    val secondarySets: Int,
    val directVolumeKg: Double,
    val indirectVolumeKg: Double
) {
    val totalSets: Int get() = directSets + secondarySets
}

data class MuscleFrequencyStats(
    val muscle: AnatomicalMuscle,
    val level: FrequencyLevel,
    val trainingDaysCount: Int,
    val directTrainingDaysCount: Int,
    val directSets: Int,
    val secondarySets: Int,
    val directReps: Int,
    val secondaryReps: Int,
    val directVolumeKg: Double,
    val indirectVolumeKg: Double,
    val averageDaysBetweenSessions: Double?,
    val mostRecentTrainingDate: Date?,
    val lastTrainedOverallDate: Date?,
    val frequencyPerWeek: Double?,
    val trainingDayKeys: List<String>,
    val exercises: List<MuscleExerciseFrequencyDetail>,
    val weeklyHistory: List<MuscleWeeklyHistoryPoint>
) {
    val totalCompletedSets: Int get() = directSets + secondarySets
    val totalReps: Int get() = directReps + secondaryReps
    val totalVolumeKg: Double get() = directVolumeKg + indirectVolumeKg
    val isTrained: Boolean get() = trainingDaysCount > 0 && totalCompletedSets > 0
}

data class FrequencyCalendarDay(
    val dateKey: String,
    val date: Date,
    val dayOfMonth: Int,
    val isToday: Boolean,
    val isFuture: Boolean,
    val workoutCount: Int,
    val completedSets: Int,
    val trainedMuscles: Map<AnatomicalMuscle, Int>
)

data class MuscleFrequencySnapshot(
    val filter: FrequencyTimeFilter,
    val totalWorkoutsInPeriod: Int,
    val totalUniqueTrainingDaysInPeriod: Int,
    val totalCompletedSetsInPeriod: Int,
    val weeksInPeriod: Double,
    val statsByMuscle: Map<AnatomicalMuscle, MuscleFrequencyStats>,
    val orderedStats: List<MuscleFrequencyStats>,
    val warnings: List<FrequencyWarning>,
    val calendarWeeks: List<List<FrequencyCalendarDay>>,
    val maxFrequencyPerWeek: Double,
    val maxTotalSets: Int,
    val frequentCount: Int,
    val moderateCount: Int,
    val untrainedCount: Int
)

object MuscleFrequencyEngine {

    private val trLocale = Locale.forLanguageTag("tr-TR")
    private const val DAY_MILLIS = 24L * 3600L * 1000L

    fun calculate(
        workouts: List<WorkoutSession>,
        filter: FrequencyTimeFilter,
        nowMillis: Long = System.currentTimeMillis()
    ): MuscleFrequencySnapshot {
        val dayKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val shortDateFormat = SimpleDateFormat("dd MMM", trLocale)

        val cutoffMillis = computeCutoffMillis(filter, nowMillis)
        val sortedAllWorkouts = workouts.mapNotNull { w ->
            val d = (w.completedAt ?: w.createdAt)?.toDate() ?: return@mapNotNull null
            w to d
        }.sortedBy { it.second.time }

        val periodWorkouts = if (cutoffMillis == null) {
            sortedAllWorkouts
        } else {
            sortedAllWorkouts.filter { (_, date) -> date.time >= cutoffMillis }
        }

        val weeksInPeriod: Double = when (filter) {
            FrequencyTimeFilter.DAYS_7 -> 1.0
            FrequencyTimeFilter.DAYS_14 -> 2.0
            FrequencyTimeFilter.DAYS_30 -> 30.0 / 7.0
            FrequencyTimeFilter.DAYS_90 -> 90.0 / 7.0
            FrequencyTimeFilter.DAYS_180 -> 180.0 / 7.0
            FrequencyTimeFilter.ALL_TIME -> {
                val oldest = periodWorkouts.firstOrNull()?.second?.time
                if (oldest == null) 1.0
                else max(1.0, ((nowMillis - oldest).toDouble() / DAY_MILLIS) / 7.0)
            }
        }

        // Track overall last training date across ALL workouts (for accurate inactivity warnings)
        val lastOverallByMuscle = mutableMapOf<AnatomicalMuscle, Date>()
        sortedAllWorkouts.forEach { (workout, date) ->
            workout.exercises.forEach { exercise ->
                val completedSets = exercise.sets.filter { it.completed }
                if (completedSets.isEmpty()) return@forEach
                val mapping = MuscleMappingEngine.mapExercise(exercise)
                val primarySet = mapping.primary.distinct()
                val secondarySet = mapping.secondary.distinct().filter { it !in primarySet }
                (primarySet + secondarySet).forEach { muscle ->
                    val existing = lastOverallByMuscle[muscle]
                    if (existing == null || date.time > existing.time) {
                        lastOverallByMuscle[muscle] = date
                    }
                }
            }
        }

        // Accumulators strictly within the selected filter window
        data class ExerciseAccum(
            val exerciseId: String,
            val exerciseName: String,
            var hasDirect: Boolean = false,
            var hasSecondary: Boolean = false,
            var directSets: Int = 0,
            var secondarySets: Int = 0,
            var directReps: Int = 0,
            var secondaryReps: Int = 0,
            var directVolumeKg: Double = 0.0,
            var indirectVolumeKg: Double = 0.0,
            val dateKeys: MutableSet<String> = mutableSetOf(),
            val datesByKey: MutableMap<String, Date> = mutableMapOf(),
            val sessions: MutableList<ExerciseSessionEntry> = mutableListOf()
        )

        data class MuscleAccum(
            val trainingDayKeys: MutableSet<String> = mutableSetOf(),
            val trainingDatesByKey: MutableMap<String, Date> = mutableMapOf(),
            val directDayKeys: MutableSet<String> = mutableSetOf(),
            val directDatesByKey: MutableMap<String, Date> = mutableMapOf(),
            var directSets: Int = 0,
            var secondarySets: Int = 0,
            var directReps: Int = 0,
            var secondaryReps: Int = 0,
            var directVolumeKg: Double = 0.0,
            var indirectVolumeKg: Double = 0.0,
            var mostRecentDate: Date? = null,
            val exercises: MutableMap<String, ExerciseAccum> = mutableMapOf(),
            val weeklyDaySets: MutableMap<Long, MutableSet<String>> = mutableMapOf(),
            val weeklyDirectSets: MutableMap<Long, Int> = mutableMapOf(),
            val weeklySecondarySets: MutableMap<Long, Int> = mutableMapOf(),
            val weeklyDirectVolume: MutableMap<Long, Double> = mutableMapOf(),
            val weeklyIndirectVolume: MutableMap<Long, Double> = mutableMapOf()
        )

        val muscleAccums = AnatomicalMuscle.entries.associateWith { MuscleAccum() }
        val uniquePeriodDayKeys = mutableSetOf<String>()
        var totalCompletedSetsInPeriod = 0

        periodWorkouts.forEach { (workout, date) ->
            val dateKey = dayKeyFormat.format(date)
            val weekStart = startOfWeekMillis(date.time)
            val workoutId = workout.id.ifBlank { "${date.time}_${workout.title.hashCode()}" }

            var workoutHadCompletedSet = false

            workout.exercises.forEach { exercise ->
                val completedSets = exercise.sets.filter { it.completed }
                if (completedSets.isEmpty()) return@forEach

                workoutHadCompletedSet = true
                val setCount = completedSets.size
                val repsCount = completedSets.sumOf { it.reps.toInt().coerceAtLeast(0) }
                val maxWeight = completedSets.maxOfOrNull { it.weightKg } ?: 0.0
                val rawVolume = completedSets.sumOf { it.weightKg * it.reps.toDouble() }
                val setDetails = completedSets.map { it.weightKg to it.reps.toInt().coerceAtLeast(0) }

                totalCompletedSetsInPeriod += setCount

                val mapping = MuscleMappingEngine.mapExercise(exercise)
                // Strictly prevent double counting secondary involvement when muscle is also primary
                val primaryMuscles = mapping.primary.distinct()
                val primarySet = primaryMuscles.toSet()
                val secondaryMuscles = mapping.secondary.distinct().filter { it !in primarySet }

                val exKey = exercise.exerciseId.ifBlank { exercise.exerciseName.lowercase(Locale.US) }

                fun recordForMuscle(muscle: AnatomicalMuscle, isDirect: Boolean) {
                    val acc = muscleAccums[muscle] ?: return
                    acc.trainingDayKeys.add(dateKey)
                    val prevDayDate = acc.trainingDatesByKey[dateKey]
                    if (prevDayDate == null || date.time > prevDayDate.time) {
                        acc.trainingDatesByKey[dateKey] = date
                    }
                    if (acc.mostRecentDate == null || date.time > acc.mostRecentDate!!.time) {
                        acc.mostRecentDate = date
                    }

                    acc.weeklyDaySets.getOrPut(weekStart) { mutableSetOf() }.add(dateKey)

                    if (isDirect) {
                        acc.directDayKeys.add(dateKey)
                        val prevDirectDate = acc.directDatesByKey[dateKey]
                        if (prevDirectDate == null || date.time > prevDirectDate.time) {
                            acc.directDatesByKey[dateKey] = date
                        }
                        acc.directSets += setCount
                        acc.directReps += repsCount
                        acc.directVolumeKg += rawVolume
                        acc.weeklyDirectSets[weekStart] = (acc.weeklyDirectSets[weekStart] ?: 0) + setCount
                        acc.weeklyDirectVolume[weekStart] = (acc.weeklyDirectVolume[weekStart] ?: 0.0) + rawVolume
                    } else {
                        acc.secondarySets += setCount
                        acc.secondaryReps += repsCount
                        acc.indirectVolumeKg += rawVolume
                        acc.weeklySecondarySets[weekStart] = (acc.weeklySecondarySets[weekStart] ?: 0) + setCount
                        acc.weeklyIndirectVolume[weekStart] = (acc.weeklyIndirectVolume[weekStart] ?: 0.0) + rawVolume
                    }

                    val exAcc = acc.exercises.getOrPut(exKey) {
                        ExerciseAccum(
                            exerciseId = exKey,
                            exerciseName = exercise.exerciseName.ifBlank { "Egzersiz" }
                        )
                    }
                    if (isDirect) {
                        exAcc.hasDirect = true
                        exAcc.directSets += setCount
                        exAcc.directReps += repsCount
                        exAcc.directVolumeKg += rawVolume
                    } else {
                        exAcc.hasSecondary = true
                        exAcc.secondarySets += setCount
                        exAcc.secondaryReps += repsCount
                        exAcc.indirectVolumeKg += rawVolume
                    }
                    exAcc.dateKeys.add(dateKey)
                    val prevExDate = exAcc.datesByKey[dateKey]
                    if (prevExDate == null || date.time > prevExDate.time) {
                        exAcc.datesByKey[dateKey] = date
                    }
                    exAcc.sessions.add(
                        ExerciseSessionEntry(
                            workoutId = workoutId,
                            workoutTitle = workout.title.ifBlank { "Antrenman" },
                            date = date,
                            dateKey = dateKey,
                            isDirect = isDirect,
                            completedSets = setCount,
                            totalReps = repsCount,
                            maxWeightKg = maxWeight,
                            volumeKg = rawVolume,
                            setDetails = setDetails
                        )
                    )
                }

                primaryMuscles.forEach { muscle -> recordForMuscle(muscle, isDirect = true) }
                secondaryMuscles.forEach { muscle -> recordForMuscle(muscle, isDirect = false) }
            }

            if (workoutHadCompletedSet) {
                uniquePeriodDayKeys.add(dateKey)
            }
        }

        val weeklyBucketsToBuild = buildWeeklyBucketStarts(filter, periodWorkouts.firstOrNull()?.second?.time, nowMillis)

        val statsByMuscle = AnatomicalMuscle.entries.associateWith { muscle ->
            val acc = muscleAccums[muscle]!!
            val sortedDates = acc.trainingDatesByKey.values.sortedBy { it.time }
            val trainingDaysCount = sortedDates.size
            val directDaysCount = acc.directDayKeys.size

            val avgGapDays = computeAverageDaysBetween(sortedDates.map { startOfDayMillis(it.time) })
            val freqPerWeek = if (trainingDaysCount > 0) {
                trainingDaysCount.toDouble() / weeksInPeriod
            } else {
                0.0
            }

            val level = classifyFrequencyLevel(
                trainingDays = trainingDaysCount,
                directSets = acc.directSets,
                totalSets = acc.directSets + acc.secondarySets,
                freqPerWeek = freqPerWeek,
                filter = filter
            )

            val exerciseDetails = acc.exercises.values.map { exAcc ->
                val sortedSessions = exAcc.sessions.sortedByDescending { it.date.time }
                val progressionByDay = exAcc.sessions
                    .groupBy { it.dateKey }
                    .mapNotNull { (_, entries) ->
                        val firstDate = entries.maxOfOrNull { it.date.time } ?: return@mapNotNull null
                        MuscleExerciseWeightPoint(
                            dateLabel = shortDateFormat.format(Date(firstDate)),
                            timestampMillis = firstDate,
                            maxWeightKg = entries.maxOf { it.maxWeightKg },
                            volumeKg = entries.sumOf { it.volumeKg },
                            totalReps = entries.sumOf { it.totalReps }
                        )
                    }
                    .sortedBy { it.timestampMillis }

                MuscleExerciseFrequencyDetail(
                    exerciseId = exAcc.exerciseId,
                    exerciseName = exAcc.exerciseName,
                    hasDirectInvolvement = exAcc.hasDirect,
                    hasSecondaryInvolvement = exAcc.hasSecondary,
                    directSets = exAcc.directSets,
                    secondarySets = exAcc.secondarySets,
                    directReps = exAcc.directReps,
                    secondaryReps = exAcc.secondaryReps,
                    directVolumeKg = exAcc.directVolumeKg,
                    indirectVolumeKg = exAcc.indirectVolumeKg,
                    workoutDates = exAcc.datesByKey.values.sortedByDescending { it.time },
                    sessions = sortedSessions,
                    weightProgression = progressionByDay
                )
            }.sortedWith(
                compareByDescending<MuscleExerciseFrequencyDetail> { it.hasDirectInvolvement }
                    .thenByDescending { it.totalSets }
                    .thenByDescending { it.directVolumeKg + it.indirectVolumeKg }
            )

            val weeklyHistory = weeklyBucketsToBuild.map { weekStart ->
                val label = shortDateFormat.format(Date(weekStart))
                MuscleWeeklyHistoryPoint(
                    weekStartMillis = weekStart,
                    weekLabel = label,
                    trainingDays = acc.weeklyDaySets[weekStart]?.size ?: 0,
                    directSets = acc.weeklyDirectSets[weekStart] ?: 0,
                    secondarySets = acc.weeklySecondarySets[weekStart] ?: 0,
                    directVolumeKg = acc.weeklyDirectVolume[weekStart] ?: 0.0,
                    indirectVolumeKg = acc.weeklyIndirectVolume[weekStart] ?: 0.0
                )
            }

            MuscleFrequencyStats(
                muscle = muscle,
                level = level,
                trainingDaysCount = trainingDaysCount,
                directTrainingDaysCount = directDaysCount,
                directSets = acc.directSets,
                secondarySets = acc.secondarySets,
                directReps = acc.directReps,
                secondaryReps = acc.secondaryReps,
                directVolumeKg = acc.directVolumeKg,
                indirectVolumeKg = acc.indirectVolumeKg,
                averageDaysBetweenSessions = avgGapDays,
                mostRecentTrainingDate = acc.mostRecentDate,
                lastTrainedOverallDate = lastOverallByMuscle[muscle],
                frequencyPerWeek = if (periodWorkouts.isEmpty()) null else freqPerWeek,
                trainingDayKeys = acc.trainingDayKeys.sorted(),
                exercises = exerciseDetails,
                weeklyHistory = weeklyHistory
            )
        }

        val orderedStats = statsByMuscle.values.sortedWith(
            compareByDescending<MuscleFrequencyStats> { it.frequencyPerWeek ?: 0.0 }
                .thenByDescending { it.totalCompletedSets }
                .thenByDescending { it.directSets }
                .thenBy { it.muscle.displayNameTr }
        )

        val warnings = if (periodWorkouts.isEmpty()) {
            emptyList()
        } else {
            generateSmartWarnings(
                stats = statsByMuscle,
                directDayDatesByMuscle = muscleAccums.mapValues { it.value.directDatesByKey.values.sortedBy { d -> d.time } },
                filter = filter,
                nowMillis = nowMillis,
                totalWorkoutsInPeriod = periodWorkouts.size
            )
        }

        val calendarWeeks = buildFourWeekCalendar(sortedAllWorkouts, nowMillis, dayKeyFormat)
        val maxFreq = orderedStats.maxOfOrNull { it.frequencyPerWeek ?: 0.0 } ?: 0.0
        val maxSets = orderedStats.maxOfOrNull { it.totalCompletedSets } ?: 0

        return MuscleFrequencySnapshot(
            filter = filter,
            totalWorkoutsInPeriod = periodWorkouts.size,
            totalUniqueTrainingDaysInPeriod = uniquePeriodDayKeys.size,
            totalCompletedSetsInPeriod = totalCompletedSetsInPeriod,
            weeksInPeriod = weeksInPeriod,
            statsByMuscle = statsByMuscle,
            orderedStats = orderedStats,
            warnings = warnings,
            calendarWeeks = calendarWeeks,
            maxFrequencyPerWeek = maxFreq,
            maxTotalSets = maxSets,
            frequentCount = statsByMuscle.values.count { it.level == FrequencyLevel.FREQUENT },
            moderateCount = statsByMuscle.values.count { it.level == FrequencyLevel.MODERATE },
            untrainedCount = statsByMuscle.values.count { it.level == FrequencyLevel.UNTRAINED }
        )
    }

    private fun classifyFrequencyLevel(
        trainingDays: Int,
        directSets: Int,
        totalSets: Int,
        freqPerWeek: Double,
        filter: FrequencyTimeFilter
    ): FrequencyLevel {
        if (trainingDays == 0 || totalSets == 0) return FrequencyLevel.UNTRAINED
        return when (filter) {
            FrequencyTimeFilter.DAYS_7 ->
                if (trainingDays >= 2 || directSets >= 8) FrequencyLevel.FREQUENT else FrequencyLevel.MODERATE
            FrequencyTimeFilter.DAYS_14 ->
                if (trainingDays >= 4 || freqPerWeek >= 2.0 || directSets >= 14) FrequencyLevel.FREQUENT else FrequencyLevel.MODERATE
            else ->
                if (freqPerWeek >= 1.5 || directSets >= (10 * (filter.days?.div(7.0) ?: 4.0)).roundToInt().coerceAtMost(40) && freqPerWeek >= 1.2) {
                    FrequencyLevel.FREQUENT
                } else {
                    FrequencyLevel.MODERATE
                }
        }
    }

    private fun generateSmartWarnings(
        stats: Map<AnatomicalMuscle, MuscleFrequencyStats>,
        directDayDatesByMuscle: Map<AnatomicalMuscle, List<Date>>,
        filter: FrequencyTimeFilter,
        nowMillis: Long,
        totalWorkoutsInPeriod: Int
    ): List<FrequencyWarning> {
        val warnings = mutableListOf<FrequencyWarning>()
        val todayStart = startOfDayMillis(nowMillis)

        // 1. Back-to-back direct heavy sessions (potentially insufficient recovery)
        val recoveryThresholdMillis = nowMillis - (14L * DAY_MILLIS)
        AnatomicalMuscle.entries.forEach { muscle ->
            val recentDirectDays = directDayDatesByMuscle[muscle]
                .orEmpty()
                .filter { it.time >= recoveryThresholdMillis }
                .map { startOfDayMillis(it.time) }
                .distinct()
                .sorted()
            var hasBackToBack = false
            for (i in 1 until recentDirectDays.size) {
                val gapDays = TimeUnit.MILLISECONDS.toDays(recentDirectDays[i] - recentDirectDays[i - 1])
                if (gapDays <= 1L) {
                    hasBackToBack = true
                    break
                }
            }
            if (hasBackToBack) {
                warnings.add(
                    FrequencyWarning(
                        id = "recovery_${muscle.name}",
                        type = FrequencyWarningType.INSUFFICIENT_RECOVERY,
                        severity = FrequencyWarningSeverity.ATTENTION,
                        title = "${muscle.displayNameTr}: Ardışık Gün Çalışıldı",
                        message = "Son 14 günde bu kas grubu doğrudan ardışık günlerde çalıştırıldı. Toparlanma kalitenizi, ağrı/yorgunluk hissinizi ve performans düşüşü olup olmadığını değerlendirin; yüksek sıklık tek başına aşırı yüklenme anlamına gelmez.",
                        muscle = muscle
                    )
                )
            }
        }

        // 2. Very frequently trained muscles
        stats.values.forEach { s ->
            val freq = s.frequencyPerWeek ?: 0.0
            val veryFrequent = when (filter) {
                FrequencyTimeFilter.DAYS_7 -> s.trainingDaysCount >= 4 && s.directTrainingDaysCount >= 2
                else -> freq >= 3.2 && s.directTrainingDaysCount >= 3
            }
            if (veryFrequent) {
                warnings.add(
                    FrequencyWarning(
                        id = "freq_${s.muscle.name}",
                        type = FrequencyWarningType.VERY_FREQUENT,
                        severity = FrequencyWarningSeverity.CAUTION,
                        title = "${s.muscle.displayNameTr}: Çok Yüksek Sıklık",
                        message = "Haftalık ortalama ${formatOneDecimal(freq)} gün (${s.trainingDaysCount} gün, ${s.directSets} doğrudan set). Eğer güç ve enerji durumunuz iyiyse devam edilebilir; yorgunluk hissediyorsanız hacmi veya sıklığı gözden geçirin.",
                        muscle = s.muscle
                    )
                )
            }
        }

        // 3. Large frequency differences across trained muscles
        val trainedList = stats.values.filter { it.isTrained && (it.frequencyPerWeek ?: 0.0) > 0.0 }
        if (trainedList.size >= 3 && totalWorkoutsInPeriod >= 2) {
            val highest = trainedList.maxByOrNull { it.frequencyPerWeek ?: 0.0 }
            val lowest = trainedList.minByOrNull { it.frequencyPerWeek ?: 0.0 }
            if (highest != null && lowest != null) {
                val maxF = highest.frequencyPerWeek ?: 0.0
                val minF = lowest.frequencyPerWeek ?: 0.0
                if (maxF - minF >= 1.5 || (minF > 0.0 && maxF / minF >= 3.0)) {
                    warnings.add(
                        FrequencyWarning(
                            id = "imbalance_${highest.muscle.name}_${lowest.muscle.name}",
                            type = FrequencyWarningType.LARGE_FREQUENCY_GAP,
                            severity = FrequencyWarningSeverity.CAUTION,
                            title = "Kas Grupları Arasında Sıklık Farkı",
                            message = "${highest.muscle.displayNameTr} (${formatOneDecimal(maxF)} gün/hf) ile ${lowest.muscle.displayNameTr} (${formatOneDecimal(minF)} gün/hf) arasında belirgin çalışma sıklığı farkı var. Program hedeflerinize göre dengeleyebilirsiniz.",
                            muscle = lowest.muscle
                        )
                    )
                }
            }
        }

        // 4. Muscles not trained recently (real inactivity check >= 10 days or untrained in period)
        val untrainedMuscles = stats.values.filter { !it.isTrained }
        if (untrainedMuscles.isNotEmpty()) {
            val names = untrainedMuscles.take(4).joinToString(", ") { it.muscle.displayNameTr }
            val extra = if (untrainedMuscles.size > 4) " (+${untrainedMuscles.size - 4} kas)" else ""
            warnings.add(
                FrequencyWarning(
                    id = "untrained_period",
                    type = FrequencyWarningType.NOT_TRAINED_RECENTLY,
                    severity = FrequencyWarningSeverity.INFO,
                    title = "${untrainedMuscles.size} Kas Grubu Bu Dönemde Çalışılmadı",
                    message = "${filter.labelTr} içinde kayıt bulunmayan kaslar: $names$extra.",
                    muscle = untrainedMuscles.first().muscle
                )
            )
        } else {
            val staleMuscles = stats.values.filter { s ->
                val last = s.lastTrainedOverallDate ?: return@filter false
                TimeUnit.MILLISECONDS.toDays(todayStart - startOfDayMillis(last.time)) >= 10L
            }.sortedBy { it.lastTrainedOverallDate?.time ?: 0L }
            if (staleMuscles.isNotEmpty()) {
                val first = staleMuscles.first()
                val daysAgo = TimeUnit.MILLISECONDS.toDays(todayStart - startOfDayMillis(first.lastTrainedOverallDate!!.time))
                warnings.add(
                    FrequencyWarning(
                        id = "stale_${first.muscle.name}",
                        type = FrequencyWarningType.NOT_TRAINED_RECENTLY,
                        severity = FrequencyWarningSeverity.INFO,
                        title = "${first.muscle.displayNameTr} En Uzun Süredir Bekliyor",
                        message = "En son $daysAgo gün önce çalıştırıldı. Haftalık programınızda yer açmayı düşünebilirsiniz.",
                        muscle = first.muscle
                    )
                )
            }
        }

        return warnings.take(8)
    }

    private fun buildFourWeekCalendar(
        allWorkouts: List<Pair<WorkoutSession, Date>>,
        nowMillis: Long,
        dayKeyFormat: SimpleDateFormat
    ): List<List<FrequencyCalendarDay>> {
        val todayStart = startOfDayMillis(nowMillis)
        val currentWeekStart = startOfWeekMillis(nowMillis)
        val startMillis = currentWeekStart - (3L * 7L * DAY_MILLIS)

        val dayWorkouts = mutableMapOf<String, Int>()
        val daySets = mutableMapOf<String, Int>()
        val dayMuscles = mutableMapOf<String, MutableMap<AnatomicalMuscle, Int>>()

        allWorkouts.forEach { (workout, date) ->
            if (date.time < startMillis) return@forEach
            val key = dayKeyFormat.format(date)
            var workoutHasSet = false
            val mMap = dayMuscles.getOrPut(key) { mutableMapOf() }
            workout.exercises.forEach { ex ->
                val completedCount = ex.sets.count { it.completed }
                if (completedCount <= 0) return@forEach
                workoutHasSet = true
                daySets[key] = (daySets[key] ?: 0) + completedCount
                val mapping = MuscleMappingEngine.mapExercise(ex)
                val primary = mapping.primary.distinct()
                val secondary = mapping.secondary.distinct().filter { it !in primary }
                (primary + secondary).forEach { m ->
                    mMap[m] = (mMap[m] ?: 0) + completedCount
                }
            }
            if (workoutHasSet) {
                dayWorkouts[key] = (dayWorkouts[key] ?: 0) + 1
            }
        }

        val weeks = mutableListOf<List<FrequencyCalendarDay>>()
        val cal = Calendar.getInstance()
        for (w in 0 until 4) {
            val weekDays = mutableListOf<FrequencyCalendarDay>()
            for (d in 0 until 7) {
                val ms = startMillis + ((w * 7L + d) * DAY_MILLIS)
                cal.timeInMillis = ms
                val key = dayKeyFormat.format(cal.time)
                val dayStart = startOfDayMillis(ms)
                weekDays.add(
                    FrequencyCalendarDay(
                        dateKey = key,
                        date = cal.time,
                        dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                        isToday = dayStart == todayStart,
                        isFuture = dayStart > todayStart,
                        workoutCount = dayWorkouts[key] ?: 0,
                        completedSets = daySets[key] ?: 0,
                        trainedMuscles = dayMuscles[key].orEmpty()
                    )
                )
            }
            weeks.add(weekDays)
        }
        return weeks
    }

    private fun buildWeeklyBucketStarts(
        filter: FrequencyTimeFilter,
        oldestWorkoutMillis: Long?,
        nowMillis: Long
    ): List<Long> {
        val currentWeek = startOfWeekMillis(nowMillis)
        val count = when (filter) {
            FrequencyTimeFilter.DAYS_7 -> 4
            FrequencyTimeFilter.DAYS_14 -> 4
            FrequencyTimeFilter.DAYS_30 -> 5
            FrequencyTimeFilter.DAYS_90 -> 12
            FrequencyTimeFilter.DAYS_180 -> 12
            FrequencyTimeFilter.ALL_TIME -> {
                if (oldestWorkoutMillis == null) 4
                else {
                    val weeks = (((nowMillis - oldestWorkoutMillis) / (7L * DAY_MILLIS)) + 1L).toInt()
                    weeks.coerceIn(4, 12)
                }
            }
        }
        return (count - 1 downTo 0).map { offset ->
            currentWeek - (offset * 7L * DAY_MILLIS)
        }
    }

    private fun computeAverageDaysBetween(sortedDayStartMillis: List<Long>): Double? {
        if (sortedDayStartMillis.size < 2) return null
        val gaps = mutableListOf<Long>()
        for (i in 1 until sortedDayStartMillis.size) {
            val diff = TimeUnit.MILLISECONDS.toDays(sortedDayStartMillis[i] - sortedDayStartMillis[i - 1])
            if (diff > 0L) gaps.add(diff)
        }
        return if (gaps.isEmpty()) null else gaps.average()
    }

    private fun computeCutoffMillis(filter: FrequencyTimeFilter, nowMillis: Long): Long? {
        val days = filter.days ?: return null
        val cal = Calendar.getInstance().apply {
            time = Date(nowMillis)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -(days - 1))
        }
        return cal.timeInMillis
    }

    private fun startOfDayMillis(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun startOfWeekMillis(millis: Long): Long {
        return Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val dow = get(Calendar.DAY_OF_WEEK)
            val diffFromMonday = when (dow) {
                Calendar.SUNDAY -> 6
                else -> dow - Calendar.MONDAY
            }
            add(Calendar.DAY_OF_YEAR, -diffFromMonday)
        }.timeInMillis
    }

    fun formatOneDecimal(value: Double): String {
        return String.format(trLocale, "%.1f", value)
    }

    fun formatShortDate(date: Date?): String {
        if (date == null) return "—"
        return SimpleDateFormat("dd MMM yyyy", trLocale).format(date)
    }

    fun formatRelativeDateTr(date: Date?, nowMillis: Long = System.currentTimeMillis()): String {
        if (date == null) return "Kayıt yok"
        val days = TimeUnit.MILLISECONDS.toDays(startOfDayMillis(nowMillis) - startOfDayMillis(date.time))
        return when {
            days <= 0L -> "Bugün"
            days == 1L -> "Dün"
            days < 7L -> "$days gün önce"
            days < 30L -> "${days / 7L} hafta önce"
            else -> SimpleDateFormat("dd MMM", trLocale).format(date)
        }
    }
}
