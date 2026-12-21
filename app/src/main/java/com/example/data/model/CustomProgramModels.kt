package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CustomPlanExercise(
    val id: String = "",
    val exerciseId: String = "",
    val exerciseName: String = "",
    val muscleGroup: String = MuscleGroup.CHEST.name,
    val secondaryMuscleGroups: List<String> = emptyList(),
    val equipment: String = "",
    val sets: Long = 3L,
    val targetReps: String = "8-12",
    val restSeconds: Long = 90L,
    val notes: String = "",
    val supersetGroup: String = ""
)

@Keep
@IgnoreExtraProperties
data class CustomPlanDay(
    val dayIndex: Long = 0L, // 0 = Pazartesi .. 6 = Pazar
    val title: String = "",
    val isRestDay: Boolean = false,
    val exercises: List<CustomPlanExercise> = emptyList()
)

/**
 * Firestore: users/{userId}/custom_programs/{programId}
 */
@Keep
@IgnoreExtraProperties
data class CustomWorkoutProgram(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val isActive: Boolean = false,
    val archived: Boolean = false,
    val days: List<CustomPlanDay> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val trainingDaysCount: Int
        get() = days.count { !it.isRestDay && it.exercises.isNotEmpty() }

    val totalExercisesCount: Int
        get() = days.sumOf { it.exercises.size }
}

object CustomProgramHelpers {
    val weekDayLabelsShortTr = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
    val weekDayLabelsFullTr = listOf(
        "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar"
    )
    val supersetGroupOptions = listOf("", "A", "B", "C", "D")

    fun emptyWeekDays(): List<CustomPlanDay> = (0L..6L).map { idx ->
        CustomPlanDay(
            dayIndex = idx,
            title = "",
            isRestDay = true,
            exercises = emptyList()
        )
    }

    fun normalizeWeekDays(existing: List<CustomPlanDay>): List<CustomPlanDay> {
        val byIndex = existing.associateBy { it.dayIndex.coerceIn(0L, 6L) }
        return (0L..6L).map { idx ->
            byIndex[idx]?.copy(dayIndex = idx) ?: CustomPlanDay(dayIndex = idx, isRestDay = true)
        }
    }

    fun <T> moveItem(list: List<T>, fromIndex: Int, toIndex: Int): List<T> {
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return list
        val mutable = list.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return mutable
    }

    fun nextSupersetLetter(existingExercises: List<CustomPlanExercise>): String {
        val used = existingExercises.map { it.supersetGroup }.filter { it.isNotBlank() }.toSet()
        return supersetGroupOptions.firstOrNull { it.isNotBlank() && it !in used } ?: "A"
    }

    fun copyExerciseToDay(
        days: List<CustomPlanDay>,
        exercise: CustomPlanExercise,
        targetDayIndex: Long,
        newId: String
    ): List<CustomPlanDay> {
        return normalizeWeekDays(days).map { day ->
            if (day.dayIndex == targetDayIndex) {
                val clone = exercise.copy(id = newId, supersetGroup = "")
                day.copy(
                    isRestDay = false,
                    title = day.title.ifBlank { weekDayLabelsFullTr[targetDayIndex.toInt().coerceIn(0, 6)] },
                    exercises = day.exercises + clone
                )
            } else day
        }
    }

    fun copyAllExercisesToDay(
        days: List<CustomPlanDay>,
        sourceDayIndex: Long,
        targetDayIndex: Long,
        idFactory: () -> String
    ): List<CustomPlanDay> {
        val normalized = normalizeWeekDays(days)
        val source = normalized.firstOrNull { it.dayIndex == sourceDayIndex } ?: return normalized
        if (source.exercises.isEmpty() || sourceDayIndex == targetDayIndex) return normalized
        return normalized.map { day ->
            if (day.dayIndex == targetDayIndex) {
                val clones = source.exercises.map { it.copy(id = idFactory()) }
                day.copy(
                    isRestDay = false,
                    title = day.title.ifBlank { source.title.ifBlank { weekDayLabelsFullTr[targetDayIndex.toInt().coerceIn(0, 6)] } },
                    exercises = day.exercises + clones
                )
            } else day
        }
    }
}
