package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MealCategory(val key: String, val labelTr: String, val shortLabelTr: String) {
    BREAKFAST("BREAKFAST", "Kahvaltı", "Kahvaltı"),
    LUNCH("LUNCH", "Öğle Yemeği", "Öğle"),
    DINNER("DINNER", "Akşam Yemeği", "Akşam"),
    SNACK("SNACK", "Atıştırmalık", "Ara Öğün");

    companion object {
        fun fromKey(raw: String?): MealCategory =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: SNACK
    }
}

enum class FoodSourceType(val key: String, val labelTr: String, val badgeTr: String) {
    REFERENCE_DB("REFERENCE_DB", "Referans Değer (Veri Tabanı)", "Veri Tabanı"),
    USER_ESTIMATE("USER_ESTIMATE", "Kullanıcı Tahmini / Özel Giriş", "Tahmin");

    companion object {
        fun fromKey(raw: String?): FoodSourceType =
            if (raw.equals(REFERENCE_DB.key, ignoreCase = true)) REFERENCE_DB else USER_ESTIMATE
    }
}

enum class DietaryPreferenceOption(val key: String, val labelTr: String) {
    NONE("NONE", "Kısıt Yok"),
    HIGH_PROTEIN("HIGH_PROTEIN", "Yüksek Protein"),
    LOW_CARB("LOW_CARB", "Düşük Karbonhidrat"),
    MEDITERRANEAN("MEDITERRANEAN", "Akdeniz Tipi"),
    VEGETARIAN("VEGETARIAN", "Vejetaryen"),
    VEGAN("VEGAN", "Vegan"),
    GLUTEN_FREE("GLUTEN_FREE", "Glutensiz"),
    LACTOSE_FREE("LACTOSE_FREE", "Laktozsuz")
}

data class FoodItem(
    val id: String,
    val name: String,
    val category: String,
    val kcalPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatPer100g: Double,
    val fiberPer100g: Double,
    val sourceType: FoodSourceType = FoodSourceType.REFERENCE_DB,
    val servingHintGrams: Double = 100.0,
    val isCustom: Boolean = false
) {
    fun scaleForGrams(grams: Double): ScaledNutrition {
        val factor = (grams.coerceAtLeast(0.0)) / 100.0
        return ScaledNutrition(
            kcal = kcalPer100g * factor,
            proteinG = proteinPer100g * factor,
            carbsG = carbsPer100g * factor,
            fatG = fatPer100g * factor,
            fiberG = fiberPer100g * factor
        )
    }
}

data class ScaledNutrition(
    val kcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double
)

/**
 * Firestore: users/{userId}/custom_foods/{foodId}
 */
@Keep
@IgnoreExtraProperties
data class CustomFoodDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "Özel",
    val kcalPer100g: Double = 0.0,
    val proteinPer100g: Double = 0.0,
    val carbsPer100g: Double = 0.0,
    val fatPer100g: Double = 0.0,
    val fiberPer100g: Double = 0.0,
    val servingHintGrams: Double = 100.0,
    val sourceType: String = FoodSourceType.USER_ESTIMATE.key,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFoodItem(): FoodItem = FoodItem(
        id = id,
        name = name,
        category = category.ifBlank { "Özel" },
        kcalPer100g = kcalPer100g,
        proteinPer100g = proteinPer100g,
        carbsPer100g = carbsPer100g,
        fatPer100g = fatPer100g,
        fiberPer100g = fiberPer100g,
        sourceType = FoodSourceType.fromKey(sourceType),
        servingHintGrams = if (servingHintGrams > 0.0) servingHintGrams else 100.0,
        isCustom = true
    )
}

/**
 * Firestore: users/{userId}/nutrition_entries/{entryId}
 */
@Keep
@IgnoreExtraProperties
data class MealFoodEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val mealCategory: String = MealCategory.BREAKFAST.key,
    val foodId: String = "",
    val foodName: String = "",
    val servingGrams: Double = 100.0,
    val kcal: Double = 0.0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sourceType: String = FoodSourceType.USER_ESTIMATE.key,
    val clientRequestId: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: MealCategory get() = MealCategory.fromKey(mealCategory)
    val sourceEnum: FoodSourceType get() = FoodSourceType.fromKey(sourceType)
}

@Keep
@IgnoreExtraProperties
data class WaterLogItem(
    val id: String = "",
    val amountMl: Long = 0L,
    val loggedAtMillis: Long = 0L
)

/**
 * Firestore: users/{userId}/nutrition_days/{dateKey}
 */
@Keep
@IgnoreExtraProperties
data class DailyNutritionSummary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val totalKcal: Double = 0.0,
    val totalProteinG: Double = 0.0,
    val totalCarbsG: Double = 0.0,
    val totalFatG: Double = 0.0,
    val totalFiberG: Double = 0.0,
    val waterMl: Long = 0L,
    val entryCount: Long = 0L,
    val waterLogs: List<WaterLogItem> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedMealItem(
    val foodId: String = "",
    val foodName: String = "",
    val servingGrams: Double = 100.0,
    val kcalPer100g: Double = 0.0,
    val proteinPer100g: Double = 0.0,
    val carbsPer100g: Double = 0.0,
    val fatPer100g: Double = 0.0,
    val fiberPer100g: Double = 0.0,
    val sourceType: String = FoodSourceType.USER_ESTIMATE.key
)

/**
 * Firestore: users/{userId}/saved_meals/{mealId}
 */
@Keep
@IgnoreExtraProperties
data class SavedMealTemplate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val defaultCategory: String = MealCategory.BREAKFAST.key,
    val items: List<SavedMealItem> = emptyList(),
    val totalKcal: Double = 0.0,
    val totalProteinG: Double = 0.0,
    val totalCarbsG: Double = 0.0,
    val totalFatG: Double = 0.0,
    val totalFiberG: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Firestore: users/{userId}/nutrition_settings/preferences
 */
@Keep
@IgnoreExtraProperties
data class NutritionPreferences(
    @DocumentId val id: String = "preferences",
    val userId: String = "",
    val targetKcal: Long = 2200L,
    val targetProteinG: Long = 150L,
    val targetCarbsG: Long = 230L,
    val targetFatG: Long = 70L,
    val targetFiberG: Long = 30L,
    val targetWaterMl: Long = 2500L,
    val dietaryPreferences: List<String> = emptyList(),
    val foodAllergies: String = "",
    val mealPreferences: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class NutritionCoachMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
)
