package com.example.ui.viewmodel

import android.util.Log
import com.example.core.UiState
import com.example.data.analysis.RecoveryEngine
import com.example.data.analysis.RecoverySnapshot
import com.example.data.model.DailyReadinessEntry
import com.example.data.model.SleepDataSource
import com.example.data.model.WorkoutSession
import com.example.data.repository.ReadinessRepository
import com.example.integrations.huaweihealth.HuaweiHealthConnector
import com.example.integrations.huaweihealth.HuaweiSyncResult
import com.example.integrations.huaweihealth.UnconfiguredHuaweiHealthConnector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "RecoveryController"

class RecoveryController(
    private val scope: CoroutineScope,
    private val readinessRepository: ReadinessRepository,
    private val userId: String,
    private val workoutsFlow: StateFlow<UiState<List<WorkoutSession>>>,
    private val emitEvent: (String) -> Unit,
    private val huaweiConnector: HuaweiHealthConnector = UnconfiguredHuaweiHealthConnector()
) {
    val readinessLogsState: StateFlow<UiState<List<DailyReadinessEntry>>> =
        readinessRepository.observeReadinessLogs(userId)
            .map<List<DailyReadinessEntry>, UiState<List<DailyReadinessEntry>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Readiness stream error", error)
                emit(UiState.Error(error.message ?: "Hazırlık kayıtları yüklenemedi."))
            }
            .stateIn(scope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val snapshot: StateFlow<RecoverySnapshot> = combine(
        workoutsFlow,
        readinessLogsState
    ) { wState, rState ->
        val workouts = (wState as? UiState.Success)?.data.orEmpty()
        val logs = (rState as? UiState.Success)?.data.orEmpty()
        RecoveryEngine.calculate(workouts, logs)
    }.stateIn(
        scope,
        SharingStarted.WhileSubscribed(5_000L),
        RecoveryEngine.calculate(emptyList(), emptyList())
    )

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _huaweiSleepNotice = MutableStateFlow<String?>(null)
    val huaweiSleepNotice: StateFlow<String?> = _huaweiSleepNotice.asStateFlow()

    fun saveReadinessEntry(
        dateKey: String,
        sleepHours: Double?,
        fatigueLevel: Int?,
        sorenessLevel: Int?,
        energyLevel: Int?,
        soreMuscles: List<String>,
        notes: String,
        onSaved: () -> Unit = {}
    ) {
        scope.launch {
            _isSaving.value = true
            readinessRepository.upsertReadinessEntry(
                userId = userId,
                dateKey = dateKey,
                sleepHours = sleepHours,
                sleepSource = SleepDataSource.MANUAL,
                fatigueLevel = fatigueLevel,
                sorenessLevel = sorenessLevel,
                energyLevel = energyLevel,
                soreMuscles = soreMuscles,
                notes = notes
            ).onSuccess {
                emitEvent("Günlük hazırlık ve uyku kaydı kaydedildi.")
                onSaved()
            }.onFailure { err ->
                emitEvent(err.message ?: "Kayıt sırasında hata oluştu.")
            }
            _isSaving.value = false
        }
    }

    fun deleteReadinessEntry(dateKey: String) {
        scope.launch {
            readinessRepository.deleteReadinessEntry(userId, dateKey)
                .onSuccess { emitEvent("Kayıt silindi.") }
                .onFailure { emitEvent(it.message ?: "Kayıt silinemedi.") }
        }
    }

    fun attemptHuaweiSleepSync() {
        scope.launch {
            val message = when (val res = huaweiConnector.fetchSleepRecords(days = 7)) {
                is HuaweiSyncResult.ApprovalRequired -> res.messageTr
                is HuaweiSyncResult.SdkUnavailable -> res.messageTr
                is HuaweiSyncResult.PermissionDenied -> "Huawei Health uyku okuma izni gerekli."
                is HuaweiSyncResult.Error -> res.messageTr
            }
            _huaweiSleepNotice.value = message
            emitEvent(message)
        }
    }

    fun dismissHuaweiSleepNotice() {
        _huaweiSleepNotice.value = null
    }
}
