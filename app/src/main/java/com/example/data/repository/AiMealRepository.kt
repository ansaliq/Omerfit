package com.example.data.repository

import com.example.data.model.AiMealAnalysisDraft
import com.example.data.model.AiMealHistoryRecord
import com.example.data.model.DailyNutritionSummary
import com.example.data.model.FoodSourceType
import com.example.data.model.MealCategory
import com.example.data.model.MealFoodEntry
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.UUID

class AiMealRepository(private val db: FirebaseFirestore) {

    private fun userDoc(userId: String) = db.collection("users").document(userId)
    private fun historyCol(userId: String) = userDoc(userId).collection("ai_meal_analyses")
    private fun entriesCol(userId: String) = userDoc(userId).collection("nutrition_entries")
    private fun daysCol(userId: String) = userDoc(userId).collection("nutrition_days")

    fun observeHistory(userId: String, limitCount: Long = 60L): Flow<List<AiMealHistoryRecord>> = callbackFlow {
        val listener = historyCol(userId)
            .orderBy("dateKey", Query.Direction.DESCENDING)
            .limit(limitCount)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(AiMealHistoryRecord::class.java)
                }.orEmpty()
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    /**
     * Confirmed meal save: writes nutrition_entries (deterministic IDs from draft.submissionId
     * so retries cannot duplicate rows), updates nutrition_days totals, AND logs ai_meal_analyses.
     */
    suspend fun saveConfirmedAiMeal(
        userId: String,
        dateKey: String,
        mealCategory: MealCategory,
        draft: AiMealAnalysisDraft,
        hasLocalPhoto: Boolean,
        localPhotoKey: String,
        existingEntriesForDate: List<MealFoodEntry>,
        existingSummary: DailyNutritionSummary?,
        existingHistoryIds: Set<String>
    ): Result<Boolean> = runCatching {
        require(DATE_KEY_REGEX.matches(dateKey)) { "Geçersiz tarih formatı" }
        val validItems = draft.items.filter { it.name.isNotBlank() && it.estimatedGrams > 0.0 }
        require(validItems.isNotEmpty()) { "Kaydedilecek en az bir besin olmalı" }

        val analysisId = sanitizeId(draft.submissionId)
        if (analysisId in existingHistoryIds) {
            // Strictly prevent duplicate submission of the exact same analyzed meal
            return@runCatching false
        }

        val batch = db.batch()
        val addedEntries = mutableListOf<MealFoodEntry>()

        validItems.take(25).forEachIndexed { idx, item ->
            val entryId = sanitizeId("${analysisId}_i$idx")
            val entryRef = entriesCol(userId).document(entryId)
            val kcal = round1(item.kcal.coerceIn(0.0, 30000.0))
            val p = round1(item.proteinG.coerceIn(0.0, 2000.0))
            val c = round1(item.carbsG.coerceIn(0.0, 3000.0))
            val f = round1(item.fatG.coerceIn(0.0, 2000.0))
            val fi = round1(item.fiberG.coerceIn(0.0, 1000.0))
            val grams = round1(item.estimatedGrams.coerceIn(0.5, 10000.0))
            val noteText = item.notes.ifBlank { "AI Yemek Analizi tahmini" }.take(300)

            batch.set(
                entryRef,
                hashMapOf<String, Any?>(
                    "userId" to userId,
                    "dateKey" to dateKey,
                    "mealCategory" to mealCategory.key,
                    "foodId" to entryId,
                    "foodName" to item.name.trim().take(120),
                    "servingGrams" to grams,
                    "kcal" to kcal,
                    "proteinG" to p,
                    "carbsG" to c,
                    "fatG" to f,
                    "fiberG" to fi,
                    "sourceType" to FoodSourceType.USER_ESTIMATE.key,
                    "clientRequestId" to entryId,
                    "notes" to noteText,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addedEntries.add(
                MealFoodEntry(
                    id = entryId,
                    userId = userId,
                    dateKey = dateKey,
                    mealCategory = mealCategory.key,
                    foodId = entryId,
                    foodName = item.name.trim().take(120),
                    servingGrams = grams,
                    kcal = kcal,
                    proteinG = p,
                    carbsG = c,
                    fatG = f,
                    fiberG = fi,
                    sourceType = FoodSourceType.USER_ESTIMATE.key,
                    clientRequestId = entryId,
                    notes = noteText
                )
            )
        }

        val totalKcal = round1(validItems.sumOf { it.kcal }).coerceIn(0.0, 30000.0)
        val totalP = round1(validItems.sumOf { it.proteinG }).coerceIn(0.0, 2000.0)
        val totalC = round1(validItems.sumOf { it.carbsG }).coerceIn(0.0, 3000.0)
        val totalF = round1(validItems.sumOf { it.fatG }).coerceIn(0.0, 2000.0)
        val totalFi = round1(validItems.sumOf { it.fiberG }).coerceIn(0.0, 1000.0)

        val historyRef = historyCol(userId).document(analysisId)
        batch.set(
            historyRef,
            hashMapOf<String, Any?>(
                "userId" to userId,
                "dateKey" to dateKey,
                "mealCategory" to mealCategory.key,
                "mealTitle" to draft.mealTitle.trim().ifBlank { "AI Analiz Öğünü" }.take(120),
                "items" to validItems.take(25).map { item ->
                    mapOf(
                        "name" to item.name.trim().take(120),
                        "estimatedGrams" to round1(item.estimatedGrams.coerceIn(0.5, 10000.0)),
                        "kcal" to round1(item.kcal.coerceIn(0.0, 10000.0)),
                        "proteinG" to round1(item.proteinG.coerceIn(0.0, 1000.0)),
                        "carbsG" to round1(item.carbsG.coerceIn(0.0, 1500.0)),
                        "fatG" to round1(item.fatG.coerceIn(0.0, 1000.0)),
                        "fiberG" to round1(item.fiberG.coerceIn(0.0, 500.0)),
                        "confidence" to item.confidence.key,
                        "notes" to item.notes.take(240)
                    )
                },
                "totalKcal" to totalKcal,
                "totalProteinG" to totalP,
                "totalCarbsG" to totalC,
                "totalFatG" to totalF,
                "totalFiberG" to totalFi,
                "overallConfidence" to draft.overallConfidence.key,
                "transparencyNote" to draft.transparencyNote.take(600),
                "hasLocalPhoto" to hasLocalPhoto,
                "localPhotoKey" to localPhotoKey.take(100),
                "sourceModel" to draft.sourceModel.take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        // Update daily summary atomically inside the same batch
        val mergedIds = addedEntries.map { it.id }.toSet()
        val mergedEntries = existingEntriesForDate.filterNot { it.id in mergedIds } + addedEntries
        val dayRef = daysCol(userId).document(dateKey)
        val sumKcal = round1(mergedEntries.sumOf { it.kcal }).coerceIn(0.0, 100000.0)
        val sumP = round1(mergedEntries.sumOf { it.proteinG }).coerceIn(0.0, 5000.0)
        val sumC = round1(mergedEntries.sumOf { it.carbsG }).coerceIn(0.0, 10000.0)
        val sumF = round1(mergedEntries.sumOf { it.fatG }).coerceIn(0.0, 5000.0)
        val sumFi = round1(mergedEntries.sumOf { it.fiberG }).coerceIn(0.0, 2000.0)
        val waterMl = (existingSummary?.waterMl ?: 0L).coerceIn(0L, 30000L)
        val waterLogs = existingSummary?.waterLogs.orEmpty().takeLast(60).map {
            mapOf("id" to it.id, "amountMl" to it.amountMl, "loggedAtMillis" to it.loggedAtMillis)
        }
        val count = mergedEntries.size.coerceIn(0, 500).toLong()

        if (existingSummary == null || existingSummary.createdAt == null) {
            batch.set(
                dayRef,
                hashMapOf<String, Any?>(
                    "userId" to userId,
                    "dateKey" to dateKey,
                    "totalKcal" to sumKcal,
                    "totalProteinG" to sumP,
                    "totalCarbsG" to sumC,
                    "totalFatG" to sumF,
                    "totalFiberG" to sumFi,
                    "waterMl" to waterMl,
                    "entryCount" to count,
                    "waterLogs" to waterLogs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            batch.update(
                dayRef,
                mapOf(
                    "totalKcal" to sumKcal,
                    "totalProteinG" to sumP,
                    "totalCarbsG" to sumC,
                    "totalFatG" to sumF,
                    "totalFiberG" to sumFi,
                    "waterMl" to waterMl,
                    "entryCount" to count,
                    "waterLogs" to waterLogs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        batch.commit()
        true
    }

    suspend fun reuseHistoryMeal(
        userId: String,
        record: AiMealHistoryRecord,
        targetDateKey: String,
        targetCategory: MealCategory,
        existingEntriesForDate: List<MealFoodEntry>,
        existingSummary: DailyNutritionSummary?
    ): Result<Int> = runCatching {
        val batch = db.batch()
        val added = mutableListOf<MealFoodEntry>()
        val reusePrefix = "reuse_${UUID.randomUUID().toString().replace("-", "").take(10)}"

        record.items.take(25).forEachIndexed { idx, item ->
            val entryId = "${reusePrefix}_i$idx"
            val kcal = round1(item.kcal.coerceIn(0.0, 30000.0))
            val p = round1(item.proteinG.coerceIn(0.0, 2000.0))
            val c = round1(item.carbsG.coerceIn(0.0, 3000.0))
            val f = round1(item.fatG.coerceIn(0.0, 2000.0))
            val fi = round1(item.fiberG.coerceIn(0.0, 1000.0))
            val grams = round1(item.estimatedGrams.coerceIn(0.5, 10000.0))

            batch.set(
                entriesCol(userId).document(entryId),
                hashMapOf<String, Any?>(
                    "userId" to userId,
                    "dateKey" to targetDateKey,
                    "mealCategory" to targetCategory.key,
                    "foodId" to entryId,
                    "foodName" to item.name.trim().take(120),
                    "servingGrams" to grams,
                    "kcal" to kcal,
                    "proteinG" to p,
                    "carbsG" to c,
                    "fatG" to f,
                    "fiberG" to fi,
                    "sourceType" to FoodSourceType.USER_ESTIMATE.key,
                    "clientRequestId" to entryId,
                    "notes" to "AI geçmiş öğünden eklendi: ${record.mealTitle}".take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            added.add(
                MealFoodEntry(
                    id = entryId,
                    userId = userId,
                    dateKey = targetDateKey,
                    mealCategory = targetCategory.key,
                    foodId = entryId,
                    foodName = item.name.trim().take(120),
                    servingGrams = grams,
                    kcal = kcal,
                    proteinG = p,
                    carbsG = c,
                    fatG = f,
                    fiberG = fi,
                    sourceType = FoodSourceType.USER_ESTIMATE.key
                )
            )
        }

        val merged = existingEntriesForDate + added
        val dayRef = daysCol(userId).document(targetDateKey)
        val waterMl = (existingSummary?.waterMl ?: 0L).coerceIn(0L, 30000L)
        val waterLogs = existingSummary?.waterLogs.orEmpty().takeLast(60).map {
            mapOf("id" to it.id, "amountMl" to it.amountMl, "loggedAtMillis" to it.loggedAtMillis)
        }
        val fields = hashMapOf<String, Any?>(
            "totalKcal" to round1(merged.sumOf { it.kcal }).coerceIn(0.0, 100000.0),
            "totalProteinG" to round1(merged.sumOf { it.proteinG }).coerceIn(0.0, 5000.0),
            "totalCarbsG" to round1(merged.sumOf { it.carbsG }).coerceIn(0.0, 10000.0),
            "totalFatG" to round1(merged.sumOf { it.fatG }).coerceIn(0.0, 5000.0),
            "totalFiberG" to round1(merged.sumOf { it.fiberG }).coerceIn(0.0, 2000.0),
            "waterMl" to waterMl,
            "entryCount" to merged.size.coerceIn(0, 500).toLong(),
            "waterLogs" to waterLogs,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existingSummary == null || existingSummary.createdAt == null) {
            fields["userId"] = userId
            fields["dateKey"] = targetDateKey
            fields["createdAt"] = FieldValue.serverTimestamp()
            batch.set(dayRef, fields)
        } else {
            batch.update(dayRef, fields)
        }

        batch.commit()
        added.size
    }

    suspend fun deleteHistoryRecord(userId: String, analysisId: String): Result<Unit> = runCatching {
        historyCol(userId).document(analysisId).delete()
    }

    private companion object {
        val DATE_KEY_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
        fun sanitizeId(raw: String): String =
            raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "ai_${UUID.randomUUID().toString().take(12)}" }
        fun round1(value: Double): Double = kotlin.math.round(value * 10.0) / 10.0
    }
}
