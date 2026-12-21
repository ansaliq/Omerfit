package com.example.data.repository

import com.example.data.analysis.BadgeQualificationMeta
import com.example.data.model.BadgeDefinition
import com.example.data.model.UnlockedBadgeRecord
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AchievementRepository(private val db: FirebaseFirestore) {

    private fun achievementsCol(userId: String) =
        db.collection("users").document(userId).collection("achievements")

    fun observeAchievements(userId: String): Flow<List<UnlockedBadgeRecord>> = callbackFlow {
        val listener = achievementsCol(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(UnlockedBadgeRecord::class.java)
                }.orEmpty()
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    /**
     * Persists a newly unlocked badge under deterministic document ID `definition.id`.
     * Uses a Firestore transaction so concurrent devices never overwrite the original unlock date.
     */
    suspend fun unlockBadgeIfAbsent(
        userId: String,
        definition: BadgeDefinition,
        meta: BadgeQualificationMeta,
        isLiveUnlock: Boolean
    ): Result<Boolean> = runCatching {
        val docRef = achievementsCol(userId).document(definition.id)
        val safeTarget = definition.targetValue.coerceIn(1, 100000).toLong()
        val safeProgress = meta.progressCurrent.coerceIn(0, 100000).toLong()
        val safeTrigger = meta.triggerWorkoutId.take(140)
        val nowSeconds = System.currentTimeMillis() / 1000L
        val useHistoricalTs = !isLiveUnlock && meta.qualifiedAt.seconds in 1L..(nowSeconds - 60L)
        val unlockedAtValue: Any = if (useHistoricalTs) meta.qualifiedAt else FieldValue.serverTimestamp()

        db.runTransaction { tx ->
            val snap = tx.get(docRef)
            if (snap.exists()) {
                return@runTransaction false
            }
            val payload = hashMapOf<String, Any>(
                "userId" to userId,
                "badgeId" to definition.id,
                "category" to definition.category.key,
                "progressCurrent" to safeProgress,
                "progressTarget" to safeTarget,
                "triggerWorkoutId" to safeTrigger,
                "unlockedAt" to unlockedAtValue,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            tx.set(docRef, payload)
            true
        }.await()
    }

    suspend fun getSnapshotTimestampOrNull(userId: String, badgeId: String): Timestamp? = runCatching {
        achievementsCol(userId).document(badgeId).get().await().getTimestamp("unlockedAt")
    }.getOrNull()
}
