package com.example.ui.viewmodel

import android.util.Log
import com.example.core.UiState
import com.example.core.mapFirestoreErrorToTurkish
import com.example.data.model.CustomPlanDay
import com.example.data.model.CustomPlanExercise
import com.example.data.model.CustomProgramHelpers
import com.example.data.model.CustomWorkoutProgram
import com.example.data.model.ExerciseCatalogItem
import com.example.data.model.MuscleGroup
import com.example.data.repository.CustomProgramRepository
import com.example.data.repository.GymRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class CustomProgramController(
    private val scope: CoroutineScope,
    private val repository: CustomProgramRepository,
    private val gymRepository: GymRepository,
    private val userId: String,
    private val emitEvent: (String) -> Unit
) {
    val programsState: StateFlow<UiState<List<CustomWorkoutProgram>>> =
        repository.observePrograms(userId)
            .map<List<CustomWorkoutProgram>, UiState<List<CustomWorkoutProgram>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Custom programs stream error", fsError ?: error)
                emit(UiState.Error(mapFirestoreErrorToTurkish(fsError ?: error)))
            }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _editorProgram = MutableStateFlow<CustomWorkoutProgram?>(null)
    val editorProgram: StateFlow<CustomWorkoutProgram?> = _editorProgram.asStateFlow()

    private val _selectedEditorDayIndex = MutableStateFlow(0L)
    val selectedEditorDayIndex: StateFlow<Long> = _selectedEditorDayIndex.asStateFlow()

    fun openNewProgramEditor() {
        _editorProgram.value = CustomWorkoutProgram(
            id = "",
            userId = userId,
            name = "",
            description = "",
            isActive = false,
            archived = false,
            days = CustomProgramHelpers.emptyWeekDays()
        )
        _selectedEditorDayIndex.value = 0L
    }

    fun openEditProgramEditor(program: CustomWorkoutProgram) {
        val normalized = CustomProgramHelpers.normalizeWeekDays(program.days)
        _editorProgram.value = program.copy(days = normalized)
        val firstTraining = normalized.firstOrNull { !it.isRestDay && it.exercises.isNotEmpty() }?.dayIndex ?: 0L
        _selectedEditorDayIndex.value = firstTraining
    }

    fun selectEditorDay(dayIndex: Long) {
        _selectedEditorDayIndex.value = dayIndex.coerceIn(0L, 6L)
    }

    fun updateEditorName(name: String) {
        _editorProgram.value = _editorProgram.value?.copy(name = name.take(100))
    }

    fun updateEditorDescription(description: String) {
        _editorProgram.value = _editorProgram.value?.copy(description = description.take(500))
    }

    fun updateDayTitle(dayIndex: Long, title: String) {
        updateDay(dayIndex) { it.copy(title = title.take(100)) }
    }

    fun toggleDayRest(dayIndex: Long, isRest: Boolean) {
        updateDay(dayIndex) { day ->
            day.copy(
                isRestDay = isRest,
                title = if (!isRest && day.title.isBlank()) {
                    CustomProgramHelpers.weekDayLabelsFullTr[dayIndex.toInt().coerceIn(0, 6)]
                } else day.title
            )
        }
    }

    fun addExercisesToDay(dayIndex: Long, items: List<ExerciseCatalogItem>) {
        if (items.isEmpty()) return
        val newEntries = items.map { item ->
            CustomPlanExercise(
                id = newExerciseRowId(),
                exerciseId = item.id,
                exerciseName = item.name,
                muscleGroup = item.muscleGroup.name,
                secondaryMuscleGroups = item.secondaryMuscleGroups.map { it.name },
                equipment = item.equipment,
                sets = item.defaultSets.coerceIn(1, 20).toLong(),
                targetReps = item.targetReps.ifBlank { "8-12" },
                restSeconds = item.restSeconds.coerceIn(10, 600).toLong(),
                notes = item.notes,
                supersetGroup = ""
            )
        }
        updateDay(dayIndex) { day ->
            day.copy(
                isRestDay = false,
                title = day.title.ifBlank { CustomProgramHelpers.weekDayLabelsFullTr[dayIndex.toInt().coerceIn(0, 6)] },
                exercises = day.exercises + newEntries
            )
        }
    }

    fun updateDayExercise(dayIndex: Long, updated: CustomPlanExercise) {
        updateDay(dayIndex) { day ->
            day.copy(
                exercises = day.exercises.map { if (it.id == updated.id) updated else it }
            )
        }
    }

    fun removeDayExercise(dayIndex: Long, rowId: String) {
        updateDay(dayIndex) { day ->
            day.copy(exercises = day.exercises.filterNot { it.id == rowId })
        }
    }

    fun reorderDayExercises(dayIndex: Long, fromIndex: Int, toIndex: Int) {
        updateDay(dayIndex) { day ->
            day.copy(exercises = CustomProgramHelpers.moveItem(day.exercises, fromIndex, toIndex))
        }
    }

    fun toggleSupersetWithNext(dayIndex: Long, index: Int) {
        updateDay(dayIndex) { day ->
            val list = day.exercises.toMutableList()
            if (index !in list.indices || index + 1 !in list.indices) return@updateDay day
            val current = list[index]
            val next = list[index + 1]
            if (current.supersetGroup.isNotBlank() && current.supersetGroup == next.supersetGroup) {
                list[index + 1] = next.copy(supersetGroup = "")
            } else {
                val letter = current.supersetGroup.ifBlank { CustomProgramHelpers.nextSupersetLetter(list) }
                list[index] = current.copy(supersetGroup = letter)
                list[index + 1] = next.copy(supersetGroup = letter)
            }
            day.copy(exercises = list)
        }
    }

    fun copyExerciseToDay(exercise: CustomPlanExercise, targetDayIndex: Long) {
        val prog = _editorProgram.value ?: return
        _editorProgram.value = prog.copy(
            days = CustomProgramHelpers.copyExerciseToDay(
                days = prog.days,
                exercise = exercise,
                targetDayIndex = targetDayIndex,
                newId = newExerciseRowId()
            )
        )
        emitEvent("\"${exercise.exerciseName}\" ${CustomProgramHelpers.weekDayLabelsFullTr[targetDayIndex.toInt()]} gününe kopyalandı.")
    }

    fun copyAllExercisesToDay(sourceDayIndex: Long, targetDayIndex: Long) {
        val prog = _editorProgram.value ?: return
        _editorProgram.value = prog.copy(
            days = CustomProgramHelpers.copyAllExercisesToDay(
                days = prog.days,
                sourceDayIndex = sourceDayIndex,
                targetDayIndex = targetDayIndex,
                idFactory = ::newExerciseRowId
            )
        )
        emitEvent("Egzersizler ${CustomProgramHelpers.weekDayLabelsFullTr[targetDayIndex.toInt()]} gününe kopyalandı.")
    }

    fun saveEditorProgram(onSaved: () -> Unit) {
        val prog = _editorProgram.value ?: return
        val cleanName = prog.name.trim()
        if (cleanName.isEmpty()) {
            emitEvent("Lütfen program için bir ad girin.")
            return
        }
        if (_isSaving.value) return
        scope.launch {
            _isSaving.value = true
            val result = if (prog.id.isBlank()) {
                repository.createProgram(userId, prog.copy(name = cleanName)).map { Unit }
            } else {
                repository.updateProgram(userId, prog.copy(name = cleanName))
            }
            result.onSuccess {
                emitEvent(if (prog.id.isBlank()) "Program oluşturuldu." else "Program güncellendi.")
                _editorProgram.value = null
                onSaved()
            }.onFailure { err ->
                emitEvent(mapFirestoreErrorToTurkish(err))
            }
            _isSaving.value = false
        }
    }

    fun discardEditor() {
        _editorProgram.value = null
    }

    fun setActive(program: CustomWorkoutProgram) {
        val all = (programsState.value as? UiState.Success)?.data.orEmpty()
        scope.launch {
            _isSaving.value = true
            repository.setActiveProgram(userId, program.id, all)
                .onSuccess { emitEvent("\"${program.name}\" aktif plan olarak ayarlandı.") }
                .onFailure { emitEvent(mapFirestoreErrorToTurkish(it)) }
            _isSaving.value = false
        }
    }

    fun duplicate(program: CustomWorkoutProgram) {
        scope.launch {
            _isSaving.value = true
            repository.duplicateProgram(userId, program)
                .onSuccess { emitEvent("Program kopyalandı.") }
                .onFailure { emitEvent(mapFirestoreErrorToTurkish(it)) }
            _isSaving.value = false
        }
    }

    fun setArchived(program: CustomWorkoutProgram, archived: Boolean) {
        scope.launch {
            _isSaving.value = true
            repository.setArchived(userId, program, archived)
                .onSuccess {
                    emitEvent(if (archived) "Program arşivlendi." else "Program arşivden çıkarıldı.")
                }
                .onFailure { emitEvent(mapFirestoreErrorToTurkish(it)) }
            _isSaving.value = false
        }
    }

    fun delete(programId: String) {
        scope.launch {
            _isSaving.value = true
            repository.deleteProgram(userId, programId)
                .onSuccess { emitEvent("Program silindi.") }
                .onFailure { emitEvent(mapFirestoreErrorToTurkish(it)) }
            _isSaving.value = false
        }
    }

    fun createAndOptionallyAddCustomExercise(
        name: String,
        muscleGroup: MuscleGroup,
        secondaryMuscleGroups: List<MuscleGroup>,
        equipment: String,
        description: String,
        defaultSets: Int,
        targetReps: String,
        restSeconds: Int,
        notes: String,
        addToDayIndex: Long? = null,
        onDone: () -> Unit = {}
    ) {
        if (_isSaving.value) return
        scope.launch {
            _isSaving.value = true
            gymRepository.addCustomExercise(
                userId = userId,
                name = name,
                muscleGroup = muscleGroup,
                equipment = equipment,
                description = description,
                secondaryMuscleGroups = secondaryMuscleGroups,
                defaultSets = defaultSets,
                targetReps = targetReps,
                restSeconds = restSeconds,
                notes = notes
            ).onSuccess { createdId ->
                if (addToDayIndex != null && _editorProgram.value != null) {
                    val item = ExerciseCatalogItem(
                        id = createdId,
                        name = name.trim(),
                        muscleGroup = muscleGroup,
                        equipment = equipment.ifBlank { "Özel Ekipman" },
                        targetMuscles = muscleGroup.descriptionTr,
                        description = description,
                        formTips = notes,
                        custom = true,
                        secondaryMuscleGroups = secondaryMuscleGroups,
                        defaultSets = defaultSets,
                        targetReps = targetReps,
                        restSeconds = restSeconds,
                        notes = notes
                    )
                    addExercisesToDay(addToDayIndex, listOf(item))
                }
                emitEvent("Özel egzersiz oluşturuldu.")
                onDone()
            }.onFailure { err ->
                emitEvent(mapFirestoreErrorToTurkish(err))
            }
            _isSaving.value = false
        }
    }

    private fun updateDay(dayIndex: Long, transform: (CustomPlanDay) -> CustomPlanDay) {
        val current = _editorProgram.value ?: return
        val normalized = CustomProgramHelpers.normalizeWeekDays(current.days)
        val updatedDays = normalized.map { day ->
            if (day.dayIndex == dayIndex) transform(day) else day
        }
        _editorProgram.value = current.copy(days = updatedDays)
    }

    private fun newExerciseRowId(): String =
        "cpe_${UUID.randomUUID().toString().replace("-", "").take(10)}"

    private companion object {
        const val TAG = "CustomProgramController"
    }
}
