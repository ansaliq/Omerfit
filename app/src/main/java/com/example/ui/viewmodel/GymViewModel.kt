package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.GymFormatters
import com.example.core.UiState
import com.example.core.mapFirestoreErrorToTurkish
import com.example.data.model.ActiveExerciseDraft
import com.example.data.model.ActiveSetDraft
import com.example.data.model.ActiveWorkoutDraft
import com.example.data.model.BodyMeasurement
import com.example.data.model.CustomExercise
import com.example.data.model.DraftSyncState
import com.example.data.model.ExerciseCatalog
import com.example.data.model.ExerciseCatalogItem
import com.example.data.model.ExerciseHistoryPoint
import com.example.data.model.ExerciseSet
import com.example.data.model.MuscleGroup
import com.example.data.model.NewRecordAchievement
import com.example.data.model.PersonalRecord
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutSession
import com.example.data.model.WorkoutTemplate
import com.example.data.repository.GymRepository
import com.example.integrations.huaweihealth.HuaweiHealthDataScope
import com.example.integrations.huaweihealth.HuaweiHealthRepository
import com.example.integrations.huaweihealth.HuaweiHealthState
import com.example.integrations.huaweihealth.HuaweiSdkDiagnostics
import com.example.integrations.huaweihealth.HuaweiSyncResult
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class RestTimerState(
    val running: Boolean = false,
    val totalSeconds: Int = 90,
    val remainingSeconds: Int = 90,
    val label: String = "Dinlenme"
)

data class MonthlyVolumeBucket(
    val label: String,
    val volumeKg: Double,
    val workoutCount: Int,
    val isCurrentMonth: Boolean = false
)

data class DashboardSummary(
    val todayWorkoutCount: Int = 0,
    val todaySets: Int = 0,
    val todayVolumeKg: Double = 0.0,
    val todayDurationSeconds: Long = 0L,
    val weeklyWorkoutCount: Int = 0,
    val weeklyVolumeKg: Double = 0.0,
    val weeklyDurationSeconds: Long = 0L,
    val previousWeeklyVolumeKg: Double = 0.0,
    val weeklyDayCounts: List<Int> = List(7) { 0 },
    val weeklyDayVolumes: List<Double> = List(7) { 0.0 },
    val monthlyWorkoutCount: Int = 0,
    val monthlyVolumeKg: Double = 0.0,
    val monthlyDurationSeconds: Long = 0L,
    val previousMonthlyVolumeKg: Double = 0.0,
    val monthlyBars: List<MonthlyVolumeBucket> = emptyList(),
    val totalWorkouts: Int = 0,
    val totalTrainingSeconds: Long = 0L,
    val totalVolumeKg: Double = 0.0
)

