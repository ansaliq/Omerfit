package com.example

import com.example.data.analysis.NutritionAnalyticsEngine
import com.example.data.model.DailyNutritionSummary
import com.example.data.model.FoodDatabaseCatalog
import com.example.data.model.FoodSourceType
import com.example.data.model.MealCategory
import com.example.data.model.MealFoodEntry
import com.example.data.model.NutritionPreferences
import com.example.data.model.WorkoutSession
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class NutritionAnalyticsEngineTest {

    private fun dateMillis(dateKey: String): Long {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.parse(dateKey)!!.time + 12 * 3600 * 1000L
    }

    @Test
    fun `built in food catalog marks all entries as REFERENCE_DB`() {
        assertTrue(FoodDatabaseCatalog.builtInFoods.size >= 50)
        assertTrue(FoodDatabaseCatalog.builtInFoods.all { it.sourceType == FoodSourceType.REFERENCE_DB })
    }

    @Test
    fun `calculates daily macros, source split, distribution and missing notes`() {
        val today = "2026-12-20"
        val entries = listOf(
            MealFoodEntry(
                id = "e1",
                dateKey = today,
                mealCategory = MealCategory.BREAKFAST.key,
                foodName = "Yulaf",
                servingGrams = 50.0,
                kcal = 194.5,
                proteinG = 8.5,
                carbsG = 33.2,
                fatG = 3.5,
                fiberG = 5.3,
                sourceType = FoodSourceType.REFERENCE_DB.key
            ),
            MealFoodEntry(
                id = "e2",
                dateKey = today,
                mealCategory = MealCategory.LUNCH.key,
                foodName = "Ev Yemeği",
                servingGrams = 200.0,
                kcal = 350.0,
                proteinG = 25.0,
                carbsG = 30.0,
                fatG = 14.0,
                fiberG = 4.0,
                sourceType = FoodSourceType.USER_ESTIMATE.key
            )
        )
        val summaries = listOf(
            DailyNutritionSummary(
                dateKey = "2026-12-19",
                totalKcal = 2000.0,
                totalProteinG = 140.0,
                totalFiberG = 25.0,
                waterMl = 2200L,
                entryCount = 4L
            ),
            DailyNutritionSummary(
                dateKey = today,
                totalKcal = 544.5,
                totalProteinG = 33.5,
                totalFiberG = 9.3,
                waterMl = 0L,
                entryCount = 2L
            )
        )
        val prefs = NutritionPreferences(
            targetKcal = 2200L,
            targetProteinG = 150L,
            targetCarbsG = 230L,
            targetFatG = 70L,
            targetFiberG = 30L,
            targetWaterMl = 2500L
        )
        val workout = WorkoutSession(
            id = "w1",
            durationSeconds = 3600L,
            totalVolumeKg = 5000.0,
            completedAt = Timestamp(dateMillis(today) / 1000L, 0)
        )

        val snap = NutritionAnalyticsEngine.calculate(
            selectedDateKey = today,
            entriesForSelectedDate = entries,
            dailySummaries = summaries,
            preferences = prefs,
            workouts = listOf(workout),
            recoverySnapshot = null,
            nowMillis = dateMillis(today)
        )

        assertEquals(544.5, snap.totalKcal, 0.01)
        assertEquals(33.5, snap.totalProteinG, 0.01)
        assertEquals(9.3, snap.totalFiberG, 0.01)
        assertEquals(1, snap.verifiedEntryCount)
        assertEquals(1, snap.estimatedEntryCount)
        assertEquals(2, snap.loggedDays7d)
        assertEquals(1272.25, snap.avgDailyKcal7d, 0.5)
        assertEquals(7, snap.weeklyTrend7d.size)
        assertTrue(snap.weeklyTrend7d.last().hadWorkout)
        assertEquals(60, snap.workoutLink.workoutTodayMinutes)
        assertTrue(snap.workoutLink.insightTr.contains("kesin kalori"))
        assertTrue(snap.missingInfoNotes.any { it.contains("tahmini") })
        assertTrue(snap.missingInfoNotes.any { it.contains("su tüketimi") })
    }
}
