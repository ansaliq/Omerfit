package com.example.ui.viewmodel

import android.util.Log
import com.example.core.UiState
import com.example.data.analysis.AiCoachService
import com.example.data.analysis.WorkoutAnalyticsEngine
import com.example.data.analysis.WorkoutAnalyticsSnapshot
import com.example.data.model.AiCoachReport
import com.example.data.model.AiReportUiState
import com.example.data.model.SmartReportType
import com.example.data.model.WorkoutSession
import com.example.data.repository.AiReportRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "AiAnalysisController"

class AiAnalysisController(
    private val scope: CoroutineScope,
    private val currentUserId: String,
    private val reportRepository: AiReportRepository,
    private val aiCoachService: AiCoachService,
    workoutsState: StateFlow<UiState<List<WorkoutSession>>>,
    private val currentUnit: StateFlow<String>
) {
    val analyticsSnapshot: StateFlow<WorkoutAnalyticsSnapshot> =
        workoutsState
            .map { state ->
                if (state is UiState.Success) WorkoutAnalyticsEngine.compute(state.data)
                else WorkoutAnalyticsSnapshot()
            }
            .stateIn(
                scope = scope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = WorkoutAnalyticsSnapshot()
            )

    private val cachedReports: StateFlow<Map<SmartReportType, AiCoachReport>> =
        reportRepository.observeReports(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Cached AI reports stream error", error)
                emit(emptyMap())
            }
            .stateIn(
                scope = scope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyMap()
            )

    private val _selectedReportType = MutableStateFlow(SmartReportType.WEEKLY)
    val selectedReportType: StateFlow<SmartReportType> = _selectedReportType.asStateFlow()

    private val _runtimeStates = MutableStateFlow<Map<SmartReportType, AiReportUiState>>(emptyMap())

    val activeReportState: StateFlow<AiReportUiState> =
        combine(
            _selectedReportType,
            _runtimeStates,
            cachedReports,
            analyticsSnapshot
        ) { type, runtimeMap, cacheMap, snapshot ->
            val runtime = runtimeMap[type]
            if (runtime is AiReportUiState.Loading || runtime is AiReportUiState.Error) {
                return@combine runtime
            }
            if (runtime is AiReportUiState.Success) {
                val isStale = runtime.report.dataFingerprint != snapshot.dataFingerprint
                return@combine runtime.copy(isStale = isStale)
            }
            val cached = cacheMap[type]
            if (cached != null) {
                AiReportUiState.Success(
                    report = cached,
                    fromCache = true,
                    isStale = cached.dataFingerprint != snapshot.dataFingerprint
                )
            } else {
                AiReportUiState.Idle
            }
        }.stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AiReportUiState.Idle
        )

    fun selectReportType(type: SmartReportType) {
        _selectedReportType.value = type
    }

    fun generateReport(type: SmartReportType = _selectedReportType.value, forceRefresh: Boolean = false) {
        val snapshot = analyticsSnapshot.value
        if (!forceRefresh) {
            val cached = cachedReports.value[type]
            if (cached != null && cached.dataFingerprint == snapshot.dataFingerprint) {
                _runtimeStates.update {
                    it + (type to AiReportUiState.Success(cached, fromCache = true, isStale = false))
                }
                return
            }
        }

        if (_runtimeStates.value[type] is AiReportUiState.Loading) return

        scope.launch {
            _runtimeStates.update {
                it + (type to AiReportUiState.Loading("${type.titleTr} hazırlanıyor..."))
            }
            try {
                val generated = aiCoachService.generateReport(
                    userId = currentUserId,
                    reportType = type,
                    snapshot = snapshot,
                    preferredUnit = currentUnit.value
                )
                // Persist report to Firestore cache isolated under current user
                reportRepository.saveReport(currentUserId, generated)
                    .onFailure { saveError ->
                        Log.w(TAG, "Failed to cache AI report in Firestore: ${saveError.message}")
                    }

                _runtimeStates.update {
                    it + (type to AiReportUiState.Success(generated, fromCache = false, isStale = false))
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI coach timed out for $type", e)
                _runtimeStates.update {
                    it + (type to AiReportUiState.Error("AI koç yanıt süresi doldu. Lütfen internet bağlantınızı kontrol edip tekrar deneyin."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI coach failed for $type", e)
                val rawMessage = e.localizedMessage.orEmpty()
                val friendlyMessage = when {
                    rawMessage.contains("app check", ignoreCase = true) || rawMessage.contains("403") ->
                        "Güvenlik doğrulaması (App Check) başarısız oldu: $rawMessage"
                    rawMessage.contains("quota", ignoreCase = true) || rawMessage.contains("429") ->
                        "AI analiz kotası geçici olarak doldu. Lütfen kısa süre sonra tekrar deneyin."
                    rawMessage.isNotBlank() -> rawMessage
                    else -> "AI analizi oluşturulurken bir hata oluştu. Lütfen tekrar deneyin."
                }
                _runtimeStates.update {
                    it + (type to AiReportUiState.Error(friendlyMessage))
                }
            }
        }
    }

    fun clearError(type: SmartReportType = _selectedReportType.value) {
        _runtimeStates.update { current ->
            if (current[type] is AiReportUiState.Error) current - type else current
        }
    }
}
