package com.example.data.repository

import com.example.data.model.DailyReadinessEntry
import com.example.data.model.SleepDataSource
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ReadinessRepository(private val db: FirebaseFirestore) {

    private fun readinessCol(userId: String) =
        db.collection("users").document(userId).collection("readiness_logs")

    fun observeReadinessLogs(userId: String, limitCount: Long = 60L): Flow<List<DailyReadinessEntry>> = callbackFlow {
        val listener = readinessCol(userId)
            .orderBy("dateKey", Query.Direction.DESCENDING)
            .limit(limitCount)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(DailyReadinessEntry::class.java)
                }.orEmpty()
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    suspend fun upsertReadinessEntry(
        userId: String,
        dateKey: String,
        sleepHours: Double?,
        sleepSource: SleepDataSource = SleepDataSource.MANUAL,
        fatigueLevel: Int?,
        sorenessLevel: Int?,
        energyLevel: Int?,
        soreMuscles: List<String>,
        notes: String
    ): Result<Unit> = runCatching {
        require(dateKey.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) { "Geçersiz tarih formatı" }
        val docRef = readinessCol(userId).document(dateKey)
        val existing = docRef.get().await()

        val payload = hashMapOf<String, Any?>(
            "userId" to userId,
            "dateKey" to dateKey,
            "sleepHours" to sleepHours?.coerceIn(0.5, 24.0),
            "sleepSource" to sleepSource.name,
            "fatigueLevel" to fatigueLevel?.coerceIn(1, 5)?.toLong(),
            "sorenessLevel" to sorenessLevel?.coerceIn(1, 5)?.toLong(),
            "energyLevel" to energyLevel?.coerceIn(1, 5)?.toLong(),
            "soreMuscles" to soreMuscles.distinct().take(10),
            "notes" to notes.trim().take(500),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        if (!existing.exists()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
            docRef.set(payload).await()
        } else {
            val updates = hashMapOf<String, Any?>(
                "sleepHours" to payload["sleepHours"],
                "sleepSource" to payload["sleepSource"],
                "fatigueLevel" to payload["fatigueLevel"],
                "sorenessLevel" to payload["sorenessLevel"],
                "energyLevel" to payload["energyLevel"],
                "soreMuscles" to payload["soreMuscles"],
                "notes" to payload["notes"],
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
        }
    }

    suspend fun deleteReadinessEntry(userId: String, dateKey: String): Result<Unit> = runCatching {
        readinessCol(userId).document(dateKey).delete().await()
    }
}
