package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BadgeCategory(val key: String, val labelTr: String) {
    WORKOUT_COUNT("WORKOUT_COUNT", "Antrenman"),
    WEEKLY_GOAL("WEEKLY_GOAL", "Haftalık Hedef"),
    MUSCLE_CONSISTENCY("MUSCLE_CONSISTENCY", "Kas Dengesi"),
    PERSONAL_RECORDS("PERSONAL_RECORDS", "Rekorlar"),
    STREAK_CONSISTENCY("STREAK_CONSISTENCY", "Seri & İstikrar");

    companion object {
        fun fromKey(raw: String?): BadgeCategory =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: WORKOUT_COUNT
    }
}

enum class BadgeIconKey {
    FIRST_STEP,
    MEDAL_10,
    MEDAL_25,
    MEDAL_50,
    CROWN_100,
    WEEKLY_TARGET,
    WEEKLY_STREAK,
    MUSCLE_3,
    MUSCLE_6,
    FULL_BODY,
    BALANCED_MONTH,
    PR_FIRST,
    PR_5,
    PR_15,
    STREAK_3,
    STREAK_7,
    ACTIVE_WEEKS_4
}

enum class BadgeRarityColor {
    CRIMSON,
    GOLD,
    EMERALD,
    AMBER,
    BLUE
}

data class BadgeDefinition(
    val id: String,
    val nameTr: String,
    val descriptionTr: String,
    val requirementTr: String,
    val category: BadgeCategory,
    val targetValue: Int,
    val iconKey: BadgeIconKey,
    val rarityColor: BadgeRarityColor
)

/**
 * Firestore: users/{userId}/achievements/{badgeId}
 */
@Keep
@IgnoreExtraProperties
data class UnlockedBadgeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val badgeId: String = "",
    val category: String = BadgeCategory.WORKOUT_COUNT.key,
    val progressCurrent: Long = 0L,
    val progressTarget: Long = 1L,
    val triggerWorkoutId: String = "",
    val unlockedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class BadgeDisplayItem(
    val definition: BadgeDefinition,
    val isUnlocked: Boolean,
    val progressCurrent: Int,
    val progressTarget: Int,
    val unlockedAt: Timestamp? = null
) {
    val progressFraction: Float
        get() = if (progressTarget > 0) (progressCurrent.toFloat() / progressTarget.toFloat()).coerceIn(0f, 1f) else 0f
}
