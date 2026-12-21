package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * 10 bağımsız toparlanma takip grubu (kullanıcının istediği tüm bölgeler).
 * Var olan 15 kaslık anatomik eşleştirmeden türetilir; doğrudan tıbbi ölçüm iddiası taşımaz.
 */
enum class RecoveryMuscleGroup(
    val displayNameTr: String,
    val baseRecoveryHours: Double,
    val mappedAnatomicalMuscles: List<AnatomicalMuscle>
) {
    CHEST("Göğüs", 60.0, listOf(AnatomicalMuscle.CHEST)),
    BACK("Sırt", 64.0, listOf(AnatomicalMuscle.UPPER_BACK, AnatomicalMuscle.LATS, AnatomicalMuscle.LOWER_BACK)),
    SHOULDERS("Omuz", 48.0, listOf(AnatomicalMuscle.FRONT_SHOULDERS, AnatomicalMuscle.SIDE_SHOULDERS, AnatomicalMuscle.REAR_SHOULDERS)),
    BICEPS("Biceps", 44.0, listOf(AnatomicalMuscle.BICEPS)),
    TRICEPS("Triceps", 44.0, listOf(AnatomicalMuscle.TRICEPS)),
    FOREARMS("Ön Kol", 36.0, listOf(AnatomicalMuscle.FOREARMS)),
    LEGS("Bacak", 72.0, listOf(AnatomicalMuscle.QUADRICEPS, AnatomicalMuscle.HAMSTRINGS)),
    GLUTES("Kalça", 64.0, listOf(AnatomicalMuscle.GLUTES)),
    CALVES("Baldır", 40.0, listOf(AnatomicalMuscle.CALVES)),
    ABS("Karın", 36.0, listOf(AnatomicalMuscle.ABS))
}

enum class RecoveryStatus(val labelTr: String) {
    FAVORABLE("Olumlu"),
    MODERATE("Ek Dinlenme Faydalı"),
    HIGH_FATIGUE("Yoğunluğu Azalt / Dinlen")
}

enum class SleepDataSource(val labelTr: String) {
    MANUAL("Manuel Giriş"),
    HUAWEI_HEALTH("Huawei Health")
}

/**
 * Firestore: users/{userId}/readiness_logs/{dateKey}
 * dateKey formatı: yyyy-MM-dd (örn: "2026-12-20")
 */
@Keep
@IgnoreExtraProperties
data class DailyReadinessEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val sleepHours: Double? = null,
    val sleepSource: String = SleepDataSource.MANUAL.name,
    val fatigueLevel: Long? = null,   // 1 (çok dinç) .. 5 (çok yorgun)
    val sorenessLevel: Long? = null,  // 1 (ağrı yok) .. 5 (yüksek kas ağrısı)
    val energyLevel: Long? = null,    // 1 (çok düşük) .. 5 (yüksek enerji)
    val soreMuscles: List<String> = emptyList(),
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val hasSleepData: Boolean get() = sleepHours != null && sleepHours > 0.0
    val hasSubjectiveInputs: Boolean get() = fatigueLevel != null || sorenessLevel != null || energyLevel != null
}
