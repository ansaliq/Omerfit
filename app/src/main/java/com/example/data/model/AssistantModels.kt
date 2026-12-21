package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AssistantActionType(val wire: String) {
    NAVIGATE("NAVIGATE"),
    UPDATE_PREFERENCES("UPDATE_PREFERENCES"),
    OPEN_EXERCISE_BUILDER("OPEN_EXERCISE_BUILDER"),
    UNSUPPORTED("UNSUPPORTED");

    companion object {
        fun fromWire(value: String): AssistantActionType =
            entries.firstOrNull { it.wire == value } ?: UNSUPPORTED
    }
}

enum class AssistantActionStatus(val wire: String) {
    PENDING("PENDING"),
    EXECUTED("EXECUTED"),
    DISMISSED("DISMISSED");

    companion object {
        fun fromWire(value: String): AssistantActionStatus =
            entries.firstOrNull { it.wire == value } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class AssistantAction(
    val id: String = "",
    val type: String = AssistantActionType.NAVIGATE.wire,
    val label: String = "",
    val route: String = "",
    val detail: String = "",
    val payloadJson: String = "",
    val requiresConfirmation: Boolean = false,
    val status: String = AssistantActionStatus.PENDING.wire
) {
    val actionType: AssistantActionType get() = AssistantActionType.fromWire(type)
    val actionStatus: AssistantActionStatus get() = AssistantActionStatus.fromWire(status)
}

/**
 * Firestore: users/{userId}/assistant_conversations/{convId}
 */
@Keep
@IgnoreExtraProperties
data class AssistantConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    val lastScreenRoute: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Firestore: users/{userId}/assistant_conversations/{convId}/messages/{msgId}
 */
@Keep
@IgnoreExtraProperties
data class AssistantMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user", // "user" | "assistant"
    val text: String = "",
    val actions: List<AssistantAction> = emptyList(),
    val sourceModel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isUser: Boolean get() = role == "user"
}

data class AssistantContextSnapshot(
    val currentRoute: String = "dashboard",
    val currentScreenTitle: String = "Panel",
    val shareStatsEnabled: Boolean = true,
    val hasActiveWorkout: Boolean = false,
    val activeWorkoutTitle: String = "",
    val totalWorkouts: Int = 0,
    val weeklyWorkouts: Int = 0,
    val weeklyVolumeKg: Double = 0.0,
    val totalVolumeKg: Double = 0.0,
    val personalRecordCount: Int = 0,
    val customProgramCount: Int = 0,
    val activeCustomProgramName: String = "",
    val customExerciseCount: Int = 0,
    val unlockedBadgeCount: Int = 0,
    val totalBadgeCount: Int = 0,
    val preferredUnit: String = "kg",
    val weeklyGoalDays: Int = 4,
    val defaultRestSeconds: Int = 90,
    val todayCaloriesKcal: Double = 0.0,
    val targetCaloriesKcal: Int = 2200,
    val todayWaterMl: Int = 0
)

/**
 * Simple sliding-window rate limiter to protect Gemini AI Logic quota.
 */
class AssistantRateLimiter(
    private val maxRequestsPerWindow: Int = 10,
    private val windowMillis: Long = 60_000L,
    private val nowProvider: () -> Long = { System.currentTimeMillis() }
) {
    private val timestamps = ArrayDeque<Long>()

    @Synchronized
    fun checkAndRecord(): Int {
        val now = nowProvider()
        while (timestamps.isNotEmpty() && now - timestamps.first() >= windowMillis) {
            timestamps.removeFirst()
        }
        if (timestamps.size >= maxRequestsPerWindow) {
            val waitMs = (windowMillis - (now - timestamps.first())).coerceAtLeast(1_000L)
            return ((waitMs + 999L) / 1000L).toInt()
        }
        timestamps.addLast(now)
        return 0
    }

    @Synchronized
    fun remainingSeconds(): Int {
        val now = nowProvider()
        while (timestamps.isNotEmpty() && now - timestamps.first() >= windowMillis) {
            timestamps.removeFirst()
        }
        if (timestamps.size < maxRequestsPerWindow) return 0
        val waitMs = (windowMillis - (now - timestamps.first())).coerceAtLeast(0L)
        return ((waitMs + 999L) / 1000L).toInt()
    }
}
