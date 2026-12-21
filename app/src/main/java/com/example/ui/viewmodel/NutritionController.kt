package com.example.ui.viewmodel

import android.util.Log
import com.example.core.UiState
import com.example.core.mapFirestoreErrorToTurkish
import com.example.data.analysis.NutritionAiService
import com.example.data.analysis.NutritionAnalyticsEngine
import com.example.data.analysis.NutritionAnalyticsSnapshot
import com.example.data.analysis.RecoverySnapshot
import com.example.data.model.CustomFoodDoc
import com.example.data.model.DailyNutritionSummary
import com.example.data.model.FoodDatabaseCatalog
import com.example.data.model.FoodItem
import com.example.data.model.FoodSourceType
import com.example.data.model.MealCategory
import com.example.data.model.MealFoodEntry
import com.example.data.model.NutritionCoachMessage
import com.example.data.model.NutritionPreferences
import com.example.data.model.SavedMealTemplate
import com.example.data.model.WorkoutSession
import com.example.data.repository.NutritionRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class NutritionController(
    private val scope: CoroutineScope,
    private val repository: NutritionRepository,
    private val aiService: NutritionAiService,
    private val userId: String,
    workoutsFlow: StateFlow<UiState<List<WorkoutSession>>>,
    recoveryFlow: StateFlow<RecoverySnapshot>,
    private val emitEvent: (String) -> Unit
) {
    private val _selectedDateKey = MutableStateFlow(NutritionAnalyticsEngine.todayKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _coachMessages = MutableStateFlow<List<NutritionCoachMessage>>(emptyList())
    val coachMessages: StateFlow<List<NutritionCoachMessage>> = _coachMessages.asStateFlow()

    private val _isCoachLoading = MutableStateFlow(false)
    val isCoachLoading: StateFlow<Boolean> = _isCoachLoading.asStateFlow()

    val entriesForDateState: StateFlow<UiState<List<MealFoodEntry>>> =
        _selectedDateKey
            .flatMapLatest { dateKey ->
                repository.observeEntriesForDate(userId, dateKey)
                    .map<List<MealFoodEntry>, UiState<List<MealFoodEntry>>> { UiState.Success(it) }
                    .catch { emit(mapStreamError("öğünler", it)) }
            }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val recentEntries: StateFlow<List<MealFoodEntry>> =
        repository.observeRecentEntries(userId)
            .catch { Log.w(TAG, "recentEntries error", it); emit(emptyList()) }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dailySummaries: StateFlow<List<DailyNutritionSummary>> =
        repository.observeDailySummaries(userId)
            .catch { Log.w(TAG, "dailySummaries error", it); emit(emptyList()) }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val customFoods: StateFlow<List<CustomFoodDoc>> =
        repository.observeCustomFoods(userId)
            .catch { Log.w(TAG, "customFoods error", it); emit(emptyList()) }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val savedMeals: StateFlow<List<SavedMealTemplate>> =
        repository.observeSavedMeals(userId)
            .catch { Log.w(TAG, "savedMeals error", it); emit(emptyList()) }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val preferences: StateFlow<NutritionPreferences> =
        repository.observePreferences(userId)
            .catch { Log.w(TAG, "preferences error", it); emit(NutritionPreferences(userId = userId)) }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), NutritionPreferences(userId = userId))

    val allFoods: StateFlow<List<FoodItem>> =
        customFoods
            .map { customList ->
                customList.map { it.toFoodItem() } + FoodDatabaseCatalog.builtInFoods
            }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), FoodDatabaseCatalog.builtInFoods)

    val snapshot: StateFlow<NutritionAnalyticsSnapshot> =
        combine(
            _selectedDateKey,
            entriesForDateState,
            dailySummaries,
            preferences,
            combine(workoutsFlow, recoveryFlow) { w, r -> w to r }
        ) { dateKey, entriesState, summaries, prefs, (workoutsState, recoverySnap) ->
            val entries = (entriesState as? UiState.Success)?.data.orEmpty()
            val workouts = (workoutsState as? UiState.Success)?.data.orEmpty()
            NutritionAnalyticsEngine.calculate(
                selectedDateKey = dateKey,
                entriesForSelectedDate = entries,
                dailySummaries = summaries,
                preferences = prefs,
                workouts = workouts,
                recoverySnapshot = recoverySnap
            )
        }.stateIn(
            scope,
            SharingStarted.WhileSubscribed(5000L),
            NutritionAnalyticsEngine.calculate(
                selectedDateKey = _selectedDateKey.value,
                entriesForSelectedDate = emptyList(),
                dailySummaries = emptyList(),
                preferences = NutritionPreferences(userId = userId),
                workouts = emptyList(),
                recoverySnapshot = null
            )
        )

    private fun currentEntries(): List<MealFoodEntry> =
        (entriesForDateState.value as? UiState.Success)?.data.orEmpty()

    private fun currentSummary(): DailyNutritionSummary? =
        dailySummaries.value.firstOrNull { it.dateKey == _selectedDateKey.value }

    fun shiftDate(deltaDays: Int) {
        val next = NutritionAnalyticsEngine.shiftDateKey(_selectedDateKey.value, deltaDays)
        val today = NutritionAnalyticsEngine.todayKey()
        if (next <= today) {
            _selectedDateKey.value = next
        }
    }

    fun selectDate(dateKey: String) {
        if (dateKey <= NutritionAnalyticsEngine.todayKey()) {
            _selectedDateKey.value = dateKey
        }
    }

    fun addFoodEntry(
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
        clientRequestId: String = "req_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    ) {
        if (_isSaving.value) return
        val dateKey = _selectedDateKey.value
        scope.launch {
            _isSaving.value = true
            repository.addFoodEntry(
                userId = userId,
                dateKey = dateKey,
                mealCategory = mealCategory,
                foodId = foodId,
                foodName = foodName,
                servingGrams = servingGrams,
                kcal = kcal,
                proteinG = proteinG,
                carbsG = carbsG,
                fatG = fatG,
                fiberG = fiberG,
                sourceType = sourceType,
                notes = notes,
                clientRequestId = clientRequestId,
                currentEntriesForDate = currentEntries(),
                currentSummary = currentSummary()
            ).onSuccess { inserted ->
                if (inserted) emitEvent("${foodName.trim()} eklendi.")
                else emitEvent("Bu besin kaydı zaten eklendi.")
            }.onFailure {
                emitEvent(mapFirestoreErrorToTurkish(it))
            }
            _isSaving.value = false
        }
    }

    fun updateFoodEntry(
        entry: MealFoodEntry,
        mealCategory: MealCategory,
        servingGrams: Double,
        kcal: Double,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        fiberG: Double,
        notes: String
    ) {
        scope.launch {
            _isSaving.value = true
            repository.updateFoodEntry(
                userId = userId,
                entry = entry,
                mealCategory = mealCategory,
                servingGrams = servingGrams,
                kcal = kcal,
                proteinG = proteinG,
                carbsG = carbsG,
                fatG = fatG,
                fiberG = fiberG,
                notes = notes,
                currentEntriesForDate = currentEntries(),
                currentSummary = currentSummary()
            ).onSuccess {
                emitEvent("Besin kaydı güncellendi.")
            }.onFailure {
                emitEvent(mapFirestoreErrorToTurkish(it))
            }
            _isSaving.value = false
        }
    }

    fun deleteFoodEntry(entry: MealFoodEntry) {
        scope.launch {
            repository.deleteFoodEntry(
                userId = userId,
                entry = entry,
                currentEntriesForDate = currentEntries(),
                currentSummary = currentSummary()
            ).onSuccess {
                emitEvent("Besin kaydı silindi.")
            }.onFailure {
                emitEvent(mapFirestoreErrorToTurkish(it))
            }
        }
    }

    fun duplicatePreviousMeal(sourceDateKey: String, sourceCategory: MealCategory, targetCategory: MealCategory) {
        val toCopy = recentEntries.value.filter {
            it.dateKey == sourceDateKey && it.categoryEnum == sourceCategory
        }
        if (toCopy.isEmpty()) {
            emitEvent("Kopyalanacak öğün kaydı bulunamadı.")
            return
        }
        scope.launch {
            _isSaving.value = true
            repository.addBatchEntries(
                userId = userId,
                targetDateKey = _selectedDateKey.value,
                targetCategory = targetCategory,
                entriesToCopy = toCopy,
                currentEntriesForDate = currentEntries(),
                currentSummary = currentSummary()
            ).onSuccess { count ->
                emitEvent("$count besin ${targetCategory.labelTr} öğününe kopyalandı.")
            }.onFailure {
                emitEvent(mapFirestoreErrorToTurkish(it))
            }
            _isSaving.value = false
        }
    }

    fun addWater(amountMl: Int) {
        val dateKey = _selectedDateKey.value
        scope.launch {
            repository.addWaterLog(
                userId = userId,
                dateKey = dateKey,
                amountMl = amountMl,
                currentEntriesForDate = currentEntries(),
                currentSummary = currentSummary()
            ).onSuccess {
                emitEvent("+$amountMl ml su eklendi.")
            }.onFailure {
                emitEvent(mapFirestoreErrorToTurkish(it))
            }
        }
    }

    fun removeWaterLog(logId: String) {
        val dateKey = _selectedDateKey.value
        scope.launch {
            repository.removeWaterLog(
                userId = userId,
                dateKey = dateKey,
                logId = logId,
                currentEntriesForDate = currentEntries(),
                currentSummary = currentSummary()
            ).onSuccess {
                emitEvent("Su kaydı geri alındı.")
            }.onFailure {
                emitEvent(mapFirestoreErrorToTurkish(it))
            }
        }
    }

    fun addCustomFood(
        name: String,
        category: String,
        kcalPer100g: Double,
        proteinPer100g: Double,
        carbsPer100g: Double,
        fatPer100g: Double,
        fiberPer100g: Double,
        servingHintGrams: Double
    ) {
        scope.launch {
            _isSaving.value = true
            repository.addCustomFood(
                userId = userId,
                name = name,
                category = category,
                kcalPer100g = kcalPer100g,
                proteinPer100g = proteinPer100g,
                carbsPer100g = carbsPer100g,
                fatPer100g = fatPer100g,
                fiberPer100g = fiberPer100g,
                servingHintGrams = servingHintGrams
            ).onSuccess {
                emitEvent("Özel besin kaydedildi (Kullanıcı Tahmini).")
            }.onFailure {
                emitEvent(mapFirestoreErrorToTurkish(it))
            }
            _isSaving.value = false
        }
    }

    fun deleteCustomFood(foodId: String) {
        scope.launch {
            repository.deleteCustomFood(userId, foodId)
                .onSuccess { emitEvent("Özel besin silindi.") }
                .onFailure { emitEvent(mapFirestoreErrorToTurkish(it)) }
        }
    }

    fun saveMealTemplate(name: String, category: MealCategory, entries: List<MealFoodEntry>) {
        if (entries.isEmpty()) {
            emitEvent("Kaydetmek için öğünde en az bir besin olmalı.")
            return
        }
        scope.launch {
            _isSaving.value = true
            repository.saveMealTemplate(userId, name, category, entries)
                .onSuccess { emitEvent("Öğün şablonu kaydedildi.") }
                .onFailure { emitEvent(mapFirestoreErrorToTurkish(it)) }
            _isSaving.value = false
        }
    }

    fun applySavedMeal(template: SavedMealTemplate, targetCategory: MealCategory) {
        scope.launch {
            _isSaving.value = true
            repository.applySavedMeal(
                userId = userId,
                template = template,
                targetDateKey = _selectedDateKey.value,
                targetCategory = targetCategory,
                currentEntriesForDate = currentEntries(),
                currentSummary = currentSummary()
            ).onSuccess { count ->
                emitEvent("${template.name} ($count besin) eklendi.")
            }.onFailure {
                emitEvent(mapFirestoreErrorToTurkish(it))
            }
            _isSaving.value = false
        }
    }

    fun deleteSavedMeal(mealId: String) {
        scope.launch {
            repository.deleteSavedMeal(userId, mealId)
                .onSuccess { emitEvent("Kayıtlı öğün silindi.") }
                .onFailure { emitEvent(mapFirestoreErrorToTurkish(it)) }
        }
    }

    fun savePreferences(
        targetKcal: Long,
        targetProteinG: Long,
        targetCarbsG: Long,
        targetFatG: Long,
        targetFiberG: Long,
        targetWaterMl: Long,
        dietaryPreferences: List<String>,
        foodAllergies: String,
        mealPreferences: String
    ) {
        val hasExisting = preferences.value.createdAt != null
        scope.launch {
            _isSaving.value = true
            repository.savePreferences(
                userId = userId,
                targetKcal = targetKcal,
                targetProteinG = targetProteinG,
                targetCarbsG = targetCarbsG,
                targetFatG = targetFatG,
                targetFiberG = targetFiberG,
                targetWaterMl = targetWaterMl,
                dietaryPreferences = dietaryPreferences,
                foodAllergies = foodAllergies,
                mealPreferences = mealPreferences,
                hasExistingDoc = hasExisting
            ).onSuccess {
                emitEvent("Beslenme hedefleri ve tercihleri güncellendi.")
            }.onFailure {
                emitEvent(mapFirestoreErrorToTurkish(it))
            }
            _isSaving.value = false
        }
    }

    fun askNutritionCoach(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty() || _isCoachLoading.value) return
        val userMsg = NutritionCoachMessage(
            id = "u_${UUID.randomUUID().toString().take(8)}",
            isUser = true,
            text = trimmed
        )
        _coachMessages.update { it + userMsg }
        _isCoachLoading.value = true
        val snap = snapshot.value
        val prefs = preferences.value
        scope.launch {
            runCatching {
                aiService.askAssistant(trimmed, snap, prefs)
            }.onSuccess { answer ->
                _coachMessages.update {
                    it + NutritionCoachMessage(
                        id = "a_${UUID.randomUUID().toString().take(8)}",
                        isUser = false,
                        text = answer
                    )
                }
            }.onFailure { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Nutrition AI failed", error)
                val msg = error.message?.takeIf { it.isNotBlank() && it.length < 180 }
                    ?: "Beslenme asistanı şu anda yanıt veremiyor. Lütfen biraz sonra tekrar deneyin."
                _coachMessages.update {
                    it + NutritionCoachMessage(
                        id = "e_${UUID.randomUUID().toString().take(8)}",
                        isUser = false,
                        text = msg
                    )
                }
            }
            _isCoachLoading.value = false
        }
    }

    fun clearCoachHistory() {
        _coachMessages.value = emptyList()
    }

    private fun mapStreamError(label: String, error: Throwable): UiState.Error {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        Log.w(TAG, "Nutrition stream error ($label)", fsError ?: error)
        return UiState.Error(mapFirestoreErrorToTurkish(fsError ?: error))
    }

    private companion object {
        const val TAG = "NutritionController"
    }
}
