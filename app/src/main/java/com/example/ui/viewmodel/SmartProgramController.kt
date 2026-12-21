package com.example.ui.viewmodel

import android.util.Log
import com.example.core.UiState
import com.example.data.analysis.ProgramGenerationInput
import com.example.data.analysis.ProgramProgressionEngine
import com.example.data.analysis.SmartProgramAiService
import com.example.data.analysis.WorkoutAnalyticsSnapshot
import com.example.data.model.ExerciseCatalogItem
import com.example.data.model.ProgramCoachMessage
import com.example.data.model.ProgramDay
import com.example.data.model.ProgramExercise
import com.example.data.model.ProgramGenerationState
import com.example.data.model.ProgramStatus
import com.example.data.model.ProgressionSuggestion
import com.example.data.model.SmartProgram
import com.example.data.model.WorkoutSession
import com.example.data.repository.GymRepository
import com.example.data.repository.SmartProgramRepository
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "SmartProgramController"

class SmartProgramController(
    private val scope: CoroutineScope,
    private val programRepository: SmartProgramRepository,
    private val gymRepository: GymRepository,
    private val aiService: SmartProgramAiService,
    private val userId: String,
    private val workoutsFlow: StateFlow<UiState<List<WorkoutSession>>>,
    private val analyticsFlow: StateFlow<WorkoutAnalyticsSnapshot>,
    private val exercisesFlow: StateFlow<List<ExerciseCatalogItem>>,
    private val preferredUnitFlow: StateFlow<String>,
    private val emitEvent: (String) -> Unit
) {
    val programsState: StateFlow<UiState<List<SmartProgram>>> =
        programRepository.observePrograms(userId)
            .map<List<SmartProgram>, UiState<List<SmartProgram>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Program stream error", error)
                emit(UiState.Error(error.message ?: "Programlar yüklenemedi."))
            }
            .stateIn(scope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    private val _selectedProgramId = MutableStateFlow<String?>(null)
    val selectedProgramId: StateFlow<String?> = _selectedProgramId.asStateFlow()

    val selectedProgram: StateFlow<SmartProgram?> = combine(
        programsState,
        _selectedProgramId
    ) { state, selectedId ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        list.firstOrNull { it.id == selectedId }
            ?: list.firstOrNull { it.statusEnum == ProgramStatus.ACTIVE }
            ?: list.firstOrNull()
    }.stateIn(scope, SharingStarted.WhileSubscribed(5_000L), null)

    private val _generationState = MutableStateFlow<ProgramGenerationState>(ProgramGenerationState.Idle)
    val generationState: StateFlow<ProgramGenerationState> = _generationState.asStateFlow()

    private val _dismissedSuggestionKeys = MutableStateFlow<Set<String>>(emptySet())

    val progressionSuggestions: StateFlow<List<ProgressionSuggestion>> = combine(
        selectedProgram,
        workoutsFlow,
        _dismissedSuggestionKeys
    ) { program, workoutsState, dismissed ->
        val workouts = (workoutsState as? UiState.Success)?.data.orEmpty()
        ProgramProgressionEngine.computeSuggestions(program, workouts, dismissed)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val _coachMessagesByProgram = MutableStateFlow<Map<String, List<ProgramCoachMessage>>>(emptyMap())
    val activeCoachMessages: StateFlow<List<ProgramCoachMessage>> = combine(
        _coachMessagesByProgram,
        selectedProgram
    ) { map, prog ->
        if (prog == null) emptyList() else map[prog.id].orEmpty()
    }.stateIn(scope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val _isCoachLoading = MutableStateFlow(false)
    val isCoachLoading: StateFlow<Boolean> = _isCoachLoading.asStateFlow()

    fun selectProgram(programId: String) {
        _selectedProgramId.value = programId
    }

    fun clearGenerationState() {
        _generationState.value = ProgramGenerationState.Idle
    }

    fun generatePersonalizedProgram(input: ProgramGenerationInput) {
        if (_generationState.value is ProgramGenerationState.Generating) return
        scope.launch {
            _generationState.value = ProgramGenerationState.Generating(
                "Profiliniz ve antrenman geçmişiniz analiz ediliyor..."
            )
            // Persist user's updated training profile to Firestore first
            gymRepository.updateTrainingProfile(
                userId = userId,
                age = input.age,
                heightCm = input.heightCm,
                weightKg = input.weightKg,
                experienceLevel = input.experience.key,
                availableDaysPerWeek = input.daysPerWeek,
                workoutDurationMinutes = input.sessionDurationMinutes,
                trainingGoals = input.goals.map { it.key },
                availableEquipment = input.equipment.map { it.key },
                injuriesNotes = input.injuriesNotes
            )

            try {
                _generationState.value = ProgramGenerationState.Generating(
                    "AI koç haftalık programınızı oluşturuyor..."
                )
                val completedWorkouts = ((workoutsFlow.value as? UiState.Success)?.data).orEmpty()
                val generated = aiService.generateProgram(
                    input = input,
                    completedWorkouts = completedWorkouts,
                    analyticsSnapshot = analyticsFlow.value,
                    catalog = exercisesFlow.value
                )
                val saveRes = programRepository.createProgram(userId, generated)
                saveRes.onSuccess { newId ->
                    _selectedProgramId.value = newId
                    _generationState.value = ProgramGenerationState.Success(newId, generated.name)
                    emitEvent("Program oluşturuldu: ${generated.name}")
                }.onFailure { err ->
                    _generationState.value = ProgramGenerationState.Error(
                        err.message ?: "Program kaydedilirken hata oluştu."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Program generation failed", e)
                _generationState.value = ProgramGenerationState.Error(
                    mapAiErrorToTurkish(e)
                )
            }
        }
    }

    fun toggleDayCompleted(program: SmartProgram, dayIndex: Int) {
        val updatedDays = program.days.map { day ->
            if (day.dayIndex.toInt() == dayIndex && !day.isRestDay) {
                val nextDone = !day.completed
                day.copy(
                    completed = nextDone,
                    completedAtMillis = if (nextDone) System.currentTimeMillis() else null
                )
            } else day
        }
        persistUpdatedDays(program, updatedDays) {
            val doneNow = updatedDays.firstOrNull { it.dayIndex.toInt() == dayIndex }?.completed == true
            emitEvent(if (doneNow) "Antrenman günü tamamlandı olarak işaretlendi." else "Tamamlanma işareti kaldırıldı.")
        }
    }

    fun rescheduleDay(program: SmartProgram, fromDayIndex: Int, toDayIndex: Int) {
        if (fromDayIndex == toDayIndex) return
        val fromDay = program.days.firstOrNull { it.dayIndex.toInt() == fromDayIndex } ?: return
        val toDay = program.days.firstOrNull { it.dayIndex.toInt() == toDayIndex } ?: return
        val updatedDays = program.days.map { d ->
            when (d.dayIndex.toInt()) {
                fromDayIndex -> toDay.copy(dayIndex = fromDayIndex.toLong())
                toDayIndex -> fromDay.copy(dayIndex = toDayIndex.toLong())
                else -> d
            }
        }.sortedBy { it.dayIndex }
        persistUpdatedDays(program, updatedDays) {
            emitEvent("Program günü yeniden planlandı.")
        }
    }

    fun swapExerciseWithAlternative(program: SmartProgram, dayIndex: Int, exerciseItemId: String, newExerciseName: String) {
        val updatedDays = program.days.map { day ->
            if (day.dayIndex.toInt() == dayIndex) {
                day.copy(
                    exercises = day.exercises.map { ex ->
                        if (ex.id == exerciseItemId) {
                            val catalogMatch = exercisesFlow.value.firstOrNull {
                                it.name.equals(newExerciseName, ignoreCase = true)
                            }
                            val newAlts = (ex.alternatives.filterNot { it.equals(newExerciseName, ignoreCase = true) } + ex.exerciseName).distinct().take(4)
                            ex.copy(
                                exerciseId = catalogMatch?.id ?: "",
                                exerciseName = newExerciseName.trim().take(100),
                                muscleGroup = catalogMatch?.muscleGroup?.name ?: ex.muscleGroup,
                                suggestedWeightKg = null,
                                alternatives = newAlts
                            )
                        } else ex
                    }
                )
            } else day
        }
        persistUpdatedDays(program, updatedDays) {
            emitEvent("Egzersiz değiştirildi: $newExerciseName")
        }
    }

    fun updateProgramExercise(program: SmartProgram, dayIndex: Int, updated: ProgramExercise) {
        val updatedDays = program.days.map { day ->
            if (day.dayIndex.toInt() == dayIndex) {
                day.copy(
                    exercises = day.exercises.map { if (it.id == updated.id) updated else it }
                )
            } else day
        }
        persistUpdatedDays(program, updatedDays) {
            emitEvent("Egzersiz güncellendi.")
        }
    }

    fun renameProgram(program: SmartProgram, newName: String, newGoalSummary: String) {
        scope.launch {
            val updated = program.copy(
                name = newName.trim().take(120).ifBlank { program.name },
                goalSummary = newGoalSummary.trim().take(300)
            )
            programRepository.updateProgram(userId, updated)
                .onSuccess { emitEvent("Program bilgileri güncellendi.") }
                .onFailure { emitEvent(it.message ?: "Program güncellenemedi.") }
        }
    }

    fun toggleProgramStatus(program: SmartProgram) {
        val nextStatus = if (program.statusEnum == ProgramStatus.ACTIVE) ProgramStatus.PAUSED else ProgramStatus.ACTIVE
        scope.launch {
            programRepository.setProgramStatus(userId, program.id, nextStatus)
                .onSuccess {
                    emitEvent(if (nextStatus == ProgramStatus.ACTIVE) "Program devam ettiriliyor." else "Program duraklatıldı.")
                }
                .onFailure { emitEvent(it.message ?: "Durum güncellenemedi.") }
        }
    }

    fun duplicateProgram(program: SmartProgram) {
        scope.launch {
            programRepository.duplicateProgram(userId, program)
                .onSuccess { newId ->
                    _selectedProgramId.value = newId
                    emitEvent("Program kopyalandı.")
                }
                .onFailure { emitEvent(it.message ?: "Program kopyalanamadı.") }
        }
    }

    fun deleteProgram(programId: String) {
        scope.launch {
            programRepository.deleteProgram(userId, programId)
                .onSuccess {
                    if (_selectedProgramId.value == programId) _selectedProgramId.value = null
                    emitEvent("Program silindi.")
                }
                .onFailure { emitEvent(it.message ?: "Program silinemedi.") }
        }
    }

    fun approveProgression(program: SmartProgram, suggestion: ProgressionSuggestion) {
        val newWeight = suggestion.suggestedWeightKg ?: return
        val updatedDays = program.days.map { day ->
            if (day.dayIndex.toInt() == suggestion.dayIndex) {
                day.copy(
                    exercises = day.exercises.map { ex ->
                        if (ex.id == suggestion.exerciseItemId) {
                            ex.copy(suggestedWeightKg = newWeight)
                        } else ex
                    }
                )
            } else day
        }
        persistUpdatedDays(program, updatedDays) {
            _dismissedSuggestionKeys.update { it + suggestion.key }
            emitEvent("${suggestion.exerciseName} için yeni önerilen ağırlık onaylandı.")
        }
    }

    fun dismissSuggestion(suggestionKey: String) {
        _dismissedSuggestionKeys.update { it + suggestionKey }
    }

    fun askCoach(question: String) {
        val trimmed = question.trim()
        val program = selectedProgram.value ?: return
        if (trimmed.isEmpty() || _isCoachLoading.value) return

        val userMsg = ProgramCoachMessage(
            id = "m_${UUID.randomUUID().toString().take(8)}",
            isUser = true,
            text = trimmed
        )
        _coachMessagesByProgram.update { current ->
            val list = current[program.id].orEmpty() + userMsg
            current + (program.id to list)
        }
        _isCoachLoading.value = true

        scope.launch {
            try {
                val workouts = ((workoutsFlow.value as? UiState.Success)?.data).orEmpty()
                val reply = aiService.askCoach(
                    question = trimmed,
                    program = program,
                    completedWorkouts = workouts,
                    analyticsSnapshot = analyticsFlow.value,
                    preferredUnit = preferredUnitFlow.value
                )
                val botMsg = ProgramCoachMessage(
                    id = "m_${UUID.randomUUID().toString().take(8)}",
                    isUser = false,
                    text = reply
                )
                _coachMessagesByProgram.update { current ->
                    val list = current[program.id].orEmpty() + botMsg
                    current + (program.id to list)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Coach Q&A error", e)
                val errMsg = ProgramCoachMessage(
                    id = "m_${UUID.randomUUID().toString().take(8)}",
                    isUser = false,
                    text = mapAiErrorToTurkish(e)
                )
                _coachMessagesByProgram.update { current ->
                    val list = current[program.id].orEmpty() + errMsg
                    current + (program.id to list)
                }
            } finally {
                _isCoachLoading.value = false
            }
        }
    }

    private fun persistUpdatedDays(
        program: SmartProgram,
        days: List<ProgramDay>,
        onDone: () -> Unit
    ) {
        scope.launch {
            programRepository.updateProgram(userId, program.copy(days = days))
                .onSuccess { onDone() }
                .onFailure { emitEvent(it.message ?: "Değişiklikler kaydedilemedi.") }
        }
    }

    private fun mapAiErrorToTurkish(error: Exception): String {
        val msg = error.message.orEmpty().lowercase()
        return when {
            "app check" in msg || "403" in msg -> "Güvenlik doğrulaması başarısız oldu. Lütfen uygulamayı güncelleyip tekrar deneyin."
            "quota" in msg || "429" in msg -> "AI servisi şu anda yoğun. Biraz sonra tekrar deneyin."
            "network" in msg || "timeout" in msg || "deadline" in msg -> "Bağlantı zaman aşımına uğradı. İnternet bağlantınızı kontrol edip tekrar deneyin."
            else -> error.message?.takeIf { it.isNotBlank() } ?: "AI yanıtı alınamadı. Lütfen tekrar deneyin."
        }
    }
}
