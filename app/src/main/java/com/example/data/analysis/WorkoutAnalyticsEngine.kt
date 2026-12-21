package com.example.data.analysis

import com.example.core.GymFormatters
import com.example.data.model.AnatomicalMuscle
import com.example.data.model.MuscleGroup
import com.example.data.model.MuscleMappingEngine
import com.example.data.model.MuscleTimeFilter
import com.example.data.model.SmartReportType
import com.example.data.model.WorkoutSession
import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Calendar
import java.util.Date
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ExerciseTrendStatus(val labelTr: String) {
    IMPROVING("Gelişiyor"),
    STABLE("Sabit"),
    DECLINING("Düşüşte"),
    SINGLE_SESSION("Tek Kayıt")
}

data class PeriodTrendBucket(
    val label: String,
    val detailLabel: String,
    val volumeKg: Double,
    val workoutCount: Int,
    val totalSets: Int,
    val durationSeconds: Long,
    val isCurrent: Boolean = false
)

data class ExercisePerformanceComparison(
    val exerciseId: String,
    val exerciseName: String,
    val muscleGroup: MuscleGroup,
    val sessionCount: Int,
    val previousDate: Timestamp?,
    val latestDate: Timestamp?,
    val previousMaxWeightKg: Double,
    val latestMaxWeightKg: Double,
    val previousTotalReps: Int,
    val latestTotalReps: Int,
    val previousSetCount: Int,
    val latestSetCount: Int,
    val previousVolumeKg: Double,
    val latestVolumeKg: Double,
    val previousOneRepMaxKg: Double,
    val latestOneRepMaxKg: Double,
    val trend: ExerciseTrendStatus,
    val isPlateau: Boolean,
    val historyMaxWeightsKg: List<Double>,
    val historyLabels: List<String> = emptyList()
) {
    val weightDeltaKg: Double get() = if (sessionCount >= 2) latestMaxWeightKg - previousMaxWeightKg else 0.0
    val repsDelta: Int get() = if (sessionCount >= 2) latestTotalReps - previousTotalReps else 0
    val setsDelta: Int get() = if (sessionCount >= 2) latestSetCount - previousSetCount else 0
    val volumeDeltaKg: Double get() = if (sessionCount >= 2) latestVolumeKg - previousVolumeKg else 0.0
    val oneRepMaxDeltaKg: Double get() = if (sessionCount >= 2) latestOneRepMaxKg - previousOneRepMaxKg else 0.0
}

data class MuscleGroupAnalysisItem(
    val muscleGroup: MuscleGroup,
    val weeklySessionCount: Int,
    val monthlySessionCount: Int,
    val totalSessionCount: Int,
    val weeklySets: Int,
    val monthlySets: Int,
    val weeklyVolumeKg: Double,
    val monthlyVolumeKg: Double,
    val sharePercent: Double,
    val daysSinceLastTrained: Int?,
    val isNeglected: Boolean
)

data class NeglectedAnatomicalMuscle(
    val muscle: AnatomicalMuscle,
    val daysSinceLastTrained: Int?,
    val setsLast30Days: Int
)

