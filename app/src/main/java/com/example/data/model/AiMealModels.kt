package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.UUID

enum class AiConfidenceLevel(val key: String, val labelTr: String) {
    HIGH("HIGH", "Yüksek (Tahmin)"),
    MEDIUM("MEDIUM", "Orta — Porsiyonu Kontrol Edin"),
    LOW("LOW", "Düşük — Doğrulama Gerekli");

    companion object {
        fun fromKey(raw: String?): AiConfidenceLevel =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

data class AiMealFoodItem(
    val id: String = "ai_${UUID.randomUUID().toString().replace("-", "").take(10)}",
    val name: String = "",
    val estimatedGrams: Double = 100.0,
    val kcal: Double = 0.0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val confidence: AiConfidenceLevel = AiConfidenceLevel.MEDIUM,
    val needsPortionConfirm: Boolean = true,
    val notes: String = "",
    val isReliable: Boolean = true
)

data class AiMealAnalysisDraft(
    val submissionId: String = "sub_${UUID.randomUUID().toString().replace("-", "").take(14)}",
    val mealTitle: String = "",
    val summaryNote: String = "",
    val transparencyNote: String = "",
    val overallConfidence: AiConfidenceLevel = AiConfidenceLevel.MEDIUM,
    val items: List<AiMealFoodItem> = emptyList(),
    val unreliableReason: String = "",
    val isPhotoUnreliable: Boolean = false,
    val sourceModel: String = ""
) {
    val totalKcal: Double get() = items.sumOf { it.kcal }
    val totalProteinG: Double get() = items.sumOf { it.proteinG }
    val totalCarbsG: Double get() = items.sumOf { it.carbsG }
    val totalFatG: Double get() = items.sumOf { it.fatG }
    val totalFiberG: Double get() = items.sumOf { it.fiberG }
    val hasUncertainPortions: Boolean get() = items.any { it.needsPortionConfirm || it.confidence != AiConfidenceLevel.HIGH }
}

sealed interface AiMealUiState {
    data object Idle : AiMealUiState
    data object Analyzing : AiMealUiState
    data class Review(val draft: AiMealAnalysisDraft) : AiMealUiState
    data class Error(val message: String) : AiMealUiState
}

@Keep
@IgnoreExtraProperties
data class AiMealSavedItem(
    val name: String = "",
    val estimatedGrams: Double = 100.0,
    val kcal: Double = 0.0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val confidence: String = AiConfidenceLevel.MEDIUM.key,
    val notes: String = ""
)

/**
 * Firestore: users/{userId}/ai_meal_analyses/{analysisId}
 */
@Keep
@IgnoreExtraProperties
data class AiMealHistoryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val mealCategory: String = MealCategory.LUNCH.key,
    val mealTitle: String = "",
    val items: List<AiMealSavedItem> = emptyList(),
    val totalKcal: Double = 0.0,
    val totalProteinG: Double = 0.0,
    val totalCarbsG: Double = 0.0,
    val totalFatG: Double = 0.0,
    val totalFiberG: Double = 0.0,
    val overallConfidence: String = AiConfidenceLevel.MEDIUM.key,
    val transparencyNote: String = "",
    val hasLocalPhoto: Boolean = false,
    val localPhotoKey: String = "",
    val sourceModel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: MealCategory get() = MealCategory.fromKey(mealCategory)
    val confidenceEnum: AiConfidenceLevel get() = AiConfidenceLevel.fromKey(overallConfidence)
}
