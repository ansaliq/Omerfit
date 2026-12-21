package com.example.data.repository

import com.example.data.model.CustomFoodDoc
import com.example.data.model.DailyNutritionSummary
import com.example.data.model.FoodSourceType
import com.example.data.model.MealCategory
import com.example.data.model.MealFoodEntry
import com.example.data.model.NutritionPreferences
import com.example.data.model.SavedMealItem
import com.example.data.model.SavedMealTemplate
import com.example.data.model.WaterLogItem
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class NutritionRepository(private val db: FirebaseFirestore) {

    private fun userDoc(userId: String) = db.collection("users").document(userId)
    private fun entriesCol(userId: String) = userDoc(userId).collection("nutrition_entries")
    private fun daysCol(userId: String) = userDoc(userId).collection("nutrition_days")
    private fun customFoodsCol(userId: String) = userDoc(userId).collection("custom_foods")
    private fun savedMealsCol(userId: String) = userDoc(userId).collection("saved_meals")
    private fun preferencesDoc(userId: String) =
        userDoc(userId).collection("nutrition_settings").document("preferences")

    // --- Real-time Streams (offline-friendly via Firestore cache + snapshots) ---

    fun observeEntriesForDate(userId: String, dateKey: String): Flow<List<MealFoodEntry>> = callbackFlow {
        val listener = entriesCol(userId)
            .whereEqualTo("dateKey", dateKey)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(MealFoodEntry::class.java)
                }?.sortedBy { it.createdAt?.toDate()?.time ?: 0L }.orEmpty()
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    fun observeRecentEntries(userId: String, limitCount: Long = 200L): Flow<List<MealFoodEntry>> = callbackFlow {
        val listener = entriesCol(userId)
            .orderBy("dateKey", Query.Direction.DESCENDING)
            .limit(limitCount)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(MealFoodEntry::class.java)
                }.orEmpty()
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    fun observeDailySummaries(userId: String, limitCount: Long = 45L): Flow<List<DailyNutritionSummary>> = callbackFlow {
        val listener = daysCol(userId)
            .orderBy("dateKey", Query.Direction.DESCENDING)
            .limit(limitCount)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(DailyNutritionSummary::class.java)
                }.orEmpty()
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    fun observeCustomFoods(userId: String): Flow<List<CustomFoodDoc>> = callbackFlow {
        val listener = customFoodsCol(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(CustomFoodDoc::class.java)
                }?.sortedBy { it.name.lowercase() }.orEmpty()
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    fun observeSavedMeals(userId: String): Flow<List<SavedMealTemplate>> = callbackFlow {
        val listener = savedMealsCol(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(SavedMealTemplate::class.java)
                }?.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }.orEmpty()
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    fun observePreferences(userId: String): Flow<NutritionPreferences> = callbackFlow {
        val listener = preferencesDoc(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val prefs = snapshot?.toObject(NutritionPreferences::class.java)
                    ?: NutritionPreferences(userId = userId)
                trySend(prefs)
            }
        awaitClose { listener.remove() }
    }

    // --- Meal Entry CRUD (with duplicate protection & daily summary sync) ---

    suspend fun addFoodEntry(
        userId: String,
        dateKey: String,
        mealCategory: MealCategory,
        foodId: String,
        foodName: String,
        servingGrams: Double,
        kcal: Double,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        fiberG: Double,
        sourceType: FoodSourceType,
        notes: String = "",
        clientRequestId: String = newId("req"),
        currentEntriesForDate: List<MealFoodEntry> = emptyList(),
        currentSummary: DailyNutritionSummary? = null
    ): Result<Boolean> = runCatching {
        require(DATE_KEY_REGEX.matches(dateKey)) { "Geçersiz tarih formatı" }
        val cleanName = foodName.trim().take(120)
        require(cleanName.isNotEmpty()) { "Besin adı boş olamaz" }
        val safeGrams = servingGrams.coerceIn(0.5, 10000.0)

        // Prevent accidental duplicate entry using idempotency key
        val duplicateInMemory = currentEntriesForDate.any {
            it.clientRequestId.isNotBlank() && it.clientRequestId == clientRequestId
        }
        if (duplicateInMemory) return@runCatching false

        // Deterministic document ID derived from clientRequestId avoids duplicate writes on retries/offline replay
        val entryId = sanitizeId(clientRequestId.ifBlank { newId("ne") })
        val entryRef = entriesCol(userId).document(entryId)
        val payload = hashMapOf<String, Any?>(
            "userId" to userId,
            "dateKey" to dateKey,
            "mealCategory" to mealCategory.key,
            "foodId" to foodId.trim().take(128),
            "foodName" to cleanName,
            "servingGrams" to round2(safeGrams),
            "kcal" to round1(kcal.coerceIn(0.0, 30000.0)),
            "proteinG" to round1(proteinG.coerceIn(0.0, 2000.0)),
            "carbsG" to round1(carbsG.coerceIn(0.0, 3000.0)),
            "fatG" to round1(fatG.coerceIn(0.0, 2000.0)),
            "fiberG" to round1(fiberG.coerceIn(0.0, 1000.0)),
            "sourceType" to sourceType.key,
            "clientRequestId" to entryId,
            "notes" to notes.trim().take(300),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        entryRef.set(payload) // Offline-safe optimistic write (Firestore persists locally immediately)

        val newEntry = MealFoodEntry(
            id = entryId,
            userId = userId,
            dateKey = dateKey,
            mealCategory = mealCategory.key,
            foodId = foodId,
            foodName = cleanName,
            servingGrams = round2(safeGrams),
            kcal = round1(kcal.coerceIn(0.0, 30000.0)),
            proteinG = round1(proteinG.coerceIn(0.0, 2000.0)),
            carbsG = round1(carbsG.coerceIn(0.0, 3000.0)),
            fatG = round1(fatG.coerceIn(0.0, 2000.0)),
            fiberG = round1(fiberG.coerceIn(0.0, 1000.0)),
            sourceType = sourceType.key,
            clientRequestId = entryId,
            notes = notes.trim().take(300)
        )
        val merged = (currentEntriesForDate.filterNot { it.id == entryId } + newEntry)
        writeDailySummary(userId, dateKey, merged, currentSummary)
        true
    }

    suspend fun updateFoodEntry(
        userId: String,
        entry: MealFoodEntry,
        mealCategory: MealCategory,
        servingGrams: Double,
        kcal: Double,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        fiberG: Double,
        notes: String,
        currentEntriesForDate: List<MealFoodEntry>,
        currentSummary: DailyNutritionSummary?
    ): Result<Unit> = runCatching {
        val safeGrams = servingGrams.coerceIn(0.5, 10000.0)
        val rKcal = round1(kcal.coerceIn(0.0, 30000.0))
        val rP = round1(proteinG.coerceIn(0.0, 2000.0))
        val rC = round1(carbsG.coerceIn(0.0, 3000.0))
        val rF = round1(fatG.coerceIn(0.0, 2000.0))
        val rFi = round1(fiberG.coerceIn(0.0, 1000.0))

        entriesCol(userId).document(entry.id).update(
            mapOf(
                "mealCategory" to mealCategory.key,
                "servingGrams" to round2(safeGrams),
                "kcal" to rKcal,
                "proteinG" to rP,
                "carbsG" to rC,
                "fatG" to rF,
                "fiberG" to rFi,
                "notes" to notes.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val updated = entry.copy(
            mealCategory = mealCategory.key,
            servingGrams = round2(safeGrams),
            kcal = rKcal,
            proteinG = rP,
            carbsG = rC,
            fatG = rF,
            fiberG = rFi,
            notes = notes.trim().take(300)
        )
        val merged = currentEntriesForDate.map { if (it.id == entry.id) updated else it }
        writeDailySummary(userId, entry.dateKey, merged, currentSummary)
    }

    suspend fun deleteFoodEntry(
        userId: String,
        entry: MealFoodEntry,
        currentEntriesForDate: List<MealFoodEntry>,
        currentSummary: DailyNutritionSummary?
    ): Result<Unit> = runCatching {
        entriesCol(userId).document(entry.id).delete()
        val remaining = currentEntriesForDate.filterNot { it.id == entry.id }
        writeDailySummary(userId, entry.dateKey, remaining, currentSummary)
    }

    suspend fun addBatchEntries(
        userId: String,
        targetDateKey: String,
        targetCategory: MealCategory,
        entriesToCopy: List<MealFoodEntry>,
        currentEntriesForDate: List<MealFoodEntry>,
        currentSummary: DailyNutritionSummary?
    ): Result<Int> = runCatching {
        if (entriesToCopy.isEmpty()) return@runCatching 0
        require(DATE_KEY_REGEX.matches(targetDateKey)) { "Geçersiz tarih formatı" }
        val batch = db.batch()
        val added = mutableListOf<MealFoodEntry>()
        for (src in entriesToCopy.take(25)) {
            val newDocId = newId("ne")
            val ref = entriesCol(userId).document(newDocId)
            val payload = hashMapOf<String, Any?>(
                "userId" to userId,
                "dateKey" to targetDateKey,
                "mealCategory" to targetCategory.key,
                "foodId" to src.foodId.take(128),
                "foodName" to src.foodName.trim().take(120),
                "servingGrams" to round2(src.servingGrams.coerceIn(0.5, 10000.0)),
                "kcal" to round1(src.kcal.coerceIn(0.0, 30000.0)),
                "proteinG" to round1(src.proteinG.coerceIn(0.0, 2000.0)),
                "carbsG" to round1(src.carbsG.coerceIn(0.0, 3000.0)),
                "fatG" to round1(src.fatG.coerceIn(0.0, 2000.0)),
                "fiberG" to round1(src.fiberG.coerceIn(0.0, 1000.0)),
                "sourceType" to FoodSourceType.fromKey(src.sourceType).key,
                "clientRequestId" to newDocId,
                "notes" to src.notes.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(ref, payload)
            added.add(
                src.copy(
                    id = newDocId,
                    userId = userId,
                    dateKey = targetDateKey,
                    mealCategory = targetCategory.key,
                    clientRequestId = newDocId
                )
            )
        }
        batch.commit()
        writeDailySummary(userId, targetDateKey, currentEntriesForDate + added, currentSummary)
        added.size
    }

    // --- Water Tracking ---

    suspend fun addWaterLog(
        userId: String,
        dateKey: String,
        amountMl: Int,
        currentEntriesForDate: List<MealFoodEntry>,
        currentSummary: DailyNutritionSummary?
    ): Result<Unit> = runCatching {
        require(DATE_KEY_REGEX.matches(dateKey)) { "Geçersiz tarih formatı" }
        val delta = amountMl.coerceIn(50, 5000).toLong()
        val existingLogs = currentSummary?.waterLogs.orEmpty()
        val newLog = WaterLogItem(
            id = newId("wt"),
            amountMl = delta,
            loggedAtMillis = System.currentTimeMillis()
        )
        val updatedLogs = (existingLogs + newLog).takeLast(60)
        val newTotalWater = updatedLogs.sumOf { it.amountMl }.coerceIn(0L, 30000L)
        writeDailySummary(
            userId = userId,
            dateKey = dateKey,
            entries = currentEntriesForDate,
            existingSummary = currentSummary,
            overrideWaterMl = newTotalWater,
            overrideWaterLogs = updatedLogs
        )
    }

    suspend fun removeWaterLog(
        userId: String,
        dateKey: String,
        logId: String,
        currentEntriesForDate: List<MealFoodEntry>,
        currentSummary: DailyNutritionSummary?
    ): Result<Unit> = runCatching {
        val existingLogs = currentSummary?.waterLogs.orEmpty()
        val updatedLogs = existingLogs.filterNot { it.id == logId }
        val newTotalWater = updatedLogs.sumOf { it.amountMl }.coerceIn(0L, 30000L)
        writeDailySummary(
            userId = userId,
            dateKey = dateKey,
            entries = currentEntriesForDate,
            existingSummary = currentSummary,
            overrideWaterMl = newTotalWater,
            overrideWaterLogs = updatedLogs
        )
    }

    private fun writeDailySummary(
        userId: String,
        dateKey: String,
        entries: List<MealFoodEntry>,
        existingSummary: DailyNutritionSummary?,
        overrideWaterMl: Long? = null,
        overrideWaterLogs: List<WaterLogItem>? = null
    ) {
        val docRef = daysCol(userId).document(dateKey)
        val totalKcal = round1(entries.sumOf { it.kcal }).coerceIn(0.0, 100000.0)
        val totalProtein = round1(entries.sumOf { it.proteinG }).coerceIn(0.0, 5000.0)
        val totalCarbs = round1(entries.sumOf { it.carbsG }).coerceIn(0.0, 10000.0)
        val totalFat = round1(entries.sumOf { it.fatG }).coerceIn(0.0, 5000.0)
        val totalFiber = round1(entries.sumOf { it.fiberG }).coerceIn(0.0, 2000.0)
        val waterMl = (overrideWaterMl ?: existingSummary?.waterMl ?: 0L).coerceIn(0L, 30000L)
        val waterLogs = (overrideWaterLogs ?: existingSummary?.waterLogs.orEmpty()).takeLast(60)
        val serializedLogs = waterLogs.map {
            mapOf(
                "id" to it.id,
                "amountMl" to it.amountMl,
                "loggedAtMillis" to it.loggedAtMillis
            )
        }

        if (existingSummary == null || existingSummary.createdAt == null) {
            val payload = hashMapOf<String, Any?>(
                "userId" to userId,
                "dateKey" to dateKey,
                "totalKcal" to totalKcal,
                "totalProteinG" to totalProtein,
                "totalCarbsG" to totalCarbs,
                "totalFatG" to totalFat,
                "totalFiberG" to totalFiber,
                "waterMl" to waterMl,
                "entryCount" to entries.size.coerceIn(0, 500).toLong(),
                "waterLogs" to serializedLogs,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload)
        } else {
            docRef.update(
                mapOf(
                    "totalKcal" to totalKcal,
                    "totalProteinG" to totalProtein,
                    "totalCarbsG" to totalCarbs,
                    "totalFatG" to totalFat,
                    "totalFiberG" to totalFiber,
                    "waterMl" to waterMl,
                    "entryCount" to entries.size.coerceIn(0, 500).toLong(),
                    "waterLogs" to serializedLogs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }

    // --- Custom Foods CRUD ---

    suspend fun addCustomFood(
        userId: String,
        name: String,
        category: String,
        kcalPer100g: Double,
        proteinPer100g: Double,
        carbsPer100g: Double,
        fatPer100g: Double,
        fiberPer100g: Double,
        servingHintGrams: Double
    ): Result<String> = runCatching {
        val cleanName = name.trim().take(100)
        require(cleanName.isNotEmpty()) { "Besin adı boş olamaz" }
        val normalizedId = sanitizeId(
            "cf_" + cleanName.lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { newId("food") }
                .take(48)
        )
        val payload = hashMapOf<String, Any?>(
            "userId" to userId,
            "name" to cleanName,
            "category" to category.trim().ifBlank { "Özel" }.take(40),
            "kcalPer100g" to round1(kcalPer100g.coerceIn(0.0, 1000.0)),
            "proteinPer100g" to round1(proteinPer100g.coerceIn(0.0, 100.0)),
            "carbsPer100g" to round1(carbsPer100g.coerceIn(0.0, 100.0)),
            "fatPer100g" to round1(fatPer100g.coerceIn(0.0, 100.0)),
            "fiberPer100g" to round1(fiberPer100g.coerceIn(0.0, 100.0)),
            "servingHintGrams" to round1(servingHintGrams.coerceIn(1.0, 5000.0)),
            "sourceType" to FoodSourceType.USER_ESTIMATE.key,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        customFoodsCol(userId).document(normalizedId).set(payload)
        normalizedId
    }

    suspend fun deleteCustomFood(userId: String, foodId: String): Result<Unit> = runCatching {
        customFoodsCol(userId).document(foodId).delete()
    }

    // --- Saved Meal Templates CRUD ---

    suspend fun saveMealTemplate(
        userId: String,
        name: String,
        defaultCategory: MealCategory,
        entries: List<MealFoodEntry>
    ): Result<Unit> = runCatching {
        val cleanName = name.trim().take(100)
        require(cleanName.isNotEmpty()) { "Öğün şablonu adı boş olamaz" }
        require(entries.isNotEmpty()) { "Şablon için en az bir besin gerekli" }
        val items = entries.take(25).map { entry ->
            val factor = if (entry.servingGrams > 0.0) 100.0 / entry.servingGrams else 1.0
            SavedMealItem(
                foodId = entry.foodId.take(128),
                foodName = entry.foodName.take(120),
                servingGrams = round2(entry.servingGrams),
                kcalPer100g = round1((entry.kcal * factor).coerceIn(0.0, 1000.0)),
                proteinPer100g = round1((entry.proteinG * factor).coerceIn(0.0, 100.0)),
                carbsPer100g = round1((entry.carbsG * factor).coerceIn(0.0, 100.0)),
                fatPer100g = round1((entry.fatG * factor).coerceIn(0.0, 100.0)),
                fiberPer100g = round1((entry.fiberG * factor).coerceIn(0.0, 100.0)),
                sourceType = FoodSourceType.fromKey(entry.sourceType).key
            )
        }
        val mealId = newId("sm")
        val payload = hashMapOf<String, Any?>(
            "userId" to userId,
            "name" to cleanName,
            "defaultCategory" to defaultCategory.key,
            "items" to items.map { item ->
                mapOf(
                    "foodId" to item.foodId,
                    "foodName" to item.foodName,
                    "servingGrams" to item.servingGrams,
                    "kcalPer100g" to item.kcalPer100g,
                    "proteinPer100g" to item.proteinPer100g,
                    "carbsPer100g" to item.carbsPer100g,
                    "fatPer100g" to item.fatPer100g,
                    "fiberPer100g" to item.fiberPer100g,
                    "sourceType" to item.sourceType
                )
            },
            "totalKcal" to round1(entries.sumOf { it.kcal }).coerceIn(0.0, 30000.0),
            "totalProteinG" to round1(entries.sumOf { it.proteinG }).coerceIn(0.0, 2000.0),
            "totalCarbsG" to round1(entries.sumOf { it.carbsG }).coerceIn(0.0, 3000.0),
            "totalFatG" to round1(entries.sumOf { it.fatG }).coerceIn(0.0, 2000.0),
            "totalFiberG" to round1(entries.sumOf { it.fiberG }).coerceIn(0.0, 1000.0),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        savedMealsCol(userId).document(mealId).set(payload)
    }

    suspend fun applySavedMeal(
        userId: String,
        template: SavedMealTemplate,
        targetDateKey: String,
        targetCategory: MealCategory,
        currentEntriesForDate: List<MealFoodEntry>,
        currentSummary: DailyNutritionSummary?
    ): Result<Int> = runCatching {
        val entries = template.items.map { item ->
            val factor = (item.servingGrams.coerceAtLeast(0.5)) / 100.0
            MealFoodEntry(
                foodId = item.foodId,
                foodName = item.foodName,
                servingGrams = item.servingGrams,
                kcal = item.kcalPer100g * factor,
                proteinG = item.proteinPer100g * factor,
                carbsG = item.carbsPer100g * factor,
                fatG = item.fatPer100g * factor,
                fiberG = item.fiberPer100g * factor,
                sourceType = item.sourceType
            )
        }
        addBatchEntries(userId, targetDateKey, targetCategory, entries, currentEntriesForDate, currentSummary).getOrThrow()
    }

    suspend fun deleteSavedMeal(userId: String, mealId: String): Result<Unit> = runCatching {
        savedMealsCol(userId).document(mealId).delete()
    }

    // --- Nutrition Preferences & Targets ---

    suspend fun savePreferences(
        userId: String,
        targetKcal: Long,
        targetProteinG: Long,
        targetCarbsG: Long,
        targetFatG: Long,
        targetFiberG: Long,
        targetWaterMl: Long,
        dietaryPreferences: List<String>,
        foodAllergies: String,
        mealPreferences: String,
        hasExistingDoc: Boolean
    ): Result<Unit> = runCatching {
        val docRef = preferencesDoc(userId)
        val safeKcal = targetKcal.coerceIn(1200L, 8000L)
        val safeP = targetProteinG.coerceIn(30L, 500L)
        val safeC = targetCarbsG.coerceIn(30L, 1000L)
        val safeF = targetFatG.coerceIn(20L, 350L)
        val safeFi = targetFiberG.coerceIn(10L, 120L)
        val safeWater = targetWaterMl.coerceIn(1000L, 10000L)
        val safeDiets = dietaryPreferences.distinct().take(8)
        val safeAllergies = foodAllergies.trim().take(300)
        val safeMealPrefs = mealPreferences.trim().take(300)

        val existsOnCache = hasExistingDoc || runCatching {
            docRef.get(Source.CACHE).await().exists()
        }.getOrDefault(false)

        if (!existsOnCache) {
            docRef.set(
                hashMapOf<String, Any?>(
                    "userId" to userId,
                    "targetKcal" to safeKcal,
                    "targetProteinG" to safeP,
                    "targetCarbsG" to safeC,
                    "targetFatG" to safeF,
                    "targetFiberG" to safeFi,
                    "targetWaterMl" to safeWater,
                    "dietaryPreferences" to safeDiets,
                    "foodAllergies" to safeAllergies,
                    "mealPreferences" to safeMealPrefs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            docRef.update(
                mapOf(
                    "targetKcal" to safeKcal,
                    "targetProteinG" to safeP,
                    "targetCarbsG" to safeC,
                    "targetFatG" to safeF,
                    "targetFiberG" to safeFi,
                    "targetWaterMl" to safeWater,
                    "dietaryPreferences" to safeDiets,
                    "foodAllergies" to safeAllergies,
                    "mealPreferences" to safeMealPrefs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }

    private companion object {
        val DATE_KEY_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

        fun newId(prefix: String): String =
            "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

        fun sanitizeId(raw: String): String =
            raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { newId("id") }

        fun round1(value: Double): Double = kotlin.math.round(value * 10.0) / 10.0
        fun round2(value: Double): Double = kotlin.math.round(value * 100.0) / 100.0
    }
}
