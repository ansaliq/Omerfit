package com.example.data.analysis

import com.example.data.model.DailyReadinessEntry
import com.example.data.model.MuscleMappingEngine
import com.example.data.model.RecoveryMuscleGroup
import com.example.data.model.RecoveryStatus
import com.example.data.model.WorkoutSession
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

data class MuscleRecoveryItem(
    val group: RecoveryMuscleGroup,
    val status: RecoveryStatus,
    val estimatedRecoveryPercent: Int,
    val lastTrainedDate: Date?,
    val hoursSinceLastTrained: Double?,
    val recentVolume7dKg: Double,
    val recentDirectSets7d: Int,
    val recentSecondarySets7d: Int,
    val trainingDays7d: Int,
    val userMarkedSore: Boolean,
    val explanationTr: String
) {
    val totalSets7d: Int get() = recentDirectSets7d + recentSecondarySets7d
}

data class DailyReadinessOverview(
    val todayDateKey: String,
    val todayEntry: DailyReadinessEntry?,
    val readinessScore: Int?,
    val status: RecoveryStatus,
    val summaryTr: String,
    val recentLoadSessions7d: Int,
    val recentLoadSets7d: Int,
    val activeFactorLabels: List<String>
)

data class RecoveryAdviceItem(
    val id: String,
    val title: String,
    val message: String,
    val status: RecoveryStatus
)

data class DailyTrendPoint(
    val dateKey: String,
    val shortLabel: String,
    val workoutSets: Int,
    val workoutVolumeKg: Double,
    val sleepHours: Double?,
    val fatigueLevel: Int?,
    val sorenessLevel: Int?,
    val energyLevel: Int?,
    val isRestDay: Boolean
)

data class WeeklyRecoveryReport(
    val totalWorkouts7d: Int,
    val totalSets7d: Int,
    val totalVolume7dKg: Double,
    val restDays7d: Int,
    val loggedSleepNights7d: Int,
    val averageSleepHours7d: Double?,
    val favorableCount: Int,
    val moderateCount: Int,
    val highFatigueCount: Int,
    val dailyPoints7d: List<DailyTrendPoint>,
    val mostFrequentGroups: List<Pair<RecoveryMuscleGroup, Int>>
)

data class RecoverySnapshot(
    val todayDateKey: String,
    val muscleItems: List<MuscleRecoveryItem>,
    val readiness: DailyReadinessOverview,
    val sleepHistory: List<DailyReadinessEntry>,
    val weeklyReport: WeeklyRecoveryReport,
    val adviceList: List<RecoveryAdviceItem>,
    val hasAnyWorkouts: Boolean,
    val hasAnySleepLogs: Boolean
)

object RecoveryEngine {

    private const val DAY_MILLIS = 24L * 3600L * 1000L
    private const val HOUR_MILLIS = 3600L * 1000L
    private val trLocale = Locale.forLanguageTag("tr-TR")

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

