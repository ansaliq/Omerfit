package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val weeklyGoalDays: Long = 4L,
    val preferredUnit: String = "kg",
    val defaultRestSeconds: Long = 90L,
    val age: Long? = null,
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val experienceLevel: String = "",
    val availableDaysPerWeek: Long? = null,
    val workoutDurationMinutes: Long? = null,
    val trainingGoals: List<String> = emptyList(),
    val availableEquipment: List<String> = emptyList(),
    val injuriesNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExerciseSet(
    val setNumber: Long = 1L,
    val weightKg: Double = 0.0,
    val reps: Long = 0L,
    val completed: Boolean = false,
    val restSeconds: Long = 90L
)

@Keep
@IgnoreExtraProperties
data class LoggedExercise(
    val exerciseId: String = "",
    val exerciseName: String = "",
    val muscleGroup: String = MuscleGroup.CHEST.name,
    val sets: List<ExerciseSet> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class WorkoutSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String = "",
    val muscleGroups: List<String> = emptyList(),
    val durationSeconds: Long = 0L,
    val totalVolumeKg: Double = 0.0,
    val totalSets: Long = 0L,
    val exercises: List<LoggedExercise> = emptyList(),
    @ServerTimestamp val completedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PersonalRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val exerciseId: String = "",
    val exerciseName: String = "",
    val muscleGroup: String = MuscleGroup.CHEST.name,
    val maxWeightKg: Double = 0.0,
    val repsAtMaxWeight: Long = 0L,
    val estimatedOneRepMaxKg: Double = 0.0,
    val workoutId: String = "",
    val previousMaxWeightKg: Double = 0.0,
    val maxTotalReps: Long = 0L,
    val previousMaxTotalReps: Long = 0L,
    val previousEstimatedOneRepMaxKg: Double = 0.0,
    val lastRecordKind: String = "",
    @ServerTimestamp val achievedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BodyMeasurement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val weightKg: Double = 0.0,
    val bodyFatPercent: Double? = null,
    val chestCm: Double? = null,
    val waistCm: Double? = null,
    val armCm: Double? = null,
    val thighCm: Double? = null,
    val notes: String = "",
    @ServerTimestamp val measuredAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomExercise(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val muscleGroup: String = MuscleGroup.CHEST.name,
    val secondaryMuscleGroups: List<String> = emptyList(),
    val description: String = "",
    val equipment: String = "",
    val defaultSets: Long = 3L,
    val targetReps: String = "8-12",
    val restSeconds: Long = 90L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ExerciseCatalogItem(
    val id: String,
    val name: String,
    val muscleGroup: MuscleGroup,
    val equipment: String,
    val targetMuscles: String,
    val description: String,
    val formTips: String,
    val custom: Boolean = false,
    val secondaryMuscleGroups: List<MuscleGroup> = emptyList(),
    val defaultSets: Int = 3,
    val targetReps: String = "8-12",
    val restSeconds: Int = 90,
    val notes: String = ""
)

data class WorkoutTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val muscleGroups: List<MuscleGroup>,
    val exerciseIds: List<String>
)

data class ActiveSetDraft(
    val localId: String,
    val setNumber: Int,
    val weightText: String,
    val repsText: String,
    val completed: Boolean = false,
    val restSeconds: Int = 90
)

data class ActiveExerciseDraft(
    val localId: String,
    val exerciseId: String,
    val exerciseName: String,
    val muscleGroup: MuscleGroup,
    val sets: List<ActiveSetDraft>
)

data class ActiveWorkoutDraft(
    val title: String,
    val notes: String = "",
    val startTimeMillis: Long,
    val exercises: List<ActiveExerciseDraft> = emptyList(),
    val sessionId: String = ""
)

enum class DraftSyncState {
    IDLE,
    SAVING,
    SAVED,
    ERROR
}

data class NewRecordAchievement(
    val exerciseId: String,
    val exerciseName: String,
    val muscleGroup: MuscleGroup,
    val recordKind: String,
    val previousWeightKg: Double,
    val newWeightKg: Double,
    val previousTotalReps: Long,
    val newTotalReps: Long,
    val isFirstRecord: Boolean
)

data class ExerciseHistoryPoint(
    val workoutId: String,
    val workoutTitle: String,
    val timestamp: Timestamp?,
    val maxWeightKg: Double,
    val bestSetReps: Int,
    val totalReps: Int = 0,
    val totalVolumeKg: Double,
    val estimatedOneRepMaxKg: Double,
    val sets: List<ExerciseSet>
)
