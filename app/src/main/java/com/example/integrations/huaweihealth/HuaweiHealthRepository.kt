package com.example.integrations.huaweihealth

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.WorkoutSession
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Huawei Health izin tercihlerini kullanıcıya özel Firestore belgesinde saklar
 * ve resmi [HuaweiHealthConnector] üzerinden gerçek senkronizasyon çağrılarını yönlendirir.
 */
class HuaweiHealthRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val connector: HuaweiHealthConnector = UnconfiguredHuaweiHealthConnector()
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun docRef(uid: String) =
        db.collection("users").document(uid)
            .collection("integrations").document(INTEGRATION_DOC_ID)

    fun observeState(userId: String): Flow<HuaweiHealthState> = flow {
        val uid = userId.ifBlank {
            auth.currentUser?.uid
                ?: throw IllegalStateException("Google oturumu bulunamadı.")
        }
        val path = "users/$uid/integrations/$INTEGRATION_DOC_ID"
        emitAll(
            docRef(uid).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            HuaweiHealthState::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: HuaweiHealthState(userId = uid)
                    } else {
                        HuaweiHealthState(userId = uid)
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateScopePreference(
        userId: String,
        scope: HuaweiHealthDataScope,
        enabled: Boolean,
        currentState: HuaweiHealthState
    ): Result<Unit> {
        val path = "users/$userId/integrations/$INTEGRATION_DOC_ID"
        return try {
            val uid = auth.currentUser?.uid
                ?: throw IllegalStateException("Google oturumu bulunamadı.")
            check(uid == userId) { "Oturum değişti." }

            val ref = docRef(uid)
            val snapshot = ref.get().await()
            val nextWorkouts = if (scope == HuaweiHealthDataScope.WORKOUTS) enabled else currentState.syncWorkoutsEnabled
            val nextActivity = if (scope == HuaweiHealthDataScope.ACTIVITY) enabled else currentState.syncActivityEnabled
            val nextBody = if (scope == HuaweiHealthDataScope.BODY_METRICS) enabled else currentState.syncBodyMetricsEnabled
            val nextHr = if (scope == HuaweiHealthDataScope.HEART_RATE) enabled else currentState.syncHeartRateEnabled

            if (!snapshot.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "connectionStatus" to HuaweiConnectionStatus.AWAITING_APPROVAL.name,
                        "syncWorkoutsEnabled" to nextWorkouts,
                        "syncActivityEnabled" to nextActivity,
                        "syncBodyMetricsEnabled" to nextBody,
                        "syncHeartRateEnabled" to nextHr,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        scope.key to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun diagnoseEnvironment(context: Context): HuaweiSdkDiagnostics =
        connector.diagnoseEnvironment(context)

    suspend fun requestAuthorization(scopes: Set<HuaweiHealthDataScope>): HuaweiSyncResult =
        connector.requestAuthorization(scopes)

    suspend fun attemptSyncWorkouts(sessions: List<WorkoutSession>): HuaweiSyncResult =
        connector.syncWorkouts(sessions)

    suspend fun attemptSyncActivity(): HuaweiSyncResult =
        connector.syncDailyActivity()

    private companion object {
        const val INTEGRATION_DOC_ID = "huawei_health"
    }
}