    fun calculate(
        workouts: List<WorkoutSession>,
        readinessLogs: List<DailyReadinessEntry>,
        nowMillis: Long = System.currentTimeMillis()
    ): RecoverySnapshot {
        val dateKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val weekdayFmt = SimpleDateFormat("EEE", trLocale)
        val todayStr = dateKeyFmt.format(Date(nowMillis))

        val validWorkouts = workouts.mapNotNull { w ->
            val d = (w.completedAt ?: w.createdAt)?.toDate() ?: return@mapNotNull null
            if (w.exercises.none { ex -> ex.sets.any { it.completed } }) return@mapNotNull null
            w to d
        }.sortedBy { it.second.time }

        val logsByKey = readinessLogs.associateBy { it.dateKey }
        val todayEntry = logsByKey[todayStr]
        val latestSleepEntry = readinessLogs
            .filter { it.hasSleepData }
            .maxByOrNull { it.dateKey }

        val sevenDaysAgoStart = startOfDayMillis(nowMillis) - (6L * DAY_MILLIS)

        // Aggregate per 10 RecoveryMuscleGroups
        val lastDateMap = mutableMapOf<RecoveryMuscleGroup, Date>()
        val lastSessionSetsMap = mutableMapOf<RecoveryMuscleGroup, Int>()
        val vol7dMap = mutableMapOf<RecoveryMuscleGroup, Double>()
        val directSets7dMap = mutableMapOf<RecoveryMuscleGroup, Int>()
        val secSets7dMap = mutableMapOf<RecoveryMuscleGroup, Int>()
        val days7dMap = mutableMapOf<RecoveryMuscleGroup, MutableSet<String>>()

        validWorkouts.forEach { (workout, date) ->
            val key = dateKeyFmt.format(date)
            val inLast7d = date.time >= sevenDaysAgoStart
            val workoutSetsByGroup = mutableMapOf<RecoveryMuscleGroup, Int>()

            workout.exercises.forEach { ex ->
                val completed = ex.sets.filter { it.completed }
                if (completed.isEmpty()) return@forEach
                val setCount = completed.size
                val vol = completed.sumOf { it.weightKg.coerceAtLeast(0.0) * it.reps.toDouble() }
                val mapping = MuscleMappingEngine.mapExercise(ex)
                val primaryAnat = mapping.primary.distinct()
                val secondaryAnat = mapping.secondary.distinct().filter { it !in primaryAnat }

                val directGroups = RecoveryMuscleGroup.entries.filter { rg ->
                    rg.mappedAnatomicalMuscles.any { it in primaryAnat }
                }.toSet()
                val secondaryGroups = RecoveryMuscleGroup.entries.filter { rg ->
                    rg !in directGroups && rg.mappedAnatomicalMuscles.any { it in secondaryAnat }
                }.toSet()

                directGroups.forEach { rg ->
                    val prev = lastDateMap[rg]
                    if (prev == null || date.time > prev.time) {
                        lastDateMap[rg] = date
                    }
                    workoutSetsByGroup[rg] = (workoutSetsByGroup[rg] ?: 0) + setCount
                    if (inLast7d) {
                        directSets7dMap[rg] = (directSets7dMap[rg] ?: 0) + setCount
                        vol7dMap[rg] = (vol7dMap[rg] ?: 0.0) + vol
                        days7dMap.getOrPut(rg) { mutableSetOf() }.add(key)
                    }
                }
                secondaryGroups.forEach { rg ->
                    val prev = lastDateMap[rg]
                    if (prev == null || date.time > prev.time) {
                        lastDateMap[rg] = date
                    }
                    if (inLast7d) {
                        secSets7dMap[rg] = (secSets7dMap[rg] ?: 0) + setCount
                        vol7dMap[rg] = (vol7dMap[rg] ?: 0.0) + (vol * 0.5)
                        days7dMap.getOrPut(rg) { mutableSetOf() }.add(key)
                    }
                }
            }

            workoutSetsByGroup.forEach { (rg, sets) ->
                if (lastDateMap[rg]?.time == date.time) {
                    lastSessionSetsMap[rg] = sets
                }
            }
        }

        val soreSet = todayEntry?.soreMuscles.orEmpty().toSet()
        val recentSleepHours = todayEntry?.sleepHours ?: latestSleepEntry?.sleepHours
        val sleepPenalty = when {
            recentSleepHours == null -> 0.0
            recentSleepHours < 5.5 -> 16.0
            recentSleepHours < 6.5 -> 8.0
            else -> 0.0
        }

        val muscleItems = RecoveryMuscleGroup.entries.map { rg ->
            val lastDate = lastDateMap[rg]
            val elapsedHours = lastDate?.let { max(0.0, (nowMillis - it.time).toDouble() / HOUR_MILLIS) }
            val vol7d = vol7dMap[rg] ?: 0.0
            val dSets7d = directSets7dMap[rg] ?: 0
            val sSets7d = secSets7dMap[rg] ?: 0
            val tDays7d = days7dMap[rg]?.size ?: 0
            val lastSets = lastSessionSetsMap[rg] ?: 0
            val isSore = rg.name in soreSet

            val estimatePct = if (lastDate == null || elapsedHours == null) {
                100
            } else {
                val intensityFactor = when {
                    lastSets >= 14 -> 1.25
                    lastSets >= 9 -> 1.12
                    lastSets in 1..4 -> 0.85
                    else -> 1.0
                }
                val freqFactor = if (tDays7d >= 3) 1.18 else 1.0
                val neededHours = rg.baseRecoveryHours * intensityFactor * freqFactor
                var basePct = ((elapsedHours / neededHours) * 100.0).coerceIn(5.0, 100.0)
                if (isSore) basePct = (basePct - 25.0).coerceAtLeast(10.0)
                if (sleepPenalty > 0.0 && elapsedHours < 72.0) {
                    basePct = (basePct - sleepPenalty).coerceAtLeast(10.0)
                }
                basePct.roundToInt()
            }

            val status = when {
                isSore && estimatePct < 65 -> RecoveryStatus.HIGH_FATIGUE
                estimatePct < 45 -> RecoveryStatus.HIGH_FATIGUE
                estimatePct < 78 -> RecoveryStatus.MODERATE
                else -> RecoveryStatus.FAVORABLE
            }

            val explanation = when {
                lastDate == null ->
                    "Kayıtlı antrenman verisi bulunamadı. Toparlanma göstergesi yalnızca antrenman kayıtları girildikçe tahminlenir."
                isSore ->
                    "Bugünkü kaydınızda bu bölgede ağrı belirttiniz; tahmini süre ve hacim verilerine göre ek dinlenme değerlendirilebilir."
                status == RecoveryStatus.HIGH_FATIGUE ->
                    "Son seanstan bu yana ${formatElapsedTr(elapsedHours ?: 0.0)} geçti (${dSets7d + sSets7d} set/7g). Yoğunluğu düşürmeyi veya dinlenmeyi düşünebilirsiniz."
                status == RecoveryStatus.MODERATE ->
                    "Son çalışma ${formatElapsedTr(elapsedHours ?: 0.0)} önceydi. Hafif-orta yüklenme veya ek bir dinlenme günü faydalı olabilir."
                else ->
                    "Kayıtlı verilere göre (${formatElapsedTr(elapsedHours ?: 0.0)} ara) toparlanma göstergeleri olumlu görünüyor."
            }

            MuscleRecoveryItem(
                group = rg,
                status = status,
                estimatedRecoveryPercent = estimatePct,
                lastTrainedDate = lastDate,
                hoursSinceLastTrained = elapsedHours,
                recentVolume7dKg = vol7d,
                recentDirectSets7d = dSets7d,
                recentSecondarySets7d = sSets7d,
                trainingDays7d = tDays7d,
                userMarkedSore = isSore,
                explanationTr = explanation
            )
        }.sortedBy { it.estimatedRecoveryPercent }

        // Build rolling 7-day trend points
        val workouts7d = validWorkouts.filter { (_, d) -> d.time >= sevenDaysAgoStart }
        val dailyPoints = (6 downTo 0).map { offset ->
            val dayStart = startOfDayMillis(nowMillis) - (offset * DAY_MILLIS)
            val dayEnd = dayStart + DAY_MILLIS - 1L
            val dKey = dateKeyFmt.format(Date(dayStart))
            val dayWorkouts = workouts7d.filter { (_, d) -> d.time in dayStart..dayEnd }
            var sets = 0
            var vol = 0.0
            dayWorkouts.forEach { (w, _) ->
                w.exercises.forEach { ex ->
                    ex.sets.filter { it.completed }.forEach { s ->
                        sets += 1
                        vol += s.weightKg.coerceAtLeast(0.0) * s.reps.toDouble()
                    }
                }
            }
            val log = logsByKey[dKey]
            DailyTrendPoint(
                dateKey = dKey,
                shortLabel = weekdayFmt.format(Date(dayStart)).replace(".", "").replaceFirstChar { it.uppercase(trLocale) },
                workoutSets = sets,
                workoutVolumeKg = vol,
                sleepHours = log?.sleepHours,
                fatigueLevel = log?.fatigueLevel?.toInt(),
                sorenessLevel = log?.sorenessLevel?.toInt(),
                energyLevel = log?.energyLevel?.toInt(),
                isRestDay = dayWorkouts.isEmpty()
            )
        }

        val totalSets7d = dailyPoints.sumOf { it.workoutSets }
        val totalVol7d = dailyPoints.sumOf { it.workoutVolumeKg }
        val restDays7d = dailyPoints.count { it.isRestDay }
        val sleepValues7d = dailyPoints.mapNotNull { it.sleepHours }
        val avgSleep7d = if (sleepValues7d.isNotEmpty()) sleepValues7d.average() else null

        val mostFrequentGroups = muscleItems
            .filter { it.trainingDays7d > 0 }
            .sortedWith(compareByDescending<MuscleRecoveryItem> { it.trainingDays7d }.thenByDescending { it.recentDirectSets7d })
            .take(5)
            .map { it.group to it.trainingDays7d }

        val weeklyReport = WeeklyRecoveryReport(
            totalWorkouts7d = workouts7d.size,
            totalSets7d = totalSets7d,
            totalVolume7dKg = totalVol7d,
            restDays7d = restDays7d,
            loggedSleepNights7d = sleepValues7d.size,
            averageSleepHours7d = avgSleep7d,
            favorableCount = muscleItems.count { it.status == RecoveryStatus.FAVORABLE },
            moderateCount = muscleItems.count { it.status == RecoveryStatus.MODERATE },
            highFatigueCount = muscleItems.count { it.status == RecoveryStatus.HIGH_FATIGUE },
            dailyPoints7d = dailyPoints,
            mostFrequentGroups = mostFrequentGroups
        )

        val readiness = computeDailyReadiness(
            todayKey = todayStr,
            todayEntry = todayEntry,
            recentLoadSessions7d = workouts7d.size,
            recentLoadSets7d = totalSets7d,
            highFatigueCount = weeklyReport.highFatigueCount,
            latestRestDays7d = restDays7d
        )

        val sleepHistory = readinessLogs
            .filter { it.hasSleepData }
            .sortedByDescending { it.dateKey }
            .take(14)

        val adviceList = generateRecoveryAdvice(
            muscleItems = muscleItems,
            readiness = readiness,
            weeklyReport = weeklyReport,
            hasAnyWorkouts = validWorkouts.isNotEmpty()
        )

        return RecoverySnapshot(
            todayDateKey = todayStr,
            muscleItems = muscleItems,
            readiness = readiness,
            sleepHistory = sleepHistory,
            weeklyReport = weeklyReport,
            adviceList = adviceList,
            hasAnyWorkouts = validWorkouts.isNotEmpty(),
            hasAnySleepLogs = sleepHistory.isNotEmpty()
        )
    }

