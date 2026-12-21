package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AiCoachReport
import com.example.data.model.SmartReportType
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

class AiReportRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("AI raporları için Google hesabı ile giriş yapılmalıdır.")

    private fun reportsCol(uid: String) =
        db.collection("users").document(uid).collection("ai_reports")

    fun observeReports(userId: String): Flow<Map<SmartReportType, AiCoachReport>> = flow {
        val uid = userId.ifBlank { requireUserId() }
        val path = "users/$uid/ai_reports"
        emitAll(
            reportsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AiCoachReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associateBy { SmartReportType.fromKey(it.reportType) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveReport(userId: String, report: AiCoachReport): Result<Unit> {
        val reportType = SmartReportType.fromKey(report.reportType)
        val path = "users/$userId/ai_reports/${reportType.key}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val ref = reportsCol(uid).document(reportType.key)
            val exists = ref.get().await().exists()

            val commonFields = mapOf<String, Any>(
                "dataFingerprint" to report.dataFingerprint.take(128).ifBlank { "empty" },
                "workoutCount" to report.workoutCount.coerceIn(0L, 100_000L),
                "headline" to report.headline.trim().take(200).ifBlank { reportType.titleTr },
                "summary" to report.summary.trim().take(2500),
                "dataQualityNote" to report.dataQualityNote.trim().take(600),
                "positiveTrends" to report.positiveTrends.take(10).map { it.take(300) },
                "negativeTrends" to report.negativeTrends.take(10).map { it.take(300) },
                "trainingAdjustments" to report.trainingAdjustments.take(10).map { it.take(300) },
                "recoveryAdvice" to report.recoveryAdvice.trim().take(1000),
                "focusMuscles" to report.focusMuscles.take(15).map { it.take(100) },
                "sourceModel" to report.sourceModel.trim().take(80),
                "generatedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (exists) {
                ref.update(commonFields).await()
            } else {
                val createPayload = commonFields + mapOf(
                    "userId" to uid,
                    "reportType" to reportType.key,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                ref.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