data class WorkoutAnalyticsSnapshot(
    val totalCompletedWorkouts: Int = 0,
    val dataFingerprint: String = "empty",
    val avgWorkoutDurationSeconds: Long = 0L,
    val totalVolumeAllTimeKg: Double = 0.0,
    val weeklyWorkouts: Int = 0,
    val prevWeeklyWorkouts: Int = 0,
    val weeklyVolumeKg: Double = 0.0,
    val prevWeeklyVolumeKg: Double = 0.0,
    val weeklySets: Int = 0,
    val weeklyDurationSeconds: Long = 0L,
    val weeklyTrendBuckets: List<PeriodTrendBucket> = emptyList(),
    val monthlyWorkouts: Int = 0,
    val prevMonthlyWorkouts: Int = 0,
    val monthlyVolumeKg: Double = 0.0,
    val prevMonthlyVolumeKg: Double = 0.0,
    val monthlySets: Int = 0,
    val monthlyDurationSeconds: Long = 0L,
    val monthlyTrendBuckets: List<PeriodTrendBucket> = emptyList(),
    val exerciseComparisons: List<ExercisePerformanceComparison> = emptyList(),
    val improvingCount: Int = 0,
    val stableCount: Int = 0,
    val decliningCount: Int = 0,
    val singleSessionCount: Int = 0,
    val plateauCount: Int = 0,
    val muscleGroupItems: List<MuscleGroupAnalysisItem> = emptyList(),
    val neglectedAnatomicalMuscles: List<NeglectedAnatomicalMuscle> = emptyList(),
    val hoursSinceLastWorkout: Long? = null,
    val avgRestDaysBetweenWorkouts: Double? = null,
    val workoutsLast7Days: Int = 0,
    val activeWeekStreak: Int = 0,
    val consistencyScore: Int = 0,
    val avgWorkoutsPerWeekLast4Weeks: Double = 0.0,
    val mostActiveWeekdayTr: String? = null,
    val weekdayCounts: List<Pair<String, Int>> = emptyList(),
    val lastWorkoutDate: Timestamp? = null
) {
    val hasAnyWorkouts: Boolean get() = totalCompletedWorkouts > 0
    val hasSufficientData: Boolean get() = totalCompletedWorkouts >= 2

    val weeklyVolumeDeltaPercent: Double?
        get() = if (prevWeeklyVolumeKg > 0.0) ((weeklyVolumeKg - prevWeeklyVolumeKg) / prevWeeklyVolumeKg) * 100.0 else null

    val monthlyVolumeDeltaPercent: Double?
        get() = if (prevMonthlyVolumeKg > 0.0) ((monthlyVolumeKg - prevMonthlyVolumeKg) / prevMonthlyVolumeKg) * 100.0 else null

    val neglectedMajorGroups: List<MuscleGroupAnalysisItem>
        get() = muscleGroupItems.filter { it.isNeglected }

    fun toFactualPromptJson(
        reportType: SmartReportType,
        preferredUnit: String
    ): String {
        val root = JSONObject()
        root.put("rapor_turu", reportType.key)
        root.put("rapor_basligi", reportType.titleTr)
        root.put("birim", preferredUnit)
        root.put("toplam_tamamlanan_antrenman", totalCompletedWorkouts)
        root.put("yeterli_veri_var_mi", hasSufficientData)
        root.put("son_7_gun_antrenman", workoutsLast7Days)
        root.put("ortalama_seans_suresi_dakika", avgWorkoutDurationSeconds / 60L)
        root.put("egitim_istikrari", JSONObject().apply {
            put("haftalik_aktif_seri", activeWeekStreak)
            put("istikrar_puani_100", consistencyScore)
            put("son_4_hafta_ort_seans", round1(avgWorkoutsPerWeekLast4Weeks))
            mostActiveWeekdayTr?.let { put("en_aktif_gun", it) }
        })
        hoursSinceLastWorkout?.let { root.put("son_antrenmandan_gecen_saat", it) }
        avgRestDaysBetweenWorkouts?.let { root.put("ortalama_dinlenme_gunu", round1(it)) }

        val unitFactor = if (preferredUnit == "lb") 2.20462 else 1.0
        fun cv(kg: Double): Double = round1(kg * unitFactor)

        val weeklyObj = JSONObject().apply {
            put("antrenman_sayisi", weeklyWorkouts)
            put("onceki_hafta_antrenman", prevWeeklyWorkouts)
            put("toplam_hacim", cv(weeklyVolumeKg))
            put("onceki_hafta_hacim", cv(prevWeeklyVolumeKg))
            weeklyVolumeDeltaPercent?.let { put("hacim_degisim_yuzde", round1(it)) }
            put("tamamlanan_set", weeklySets)
            put("sure_dakika", weeklyDurationSeconds / 60L)
        }
        root.put("bu_hafta", weeklyObj)

        val monthlyObj = JSONObject().apply {
            put("antrenman_sayisi", monthlyWorkouts)
            put("onceki_ay_antrenman", prevMonthlyWorkouts)
            put("toplam_hacim", cv(monthlyVolumeKg))
            put("onceki_ay_hacim", cv(prevMonthlyVolumeKg))
            monthlyVolumeDeltaPercent?.let { put("hacim_degisim_yuzde", round1(it)) }
            put("tamamlanan_set", monthlySets)
            put("sure_dakika", monthlyDurationSeconds / 60L)
        }
        root.put("bu_ay", monthlyObj)

        val weekSeries = JSONArray()
        weeklyTrendBuckets.forEach { b ->
            weekSeries.put(JSONObject().apply {
                put("donem", b.label)
                put("hacim", cv(b.volumeKg))
                put("seans", b.workoutCount)
            })
        }
        root.put("son_4_hafta_trend", weekSeries)

        val monthSeries = JSONArray()
        monthlyTrendBuckets.forEach { b ->
            monthSeries.put(JSONObject().apply {
                put("ay", b.label)
                put("hacim", cv(b.volumeKg))
                put("seans", b.workoutCount)
            })
        }
        root.put("son_6_ay_trend", monthSeries)

        val exArray = JSONArray()
        exerciseComparisons.take(15).forEach { ex ->
            exArray.put(JSONObject().apply {
                put("ad", ex.exerciseName)
                put("kas_grubu", ex.muscleGroup.displayNameTr)
                put("kayit_sayisi", ex.sessionCount)
                put("durum", ex.trend.labelTr)
                put("son_maks_agirlik", cv(ex.latestMaxWeightKg))
                if (ex.sessionCount >= 2) {
                    put("onceki_maks_agirlik", cv(ex.previousMaxWeightKg))
                    put("agirlik_fark", cv(ex.weightDeltaKg))
                    put("onceki_set", ex.previousSetCount)
                    put("son_set", ex.latestSetCount)
                    put("onceki_toplam_tekrar", ex.previousTotalReps)
                    put("son_toplam_tekrar", ex.latestTotalReps)
                    put("onceki_hacim", cv(ex.previousVolumeKg))
                    put("son_hacim", cv(ex.latestVolumeKg))
                    put("tahmini_1rm_fark", cv(ex.oneRepMaxDeltaKg))
                    put("plato_mu", ex.isPlateau)
                } else {
                    put("son_set", ex.latestSetCount)
                    put("son_toplam_tekrar", ex.latestTotalReps)
                    put("son_hacim", cv(ex.latestVolumeKg))
                }
            })
        }
        root.put("egzersiz_ozeti", JSONObject().apply {
            put("gelisen_sayisi", improvingCount)
            put("sabit_sayisi", stableCount)
            put("plato_sayisi", plateauCount)
            put("dususte_sayisi", decliningCount)
            put("tek_kayit_sayisi", singleSessionCount)
            put("egzersizler", exArray)
        })

        val mgArray = JSONArray()
        muscleGroupItems.forEach { mg ->
            mgArray.put(JSONObject().apply {
                put("kas_grubu", mg.muscleGroup.displayNameTr)
                put("haftalik_seans", mg.weeklySessionCount)
                put("haftalik_set", mg.weeklySets)
                put("aylik_seans", mg.monthlySessionCount)
                put("aylik_set", mg.monthlySets)
                put("haftalik_hacim", cv(mg.weeklyVolumeKg))
                put("aylik_hacim", cv(mg.monthlyVolumeKg))
                put("dagilim_yuzde", round1(mg.sharePercent))
                put("ihmal_edildi_mi", mg.isNeglected)
                mg.daysSinceLastTrained?.let { put("son_calisma_gun_once", it) }
            })
        }
        root.put("kas_grubu_analizi", mgArray)

        val neglectedArray = JSONArray()
        neglectedAnatomicalMuscles.take(8).forEach { nm ->
            neglectedArray.put(JSONObject().apply {
                put("kas", nm.muscle.displayNameTr)
                put("son_30_gun_set", nm.setsLast30Days)
                nm.daysSinceLastTrained?.let { put("son_calisma_gun_once", it) }
            })
        }
        root.put("ihmal_edilen_alt_kaslar", neglectedArray)

        return root.toString()
    }

    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0
}

