package com.example.data.analysis

import com.example.data.model.DailyNutritionSummary
import com.example.data.model.FoodSourceType
import com.example.data.model.MealCategory
import com.example.data.model.MealFoodEntry
import com.example.data.model.NutritionPreferences
import com.example.data.model.WorkoutSession
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class MacroDistribution(
    val proteinPercent: Float,
    val carbsPercent: Float,
    val fatPercent: Float,
    val proteinKcal: Double,
    val carbsKcal: Double,
    val fatKcal: Double
) {
    val totalMacroKcal: Double get() = proteinKcal + carbsKcal + fatKcal
}

data class DailyNutritionTrendPoint(
    val dateKey: String,
    val shortLabel: String,
    val kcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val waterMl: Long,
    val entryCount: Int,
    val hadWorkout: Boolean,
    val workoutMinutes: Int
)

data class MealCategorySummary(
    val category: MealCategory,
    val entries: List<MealFoodEntry>,
    val totalKcal: Double,
    val totalProteinG: Double,
    val totalCarbsG: Double,
    val totalFatG: Double,
    val totalFiberG: Double
)

data class NutritionWorkoutLink(
    val workoutTodayCount: Int,
    val workoutTodayMinutes: Int,
    val workoutsLast7Days: Int,
    val avgWorkoutDurationMinutes7d: Int,
    val weeklyTrainingVolumeKg: Double,
    val readinessScore: Int?,
    val sleepHoursToday: Double?,
    val recoveryStatusLabel: String?,
    val insightTr: String
)

data class NutritionAnalyticsSnapshot(
    val selectedDateKey: String,
    val totalKcal: Double,
    val totalProteinG: Double,
    val totalCarbsG: Double,
    val totalFatG: Double,
    val totalFiberG: Double,
    val waterMl: Long,
    val targetKcal: Long,
    val targetProteinG: Long,
    val targetCarbsG: Long,
    val targetFatG: Long,
    val targetFiberG: Long,
    val targetWaterMl: Long,
    val verifiedEntryCount: Int,
    val estimatedEntryCount: Int,
    val mealSummaries: List<MealCategorySummary>,
    val macroDistribution: MacroDistribution,
    val weeklyTrend7d: List<DailyNutritionTrendPoint>,
    val loggedDays7d: Int,
    val avgDailyKcal7d: Double,
    val avgDailyProtein7d: Double,
    val avgDailyFiber7d: Double,
    val avgDailyWaterMl7d: Double,
    val missingInfoNotes: List<String>,
    val workoutLink: NutritionWorkoutLink
) {
    val kcalProgress: Float get() = if (targetKcal > 0L) (totalKcal / targetKcal.toDouble()).toFloat().coerceAtLeast(0f) else 0f
    val proteinProgress: Float get() = if (targetProteinG > 0L) (totalProteinG / targetProteinG.toDouble()).toFloat().coerceAtLeast(0f) else 0f
    val carbsProgress: Float get() = if (targetCarbsG > 0L) (totalCarbsG / targetCarbsG.toDouble()).toFloat().coerceAtLeast(0f) else 0f
    val fatProgress: Float get() = if (targetFatG > 0L) (totalFatG / targetFatG.toDouble()).toFloat().coerceAtLeast(0f) else 0f
    val fiberProgress: Float get() = if (targetFiberG > 0L) (totalFiberG / targetFiberG.toDouble()).toFloat().coerceAtLeast(0f) else 0f
    val waterProgress: Float get() = if (targetWaterMl > 0L) (waterMl.toDouble() / targetWaterMl.toDouble()).toFloat().coerceAtLeast(0f) else 0f
    val hasAnyEntriesToday: Boolean get() = verifiedEntryCount + estimatedEntryCount > 0
}

object NutritionAnalyticsEngine {

    private val trLocale = Locale.forLanguageTag("tr-TR")

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

