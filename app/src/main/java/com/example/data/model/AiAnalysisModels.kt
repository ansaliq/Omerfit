package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SmartReportType(
    val key: String,
    val titleTr: String,
    val shortLabelTr: String,
    val subtitleTr: String
) {
    WEEKLY(
        key = "WEEKLY",
        titleTr = "Haftalık Antrenman Raporu",
        shortLabelTr = "Haftalık",
        subtitleTr = "Son 7 günün hacim, sıklık ve toparlanma özeti"
    ),
    MONTHLY(
        key = "MONTHLY",
        titleTr = "Aylık Gelişim Raporu",
        shortLabelTr = "Aylık",
        subtitleTr = "Son 30 günün progresyon ve tutarlılık analizi"
    ),
    EXERCISE(
        key = "EXERCISE",
        titleTr = "Egzersiz Performans Raporu",
        shortLabelTr = "Egzersizler",
        subtitleTr = "Ağırlık, tekrar ve tahminî 1RM karşılaştırmaları"
    ),
    MUSCLE_GROUP(
        key = "MUSCLE_GROUP",
        titleTr = "Kas Grubu Gelişim Raporu",
        shortLabelTr = "Kas Grupları",
        subtitleTr = "Bölgesel denge, hacim dağılımı ve ihmal edilen kaslar"
    ),
    CONSISTENCY(
        key = "CONSISTENCY",
        titleTr = "Antrenman İstikrar Raporu",
        shortLabelTr = "İstikrar",
        subtitleTr = "Haftalık düzen, aktif seri, gün dağılımı ve toparlanma ritmi"
    );

    companion object {
        fun fromKey(raw: String?): SmartReportType =
            entries.firstOrNull { it.key == raw } ?: WEEKLY
    }
}

@Keep
@IgnoreExtraProperties
data class AiCoachReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reportType: String = SmartReportType.WEEKLY.key,
    val dataFingerprint: String = "",
    val workoutCount: Long = 0L,
    val headline: String = "",
    val summary: String = "",
    val dataQualityNote: String = "",
    val positiveTrends: List<String> = emptyList(),
    val negativeTrends: List<String> = emptyList(),
    val trainingAdjustments: List<String> = emptyList(),
    val recoveryAdvice: String = "",
    val focusMuscles: List<String> = emptyList(),
    val sourceModel: String = "",
    @ServerTimestamp val generatedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface AiReportUiState {
    data object Idle : AiReportUiState
    data class Loading(val message: String = "AI koç verilerinizi analiz ediyor...") : AiReportUiState
    data class Success(
        val report: AiCoachReport,
        val fromCache: Boolean,
        val isStale: Boolean
    ) : AiReportUiState
    data class Error(val message: String) : AiReportUiState
}