object WorkoutAnalyticsEngine {

    private val monthLabelsTr = listOf("Oca", "Şub", "Mar", "Nis", "May", "Haz", "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara")
    private val weekdayLabelsTr = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
    private val weekdayFullTr = listOf("Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar")

    fun compute(
        workouts: List<WorkoutSession>,
        nowMillis: Long = System.currentTimeMillis()
    ): WorkoutAnalyticsSnapshot {
        // Analyze only workouts that have at least one completed set
        val completedWorkouts = workouts.filter { w ->
            w.exercises.any { ex -> ex.sets.any { it.completed } }
        }.sortedByDescending { (it.completedAt ?: it.createdAt)?.toDate()?.time ?: 0L }

        if (completedWorkouts.isEmpty()) {
            return WorkoutAnalyticsSnapshot(dataFingerprint = "empty_0")
        }

        val fingerprint = buildFingerprint(completedWorkouts)
        val nowDate = Date(nowMillis)
        val dayMs = 24L * 3600L * 1000L

        val last7DaysCutoff = startOfDayMillis(nowMillis, daysBack = 6)
        val prev7DaysCutoff = startOfDayMillis(nowMillis, daysBack = 13)
        val last30DaysCutoff = startOfDayMillis(nowMillis, daysBack = 29)
        val prev30DaysCutoff = startOfDayMillis(nowMillis, daysBack = 59)

        var weeklyWorkouts = 0
        var prevWeeklyWorkouts = 0
        var weeklyVolume = 0.0
        var prevWeeklyVolume = 0.0
        var weeklySets = 0
        var weeklyDuration = 0L

        var monthlyWorkouts = 0
        var prevMonthlyWorkouts = 0
        var monthlyVolume = 0.0
        var prevMonthlyVolume = 0.0
        var monthlySets = 0
        var monthlyDuration = 0L

        // Rolling 4 weeks (oldest -> newest)
        val weekBuckets = (3 downTo 0).map { offset ->
            val startMs = startOfDayMillis(nowMillis, daysBack = offset * 7 + 6)
            val endMs = if (offset == 0) nowMillis + dayMs else startOfDayMillis(nowMillis, daysBack = offset * 7 - 1)
            val label = when (offset) {
                0 -> "Bu Hft"
                1 -> "1 Hft Önc"
                else -> "$offset Hft Önc"
            }
            val startCal = Calendar.getInstance().apply { timeInMillis = startMs }
            val endCal = Calendar.getInstance().apply { timeInMillis = (endMs - 1L).coerceAtLeast(startMs) }
            val detail = "${startCal.get(Calendar.DAY_OF_MONTH)} ${monthLabelsTr[startCal.get(Calendar.MONTH)]} – " +
                "${endCal.get(Calendar.DAY_OF_MONTH)} ${monthLabelsTr[endCal.get(Calendar.MONTH)]}"
            Triple(startMs until endMs, label, detail)
        }
        val weekVols = MutableList(4) { 0.0 }
        val weekCnts = MutableList(4) { 0 }
        val weekSets = MutableList(4) { 0 }
        val weekDurs = MutableList(4) { 0L }

        // Rolling 6 calendar months (oldest -> newest)
        val monthKeys = (5 downTo 0).map { offset ->
            val c = Calendar.getInstance().apply {
                time = nowDate
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -offset)
            }
            Triple(c.get(Calendar.YEAR), c.get(Calendar.MONTH), monthLabelsTr[c.get(Calendar.MONTH)])
        }
        val monthVols = MutableList(6) { 0.0 }
        val monthCnts = MutableList(6) { 0 }
        val monthSets = MutableList(6) { 0 }
        val monthDurs = MutableList(6) { 0L }