    fun shiftDateKey(dateKey: String, deltaDays: Int): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val baseDate = runCatching { fmt.parse(dateKey) }.getOrNull() ?: Date()
        val cal = Calendar.getInstance().apply {
            time = baseDate
            add(Calendar.DAY_OF_YEAR, deltaDays)
        }
        return fmt.format(cal.time)
    }

    fun formatDateLabelTr(dateKey: String, nowMillis: Long = System.currentTimeMillis()): String {
        val today = todayKey(nowMillis)
        val yesterday = shiftDateKey(today, -1)
        return when (dateKey) {
            today -> "Bugün"
            yesterday -> "Dün"
            else -> {
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val outFmt = SimpleDateFormat("d MMMM EEEE", trLocale)
                runCatching { outFmt.format(fmt.parse(dateKey)!!) }.getOrDefault(dateKey)
            }
        }
    }

    fun calculate(
        selectedDateKey: String,
        entriesForSelectedDate: List<MealFoodEntry>,
        dailySummaries: List<DailyNutritionSummary>,
        preferences: NutritionPreferences,
        workouts: List<WorkoutSession>,
        recoverySnapshot: RecoverySnapshot?,
        nowMillis: Long = System.currentTimeMillis()
    ): NutritionAnalyticsSnapshot {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayLabelFmt = SimpleDateFormat("EEE", trLocale)

        val mealsByCategory = MealCategory.entries.map { cat ->
            val list = entriesForSelectedDate.filter { it.categoryEnum == cat }
            MealCategorySummary(
                category = cat,
                entries = list,
                totalKcal = list.sumOf { it.kcal },
                totalProteinG = list.sumOf { it.proteinG },
                totalCarbsG = list.sumOf { it.carbsG },
                totalFatG = list.sumOf { it.fatG },
                totalFiberG = list.sumOf { it.fiberG }
            )
        }

        val summariesByKey = dailySummaries.associateBy { it.dateKey }
        val selectedSummary = summariesByKey[selectedDateKey]

        val totalKcal = entriesForSelectedDate.sumOf { it.kcal }
        val totalProtein = entriesForSelectedDate.sumOf { it.proteinG }
        val totalCarbs = entriesForSelectedDate.sumOf { it.carbsG }
        val totalFat = entriesForSelectedDate.sumOf { it.fatG }
        val totalFiber = entriesForSelectedDate.sumOf { it.fiberG }
        val waterMl = selectedSummary?.waterMl ?: 0L

        val verifiedCount = entriesForSelectedDate.count { it.sourceEnum == FoodSourceType.REFERENCE_DB }
        val estimatedCount = entriesForSelectedDate.count { it.sourceEnum == FoodSourceType.USER_ESTIMATE }

        val pKcal = totalProtein * 4.0
        val cKcal = totalCarbs * 4.0
        val fKcal = totalFat * 9.0
        val macroSum = pKcal + cKcal + fKcal
        val macroDistribution = if (macroSum > 0.0) {
            MacroDistribution(
                proteinPercent = (pKcal / macroSum).toFloat(),
                carbsPercent = (cKcal / macroSum).toFloat(),
                fatPercent = (fKcal / macroSum).toFloat(),
                proteinKcal = pKcal,
                carbsKcal = cKcal,
                fatKcal = fKcal
            )
        } else {
            MacroDistribution(0f, 0f, 0f, 0.0, 0.0, 0.0)
        }

        // Map workouts by dateKey
        val workoutsByDate = workouts.groupBy { w ->
            val d = (w.completedAt ?: w.createdAt)?.toDate()
            if (d != null) dateFmt.format(d) else ""
        }.filterKeys { it.isNotEmpty() }

        // Build 7-day trend ending at selectedDateKey (or today if selected is in future)
        val anchorKey = if (selectedDateKey > todayKey(nowMillis)) todayKey(nowMillis) else selectedDateKey
        val anchorDate = runCatching { dateFmt.parse(anchorKey) }.getOrNull() ?: Date(nowMillis)
        val weeklyTrend = (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply {
                time = anchorDate
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            val key = dateFmt.format(cal.time)
            val label = dayLabelFmt.format(cal.time).replaceFirstChar { it.uppercase(trLocale) }
            val dayWorkouts = workoutsByDate[key].orEmpty()
            val workoutMinutes = (dayWorkouts.sumOf { it.durationSeconds } / 60L).toInt()
            if (key == selectedDateKey) {
                DailyNutritionTrendPoint(
                    dateKey = key,
                    shortLabel = label,
                    kcal = totalKcal,
                    proteinG = totalProtein,
                    carbsG = totalCarbs,
                    fatG = totalFat,
                    fiberG = totalFiber,
                    waterMl = waterMl,
                    entryCount = entriesForSelectedDate.size,
                    hadWorkout = dayWorkouts.isNotEmpty(),
                    workoutMinutes = workoutMinutes
                )
            } else {
                val sum = summariesByKey[key]
                DailyNutritionTrendPoint(
                    dateKey = key,
                    shortLabel = label,
                    kcal = sum?.totalKcal ?: 0.0,
                    proteinG = sum?.totalProteinG ?: 0.0,
                    carbsG = sum?.totalCarbsG ?: 0.0,
                    fatG = sum?.totalFatG ?: 0.0,
                    fiberG = sum?.totalFiberG ?: 0.0,
                    waterMl = sum?.waterMl ?: 0L,
                    entryCount = sum?.entryCount?.toInt() ?: 0,
                    hadWorkout = dayWorkouts.isNotEmpty(),
                    workoutMinutes = workoutMinutes
                )
            }
        }

        val loggedNutritionDays = weeklyTrend.filter { it.entryCount > 0 || it.kcal > 0.0 }
        val avgKcal = if (loggedNutritionDays.isNotEmpty()) loggedNutritionDays.map { it.kcal }.average() else 0.0
        val avgProtein = if (loggedNutritionDays.isNotEmpty()) loggedNutritionDays.map { it.proteinG }.average() else 0.0
        val avgFiber = if (loggedNutritionDays.isNotEmpty()) loggedNutritionDays.map { it.fiberG }.average() else 0.0
        val loggedWaterDays = weeklyTrend.filter { it.waterMl > 0L }
        val avgWater = if (loggedWaterDays.isNotEmpty()) loggedWaterDays.map { it.waterMl.toDouble() }.average() else 0.0

        val missingNotes = buildList {
            if (entriesForSelectedDate.isEmpty()) {
                add("Seçili gün için henüz öğün kaydı eklenmemiş.")
            } else {
                if (totalFiber <= 0.1) add("Lif verisi girilmedi veya 0 g görünüyor.")
                if (estimatedCount > 0) add("$estimatedCount kayıt kullanıcı tahmini içeriyor; referans değerlerden sapma olabilir.")
                if (mealsByCategory.count { it.entries.isNotEmpty() } == 1) add("Yalnızca tek öğün kaydedilmiş; günlük özet eksik olabilir.")
            }
            if (waterMl == 0L) add("Bu gün için su tüketimi henüz kaydedilmedi.")
        }

        // Workout & Recovery Integration (never assuming workout calories are exact!)
        val todayWorkouts = workoutsByDate[selectedDateKey].orEmpty()
        val workouts7d = weeklyTrend.flatMap { workoutsByDate[it.dateKey].orEmpty() }
        val avgWorkoutMins7d = if (workouts7d.isNotEmpty()) {
            (workouts7d.sumOf { it.durationSeconds } / 60.0 / workouts7d.size).roundToInt()
        } else 0
        val weeklyVolumeKg = workouts7d.sumOf { it.totalVolumeKg }
        val readinessScore = recoverySnapshot?.readiness?.readinessScore
        val sleepHours = recoverySnapshot?.readiness?.todayEntry?.sleepHours
        val recoveryLabel = recoverySnapshot?.readiness?.status?.labelTr

        val linkInsight = buildWorkoutNutritionInsight(
            todayWorkouts = todayWorkouts.size,
            todayMinutes = (todayWorkouts.sumOf { it.durationSeconds } / 60L).toInt(),
            workouts7d = workouts7d.size,
            totalProtein = totalProtein,
            targetProtein = preferences.targetProteinG,
            waterMl = waterMl,
            targetWaterMl = preferences.targetWaterMl,
            hasEntries = entriesForSelectedDate.isNotEmpty(),
            sleepHours = sleepHours,
            readinessScore = readinessScore
        )

        return NutritionAnalyticsSnapshot(
            selectedDateKey = selectedDateKey,
            totalKcal = totalKcal,
            totalProteinG = totalProtein,
            totalCarbsG = totalCarbs,
            totalFatG = totalFat,
            totalFiberG = totalFiber,
            waterMl = waterMl,
            targetKcal = preferences.targetKcal,
            targetProteinG = preferences.targetProteinG,
            targetCarbsG = preferences.targetCarbsG,
            targetFatG = preferences.targetFatG,
            targetFiberG = preferences.targetFiberG,
            targetWaterMl = preferences.targetWaterMl,
            verifiedEntryCount = verifiedCount,
            estimatedEntryCount = estimatedCount,
            mealSummaries = mealsByCategory,
            macroDistribution = macroDistribution,
            weeklyTrend7d = weeklyTrend,
            loggedDays7d = loggedNutritionDays.size,
            avgDailyKcal7d = avgKcal,
            avgDailyProtein7d = avgProtein,
            avgDailyFiber7d = avgFiber,
            avgDailyWaterMl7d = avgWater,
            missingInfoNotes = missingNotes,
            workoutLink = NutritionWorkoutLink(
                workoutTodayCount = todayWorkouts.size,
                workoutTodayMinutes = (todayWorkouts.sumOf { it.durationSeconds } / 60L).toInt(),
                workoutsLast7Days = workouts7d.size,
                avgWorkoutDurationMinutes7d = avgWorkoutMins7d,
                weeklyTrainingVolumeKg = weeklyVolumeKg,
                readinessScore = readinessScore,
                sleepHoursToday = sleepHours,
                recoveryStatusLabel = recoveryLabel,
                insightTr = linkInsight
            )
        )
    }

    private fun buildWorkoutNutritionInsight(
        todayWorkouts: Int,
        todayMinutes: Int,
        workouts7d: Int,
        totalProtein: Double,
        targetProtein: Long,
        waterMl: Long,
        targetWaterMl: Long,
        hasEntries: Boolean,
        sleepHours: Double?,
        readinessScore: Int?
    ): String {
        val parts = mutableListOf<String>()
        if (todayWorkouts > 0) {
            parts.add("Bugün $todayWorkouts antrenman ($todayMinutes dk) kaydedildi. Antrenmanda harcanan enerji kişisel faktörlere göre değiştiği için kesin kalori olarak hesaplanmaz.")
        } else if (workouts7d > 0) {
            parts.add("Son 7 günde $workouts7d antrenman kaydedildi. Dinlenme günlerinde protein ve su hedeflerini korumak toparlanmayı destekler.")
        } else {
            parts.add("Son 7 günde tamamlanan antrenman kaydı bulunmuyor. Antrenman ekledikçe beslenme ve toparlanma birlikte yorumlanır.")
        }

        if (hasEntries && targetProtein > 0L) {
            val ratio = totalProtein / targetProtein.toDouble()
            if (ratio < 0.6) {
                parts.add("Günlük protein alımınız hedefin altında; dengeli bir öğün eklemeyi düşünebilirsiniz.")
            } else if (ratio >= 0.9) {
                parts.add("Protein hedefinizin büyük kısmına ulaştınız.")
            }
        }
        if (targetWaterMl > 0L && waterMl < (targetWaterMl * 0.5).toLong()) {
            parts.add("Su takibiniz günlük hedefin yarısının altında görünüyor.")
        }
        if (sleepHours != null && sleepHours < 6.5) {
            parts.add("Kayıtlı uyku süreniz (${String.format(Locale.US, "%.1f", sleepHours)} sa) düşük olduğundan dengeli karbonhidrat ve sıvı tüketimi faydalı olabilir.")
        } else if (readinessScore != null && readinessScore < 55) {
            parts.add("Toparlanma tahmini düşük ($readinessScore/100); yeterli enerji ve hidrasyon öncelikli tutulabilir.")
        }
        return parts.joinToString(" ")
    }
}
