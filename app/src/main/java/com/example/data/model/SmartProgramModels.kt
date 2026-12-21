package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TrainingExperience(val key: String, val labelTr: String, val descTr: String) {
    BEGINNER("BEGINNER", "Başlangıç", "0–1 yıl düzenli deneyim"),
    INTERMEDIATE("INTERMEDIATE", "Orta Seviye", "1–3 yıl düzenli antrenman"),
    ADVANCED("ADVANCED", "İleri Seviye", "3+ yıl sistematik çalışma");

    companion object {
        fun fromKey(raw: String?): TrainingExperience =
            entries.firstOrNull { it.key == raw } ?: BEGINNER
    }
}

enum class TrainingGoal(val key: String, val labelTr: String) {
    HYPERTROPHY("HYPERTROPHY", "Kas Gelişimi"),
    STRENGTH("STRENGTH", "Kuvvet Artışı"),
    FAT_LOSS("FAT_LOSS", "Yağ Yakımı"),
    ENDURANCE("ENDURANCE", "Dayanıklılık"),
    GENERAL_FITNESS("GENERAL_FITNESS", "Genel Form");

    companion object {
        fun fromKey(raw: String?): TrainingGoal? = entries.firstOrNull { it.key == raw }
    }
}

enum class GymEquipment(val key: String, val labelTr: String) {
    FULL_GYM("FULL_GYM", "Tam Donanımlı Salon"),
    BARBELL("BARBELL", "Halter & Plaka"),
    DUMBBELLS("DUMBBELLS", "Dambıl"),
    MACHINES("MACHINES", "Makineler"),
    CABLES("CABLES", "Kablo İstasyonu"),
    HOME_BENCH("HOME_BENCH", "Sehpa"),
    BODYWEIGHT("BODYWEIGHT", "Vücut Ağırlığı"),
    BANDS("BANDS", "Direnç Bandı");

    companion object {
        fun fromKey(raw: String?): GymEquipment? = entries.firstOrNull { it.key == raw }
    }
}

enum class ProgramStatus(val key: String, val labelTr: String) {
    ACTIVE("ACTIVE", "Aktif"),
    PAUSED("PAUSED", "Duraklatıldı"),
    ARCHIVED("ARCHIVED", "Arşiv");

    companion object {
        fun fromKey(raw: String?): ProgramStatus =
            entries.firstOrNull { it.key == raw } ?: ACTIVE
    }
}

enum class ProgressionActionType(val labelTr: String) {
    INCREASE_WEIGHT("Ağırlık Artışı Önerisi"),
    INCREASE_REPS("Tekrar Artışı Önerisi"),
    HOLD("Mevcut Yükü Koru"),
    DELOAD_REVIEW("Toparlanma / Hacim Kontrolü")
}

object WeekDaysTr {
    val shortNames = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
    val fullNames = listOf("Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar")

    fun shortName(dayIndex: Int): String = shortNames.getOrElse(dayIndex.coerceIn(0, 6)) { "Pzt" }
    fun fullName(dayIndex: Int): String = fullNames.getOrElse(dayIndex.coerceIn(0, 6)) { "Pazartesi" }
}

@Keep
@IgnoreExtraProperties
data class ProgramExercise(
    val id: String = "",
    val exerciseId: String = "",
    val exerciseName: String = "",
    val muscleGroup: String = MuscleGroup.CHEST.name,
    val sets: Long = 3L,
    val repRange: String = "8-12",
    val restSeconds: Long = 90L,
    val suggestedWeightKg: Double? = null,
    val rationale: String = "",
    val alternatives: List<String> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class ProgramDay(
    val dayIndex: Long = 0L,
    val title: String = "",
    val isRestDay: Boolean = false,
    val muscleGroups: List<String> = emptyList(),
    val estimatedMinutes: Long = 0L,
    val exercises: List<ProgramExercise> = emptyList(),
    val completed: Boolean = false,
    val completedAtMillis: Long? = null,
    val completedWorkoutId: String = ""
)

@Keep
@IgnoreExtraProperties
data class SmartProgram(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val goalSummary: String = "",
    val experienceLevel: String = TrainingExperience.BEGINNER.key,
    val daysPerWeek: Long = 4L,
    val sessionDurationMinutes: Long = 60L,
    val status: String = ProgramStatus.ACTIVE.key,
    val coachNotes: String = "",
    val recoveryNotes: String = "",
    val progressionGuidance: String = "",
    val days: List<ProgramDay> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: ProgramStatus get() = ProgramStatus.fromKey(status)
    val workoutDays: List<ProgramDay> get() = days.filter { !it.isRestDay && it.exercises.isNotEmpty() }
    val completedWorkoutDaysCount: Int get() = workoutDays.count { it.completed }
    val completionPercent: Int
        get() = if (workoutDays.isEmpty()) 0
        else ((completedWorkoutDaysCount.toFloat() / workoutDays.size.toFloat()) * 100f).toInt().coerceIn(0, 100)
}

data class ProgressionSuggestion(
    val key: String,
    val dayIndex: Int,
    val dayTitle: String,
    val exerciseItemId: String,
    val exerciseId: String,
    val exerciseName: String,
    val actionType: ProgressionActionType,
    val currentWeightKg: Double?,
    val suggestedWeightKg: Double?,
    val currentRepRange: String,
    val reasonTr: String
)

data class ProgramCoachMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

sealed interface ProgramGenerationState {
    data object Idle : ProgramGenerationState
    data class Generating(val message: String = "Kişisel antrenman programınız hazırlanıyor...") : ProgramGenerationState
    data class Success(val programId: String, val programName: String) : ProgramGenerationState
    data class Error(val message: String) : ProgramGenerationState
}