        val cal = Calendar.getInstance()
        val sessionTimes = mutableListOf<Long>()

        for (workout in completedWorkouts) {
            val t = (workout.completedAt ?: workout.createdAt)?.toDate()?.time ?: continue
            sessionTimes.add(t)
            val wSets = workout.exercises.sumOf { ex -> ex.sets.count { it.completed } }
            val wVol = workout.exercises.sumOf { ex ->
                ex.sets.filter { it.completed }.sumOf { it.weightKg * it.reps.toDouble() }
            }

            if (t >= last7DaysCutoff) {
                weeklyWorkouts++
                weeklyVolume += wVol
                weeklySets += wSets
                weeklyDuration += workout.durationSeconds
            } else if (t >= prev7DaysCutoff) {
                prevWeeklyWorkouts++
                prevWeeklyVolume += wVol
            }

            if (t >= last30DaysCutoff) {
                monthlyWorkouts++
                monthlyVolume += wVol
                monthlySets += wSets
                monthlyDuration += workout.durationSeconds
            } else if (t >= prev30DaysCutoff) {
                prevMonthlyWorkouts++
                prevMonthlyVolume += wVol
            }

            val wbIdx = weekBuckets.indexOfFirst { t in it.first }
            if (wbIdx in 0..3) {
                weekVols[wbIdx] += wVol
                weekCnts[wbIdx] += 1
                weekSets[wbIdx] += wSets
                weekDurs[wbIdx] += workout.durationSeconds
            }

            cal.timeInMillis = t
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH)
            val mbIdx = monthKeys.indexOfFirst { it.first == y && it.second == m }
            if (mbIdx in 0..5) {
                monthVols[mbIdx] += wVol
                monthCnts[mbIdx] += 1
                monthSets[mbIdx] += wSets
                monthDurs[mbIdx] += workout.durationSeconds
            }
        }

        val weeklyTrendBuckets = weekBuckets.mapIndexed { idx, (_, label, detail) ->
            PeriodTrendBucket(
                label = label,
                detailLabel = detail,
                volumeKg = weekVols[idx],
                workoutCount = weekCnts[idx],
                totalSets = weekSets[idx],
                durationSeconds = weekDurs[idx],
                isCurrent = idx == 3
            )
        }

        val monthlyTrendBuckets = monthKeys.mapIndexed { idx, (y, _, label) ->
            PeriodTrendBucket(
                label = label,
                detailLabel = "$label $y",
                volumeKg = monthVols[idx],
                workoutCount = monthCnts[idx],
                totalSets = monthSets[idx],
                durationSeconds = monthDurs[idx],
                isCurrent = idx == 5
            )
        }

        // Rest / recovery cadence & consistency metrics
        val lastWorkoutTs = completedWorkouts.firstOrNull()?.let { it.completedAt ?: it.createdAt }
        val hoursSinceLast = lastWorkoutTs?.toDate()?.time?.let { ((nowMillis - it) / 3_600_000L).coerceAtLeast(0L) }
        val avgRestDays = if (sessionTimes.size >= 2) {
            val asc = sessionTimes.sorted()
            val gaps = asc.zipWithNext { a, b -> (b - a).toDouble() / dayMs.toDouble() }
            gaps.average().coerceAtLeast(0.0)
        } else null

        val totalDurationAll = completedWorkouts.sumOf { it.durationSeconds.coerceAtLeast(0L) }
        val avgWorkoutDurationSec = totalDurationAll / completedWorkouts.size.coerceAtLeast(1)
        val totalVolumeAll = completedWorkouts.sumOf { w ->
            w.exercises.sumOf { ex -> ex.sets.filter { it.completed }.sumOf { it.weightKg * it.reps.toDouble() } }
        }

        // Weekday distribution (Mon=0 .. Sun=6)
        val dayBuckets = IntArray(7)
        sessionTimes.forEach { t ->
            cal.timeInMillis = t
            val idx = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                else -> 6
            }
            dayBuckets[idx]++
        }
        val weekdayCounts = weekdayLabelsTr.mapIndexed { idx, label -> label to dayBuckets[idx] }
        val bestDayIdx = dayBuckets.indices.maxByOrNull { dayBuckets[it] } ?: 0
        val mostActiveWeekday = if (dayBuckets[bestDayIdx] > 0) weekdayFullTr[bestDayIdx] else null

        // Active weekly streak (consecutive calendar weeks with >= 1 workout)
        val weekSet = mutableSetOf<Int>()
        fun weekKey(millis: Long): Int {
            val c = Calendar.getInstance().apply {
                firstDayOfWeek = Calendar.MONDAY
                minimalDaysInFirstWeek = 4
                timeInMillis = millis
            }
            return c.get(Calendar.YEAR) * 100 + c.get(Calendar.WEEK_OF_YEAR)
        }
        sessionTimes.forEach { weekSet.add(weekKey(it)) }
        var streak = 0
        val cursorCal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
            timeInMillis = nowMillis
        }
        // Allow current week to be empty if user trained last week
        if (!weekSet.contains(weekKey(cursorCal.timeInMillis))) {
            cursorCal.add(Calendar.WEEK_OF_YEAR, -1)
        }
        while (weekSet.contains(weekKey(cursorCal.timeInMillis)) && streak < 104) {
            streak++
            cursorCal.add(Calendar.WEEK_OF_YEAR, -1)
        }

        val last4WeeksTotal = weekCnts.sum()
        val avgPerWeek4 = last4WeeksTotal / 4.0
        val activeWeeksOutOf4 = weekCnts.count { it > 0 }
        // Deterministic consistency score (0-100): 60% from frequency vs 3/wk baseline + 40% from active weeks spread
        val freqPart = ((avgPerWeek4 / 3.0).coerceIn(0.0, 1.0)) * 60.0
        val spreadPart = (activeWeeksOutOf4 / 4.0) * 40.0
        val consistencyScore = (freqPart + spreadPart).roundToInt().coerceIn(0, 100)

        // Exercise comparisons (oldest -> newest per exerciseId)
        val exerciseComparisons = computeExerciseComparisons(completedWorkouts)
        val improvingCount = exerciseComparisons.count { it.trend == ExerciseTrendStatus.IMPROVING }
        val stableCount = exerciseComparisons.count { it.trend == ExerciseTrendStatus.STABLE }
        val decliningCount = exerciseComparisons.count { it.trend == ExerciseTrendStatus.DECLINING }
        val singleCount = exerciseComparisons.count { it.trend == ExerciseTrendStatus.SINGLE_SESSION }
        val plateauCount = exerciseComparisons.count { it.isPlateau }

        // Major muscle group analysis (7 groups)
        val muscleGroupItems = computeMuscleGroupItems(
            completedWorkouts = completedWorkouts,
            nowMillis = nowMillis,
            last7DaysCutoff = last7DaysCutoff,
            last30DaysCutoff = last30DaysCutoff
        )

        // Fine-grained 15 anatomical muscle neglect detection via existing MuscleMappingEngine
        val stats30 = MuscleMappingEngine.calculateMuscleStats(completedWorkouts, MuscleTimeFilter.DAYS_30, nowMillis)
        val statsAll = MuscleMappingEngine.calculateMuscleStats(completedWorkouts, MuscleTimeFilter.ALL_TIME, nowMillis)
        val neglectedAnatomical = AnatomicalMuscle.entries.mapNotNull { muscle ->
            val lastTs = statsAll[muscle]?.lastTrainedAt
            val daysAgo = lastTs?.toDate()?.time?.let { ((nowMillis - it) / dayMs).toInt().coerceAtLeast(0) }
            val sets30 = stats30[muscle]?.totalSets ?: 0
            if (sets30 == 0 || (daysAgo != null && daysAgo >= 14)) {
                NeglectedAnatomicalMuscle(
                    muscle = muscle,
                    daysSinceLastTrained = daysAgo,
                    setsLast30Days = sets30
                )
            } else null
        }.sortedWith(compareBy<NeglectedAnatomicalMuscle> { it.setsLast30Days }.thenByDescending { it.daysSinceLastTrained ?: Int.MAX_VALUE })

        return WorkoutAnalyticsSnapshot(
            totalCompletedWorkouts = completedWorkouts.size,
            dataFingerprint = fingerprint,
            avgWorkoutDurationSeconds = avgWorkoutDurationSec,
            totalVolumeAllTimeKg = totalVolumeAll,
            weeklyWorkouts = weeklyWorkouts,
            prevWeeklyWorkouts = prevWeeklyWorkouts,
            weeklyVolumeKg = weeklyVolume,
            prevWeeklyVolumeKg = prevWeeklyVolume,
            weeklySets = weeklySets,
            weeklyDurationSeconds = weeklyDuration,
            weeklyTrendBuckets = weeklyTrendBuckets,
            monthlyWorkouts = monthlyWorkouts,
            prevMonthlyWorkouts = prevMonthlyWorkouts,
            monthlyVolumeKg = monthlyVolume,
            prevMonthlyVolumeKg = prevMonthlyVolume,
            monthlySets = monthlySets,
            monthlyDurationSeconds = monthlyDuration,
            monthlyTrendBuckets = monthlyTrendBuckets,
            exerciseComparisons = exerciseComparisons,
            improvingCount = improvingCount,
            stableCount = stableCount,
            decliningCount = decliningCount,
            singleSessionCount = singleCount,
            plateauCount = plateauCount,
            muscleGroupItems = muscleGroupItems,
            neglectedAnatomicalMuscles = neglectedAnatomical,
            hoursSinceLastWorkout = hoursSinceLast,
            avgRestDaysBetweenWorkouts = avgRestDays,
            workoutsLast7Days = weeklyWorkouts,
            activeWeekStreak = streak,
            consistencyScore = consistencyScore,
            avgWorkoutsPerWeekLast4Weeks = avgPerWeek4,
            mostActiveWeekdayTr = mostActiveWeekday,
            weekdayCounts = weekdayCounts,
            lastWorkoutDate = lastWorkoutTs
        )
    }

    private fun computeExerciseComparisons(completedWorkouts: List<WorkoutSession>): List<ExercisePerformanceComparison> {
        data class Entry(
            val exerciseName: String,
            val muscleGroup: MuscleGroup,
            val ts: Timestamp?,
            val maxWeightKg: Double,
            val totalReps: Int,
            val setCount: Int,
            val totalVolumeKg: Double,
            val best1RmKg: Double
        )

        val byExercise = mutableMapOf<String, MutableList<Entry>>()
        for (workout in completedWorkouts.asReversed()) {
            val ts = workout.completedAt ?: workout.createdAt
            for (ex in workout.exercises) {
                val doneSets = ex.sets.filter { it.completed }
                if (doneSets.isEmpty()) continue
                val key = ex.exerciseId.ifBlank { ex.exerciseName.lowercase() }
                val maxW = doneSets.maxOfOrNull { it.weightKg } ?: 0.0
                val totR = doneSets.sumOf { it.reps.toInt() }
                val vol = doneSets.sumOf { it.weightKg * it.reps.toDouble() }
                val best1Rm = doneSets.maxOfOrNull { GymFormatters.calculateOneRepMax(it.weightKg, it.reps.toInt()) } ?: 0.0
                byExercise.getOrPut(key) { mutableListOf() }.add(
                    Entry(
                        exerciseName = ex.exerciseName,
                        muscleGroup = MuscleGroup.fromKey(ex.muscleGroup),
                        ts = ts,
                        maxWeightKg = maxW,
                        totalReps = totR,
                        setCount = doneSets.size,
                        totalVolumeKg = vol,
                        best1RmKg = best1Rm
                    )
                )
            }
        }

        return byExercise.map { (id, entries) ->
            val sorted = entries.sortedBy { it.ts?.toDate()?.time ?: 0L }
            val latest = sorted.last()
            val prev = if (sorted.size >= 2) sorted[sorted.size - 2] else null

            val trend = if (prev == null) {
                ExerciseTrendStatus.SINGLE_SESSION
            } else {
                val wDiff = latest.maxWeightKg - prev.maxWeightKg
                val rDiff = latest.totalReps - prev.totalReps
                val vDiff = latest.totalVolumeKg - prev.totalVolumeKg
                val rmDiff = latest.best1RmKg - prev.best1RmKg
                when {
                    wDiff > 0.25 || rmDiff > 0.5 || (wDiff >= -0.25 && rDiff >= 2) || (vDiff > 0.0 && prev.totalVolumeKg > 0.0 && vDiff / prev.totalVolumeKg >= 0.03) ->
                        ExerciseTrendStatus.IMPROVING
                    wDiff < -0.25 || rmDiff < -0.5 || (vDiff < 0.0 && prev.totalVolumeKg > 0.0 && abs(vDiff) / prev.totalVolumeKg >= 0.05) ->
                        ExerciseTrendStatus.DECLINING
                    else -> ExerciseTrendStatus.STABLE
                }
            }

            // Plateau: >= 3 sessions with zero max-weight/1RM gain across last 3 sessions, OR STABLE with >= 2 sessions
            val isPlateau = when {
                sorted.size >= 3 -> {
                    val last3 = sorted.takeLast(3)
                    val maxDelta = last3.maxOf { it.maxWeightKg } - last3.minOf { it.maxWeightKg }
                    val repDelta = last3.last().totalReps - last3.first().totalReps
                    maxDelta <= 0.25 && repDelta <= 1
                }
                sorted.size == 2 -> trend == ExerciseTrendStatus.STABLE
                else -> false
            }

            val recent8 = sorted.takeLast(8)
            ExercisePerformanceComparison(
                exerciseId = id,
                exerciseName = latest.exerciseName,
                muscleGroup = latest.muscleGroup,
                sessionCount = sorted.size,
                previousDate = prev?.ts,
                latestDate = latest.ts,
                previousMaxWeightKg = prev?.maxWeightKg ?: 0.0,
                latestMaxWeightKg = latest.maxWeightKg,
                previousTotalReps = prev?.totalReps ?: 0,
                latestTotalReps = latest.totalReps,
                previousSetCount = prev?.setCount ?: 0,
                latestSetCount = latest.setCount,
                previousVolumeKg = prev?.totalVolumeKg ?: 0.0,
                latestVolumeKg = latest.totalVolumeKg,
                previousOneRepMaxKg = prev?.best1RmKg ?: 0.0,
                latestOneRepMaxKg = latest.best1RmKg,
                trend = trend,
                isPlateau = isPlateau,
                historyMaxWeightsKg = recent8.map { it.maxWeightKg },
                historyLabels = recent8.map { GymFormatters.formatShortDate(it.ts) }
            )
        }.sortedWith(
            compareByDescending<ExercisePerformanceComparison> { it.sessionCount >= 2 }
                .thenByDescending { it.latestDate?.toDate()?.time ?: 0L }
        )
    }

    private fun computeMuscleGroupItems(
        completedWorkouts: List<WorkoutSession>,
        nowMillis: Long,
        last7DaysCutoff: Long,
        last30DaysCutoff: Long
    ): List<MuscleGroupAnalysisItem> {
        val dayMs = 24L * 3600L * 1000L
        val weeklySessions = mutableMapOf<MuscleGroup, MutableSet<String>>()
        val monthlySessions = mutableMapOf<MuscleGroup, MutableSet<String>>()
        val totalSessions = mutableMapOf<MuscleGroup, MutableSet<String>>()
        val weeklySetsMap = mutableMapOf<MuscleGroup, Int>()
        val monthlySetsMap = mutableMapOf<MuscleGroup, Int>()
        val weeklyVolumes = mutableMapOf<MuscleGroup, Double>()
        val monthlyVolumes = mutableMapOf<MuscleGroup, Double>()
        val totalVolumes = mutableMapOf<MuscleGroup, Double>()
        val lastDateMs = mutableMapOf<MuscleGroup, Long>()

        for (w in completedWorkouts) {
            val t = (w.completedAt ?: w.createdAt)?.toDate()?.time ?: continue
            val wId = w.id.ifBlank { w.hashCode().toString() }
            for (ex in w.exercises) {
                val doneSets = ex.sets.filter { it.completed }
                if (doneSets.isEmpty()) continue
                val mg = MuscleGroup.fromKey(ex.muscleGroup)
                val vol = doneSets.sumOf { it.weightKg * it.reps.toDouble() }
                totalSessions.getOrPut(mg) { mutableSetOf() }.add(wId)
                totalVolumes[mg] = (totalVolumes[mg] ?: 0.0) + vol
                if (t >= last7DaysCutoff) {
                    weeklySessions.getOrPut(mg) { mutableSetOf() }.add(wId)
                    weeklySetsMap[mg] = (weeklySetsMap[mg] ?: 0) + doneSets.size
                    weeklyVolumes[mg] = (weeklyVolumes[mg] ?: 0.0) + vol
                }
                if (t >= last30DaysCutoff) {
                    monthlySessions.getOrPut(mg) { mutableSetOf() }.add(wId)
                    monthlySetsMap[mg] = (monthlySetsMap[mg] ?: 0) + doneSets.size
                    monthlyVolumes[mg] = (monthlyVolumes[mg] ?: 0.0) + vol
                }
                val prevLast = lastDateMs[mg]
                if (prevLast == null || t > prevLast) lastDateMs[mg] = t
            }
        }

        // Distribution uses monthly volume if available, else all-time volume
        val distBase = if (monthlyVolumes.values.sum() > 0.0) monthlyVolumes else totalVolumes
        val totalBaseVol = distBase.values.sum()
        val hasRecentHistory = completedWorkouts.any {
            ((it.completedAt ?: it.createdAt)?.toDate()?.time ?: 0L) >= last30DaysCutoff
        }

        return MuscleGroup.entries.map { mg ->
            val wSess = weeklySessions[mg]?.size ?: 0
            val mSess = monthlySessions[mg]?.size ?: 0
            val tSess = totalSessions[mg]?.size ?: 0
            val daysAgo = lastDateMs[mg]?.let { ((nowMillis - it) / dayMs).toInt().coerceAtLeast(0) }
            val share = if (totalBaseVol > 0.0) ((distBase[mg] ?: 0.0) / totalBaseVol) * 100.0 else 0.0
            val isNeglected = hasRecentHistory && (mSess == 0 || (daysAgo != null && daysAgo >= 14))

            MuscleGroupAnalysisItem(
                muscleGroup = mg,
                weeklySessionCount = wSess,
                monthlySessionCount = mSess,
                totalSessionCount = tSess,
                weeklySets = weeklySetsMap[mg] ?: 0,
                monthlySets = monthlySetsMap[mg] ?: 0,
                weeklyVolumeKg = weeklyVolumes[mg] ?: 0.0,
                monthlyVolumeKg = monthlyVolumes[mg] ?: 0.0,
                sharePercent = share,
                daysSinceLastTrained = daysAgo,
                isNeglected = isNeglected
            )
        }.sortedByDescending { it.monthlyVolumeKg }
    }

    private fun startOfDayMillis(nowMillis: Long, daysBack: Int): Long {
        return Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (daysBack != 0) add(Calendar.DAY_OF_YEAR, -daysBack)
        }.timeInMillis
    }

    private fun buildFingerprint(workouts: List<WorkoutSession>): String {
        val raw = buildString {
            append(workouts.size)
            append('|')
            workouts.take(50).forEach { w ->
                val ts = (w.completedAt ?: w.updatedAt ?: w.createdAt)?.toDate()?.time ?: 0L
                append(w.id).append(':').append(ts).append(':').append(w.totalSets).append(':').append(w.totalVolumeKg.roundToInt()).append(';')
            }
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