class GymViewModel(
    private val gymRepository: GymRepository,
    private val huaweiRepository: HuaweiHealthRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _restCompletedTick = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val restCompletedTick: SharedFlow<Unit> = _restCompletedTick.asSharedFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _activeWorkout = MutableStateFlow<ActiveWorkoutDraft?>(null)
    val activeWorkout: StateFlow<ActiveWorkoutDraft?> = _activeWorkout.asStateFlow()

    private val _draftSyncState = MutableStateFlow(DraftSyncState.IDLE)
    val draftSyncState: StateFlow<DraftSyncState> = _draftSyncState.asStateFlow()

    private val _isRestoringDraft = MutableStateFlow(true)
    val isRestoringDraft: StateFlow<Boolean> = _isRestoringDraft.asStateFlow()

    private val _latestAchievements = MutableStateFlow<List<NewRecordAchievement>>(emptyList())
    val latestAchievements: StateFlow<List<NewRecordAchievement>> = _latestAchievements.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0L)
    val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private val _restTimer = MutableStateFlow(RestTimerState())
    val restTimer: StateFlow<RestTimerState> = _restTimer.asStateFlow()

    private val _huaweiSyncMessage = MutableStateFlow<String?>(null)
    val huaweiSyncMessage: StateFlow<String?> = _huaweiSyncMessage.asStateFlow()

    private val _huaweiDiagnostics = MutableStateFlow<HuaweiSdkDiagnostics?>(null)
    val huaweiDiagnostics: StateFlow<HuaweiSdkDiagnostics?> = _huaweiDiagnostics.asStateFlow()

    private var elapsedJob: Job? = null
    private var restJob: Job? = null
    private var draftSaveJob: Job? = null
    private var activeDraftMutationSeq = 0L

    init {
        viewModelScope.launch {
            gymRepository.ensureUserProfileExists(currentUserId)
                .onFailure { error ->
                    Log.w(TAG, "Profile bootstrap failed: ${error.message}")
                }
        }
        viewModelScope.launch {
            gymRepository.loadActiveWorkoutDraft(currentUserId)
                .onSuccess { restored ->
                    if (restored != null && _activeWorkout.value == null) {
                        _activeWorkout.value = restored
                        _draftSyncState.value = DraftSyncState.SAVED
                        startElapsedTimer(restored.startTimeMillis)
                        val name = restored.title.ifBlank { "Özel Antrenman" }
                        _events.tryEmit("Yarım kalan antrenmanınız geri yüklendi: $name")
                    }
                }
                .onFailure { error ->
                    Log.w(TAG, "Draft restore failed: ${error.message}")
                }
            _isRestoringDraft.value = false
        }
    }

    // --- Firestore Real-Time StateFlows with Two-Tier CancellationException Unwrapping ---

    val profileState: StateFlow<UiState<UserProfile?>> =
        gymRepository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error -> handleStreamError("profil", error) { emit(it) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val workoutsState: StateFlow<UiState<List<WorkoutSession>>> =
        gymRepository.observeWorkouts(currentUserId)
            .map<List<WorkoutSession>, UiState<List<WorkoutSession>>> { UiState.Success(it) }
            .catch { error -> handleStreamError("antrenmanlar", error) { emit(it) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val recordsState: StateFlow<UiState<List<PersonalRecord>>> =
        gymRepository.observePersonalRecords(currentUserId)
            .map<List<PersonalRecord>, UiState<List<PersonalRecord>>> { UiState.Success(it) }
            .catch { error -> handleStreamError("rekorlar", error) { emit(it) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val measurementsState: StateFlow<UiState<List<BodyMeasurement>>> =
        gymRepository.observeMeasurements(currentUserId)
            .map<List<BodyMeasurement>, UiState<List<BodyMeasurement>>> { UiState.Success(it) }
            .catch { error -> handleStreamError("ölçümler", error) { emit(it) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val customExercisesState: StateFlow<UiState<List<CustomExercise>>> =
        gymRepository.observeCustomExercises(currentUserId)
            .map<List<CustomExercise>, UiState<List<CustomExercise>>> { UiState.Success(it) }
            .catch { error -> handleStreamError("özel egzersizler", error) { emit(it) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val huaweiState: StateFlow<UiState<HuaweiHealthState>> =
        huaweiRepository.observeState(currentUserId)
            .map<HuaweiHealthState, UiState<HuaweiHealthState>> { UiState.Success(it) }
            .catch { error -> handleStreamError("Huawei Health", error) { emit(it) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val allExercises: StateFlow<List<ExerciseCatalogItem>> =
        customExercisesState
            .map { state ->
                val customItems = if (state is UiState.Success) {
                    state.data.map { ce ->
                        ExerciseCatalogItem(
                            id = ce.id,
                            name = ce.name,
                            muscleGroup = MuscleGroup.fromKey(ce.muscleGroup),
                            equipment = ce.equipment.ifBlank { "Özel Ekipman" },
                            targetMuscles = MuscleGroup.fromKey(ce.muscleGroup).descriptionTr,
                            description = ce.description.ifBlank { "Kullanıcı tarafından eklenen özel egzersiz." },
                            formTips = "Set boyunca kontrollü tempo ve doğru nefes ritmi uygulayın.",
                            custom = true
                        )
                    }
                } else emptyList()
                customItems + ExerciseCatalog.builtInExercises
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                ExerciseCatalog.builtInExercises
            )

    val dashboardSummary: StateFlow<DashboardSummary> =
        workoutsState
            .map { state ->
                if (state is UiState.Success) computeDashboardSummary(state.data)
                else DashboardSummary()
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DashboardSummary())

    val currentUnit: StateFlow<String> =
        profileState
            .map { (it as? UiState.Success)?.data?.preferredUnit ?: "kg" }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), "kg")

    val defaultRestSeconds: StateFlow<Int> =
        profileState
            .map { ((it as? UiState.Success)?.data?.defaultRestSeconds ?: 90L).toInt().coerceIn(15, 600) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 90)

    val activeWorkoutPreviewCount: StateFlow<Int> =
        combine(activeWorkout, elapsedSeconds) { draft, _ -> draft?.exercises?.size ?: 0 }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    val latestSetsByExercise: StateFlow<Map<String, List<ExerciseSet>>> =
        workoutsState
            .map { state ->
                if (state !is UiState.Success) emptyMap()
                else {
                    val sorted = state.data.sortedByDescending {
                        (it.completedAt ?: it.createdAt)?.toDate()?.time ?: 0L
                    }
                    val map = mutableMapOf<String, List<ExerciseSet>>()
                    for (workout in sorted) {
                        for (ex in workout.exercises) {
                            if (ex.exerciseId !in map) {
                                val completed = ex.sets.filter { it.completed }
                                if (completed.isNotEmpty()) {
                                    map[ex.exerciseId] = completed
                                }
                            }
                        }
                    }
                    map.toMap()
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    val recentPersonalRecords: StateFlow<List<PersonalRecord>> =
        recordsState
            .map { state ->
                if (state !is UiState.Success) emptyList()
                else state.data
                    .sortedByDescending { (it.achievedAt ?: it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L }
                    .take(5)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private suspend fun handleStreamError(
        label: String,
        error: Throwable,
        emitError: suspend (UiState.Error) -> Unit
    ) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val root = fsError ?: error
        Log.w(TAG, "Stream error ($label)", root)
        emitError(UiState.Error(mapFirestoreErrorToTurkish(root)))
    }

    private fun computeDashboardSummary(workouts: List<WorkoutSession>): DashboardSummary {
        val today = java.util.Date()
        val weekStart = GymFormatters.startOfCurrentWeek()
        val prevWeekStart = java.util.Calendar.getInstance().apply {
            time = weekStart
            add(java.util.Calendar.DAY_OF_YEAR, -7)
        }.time
        val cal = java.util.Calendar.getInstance()
        val currentYear = cal.get(java.util.Calendar.YEAR)
        val currentMonth = cal.get(java.util.Calendar.MONTH)

        val monthLabelsTr = listOf("Oca", "Şub", "Mar", "Nis", "May", "Haz", "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara")
        val monthKeys = (5 downTo 0).map { offset ->
            val c = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.DAY_OF_MONTH, 1)
                add(java.util.Calendar.MONTH, -offset)
            }
            Triple(c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH), monthLabelsTr[c.get(java.util.Calendar.MONTH)])
        }
        val monthVolumes = MutableList(6) { 0.0 }
        val monthCounts = MutableList(6) { 0 }

        val prevMonthCal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.DAY_OF_MONTH, 1)
            add(java.util.Calendar.MONTH, -1)
        }
        val prevMonthYear = prevMonthCal.get(java.util.Calendar.YEAR)
        val prevMonthIndex = prevMonthCal.get(java.util.Calendar.MONTH)

        val dayCounts = MutableList(7) { 0 }
        val dayVolumes = MutableList(7) { 0.0 }

        var todayCount = 0
        var todaySets = 0
        var todayVolume = 0.0
        var todayDuration = 0L

        var weeklyCount = 0
        var weeklyVolume = 0.0
        var weeklyDuration = 0L
        var prevWeeklyVolume = 0.0

        var monthlyCount = 0
        var monthlyVolume = 0.0
        var monthlyDuration = 0L
        var prevMonthlyVolume = 0.0

        var totalSeconds = 0L
        var totalVolume = 0.0

        workouts.forEach { w ->
            totalSeconds += w.durationSeconds
            totalVolume += w.totalVolumeKg
            val date = (w.completedAt ?: w.createdAt)?.toDate() ?: return@forEach

            if (GymFormatters.isSameDay(date, today)) {
                todayCount++
                todaySets += w.totalSets.toInt()
                todayVolume += w.totalVolumeKg
                todayDuration += w.durationSeconds
            }

            if (!date.before(weekStart)) {
                weeklyCount++
                weeklyVolume += w.totalVolumeKg
                weeklyDuration += w.durationSeconds
                cal.time = date
                val index = when (cal.get(java.util.Calendar.DAY_OF_WEEK)) {
                    java.util.Calendar.MONDAY -> 0
                    java.util.Calendar.TUESDAY -> 1
                    java.util.Calendar.WEDNESDAY -> 2
                    java.util.Calendar.THURSDAY -> 3
                    java.util.Calendar.FRIDAY -> 4
                    java.util.Calendar.SATURDAY -> 5
                    java.util.Calendar.SUNDAY -> 6
                    else -> -1
                }
                if (index in 0..6) {
                    dayCounts[index] = dayCounts[index] + 1
                    dayVolumes[index] = dayVolumes[index] + w.totalVolumeKg
                }
            } else if (!date.before(prevWeekStart)) {
                prevWeeklyVolume += w.totalVolumeKg
            }

            cal.time = date
            val y = cal.get(java.util.Calendar.YEAR)
            val m = cal.get(java.util.Calendar.MONTH)
            if (y == currentYear && m == currentMonth) {
                monthlyCount++
                monthlyVolume += w.totalVolumeKg
                monthlyDuration += w.durationSeconds
            } else if (y == prevMonthYear && m == prevMonthIndex) {
                prevMonthlyVolume += w.totalVolumeKg
            }
            val bucketIndex = monthKeys.indexOfFirst { it.first == y && it.second == m }
            if (bucketIndex in 0..5) {
                monthVolumes[bucketIndex] = monthVolumes[bucketIndex] + w.totalVolumeKg
                monthCounts[bucketIndex] = monthCounts[bucketIndex] + 1
            }
        }

        val monthlyBars = monthKeys.mapIndexed { idx, (_, m, label) ->
            MonthlyVolumeBucket(
                label = label,
                volumeKg = monthVolumes[idx],
                workoutCount = monthCounts[idx],
                isCurrentMonth = idx == 5 && m == currentMonth
            )
        }

        return DashboardSummary(
            todayWorkoutCount = todayCount,
            todaySets = todaySets,
            todayVolumeKg = todayVolume,
            todayDurationSeconds = todayDuration,
            weeklyWorkoutCount = weeklyCount,
            weeklyVolumeKg = weeklyVolume,
            weeklyDurationSeconds = weeklyDuration,
            previousWeeklyVolumeKg = prevWeeklyVolume,
            weeklyDayCounts = dayCounts,
            weeklyDayVolumes = dayVolumes,
            monthlyWorkoutCount = monthlyCount,
            monthlyVolumeKg = monthlyVolume,
            monthlyDurationSeconds = monthlyDuration,
            previousMonthlyVolumeKg = prevMonthlyVolume,
            monthlyBars = monthlyBars,
            totalWorkouts = workouts.size,
            totalTrainingSeconds = totalSeconds,
            totalVolumeKg = totalVolume
        )
    }

    // --- Active Workout Builder ---

    fun startEmptyWorkout(title: String = "Özel Antrenman") {
        val now = System.currentTimeMillis()
        _activeWorkout.value = ActiveWorkoutDraft(
            title = title.ifBlank { "Özel Antrenman" },
            startTimeMillis = now,
            exercises = emptyList(),
            sessionId = GymRepository.generateSessionId()
        )
        startElapsedTimer(now)
        scheduleDraftAutoSave(immediate = true)
    }

    fun startWorkoutWithExercises(title: String, selectedItems: List<ExerciseCatalogItem>) {
        val now = System.currentTimeMillis()
        val defaultRest = defaultRestSeconds.value
        val draftExercises = selectedItems.map { item -> buildActiveExerciseDraft(item, defaultRest) }
        _activeWorkout.value = ActiveWorkoutDraft(
            title = title.trim().ifBlank { "Özel Antrenman" }.take(100),
            startTimeMillis = now,
            exercises = draftExercises,
            sessionId = GymRepository.generateSessionId()
        )
        startElapsedTimer(now)
        scheduleDraftAutoSave(immediate = true)
    }

    fun startFromTemplate(template: WorkoutTemplate) {
        val items = template.exerciseIds.mapNotNull { ExerciseCatalog.findById(it) }
        startWorkoutWithExercises(template.title, items)
    }

    private fun buildActiveExerciseDraft(item: ExerciseCatalogItem, defaultRest: Int): ActiveExerciseDraft {
        val previousSets = getLatestSetsForExercise(item.id)
        val initialSets = if (previousSets.isNotEmpty()) {
            previousSets.take(6).mapIndexed { index, prev ->
                ActiveSetDraft(
                    localId = UUID.randomUUID().toString(),
                    setNumber = index + 1,
                    weightText = formatDraftWeight(prev.weightKg),
                    repsText = prev.reps.takeIf { it > 0 }?.toString() ?: "10",
                    completed = false,
                    restSeconds = prev.restSeconds.toInt().coerceIn(10, 600)
                )
            }
        } else {
            List(3) { index ->
                ActiveSetDraft(
                    localId = UUID.randomUUID().toString(),
                    setNumber = index + 1,
                    weightText = "",
                    repsText = "10",
                    completed = false,
                    restSeconds = defaultRest
                )
            }
        }
        return ActiveExerciseDraft(
            localId = UUID.randomUUID().toString(),
            exerciseId = item.id,
            exerciseName = item.name,
            muscleGroup = item.muscleGroup,
            sets = initialSets
        )
    }

    private fun formatDraftWeight(weightKg: Double): String {
        if (weightKg <= 0.0) return ""
        return if (weightKg % 1.0 == 0.0) weightKg.toInt().toString()
        else String.format(java.util.Locale.US, "%.1f", weightKg)
    }

    private fun startElapsedTimer(startMillis: Long) {
        elapsedJob?.cancel()
        elapsedJob = viewModelScope.launch {
            while (true) {
                _elapsedSeconds.value = ((System.currentTimeMillis() - startMillis) / 1000L).coerceAtLeast(0L)
                delay(1000L)
            }
        }
    }

    private fun scheduleDraftAutoSave(immediate: Boolean = false) {
        val snapshot = _activeWorkout.value ?: return
        val seq = ++activeDraftMutationSeq
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            if (!immediate) delay(DRAFT_AUTOSAVE_DEBOUNCE_MS)
            if (_activeWorkout.value == null || seq != activeDraftMutationSeq) return@launch
            _draftSyncState.value = DraftSyncState.SAVING
            gymRepository.saveActiveWorkoutDraft(currentUserId, snapshot)
                .onSuccess {
                    if (seq == activeDraftMutationSeq) {
                        _draftSyncState.value = DraftSyncState.SAVED
                    }
                }
                .onFailure {
                    if (seq == activeDraftMutationSeq) {
                        _draftSyncState.value = DraftSyncState.ERROR
                    }
                }
        }
    }

    fun flushActiveWorkoutSave() {
        if (_activeWorkout.value == null) return
        if (_draftSyncState.value == DraftSyncState.SAVED && draftSaveJob?.isActive != true) return
        scheduleDraftAutoSave(immediate = true)
    }

    fun updateActiveTitle(title: String) {
        _activeWorkout.update { it?.copy(title = title.take(100)) }
        scheduleDraftAutoSave(immediate = false)
    }

    fun updateActiveNotes(notes: String) {
        _activeWorkout.update { it?.copy(notes = notes.take(500)) }
        scheduleDraftAutoSave(immediate = false)
    }

    fun addExerciseToActiveWorkout(item: ExerciseCatalogItem) {
        addExercisesToActiveWorkout(listOf(item))
    }

    fun addExercisesToActiveWorkout(items: List<ExerciseCatalogItem>) {
        if (items.isEmpty()) return
        if (_activeWorkout.value == null) {
            val title = items.map { it.muscleGroup }.distinct()
                .joinToString(" & ") { it.shortNameTr }
                .ifBlank { "Özel Antrenman" }
            startWorkoutWithExercises(title, items)
            return
        }
        val defaultRest = defaultRestSeconds.value
        val newDrafts = items.map { buildActiveExerciseDraft(it, defaultRest) }
        _activeWorkout.update { draft ->
            draft?.copy(exercises = draft.exercises + newDrafts)
        }
        scheduleDraftAutoSave(immediate = true)
    }

    fun applyPreviousWeightsToExercise(exerciseLocalId: String) {
        val currentDraft = _activeWorkout.value ?: return
        val ex = currentDraft.exercises.firstOrNull { it.localId == exerciseLocalId } ?: return
        val previous = getLatestSetsForExercise(ex.exerciseId)
        if (previous.isEmpty()) return
        val defaultRest = defaultRestSeconds.value
        _activeWorkout.update { draft ->
            draft?.copy(
                exercises = draft.exercises.map { item ->
                    if (item.localId == exerciseLocalId) {
                        val updatedSets = item.sets.mapIndexed { idx, set ->
                            val ref = previous.getOrNull(idx) ?: previous.last()
                            set.copy(
                                weightText = formatDraftWeight(ref.weightKg),
                                repsText = ref.reps.takeIf { it > 0 }?.toString() ?: set.repsText,
                                restSeconds = ref.restSeconds.toInt().coerceIn(10, 600).takeIf { it > 0 } ?: defaultRest
                            )
                        }
                        item.copy(sets = updatedSets)
                    } else item
                }
            )
        }
        scheduleDraftAutoSave(immediate = true)
        _events.tryEmit("Önceki ağırlık ve tekrar değerleri uygulandı.")
    }

    fun removeExerciseFromActive(exerciseLocalId: String) {
        _activeWorkout.update { draft ->
            draft?.copy(exercises = draft.exercises.filterNot { it.localId == exerciseLocalId })
        }
        scheduleDraftAutoSave(immediate = true)
    }

    fun addSetToExercise(exerciseLocalId: String) {
        val defaultRest = defaultRestSeconds.value
        _activeWorkout.update { draft ->
            draft?.copy(
                exercises = draft.exercises.map { ex ->
                    if (ex.localId == exerciseLocalId) {
                        val lastSet = ex.sets.lastOrNull()
                        val newSet = ActiveSetDraft(
                            localId = UUID.randomUUID().toString(),
                            setNumber = ex.sets.size + 1,
                            weightText = lastSet?.weightText ?: "",
                            repsText = lastSet?.repsText ?: "10",
                            completed = false,
                            restSeconds = lastSet?.restSeconds ?: defaultRest
                        )
                        ex.copy(sets = ex.sets + newSet)
                    } else ex
                }
            )
        }
        scheduleDraftAutoSave(immediate = true)
    }

    fun updateSet(
        exerciseLocalId: String,
        setLocalId: String,
        weightText: String? = null,
        repsText: String? = null,
        completed: Boolean? = null,
        restSeconds: Int? = null
    ) {
        var autoStartRest: Pair<Int, String>? = null
        _activeWorkout.update { draft ->
            draft?.copy(
                exercises = draft.exercises.map { ex ->
                    if (ex.localId == exerciseLocalId) {
                        ex.copy(
                            sets = ex.sets.map { s ->
                                if (s.localId == setLocalId) {
                                    val nextCompleted = completed ?: s.completed
                                    if (completed == true && !s.completed) {
                                        autoStartRest = (restSeconds ?: s.restSeconds) to ex.exerciseName
                                    }
                                    s.copy(
                                        weightText = weightText?.take(7) ?: s.weightText,
                                        repsText = repsText?.filter { it.isDigit() }?.take(3) ?: s.repsText,
                                        completed = nextCompleted,
                                        restSeconds = restSeconds?.coerceIn(10, 600) ?: s.restSeconds
                                    )
                                } else s
                            }
                        )
                    } else ex
                }
            )
        }
        val saveImmediately = completed != null || restSeconds != null
        scheduleDraftAutoSave(immediate = saveImmediately)
        autoStartRest?.let { (seconds, name) -> startRestTimer(seconds, name) }
    }

    fun deleteSet(exerciseLocalId: String, setLocalId: String) {
        _activeWorkout.update { draft ->
            draft?.copy(
                exercises = draft.exercises.map { ex ->
                    if (ex.localId == exerciseLocalId) {
                        val remaining = ex.sets.filterNot { it.localId == setLocalId }
                            .mapIndexed { idx, s -> s.copy(setNumber = idx + 1) }
                        ex.copy(sets = remaining)
                    } else ex
                }
            )
        }
        scheduleDraftAutoSave(immediate = true)
    }

    fun discardActiveWorkout() {
        activeDraftMutationSeq++
        draftSaveJob?.cancel()
        elapsedJob?.cancel()
        restJob?.cancel()
        _activeWorkout.value = null
        _draftSyncState.value = DraftSyncState.IDLE
        _elapsedSeconds.value = 0L
        _restTimer.value = RestTimerState(totalSeconds = defaultRestSeconds.value, remainingSeconds = defaultRestSeconds.value)
        viewModelScope.launch {
            gymRepository.clearActiveWorkoutDraft(currentUserId)
                .onFailure { Log.w(TAG, "Failed to clear active draft: ${it.message}") }
        }
    }

    fun saveActiveWorkout(onSaved: () -> Unit = {}) {
        val draft = _activeWorkout.value ?: return
        if (_isSaving.value) return
        activeDraftMutationSeq++
        draftSaveJob?.cancel()
        val currentRecords = (recordsState.value as? UiState.Success)?.data ?: emptyList()

        viewModelScope.launch {
            _isSaving.value = true
            gymRepository.saveCompletedWorkout(currentUserId, draft, currentRecords)
                .onSuccess { result ->
                    elapsedJob?.cancel()
                    restJob?.cancel()
                    _activeWorkout.value = null
                    _draftSyncState.value = DraftSyncState.IDLE
                    _elapsedSeconds.value = 0L
                    _restTimer.value = RestTimerState(totalSeconds = defaultRestSeconds.value, remainingSeconds = defaultRestSeconds.value)
                    if (result.achievements.isNotEmpty()) {
                        _latestAchievements.value = result.achievements
                    }
                    val msg = when {
                        result.alreadySaved -> "Bu antrenman zaten kaydedildi."
                        result.newPrCount > 0 -> "Antrenman kaydedildi! ${result.newPrCount} yeni kişisel rekor!"
                        else -> "Antrenman başarıyla kaydedildi."
                    }
                    _events.tryEmit(msg)
                    onSaved()
                }
                .onFailure { error ->
                    _events.tryEmit(mapFirestoreErrorToTurkish(error))
                    // Keep active draft resumable if completing failed
                    scheduleDraftAutoSave(immediate = true)
                }
            _isSaving.value = false
        }
    }

    fun dismissAchievements() {
        _latestAchievements.value = emptyList()
    }

    // --- Rest Timer ---

    fun startRestTimer(seconds: Int, label: String = "Dinlenme") {
        val safe = seconds.coerceIn(10, 600)
        restJob?.cancel()
        _restTimer.value = RestTimerState(
            running = true,
            totalSeconds = safe,
            remainingSeconds = safe,
            label = label
        )
        restJob = viewModelScope.launch {
            var remaining = safe
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _restTimer.update { it.copy(remainingSeconds = remaining, running = remaining > 0) }
            }
            _restCompletedTick.tryEmit(Unit)
            _events.tryEmit("Dinlenme süresi tamamlandı!")
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        val current = _restTimer.value
        val nextRemaining = (current.remainingSeconds + deltaSeconds).coerceIn(5, 600)
        val nextTotal = maxOf(current.totalSeconds, nextRemaining)
        if (current.running) {
            startRestTimer(nextRemaining, current.label)
        } else {
            _restTimer.value = current.copy(totalSeconds = nextTotal, remainingSeconds = nextRemaining)
        }
    }

    fun stopRestTimer() {
        restJob?.cancel()
        _restTimer.update { it.copy(running = false, remainingSeconds = it.totalSeconds) }
    }

    // --- History & Chart Helpers ---

    fun getExerciseHistory(exerciseId: String): List<ExerciseHistoryPoint> {
        val workouts = (workoutsState.value as? UiState.Success)?.data ?: return emptyList()
        return workouts.mapNotNull { workout ->
            val match = workout.exercises.firstOrNull { it.exerciseId == exerciseId } ?: return@mapNotNull null
            val completedSets = match.sets.filter { it.completed }
            if (completedSets.isEmpty()) return@mapNotNull null
            val bestSet = completedSets.maxByOrNull { it.weightKg } ?: completedSets.first()
            val maxWeight = completedSets.maxOfOrNull { it.weightKg } ?: 0.0
            val best1Rm = completedSets.maxOfOrNull {
                GymFormatters.calculateOneRepMax(it.weightKg, it.reps.toInt())
            } ?: 0.0
            val totalReps = completedSets.sumOf { it.reps.toInt() }
            val volume = completedSets.sumOf { it.weightKg * it.reps }
            ExerciseHistoryPoint(
                workoutId = workout.id,
                workoutTitle = workout.title,
                timestamp = workout.completedAt ?: workout.createdAt,
                maxWeightKg = maxWeight,
                bestSetReps = bestSet.reps.toInt(),
                totalReps = totalReps,
                totalVolumeKg = volume,
                estimatedOneRepMaxKg = best1Rm,
                sets = completedSets
            )
        }.sortedBy { it.timestamp?.toDate()?.time ?: 0L }
    }

    fun getLatestSetsForExercise(exerciseId: String) =
        getExerciseHistory(exerciseId).lastOrNull()?.sets ?: emptyList()

    // --- CRUD Actions ---

    fun deleteWorkout(workoutId: String) {
        viewModelScope.launch {
            gymRepository.deleteWorkout(currentUserId, workoutId)
                .onSuccess { _events.tryEmit("Antrenman kaydı silindi.") }
                .onFailure { _events.tryEmit(mapFirestoreErrorToTurkish(it)) }
        }
    }

    fun addMeasurement(
        weightKg: Double,
        bodyFatPercent: Double?,
        chestCm: Double?,
        waistCm: Double?,
        armCm: Double?,
        thighCm: Double?,
        notes: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            gymRepository.addBodyMeasurement(
                currentUserId, weightKg, bodyFatPercent, chestCm, waistCm, armCm, thighCm, notes
            ).onSuccess {
                _events.tryEmit("Vücut ölçümü kaydedildi.")
                onSuccess()
            }.onFailure {
                _events.tryEmit(mapFirestoreErrorToTurkish(it))
            }
            _isSaving.value = false
        }
    }

    fun deleteMeasurement(measurementId: String) {
        viewModelScope.launch {
            gymRepository.deleteMeasurement(currentUserId, measurementId)
                .onSuccess { _events.tryEmit("Ölçüm kaydı silindi.") }
                .onFailure { _events.tryEmit(mapFirestoreErrorToTurkish(it)) }
        }
    }

    fun addCustomExercise(
        name: String,
        muscleGroup: MuscleGroup,
        equipment: String,
        description: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            gymRepository.addCustomExercise(currentUserId, name, muscleGroup, equipment, description)
                .onSuccess {
                    _events.tryEmit("Özel egzersiz kütüphaneye eklendi.")
                    onSuccess()
                }
                .onFailure { _events.tryEmit(mapFirestoreErrorToTurkish(it)) }
            _isSaving.value = false
        }
    }

    fun deleteCustomExercise(exerciseId: String) {
        viewModelScope.launch {
            gymRepository.deleteCustomExercise(currentUserId, exerciseId)
                .onSuccess { _events.tryEmit("Özel egzersiz silindi.") }
                .onFailure { _events.tryEmit(mapFirestoreErrorToTurkish(it)) }
        }
    }

    fun updateProfilePreferences(
        displayName: String,
        weeklyGoalDays: Int,
        preferredUnit: String,
        defaultRestSeconds: Int,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            gymRepository.updateProfilePreferences(
                currentUserId, displayName, weeklyGoalDays, preferredUnit, defaultRestSeconds
            ).onSuccess {
                _events.tryEmit("Profil tercihleri güncellendi.")
                onSuccess()
            }.onFailure {
                _events.tryEmit(mapFirestoreErrorToTurkish(it))
            }
            _isSaving.value = false
        }
    }

    // --- Huawei Health Module Actions (No Fake Sync) ---

    fun refreshHuaweiDiagnostics(context: Context) {
        _huaweiDiagnostics.value = huaweiRepository.diagnoseEnvironment(context)
    }

    fun toggleHuaweiScope(scope: HuaweiHealthDataScope, enabled: Boolean) {
        val current = (huaweiState.value as? UiState.Success)?.data ?: HuaweiHealthState(userId = currentUserId)
        viewModelScope.launch {
            huaweiRepository.updateScopePreference(currentUserId, scope, enabled, current)
                .onSuccess {
                    _events.tryEmit("${scope.titleTr} izin tercihi kaydedildi.")
                }
                .onFailure { _events.tryEmit(mapFirestoreErrorToTurkish(it)) }
        }
    }

    fun attemptHuaweiAuthorization() {
        val current = (huaweiState.value as? UiState.Success)?.data ?: HuaweiHealthState(userId = currentUserId)
        val enabledScopes = HuaweiHealthDataScope.entries.filter { current.isScopeEnabled(it) }.toSet()
        viewModelScope.launch {
            val result = huaweiRepository.requestAuthorization(enabledScopes)
            _huaweiSyncMessage.value = when (result) {
                is HuaweiSyncResult.ApprovalRequired -> result.messageTr
                is HuaweiSyncResult.SdkUnavailable -> result.messageTr
                is HuaweiSyncResult.PermissionDenied -> "Eksik izinler: ${result.missingScopes.joinToString { it.titleTr }}"
                is HuaweiSyncResult.Error -> result.messageTr
            }
        }
    }

    fun attemptHuaweiWorkoutSync() {
        val workouts = (workoutsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            val result = huaweiRepository.attemptSyncWorkouts(workouts)
            _huaweiSyncMessage.value = when (result) {
                is HuaweiSyncResult.ApprovalRequired -> result.messageTr
                is HuaweiSyncResult.SdkUnavailable -> result.messageTr
                is HuaweiSyncResult.PermissionDenied -> "Eksik izinler: ${result.missingScopes.joinToString { it.titleTr }}"
                is HuaweiSyncResult.Error -> result.messageTr
            }
        }
    }

    fun clearHuaweiMessage() {
        _huaweiSyncMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        elapsedJob?.cancel()
        restJob?.cancel()
        draftSaveJob?.cancel()
    }

    private companion object {
        const val TAG = "GymViewModel"
        const val STOP_TIMEOUT_MS = 5000L
        const val DRAFT_AUTOSAVE_DEBOUNCE_MS = 500L
    }
}
