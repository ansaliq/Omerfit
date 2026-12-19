package com.example.integrations.huaweihealth

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Bağımsız Huawei Health Kit / Health Service Kit entegrasyon modülü durum modelleri.
 *
 * ÖNEMLİ: Bu modül sahte senkronizasyon başarısı ÜRETMEZ. Gerçek bağlantı yalnızca
 * Huawei Developer onayı ve resmi HMS Health Kit SDK yapılandırması tamamlandığında
 * [HuaweiHealthConnector] arayüzünün üretim implementasyonu takılarak etkinleştirilir.
 */
enum class HuaweiConnectionStatus(
    val labelTr: String,
    val descriptionTr: String
) {
    AWAITING_APPROVAL(
        labelTr = "Geliştirici Onayı Bekleniyor",
        descriptionTr = "Huawei Health Kit API erişimi ve uygulama sertifikası onayı tamamlanana kadar canlı senkronizasyon devre dışıdır."
    ),
    DISCONNECTED(
        labelTr = "Bağlı Değil",
        descriptionTr = "Huawei Health hesabınız bu uygulamaya henüz bağlanmamış."
    ),
    AUTHORIZATION_REQUIRED(
        labelTr = "Yetkilendirme Gerekli",
        descriptionTr = "Veri aktarımı için Huawei ID üzerinden açık veri izinleri verilmelidir."
    );

    companion object {
        fun fromKey(raw: String?): HuaweiConnectionStatus =
            entries.firstOrNull { it.name == raw } ?: AWAITING_APPROVAL
    }
}

enum class HuaweiHealthDataScope(
    val key: String,
    val titleTr: String,
    val descriptionTr: String,
    val officialKitName: String
) {
    WORKOUTS(
        key = "syncWorkoutsEnabled",
        titleTr = "Antrenman Kayıtları",
        descriptionTr = "Kuvvet antrenmanı süreleri ve aktivite özetlerini Huawei Health'e aktarmak için hazırlık.",
        officialKitName = "Health Kit · ActivityRecord"
    ),
    ACTIVITY(
        key = "syncActivityEnabled",
        titleTr = "Günlük Aktivite",
        descriptionTr = "Adım sayısı, aktif kalori ve günlük hareket verilerini içe aktarma izni.",
        officialKitName = "Health Service Kit · AutoRecorder"
    ),
    BODY_METRICS(
        key = "syncBodyMetricsEnabled",
        titleTr = "Vücut Ölçümleri",
        descriptionTr = "Vücut ağırlığı ve yağ oranı ölçümlerini çift yönlü eşitleme hazırlığı.",
        officialKitName = "Health Kit · BodyFat & Weight"
    ),
    HEART_RATE(
        key = "syncHeartRateEnabled",
        titleTr = "Kalp Atış Hızı",
        descriptionTr = "Antrenman sırasındaki nabız bölgelerini görüntülemek için salt-okunur izin.",
        officialKitName = "Health Kit · HeartRate"
    )
}

@Keep
@IgnoreExtraProperties
data class HuaweiHealthState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val connectionStatus: String = HuaweiConnectionStatus.AWAITING_APPROVAL.name,
    val syncWorkoutsEnabled: Boolean = false,
    val syncActivityEnabled: Boolean = false,
    val syncBodyMetricsEnabled: Boolean = false,
    val syncHeartRateEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): HuaweiConnectionStatus = HuaweiConnectionStatus.fromKey(connectionStatus)

    fun isScopeEnabled(scope: HuaweiHealthDataScope): Boolean = when (scope) {
        HuaweiHealthDataScope.WORKOUTS -> syncWorkoutsEnabled
        HuaweiHealthDataScope.ACTIVITY -> syncActivityEnabled
        HuaweiHealthDataScope.BODY_METRICS -> syncBodyMetricsEnabled
        HuaweiHealthDataScope.HEART_RATE -> syncHeartRateEnabled
    }
}

sealed interface HuaweiSyncResult {
    data class ApprovalRequired(val messageTr: String) : HuaweiSyncResult
    data class SdkUnavailable(val messageTr: String) : HuaweiSyncResult
    data class PermissionDenied(val missingScopes: List<HuaweiHealthDataScope>) : HuaweiSyncResult
    data class Error(val messageTr: String) : HuaweiSyncResult
}

data class HuaweiSdkDiagnostics(
    val hmsCoreInstalled: Boolean,
    val healthAppInstalled: Boolean,
    val sdkAdapterBound: Boolean,
    val summaryTr: String
)
