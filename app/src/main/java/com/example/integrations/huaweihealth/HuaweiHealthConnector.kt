package com.example.integrations.huaweihealth

import android.content.Context
import android.content.pm.PackageManager
import com.example.data.model.WorkoutSession

/**
 * Resmi Huawei Health Kit / Health Service Kit bağdaştırıcı sözleşmesi.
 *
 * Huawei Developer Console üzerinden Health Kit onayı alındıktan sonra bu arayüzün
 * `HmsHealthKitConnector` implementasyonu yazılarak [HuaweiHealthRepository] içine
 * enjekte edilebilir; uygulamanın geri kalan katmanlarında değişiklik gerekmez.
 */
interface HuaweiHealthConnector {
    fun diagnoseEnvironment(context: Context): HuaweiSdkDiagnostics
    suspend fun requestAuthorization(scopes: Set<HuaweiHealthDataScope>): HuaweiSyncResult
    suspend fun syncWorkouts(sessions: List<WorkoutSession>): HuaweiSyncResult
    suspend fun syncDailyActivity(): HuaweiSyncResult
    suspend fun fetchSleepRecords(days: Int = 7): HuaweiSyncResult
    suspend fun disconnect(): HuaweiSyncResult
}

/**
 * Üretim onayı öncesi kullanılan dürüst varsayılan bağdaştırıcı.
 * Hiçbir koşulda sahte bağlantı veya sahte senkronizasyon başarısı döndürmez.
 */
class UnconfiguredHuaweiHealthConnector : HuaweiHealthConnector {

    override fun diagnoseEnvironment(context: Context): HuaweiSdkDiagnostics {
        val pm = context.packageManager
        val hmsInstalled = isPackageInstalled(pm, PKG_HMS_CORE)
        val healthAppInstalled = isPackageInstalled(pm, PKG_HUAWEI_HEALTH)
        val summary = when {
            !hmsInstalled && !healthAppInstalled ->
                "Bu cihazda HMS Core ve Huawei Sağlık uygulaması tespit edilmedi. Modül, Huawei geliştirici onayı sonrasında etkinleştirilmeye hazırdır."
            hmsInstalled && !healthAppInstalled ->
                "HMS Core yüklü, ancak Huawei Sağlık uygulaması bulunamadı. Canlı aktarım için geliştirici onayı ve SDK bağdaştırıcısı gereklidir."
            else ->
                "Cihaz ortamı tespit edildi; ancak resmi Huawei Health Kit SDK bağdaştırıcısı geliştirici onayı beklediği için henüz aktif değildir."
        }
        return HuaweiSdkDiagnostics(
            hmsCoreInstalled = hmsInstalled,
            healthAppInstalled = healthAppInstalled,
            sdkAdapterBound = false,
            summaryTr = summary
        )
    }

    override suspend fun requestAuthorization(scopes: Set<HuaweiHealthDataScope>): HuaweiSyncResult =
        HuaweiSyncResult.ApprovalRequired(
            messageTr = "Huawei Health yetkilendirmesi başlatılamadı: Uygulamanın Huawei Developer Console Health Kit onayı henüz tamamlanmadı."
        )

    override suspend fun syncWorkouts(sessions: List<WorkoutSession>): HuaweiSyncResult =
        HuaweiSyncResult.ApprovalRequired(
            messageTr = "Antrenman senkronizasyonu gerçekleştirilemedi: Resmi Huawei Health Kit SDK bağlantısı geliştirici onayı bekliyor. Hiçbir veri sahte olarak eşitlenmiş işaretlenmedi."
        )

    override suspend fun syncDailyActivity(): HuaweiSyncResult =
        HuaweiSyncResult.SdkUnavailable(
            messageTr = "Günlük aktivite verisi alınamadı: Health Service Kit bağdaştırıcısı henüz yapılandırılmadı."
        )

    override suspend fun fetchSleepRecords(days: Int): HuaweiSyncResult =
        HuaweiSyncResult.ApprovalRequired(
            messageTr = "Uyku verileri alınamadı: Huawei Health Kit uyku izni ve geliştirici onayı henüz etkin değil. Sahte uyku verisi oluşturulmadı; manuel giriş kullanabilirsiniz."
        )

    override suspend fun disconnect(): HuaweiSyncResult =
        HuaweiSyncResult.SdkUnavailable(
            messageTr = "Aktif bir Huawei Health oturumu bulunmuyor."
        )

    @Suppress("DEPRECATION")
    private fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean =
        try {
            pm.getPackageInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }

    private companion object {
        const val PKG_HMS_CORE = "com.huawei.hwid"
        const val PKG_HUAWEI_HEALTH = "com.huawei.health"
    }
}
