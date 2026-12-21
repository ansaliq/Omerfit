package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import com.example.core.MealPhotoHelper
import com.example.core.UiState
import com.example.core.mapFirestoreErrorToTurkish
import com.example.data.analysis.MealPhotoAiService
import com.example.data.model.AiConfidenceLevel
import com.example.data.model.AiMealAnalysisDraft
import com.example.data.model.AiMealFoodItem
import com.example.data.model.AiMealHistoryRecord
import com.example.data.model.AiMealUiState
import com.example.data.model.DailyNutritionSummary
import com.example.data.model.MealCategory
import com.example.data.model.MealFoodEntry
import com.example.data.repository.AiMealRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AiMealController(
    private val scope: CoroutineScope,
    private val repository: AiMealRepository,
    private val aiService: MealPhotoAiService,
    private val userId: String,
    private val selectedDateKeyProvider: () -> String,
    private val currentEntriesProvider: () -> List<MealFoodEntry>,
    private val currentSummaryProvider: () -> DailyNutritionSummary?,
    private val emitEvent: (String) -> Unit
) {
    private val _uiState = MutableStateFlow<AiMealUiState>(AiMealUiState.Idle)
    val uiState: StateFlow<AiMealUiState> = _uiState.asStateFlow()

    private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
    val previewBitmap: StateFlow<Bitmap?> = _previewBitmap.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _keepPhotoLocally = MutableStateFlow(false)
    val keepPhotoLocally: StateFlow<Boolean> = _keepPhotoLocally.asStateFlow()

    val history: StateFlow<List<AiMealHistoryRecord>> =
        repository.observeHistory(userId)
            .catch { Log.w(TAG, "AI meal history stream error", it); emit(emptyList()) }
            .stateIn(scope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    fun setKeepPhotoLocally(keep: Boolean) {
        _keepPhotoLocally.value = keep
    }

    fun selectPhotoUri(context: Context, uri: Uri) {
        scope.launch {
            val bmp = MealPhotoHelper.loadCompressedBitmap(context, uri)
            if (bmp == null) {
                _uiState.value = AiMealUiState.Error("Fotoğraf okunamadı. Lütfen başka bir görsel seçin.")
                return@launch
            }
            _previewBitmap.value = bmp
            _uiState.value = AiMealUiState.Idle
        }
    }

    fun analyzeCurrentPhoto() {
        val bmp = _previewBitmap.value ?: run {
            emitEvent("Önce bir yemek fotoğrafı çekin veya galeriden seçin.")
            return
        }
        _uiState.value = AiMealUiState.Analyzing
        scope.launch {
            try {
                val draft = aiService.analyzeMealPhoto(bmp)
                _uiState.value = AiMealUiState.Review(draft)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Meal photo analysis timed out", e)
                _uiState.value = AiMealUiState.Error("Analiz zaman aşımına uğradı. Lütfen tekrar deneyin.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Meal photo analysis failed", e)
                _uiState.value = AiMealUiState.Error(
                    e.message?.takeIf { it.isNotBlank() && it.length < 200 }
                        ?: "Yemek fotoğrafı analiz edilemedi. Bağlantınızı kontrol edip tekrar deneyin."
                )
            }
        }
    }

    fun updateDraftTitle(newTitle: String) {
        val current = (_uiState.value as? AiMealUiState.Review)?.draft ?: return
        _uiState.value = AiMealUiState.Review(current.copy(mealTitle = newTitle.take(120)))
    }

    fun updateDraftItem(updated: AiMealFoodItem) {
        val current = (_uiState.value as? AiMealUiState.Review)?.draft ?: return
        _uiState.value = AiMealUiState.Review(
            current.copy(
                items = current.items.map { if (it.id == updated.id) updated else it },
                isPhotoUnreliable = false
            )
        )
    }

    fun addManualItemToDraft(item: AiMealFoodItem) {
        val current = (_uiState.value as? AiMealUiState.Review)?.draft ?: return
        _uiState.value = AiMealUiState.Review(
            current.copy(
                items = current.items + item,
                isPhotoUnreliable = false
            )
        )
    }

    fun removeDraftItem(itemId: String) {
        val current = (_uiState.value as? AiMealUiState.Review)?.draft ?: return
        _uiState.value = AiMealUiState.Review(
            current.copy(items = current.items.filterNot { it.id == itemId })
        )
    }

    fun startFreshAnalysis() {
        _previewBitmap.value = null
        _uiState.value = AiMealUiState.Idle
    }

    fun saveConfirmedMeal(
        context: Context,
        category: MealCategory,
        onSaved: () -> Unit
    ) {
        val draft = (_uiState.value as? AiMealUiState.Review)?.draft ?: return
        if (_isSaving.value) return
        val validItems = draft.items.filter { it.name.isNotBlank() && it.estimatedGrams > 0.0 }
        if (validItems.isEmpty()) {
            emitEvent("Kaydetmek için en az bir geçerli besin ekleyin.")
            return
        }
        val dateKey = selectedDateKeyProvider()
        val existingIds = history.value.map { it.id }.toSet()

        scope.launch {
            _isSaving.value = true
            var savedPhotoKey = ""
            var hasPhoto = false
            val bmp = _previewBitmap.value
            if (_keepPhotoLocally.value && bmp != null) {
                savedPhotoKey = draft.submissionId
                hasPhoto = MealPhotoHelper.saveOptionalLocalPhoto(context, bmp, savedPhotoKey)
            }

            repository.saveConfirmedAiMeal(
                userId = userId,
                dateKey = dateKey,
                mealCategory = category,
                draft = draft.copy(items = validItems),
                hasLocalPhoto = hasPhoto,
                localPhotoKey = if (hasPhoto) savedPhotoKey else "",
                existingEntriesForDate = currentEntriesProvider(),
                existingSummary = currentSummaryProvider(),
                existingHistoryIds = existingIds
            ).onSuccess { inserted ->
                if (inserted) {
                    emitEvent("${draft.mealTitle} ${category.labelTr} öğününe kaydedildi.")
                    _previewBitmap.value = null
                    _uiState.value = AiMealUiState.Idle
                    onSaved()
                } else {
                    emitEvent("Bu öğün zaten kaydedildi (tekrar engellendi).")
                }
            }.onFailure {
                emitEvent(mapFirestoreErrorToTurkish(it))
            }
            _isSaving.value = false
        }
    }

    fun reuseHistoryMeal(record: AiMealHistoryRecord, targetCategory: MealCategory) {
        val dateKey = selectedDateKeyProvider()
        scope.launch {
            _isSaving.value = true
            repository.reuseHistoryMeal(
                userId = userId,
                record = record,
                targetDateKey = dateKey,
                targetCategory = targetCategory,
                existingEntriesForDate = currentEntriesProvider(),
                existingSummary = currentSummaryProvider()
            ).onSuccess { count ->
                emitEvent("${record.mealTitle} ($count besin) ${targetCategory.labelTr} öğününe eklendi.")
            }.onFailure {
                emitEvent(mapFirestoreErrorToTurkish(it))
            }
            _isSaving.value = false
        }
    }

    fun deleteHistoryRecord(context: Context, record: AiMealHistoryRecord) {
        scope.launch {
            if (record.hasLocalPhoto && record.localPhotoKey.isNotBlank()) {
                MealPhotoHelper.deleteSavedLocalPhoto(context, record.localPhotoKey)
            }
            repository.deleteHistoryRecord(userId, record.id)
                .onSuccess { emitEvent("AI yemek analizi kaydı silindi.") }
                .onFailure { emitEvent(mapFirestoreErrorToTurkish(it)) }
        }
    }

    fun createEmptyManualDraft(): AiMealAnalysisDraft = AiMealAnalysisDraft(
        mealTitle = "Manuel Öğün",
        summaryNote = "Manuel olarak eklenen besin kalemleri",
        transparencyNote = "Tüm değerler kullanıcı tarafından girilen tahmini değerlerdir.",
        overallConfidence = AiConfidenceLevel.MEDIUM,
        items = emptyList(),
        isPhotoUnreliable = false,
        sourceModel = "manual"
    )

    private companion object {
        const val TAG = "AiMealController"
    }
}
