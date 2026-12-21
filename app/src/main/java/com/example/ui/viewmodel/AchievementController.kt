package com.example.ui.viewmodel

import android.util.Log
import com.example.core.UiState
import com.example.data.analysis.BadgeEngine
import com.example.data.analysis.BadgeEvaluationResult
import com.example.data.analysis.BadgeQualificationMeta
import com.example.data.model.BadgeCatalog
import com.example.data.model.BadgeDefinition
import com.example.data.model.BadgeDisplayItem
import com.example.data.model.PersonalRecord
import com.example.data.model.UnlockedBadgeRecord
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutSession
import com.example.data.repository.AchievementRepository
import com.google.firebase.Timestamp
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AchievementController(
    private val scope: CoroutineScope,
    private val repository: AchievementRepository,
    private val userId: String,
    private val workoutsFlow: StateFlow<UiState<List<WorkoutSession>>>,
    private val recordsFlow: StateFlow<UiState<List<PersonalRecord>>>,
    private val profileFlow: StateFlow<UiState<UserProfile?>>
) {
    private val syncMutex = Mutex()
    private val inFlightBadgeIds = mutableSetOf<String>()
    private var initialHydrationCompleted = false
    private var celebratedBadgeIds = mutableSetOf<String>()

    val unlockedRecordsState: StateFlow<UiState<List<UnlockedBadgeRecord>>> =
        repository.observeAchievements(userId)
            .map<List<UnlockedBadgeRecord>, UiState<List<UnlockedBadgeRecord>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Achievements stream error: ${error.message}")
                emit(UiState.Error(error.message ?: "Rozet verileri yüklenemedi."))
            }
            .stateIn(scope, SharingStarted.Eagerly, UiState.Loading)

    private val _evaluation = MutableStateFlow(
        BadgeEvaluationResult(
            displayItems = BadgeCatalog.allBadges.map {
                BadgeDisplayItem(
                    definition = it,
                    isUnlocked = false,
                    progressCurrent = 0,
                    progressTarget = it.targetValue,
                    unlockedAt = null
                )
            },
            newlyQualified = emptyList(),
            unlockedCount = 0,
            totalCount = BadgeCatalog.allBadges.size,
            currentDayStreak = 0,
            bestDayStreak = 0,
            uniqueWorkoutCount = 0
        )
    )
    val evaluation: StateFlow<BadgeEvaluationResult> = _evaluation.asStateFlow()

    private val _pendingCelebration = MutableStateFlow<List<BadgeDisplayItem>>(emptyList())
    val pendingCelebration: StateFlow<List<BadgeDisplayItem>> = _pendingCelebration.asStateFlow()

    init {
        scope.launch {
            combine(workoutsFlow, recordsFlow, profileFlow, unlockedRecordsState) { wState, rState, pState, aState ->
                Inputs(wState, rState, pState, aState)
            }.collect { inputs ->
                val workouts = (inputs.workouts as? UiState.Success)?.data
                val records = (inputs.records as? UiState.Success)?.data
                val unlocked = (inputs.achievements as? UiState.Success)?.data
                val profileReady = inputs.profile is UiState.Success || inputs.profile is UiState.Error
                val weeklyGoal = ((inputs.profile as? UiState.Success)?.data?.weeklyGoalDays ?: 4L).toInt()

                if (workouts != null && records != null) {
                    val existing = unlocked.orEmpty()
                    val eval = BadgeEngine.evaluate(
                        rawWorkouts = workouts,
                        rawRecords = records,
                        weeklyGoalDays = weeklyGoal,
                        existingUnlocked = existing
                    )
                    _evaluation.value = eval

                    // Only persist and celebrate once Firestore achievements stream has emitted
                    if (unlocked != null && profileReady) {
                        val isLive = initialHydrationCompleted
                        val existingIds = existing.map { it.badgeId.ifBlank { it.id } }.toSet()
                        val toPersist = eval.newlyQualified.filter { (def, _) -> def.id !in existingIds }

                        if (!initialHydrationCompleted) {
                            // First hydration silently backfills historical achievements without modal spam
                            initialHydrationCompleted = true
                            celebratedBadgeIds.addAll(existingIds)
                            celebratedBadgeIds.addAll(toPersist.map { it.first.id })
                        }

                        if (toPersist.isNotEmpty()) {
                            persistNewlyQualified(toPersist, isLiveUnlock = isLive, eval = eval)
                        }
                    }
                }
            }
        }
    }

    private fun persistNewlyQualified(
        items: List<Pair<BadgeDefinition, BadgeQualificationMeta>>,
        isLiveUnlock: Boolean,
        eval: BadgeEvaluationResult
    ) {
        scope.launch {
            syncMutex.withLock {
                val newlyCelebrated = mutableListOf<BadgeDisplayItem>()
                for ((def, meta) in items) {
                    if (!inFlightBadgeIds.add(def.id)) continue
                    val res = repository.unlockBadgeIfAbsent(
                        userId = userId,
                        definition = def,
                        meta = meta,
                        isLiveUnlock = isLiveUnlock
                    )
                    res.onSuccess { created ->
                        if (created && isLiveUnlock && celebratedBadgeIds.add(def.id)) {
                            val display = eval.displayItems.firstOrNull { it.definition.id == def.id }
                                ?.copy(isUnlocked = true, unlockedAt = Timestamp.now())
                                ?: BadgeDisplayItem(
                                    definition = def,
                                    isUnlocked = true,
                                    progressCurrent = def.targetValue,
                                    progressTarget = def.targetValue,
                                    unlockedAt = Timestamp.now()
                                )
                            newlyCelebrated.add(display)
                        }
                    }.onFailure { err ->
                        Log.w(TAG, "Failed to persist badge ${def.id}: ${err.message}")
                        inFlightBadgeIds.remove(def.id)
                    }
                }
                if (newlyCelebrated.isNotEmpty()) {
                    _pendingCelebration.update { current ->
                        val existingIds = current.map { it.definition.id }.toSet()
                        current + newlyCelebrated.filterNot { it.definition.id in existingIds }
                    }
                }
            }
        }
    }

    fun dismissCelebration() {
        _pendingCelebration.value = emptyList()
    }

    private data class Inputs(
        val workouts: UiState<List<WorkoutSession>>,
        val records: UiState<List<PersonalRecord>>,
        val profile: UiState<UserProfile?>,
        val achievements: UiState<List<UnlockedBadgeRecord>>
    )

    private companion object {
        const val TAG = "AchievementController"
    }
}