    private fun computeDailyReadiness(
        todayKey: String,
        todayEntry: DailyReadinessEntry?,
        recentLoadSessions7d: Int,
        recentLoadSets7d: Int,
        highFatigueCount: Int,
        latestRestDays7d: Int
    ): DailyReadinessOverview {
        val factors = mutableListOf<String>()
        var weightedSum = 0.0
        var totalWeight = 0.0

        // 1. Recent workout load estimate (only if workouts exist in last 7 days)
        if (recentLoadSessions7d > 0) {
            val loadScore = when {
                recentLoadSessions7d >= 6 || latestRestDays7d == 0 -> 45.0
                recentLoadSets7d >= 90 || highFatigueCount >= 3 -> 58.0
                recentLoadSessions7d in 3..5 -> 75.0
                else -> 88.0
            }
            weightedSum += loadScore * 0.30
            totalWeight += 0.30
            factors.add("Antrenman yükü ($recentLoadSessions7d seans)")
        }

        // 2. Sleep duration (only if user entered real sleep today)
        todayEntry?.sleepHours?.let { hours ->
            val sleepScore = when {
                hours >= 7.5 -> 95.0
                hours >= 6.5 -> 78.0
                hours >= 5.5 -> 58.0
                else -> 38.0
            }
            weightedSum += sleepScore * 0.25
            totalWeight += 0.25
            factors.add("Uyku (${formatOneDecimal(hours)} sa)")
        }

        // 3. Subjective fatigue (1=dinç -> 100, 5=çok yorgun -> 20)
        todayEntry?.fatigueLevel?.toInt()?.let { f ->
            val score = (6 - f) * 20.0
            weightedSum += score * 0.15
            totalWeight += 0.15
            factors.add("Yorgunluk ($f/5)")
        }

        // 4. Muscle soreness (1=ağrı yok -> 100, 5=yüksek -> 20)
        todayEntry?.sorenessLevel?.toInt()?.let { s ->
            val score = (6 - s) * 20.0
            weightedSum += score * 0.15
            totalWeight += 0.15
            factors.add("Kas ağrısı ($s/5)")
        }

        // 5. Energy level (1=düşük -> 20, 5=yüksek -> 100)
        todayEntry?.energyLevel?.toInt()?.let { e ->
            val score = e * 20.0
            weightedSum += score * 0.15
            totalWeight += 0.15
            factors.add("Enerji ($e/5)")
        }

        val score = if (totalWeight > 0.0) (weightedSum / totalWeight).roundToInt().coerceIn(0, 100) else null
        val status = when {
            score == null -> RecoveryStatus.MODERATE
            score < 48 -> RecoveryStatus.HIGH_FATIGUE
            score < 74 -> RecoveryStatus.MODERATE
            else -> RecoveryStatus.FAVORABLE
        }
        val summary = when {
            score == null -> "Günlük hazırlık tahmini için uyku, yorgunluk, kas ağrısı veya enerji bilgilerinizi girin."
            status == RecoveryStatus.HIGH_FATIGUE -> "Kayıtlı göstergeler bugün daha hafif bir seans veya aktif dinlenme düşünmenin faydalı olabileceğine işaret ediyor."
            status == RecoveryStatus.MODERATE -> "Orta düzey hazırlık tahmini. Isınmayı uzatıp yüklenmeyi performans hissinize göre ayarlayabilirsiniz."
            else -> "Kayıtlı verilerinize göre günlük hazırlık göstergeleriniz olumlu görünüyor."
        }

        return DailyReadinessOverview(
            todayDateKey = todayKey,
            todayEntry = todayEntry,
            readinessScore = score,
            status = status,
            summaryTr = summary,
            recentLoadSessions7d = recentLoadSessions7d,
            recentLoadSets7d = recentLoadSets7d,
            activeFactorLabels = factors
        )
    }

    private fun generateRecoveryAdvice(
        muscleItems: List<MuscleRecoveryItem>,
        readiness: DailyReadinessOverview,
        weeklyReport: WeeklyRecoveryReport,
        hasAnyWorkouts: Boolean
    ): List<RecoveryAdviceItem> {
        val advice = mutableListOf<RecoveryAdviceItem>()

        if (!hasAnyWorkouts && readiness.todayEntry == null) {
            advice.add(
                RecoveryAdviceItem(
                    id = "start_logging",
                    title = "Kişisel Toparlanma Tahmini İçin Veri Ekleyin",
                    message = "Antrenman tamamladıkça ve günlük uyku/yorgunluk kaydınızı girdikçe size özel tahminler oluşturulur.",
                    status = RecoveryStatus.MODERATE
                )
            )
            return advice
        }

        // Rest or lighter session guidance
        if (weeklyReport.restDays7d == 0 || (readiness.readinessScore ?: 100) < 48) {
            advice.add(
                RecoveryAdviceItem(
                    id = "prioritize_rest",
                    title = "Dinlenmeye Öncelik Vermeyi Düşünün",
                    message = if (weeklyReport.restDays7d == 0) {
                        "Son 7 günde tam dinlenme günü kaydı görünmüyor. Kısa bir yürüyüş, esneme veya tam dinlenme günü antrenman kalitenizi destekleyebilir."
                    } else {
                        "Bugünkü yorgunluk/uyku ve yük göstergeleriniz düşük. Daha hafif bir antrenman veya dinlenme günü değerlendirilebilir."
                    },
                    status = RecoveryStatus.HIGH_FATIGUE
                )
            )
        } else if (weeklyReport.highFatigueCount >= 2 || (readiness.readinessScore ?: 100) < 70) {
            advice.add(
                RecoveryAdviceItem(
                    id = "lighter_session",
                    title = "Daha Hafif Bir Seans Değerlendirilebilir",
                    message = "Birkaç kas grubunda yakın zamanlı yüksek yük görünüyor. Bugün dinlenmiş bölgelere odaklanabilir veya set/ağırlık yoğunluğunu azaltabilirsiniz.",
                    status = RecoveryStatus.MODERATE
                )
            )
        }

        // High volume muscle groups recently
        val highVolGroups = muscleItems
            .filter { it.recentDirectSets7d >= 12 || it.trainingDays7d >= 3 }
            .sortedByDescending { it.recentDirectSets7d }
        if (highVolGroups.isNotEmpty()) {
            val names = highVolGroups.take(3).joinToString(", ") { "${it.group.displayNameTr} (${it.recentDirectSets7d} set)" }
            advice.add(
                RecoveryAdviceItem(
                    id = "high_volume_muscles",
                    title = "Son 7 Günde Yüksek Hacim Alan Bölgeler",
                    message = "$names. Bu bölgelerde ek yüklenme öncesinde ağrı ve performans durumunuzu gözden geçirin.",
                    status = RecoveryStatus.MODERATE
                )
            )
        }

        // Sleep pattern consistency note (only when actual sleep logs exist!)
        val avgSleep = weeklyReport.averageSleepHours7d
        if (avgSleep != null) {
            if (avgSleep < 6.5) {
                advice.add(
                    RecoveryAdviceItem(
                        id = "sleep_impact",
                        title = "Uyku Süresi Antrenman Tutarlılığını Etkileyebilir",
                        message = "Kayıtlı ${weeklyReport.loggedSleepNights7d} gecenin ortalaması ${formatOneDecimal(avgSleep)} saat. Daha düzenli uyku rutini enerji hissinizi ve antrenman sürdürülebilirliğinizi destekleyebilir.",
                        status = RecoveryStatus.HIGH_FATIGUE
                    )
                )
            } else {
                advice.add(
                    RecoveryAdviceItem(
                        id = "sleep_good",
                        title = "Uyku Düzeni Olumlu Seyrediyor",
                        message = "Son 7 günde kaydedilen ${weeklyReport.loggedSleepNights7d} gecenin ortalaması ${formatOneDecimal(avgSleep)} saat. Bu düzeni korumak dinlenme kalitenizi destekler.",
                        status = RecoveryStatus.FAVORABLE
                    )
                )
            }
        }

        // Favorable ready muscles hint
        val readyGroups = muscleItems.filter { it.status == RecoveryStatus.FAVORABLE && it.lastTrainedDate != null }
        if (readyGroups.isNotEmpty()) {
            val names = readyGroups.take(3).joinToString(", ") { it.group.displayNameTr }
            advice.add(
                RecoveryAdviceItem(
                    id = "favorable_muscles",
                    title = "Olumlu Görünen Kas Grupları",
                    message = "Kayıtlı verilere göre yeterli ara verilmiş görünen bölgeler: $names.",
                    status = RecoveryStatus.FAVORABLE
                )
            )
        }

        return advice
    }

    fun formatElapsedTr(hours: Double): String {
        val totalHours = max(0, hours.roundToInt())
        return when {
            totalHours < 1 -> "1 saatten az"
            totalHours < 24 -> "$totalHours saat"
            else -> {
                val days = totalHours / 24
                val rem = totalHours % 24
                if (rem == 0) "$days gün" else "$days gün $rem sa"
            }
        }
    }

    fun formatOneDecimal(value: Double): String = String.format(trLocale, "%.1f", value)

    private fun startOfDayMillis(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun daysAgoKey(daysAgo: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun formatDateKeyShort(dateKey: String): String {
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey) ?: return dateKey
            SimpleDateFormat("dd MMM", trLocale).format(parsed)
        } catch (_: Exception) {
            dateKey
        }
    }

    fun formatDaysSince(date: Date?, nowMillis: Long = System.currentTimeMillis()): String {
        if (date == null) return "Kayıt yok"
        val days = TimeUnit.MILLISECONDS.toDays(startOfDayMillis(nowMillis) - startOfDayMillis(date.time))
        return when {
            days <= 0L -> "Bugün"
            days == 1L -> "Dün"
            else -> "$days gün önce"
        }
    }
}
