package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.GymFormatters
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.ActiveExerciseDraft
import com.example.data.model.ActiveSetDraft
import com.example.data.model.ActiveWorkoutDraft
import com.example.data.model.BodyMeasurement
import com.example.data.model.CustomExercise
import com.example.data.model.ExerciseSet
import com.example.data.model.LoggedExercise
import com.example.data.model.MuscleGroup
import com.example.data.model.NewRecordAchievement
import com.example.data.model.PersonalRecord
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutSession
import java.util.UUID
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt

data class SaveWorkoutResult(
    val workoutId: String,
    val newPrCount: Int,
    val achievements: List<NewRecordAchievement>,
    val alreadySaved: Boolean = false
)

class GymRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Firestore erişimi için Google hesabı ile giriş yapılmalıdır.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun activeDraftDoc(uid: String) =
        userDoc(uid).collection("active_workout").document("current")

    @Volatile
    private var knownDraftOwnerUid: String? = null

    @Volatile
    private var knownDraftExists: Boolean? = null

    // --- Real-time Streams ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = userId.ifBlank { requireUserId() }
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeWorkouts(userId: String): Flow<List<WorkoutSession>> = flow {
        val uid = userId.ifBlank { requireUserId() }
        val path = "users/$uid/workouts"
        emitAll(
            userDoc(uid).collection("workouts")
                .orderBy("completedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WorkoutSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.completedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePersonalRecords(userId: String): Flow<List<PersonalRecord>> = flow {
        val uid = userId.ifBlank { requireUserId() }
        val path = "users/$uid/personal_records"
        emitAll(
            userDoc(uid).collection("personal_records")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PersonalRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.estimatedOneRepMaxKg }
                }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMeasurements(userId: String): Flow<List<BodyMeasurement>> = flow {
        val uid = userId.ifBlank { requireUserId() }
        val path = "users/$uid/measurements"
        emitAll(
            userDoc(uid).collection("measurements")
                .orderBy("measuredAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BodyMeasurement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.measuredAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCustomExercises(userId: String): Flow<List<CustomExercise>> = flow {
        val uid = userId.ifBlank { requireUserId() }
        val path = "users/$uid/custom_exercises"
        emitAll(
            userDoc(uid).collection("custom_exercises")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CustomExercise::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Profile ---

    suspend fun ensureUserProfileExists(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val ref = userDoc(uid)
            val snapshot = ref.get().await()
            if (!snapshot.exists()) {
                val user = auth.currentUser
                val safeName = (user?.displayName?.takeIf { it.isNotBlank() } ?: "Sporcu").take(80)
                val rawMap = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to user?.email?.takeIf { it.isNotBlank() }?.take(120),
                    "photoUrl" to user?.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.take(500),
                    "weeklyGoalDays" to 4L,
                    "preferredUnit" to "kg",
                    "defaultRestSeconds" to 90L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                ref.set(rawMap as Map<String, Any>).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        userId: String,
        displayName: String,
        weeklyGoalDays: Int,
        preferredUnit: String,
        defaultRestSeconds: Int
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val trimmedName = displayName.trim().take(80)
            require(trimmedName.isNotEmpty()) { "Ad soyad boş olamaz." }
            val safeGoal = weeklyGoalDays.coerceIn(1, 7).toLong()
            val safeUnit = if (preferredUnit == "lb") "lb" else "kg"
            val safeRest = defaultRestSeconds.coerceIn(15, 600).toLong()

            userDoc(uid).update(
                mapOf(
                    "displayName" to trimmedName,
                    "weeklyGoalDays" to safeGoal,
                    "preferredUnit" to safeUnit,
                    "defaultRestSeconds" to safeRest,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTrainingProfile(
        userId: String,
        age: Int?,
        heightCm: Double?,
        weightKg: Double?,
        experienceLevel: String,
        availableDaysPerWeek: Int,
        workoutDurationMinutes: Int,
        trainingGoals: List<String>,
        availableEquipment: List<String>,
        injuriesNotes: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val safeAge = age?.coerceIn(13, 100)?.toLong()
            val safeHeight = heightCm?.coerceIn(100.0, 250.0)
            val safeWeight = weightKg?.coerceIn(25.0, 300.0)
            val safeExp = experienceLevel.takeIf { it in setOf("", "BEGINNER", "INTERMEDIATE", "ADVANCED") } ?: ""
            val safeDays = availableDaysPerWeek.coerceIn(1, 7).toLong()
            val safeDuration = workoutDurationMinutes.coerceIn(20, 180).toLong()
            val safeGoals = trainingGoals.distinct().take(6)
            val safeEquip = availableEquipment.distinct().take(10)
            val safeInjuries = injuriesNotes.trim().take(500)

            val updates = hashMapOf<String, Any?>(
                "age" to safeAge,
                "heightCm" to safeHeight,
                "weightKg" to safeWeight,
                "experienceLevel" to safeExp,
                "availableDaysPerWeek" to safeDays,
                "workoutDurationMinutes" to safeDuration,
                "weeklyGoalDays" to safeDays,
                "trainingGoals" to safeGoals,
                "availableEquipment" to safeEquip,
                "injuriesNotes" to safeInjuries,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Resumable Active Workout Draft (Auto-Save) ---

    suspend fun loadActiveWorkoutDraft(userId: String): Result<ActiveWorkoutDraft?> {
        val path = "users/$userId/active_workout/current"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val snapshot = activeDraftDoc(uid).get().await()
            knownDraftOwnerUid = uid
            knownDraftExists = snapshot.exists()
            if (!snapshot.exists()) return Result.success(null)

            val data = snapshot.data ?: return Result.success(null)
            val sessionId = (data["sessionId"] as? String)
                ?.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
                ?.take(64)
                ?.takeIf { it.isNotBlank() }
                ?: generateSessionId()
            val title = (data["title"] as? String ?: "").take(100)
            val notes = (data["notes"] as? String ?: "").take(500)
            val startTimeMillis = (data["startTimeMillis"] as? Number)?.toLong()
                ?.takeIf { it > 0L } ?: System.currentTimeMillis()

            val rawExercises = data["exercises"] as? List<*> ?: emptyList<Any>()
            val exercises = rawExercises.mapNotNull { entry ->
                val exMap = entry as? Map<*, *> ?: return@mapNotNull null
                val exId = exMap["exerciseId"] as? String ?: return@mapNotNull null
                val exName = exMap["exerciseName"] as? String ?: return@mapNotNull null
                val localId = (exMap["localId"] as? String)?.takeIf { it.isNotBlank() }
                    ?: "${exId}_${System.nanoTime()}"
                val muscleGroup = MuscleGroup.fromKey(exMap["muscleGroup"] as? String)
                val rawSets = exMap["sets"] as? List<*> ?: emptyList<Any>()
                val sets = rawSets.mapIndexedNotNull { index, sEntry ->
                    val setMap = sEntry as? Map<*, *> ?: return@mapIndexedNotNull null
                    val setLocalId = (setMap["localId"] as? String)?.takeIf { it.isNotBlank() }
                        ?: "${localId}_set_${index + 1}"
                    ActiveSetDraft(
                        localId = setLocalId,
                        setNumber = (setMap["setNumber"] as? Number)?.toInt() ?: (index + 1),
                        weightText = (setMap["weightText"] as? String ?: "").take(10),
                        repsText = (setMap["repsText"] as? String ?: "").take(5),
                        completed = setMap["completed"] as? Boolean ?: false,
                        restSeconds = ((setMap["restSeconds"] as? Number)?.toInt() ?: 90).coerceIn(10, 600)
                    )
                }.mapIndexed { idx, s -> s.copy(setNumber = idx + 1) }

                ActiveExerciseDraft(
                    localId = localId,
                    exerciseId = exId.take(64),
                    exerciseName = exName.take(100),
                    muscleGroup = muscleGroup,
                    sets = sets
                )
            }

            Result.success(
                ActiveWorkoutDraft(
                    title = title,
                    notes = notes,
                    startTimeMillis = startTimeMillis,
                    exercises = exercises,
                    sessionId = sessionId
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveActiveWorkoutDraft(
        userId: String,
        draft: ActiveWorkoutDraft
    ): Result<Unit> {
        val path = "users/$userId/active_workout/current"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val ref = activeDraftDoc(uid)

            val exerciseMaps = draft.exercises.take(30).map { ex ->
                mapOf(
                    "localId" to ex.localId.take(80),
                    "exerciseId" to ex.exerciseId.take(64),
                    "exerciseName" to ex.exerciseName.take(100),
                    "muscleGroup" to ex.muscleGroup.name,
                    "sets" to ex.sets.take(100).mapIndexed { idx, s ->
                        mapOf(
                            "localId" to s.localId.take(80),
                            "setNumber" to (idx + 1).toLong(),
                            "weightText" to s.weightText.take(10),
                            "repsText" to s.repsText.take(5),
                            "completed" to s.completed,
                            "restSeconds" to s.restSeconds.coerceIn(10, 600).toLong()
                        )
                    }
                )
            }

            val safeStartMillis = draft.startTimeMillis.coerceIn(1L, 9_999_999_999_999L)
            val safeTitle = draft.title.take(100)
            val safeNotes = draft.notes.take(500)
            val safeSessionId = draft.sessionId
                .filter { it.isLetterOrDigit() || it == '_' || it == '-' }
                .take(64)
                .ifBlank { generateSessionId() }

            val exists = if (knownDraftOwnerUid == uid && knownDraftExists != null) {
                knownDraftExists!!
            } else {
                val snapExists = ref.get().await().exists()
                knownDraftOwnerUid = uid
                knownDraftExists = snapExists
                snapExists
            }

            if (exists) {
                val updatePayload = mapOf<String, Any>(
                    "sessionId" to safeSessionId,
                    "title" to safeTitle,
                    "notes" to safeNotes,
                    "startTimeMillis" to safeStartMillis,
                    "exercises" to exerciseMaps,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                try {
                    ref.update(updatePayload).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        val createPayload = updatePayload + mapOf(
                            "userId" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                        ref.set(createPayload).await()
                        knownDraftOwnerUid = uid
                        knownDraftExists = true
                    } else {
                        throw e
                    }
                }
            } else {
                val createPayload = mapOf<String, Any>(
                    "userId" to uid,
                    "sessionId" to safeSessionId,
                    "title" to safeTitle,
                    "notes" to safeNotes,
                    "startTimeMillis" to safeStartMillis,
                    "exercises" to exerciseMaps,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(createPayload).await()
                knownDraftOwnerUid = uid
                knownDraftExists = true
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearActiveWorkoutDraft(userId: String): Result<Unit> {
        val path = "users/$userId/active_workout/current"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            activeDraftDoc(uid).delete().await()
            knownDraftOwnerUid = uid
            knownDraftExists = false
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Workouts & Auto PR Updates ---

    suspend fun saveCompletedWorkout(
        userId: String,
        draft: ActiveWorkoutDraft,
        existingRecords: List<PersonalRecord>
    ): Result<SaveWorkoutResult> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val safeSessionId = draft.sessionId
            .filter { it.isLetterOrDigit() || it == '_' || it == '-' }
            .take(64)
            .ifBlank { generateSessionId() }
        val workoutsCol = userDoc(uid).collection("workouts")
        val workoutRef = workoutsCol.document(safeSessionId)
        return try {
            check(uid == userId) { "Oturum değişti." }

            // Duplicate prevention: if this session ID was already persisted (e.g., network retry or double-tap),
            // clear any stale draft and return success without duplicating the workout or double-counting PRs.
            if (workoutRef.get().await().exists()) {
                runCatching { activeDraftDoc(uid).delete().await() }
                knownDraftOwnerUid = uid
                knownDraftExists = false
                return Result.success(
                    SaveWorkoutResult(
                        workoutId = safeSessionId,
                        newPrCount = 0,
                        achievements = emptyList(),
                        alreadySaved = true
                    )
                )
            }

            val durationSeconds = ((System.currentTimeMillis() - draft.startTimeMillis) / 1000L)
                .coerceIn(0L, 86400L)

            val loggedExercises = draft.exercises.take(30).mapNotNull { exDraft ->
                val validSets = exDraft.sets.take(100).mapIndexedNotNull { idx, setDraft ->
                    if (!setDraft.completed) return@mapIndexedNotNull null
                    val weight = setDraft.weightText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val reps = setDraft.repsText.toLongOrNull() ?: 0L
                    if (weight < 0.0 || reps < 0L) null
                    else ExerciseSet(
                        setNumber = (idx + 1).toLong(),
                        weightKg = weight.coerceIn(0.0, 2000.0),
                        reps = reps.coerceIn(0L, 500L),
                        completed = true,
                        restSeconds = setDraft.restSeconds.coerceIn(10, 600).toLong()
                    )
                }.mapIndexed { idx, s -> s.copy(setNumber = (idx + 1).toLong()) }
                if (validSets.isEmpty()) null
                else LoggedExercise(
                    exerciseId = exDraft.exerciseId.take(64),
                    exerciseName = exDraft.exerciseName.take(100),
                    muscleGroup = exDraft.muscleGroup.name,
                    sets = validSets
                )
            }

            require(loggedExercises.isNotEmpty()) { "Kaydetmek için en az bir seti tamamlandı olarak işaretleyin." }

            val totalSets = loggedExercises.sumOf { ex -> ex.sets.count { it.completed } }
                .coerceIn(0, 500).toLong()
            require(totalSets > 0L) { "Kaydetmek için en az bir seti tamamlandı olarak işaretleyin." }
            val totalVolumeKg = loggedExercises.sumOf { ex ->
                ex.sets.filter { it.completed }.sumOf { it.weightKg * it.reps }
            }.let { ((it * 10.0).roundToInt() / 10.0).coerceIn(0.0, 1_000_000.0) }
            val muscleGroups = loggedExercises.map { it.muscleGroup }.distinct().take(10)

            val safeTitle = draft.title.trim().ifBlank { "Özel Antrenman" }.take(100)
            val safeNotes = draft.notes.trim().take(500)

            val exerciseMaps = loggedExercises.map { ex ->
                mapOf(
                    "exerciseId" to ex.exerciseId,
                    "exerciseName" to ex.exerciseName,
                    "muscleGroup" to ex.muscleGroup,
                    "sets" to ex.sets.map { s ->
                        mapOf(
                            "setNumber" to s.setNumber,
                            "weightKg" to s.weightKg,
                            "reps" to s.reps,
                            "completed" to s.completed,
                            "restSeconds" to s.restSeconds
                        )
                    }
                )
            }

            val workoutPayload = mapOf<String, Any?>(
                "userId" to uid,
                "title" to safeTitle,
                "notes" to safeNotes.takeIf { it.isNotEmpty() },
                "muscleGroups" to muscleGroups,
                "durationSeconds" to durationSeconds,
                "totalVolumeKg" to totalVolumeKg,
                "totalSets" to totalSets,
                "exercises" to exerciseMaps,
                "completedAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val recordMap = existingRecords.associateBy { it.exerciseId }
            val batch = db.batch()
            @Suppress("UNCHECKED_CAST")
            batch.set(workoutRef, workoutPayload as Map<String, Any>)
            // Atomically clear the unfinished workout draft so it cannot reappear after completion
            batch.delete(activeDraftDoc(uid))

            val achievements = mutableListOf<NewRecordAchievement>()
            for (ex in loggedExercises) {
                val safeExId = ex.exerciseId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64)
                if (safeExId.isEmpty()) continue
                val completedSets = ex.sets.filter { it.completed && it.reps > 0L }
                if (completedSets.isEmpty()) continue

                val sessionTotalReps = completedSets.sumOf { it.reps }.coerceIn(0L, 10000L)
                val bestWeightSet = completedSets.filter { it.weightKg > 0.0 }
                    .maxWithOrNull(compareBy({ it.weightKg }, { it.reps }))
                val best1RmSet = completedSets.filter { it.weightKg > 0.0 }
                    .maxByOrNull { GymFormatters.calculateOneRepMax(it.weightKg, it.reps.toInt()) }

                val candidateWeight = bestWeightSet?.weightKg ?: 0.0
                val candidateWeightReps = bestWeightSet?.reps ?: 0L
                val candidate1Rm = best1RmSet?.let {
                    GymFormatters.calculateOneRepMax(it.weightKg, it.reps.toInt())
                } ?: 0.0

                val currentPr = recordMap[safeExId]
                val isWeightBroken = currentPr != null && candidateWeight > currentPr.maxWeightKg
                val isOneRmBroken = currentPr != null && candidate1Rm > currentPr.estimatedOneRepMaxKg
                val isRepsBroken = currentPr != null && sessionTotalReps > currentPr.maxTotalReps

                if (currentPr == null) {
                    val prRef = userDoc(uid).collection("personal_records").document(safeExId)
                    val createPr = mapOf<String, Any>(
                        "userId" to uid,
                        "exerciseId" to safeExId,
                        "exerciseName" to ex.exerciseName.take(100),
                        "muscleGroup" to MuscleGroup.fromKey(ex.muscleGroup).name,
                        "maxWeightKg" to candidateWeight.coerceIn(0.0, 2000.0),
                        "repsAtMaxWeight" to candidateWeightReps.coerceIn(0L, 500L),
                        "estimatedOneRepMaxKg" to candidate1Rm.coerceIn(0.0, 3000.0),
                        "workoutId" to workoutRef.id,
                        "previousMaxWeightKg" to 0.0,
                        "maxTotalReps" to sessionTotalReps,
                        "previousMaxTotalReps" to 0L,
                        "previousEstimatedOneRepMaxKg" to 0.0,
                        "lastRecordKind" to "NEW",
                        "achievedAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(prRef, createPr)
                    achievements.add(
                        NewRecordAchievement(
                            exerciseId = safeExId,
                            exerciseName = ex.exerciseName,
                            muscleGroup = MuscleGroup.fromKey(ex.muscleGroup),
                            recordKind = "NEW",
                            previousWeightKg = 0.0,
                            newWeightKg = candidateWeight,
                            previousTotalReps = 0L,
                            newTotalReps = sessionTotalReps,
                            isFirstRecord = true
                        )
                    )
                } else if (isWeightBroken || isOneRmBroken || isRepsBroken) {
                    val prRef = userDoc(uid).collection("personal_records").document(safeExId)
                    val recordKind = when {
                        (isWeightBroken || isOneRmBroken) && isRepsBroken -> "BOTH"
                        isRepsBroken -> "REPS"
                        else -> "WEIGHT"
                    }
                    val nextMaxWeight = maxOf(candidateWeight, currentPr.maxWeightKg).coerceIn(0.0, 2000.0)
                    val nextRepsAtMax = if (isWeightBroken) candidateWeightReps else currentPr.repsAtMaxWeight
                    val next1Rm = maxOf(candidate1Rm, currentPr.estimatedOneRepMaxKg).coerceIn(0.0, 3000.0)
                    val nextMaxTotalReps = maxOf(sessionTotalReps, currentPr.maxTotalReps).coerceIn(0L, 10000L)

                    val prevWeightToStore = if (isWeightBroken) currentPr.maxWeightKg else currentPr.previousMaxWeightKg
                    val prevRepsToStore = if (isRepsBroken) currentPr.maxTotalReps else currentPr.previousMaxTotalReps
                    val prev1RmToStore = if (isOneRmBroken) currentPr.estimatedOneRepMaxKg else currentPr.previousEstimatedOneRepMaxKg

                    val updatePr = mapOf<String, Any>(
                        "exerciseName" to ex.exerciseName.take(100),
                        "muscleGroup" to MuscleGroup.fromKey(ex.muscleGroup).name,
                        "maxWeightKg" to nextMaxWeight,
                        "repsAtMaxWeight" to nextRepsAtMax.coerceIn(0L, 500L),
                        "estimatedOneRepMaxKg" to next1Rm,
                        "workoutId" to workoutRef.id,
                        "previousMaxWeightKg" to prevWeightToStore.coerceIn(0.0, 2000.0),
                        "maxTotalReps" to nextMaxTotalReps,
                        "previousMaxTotalReps" to prevRepsToStore.coerceIn(0L, 10000L),
                        "previousEstimatedOneRepMaxKg" to prev1RmToStore.coerceIn(0.0, 3000.0),
                        "lastRecordKind" to recordKind,
                        "achievedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.update(prRef, updatePr)
                    achievements.add(
                        NewRecordAchievement(
                            exerciseId = safeExId,
                            exerciseName = ex.exerciseName,
                            muscleGroup = MuscleGroup.fromKey(ex.muscleGroup),
                            recordKind = recordKind,
                            previousWeightKg = currentPr.maxWeightKg,
                            newWeightKg = nextMaxWeight,
                            previousTotalReps = currentPr.maxTotalReps,
                            newTotalReps = nextMaxTotalReps,
                            isFirstRecord = false
                        )
                    )
                }
            }

            batch.commit().await()
            knownDraftOwnerUid = uid
            knownDraftExists = false
            Result.success(
                SaveWorkoutResult(
                    workoutId = workoutRef.id,
                    newPrCount = achievements.size,
                    achievements = achievements,
                    alreadySaved = false
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, workoutRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkout(userId: String, workoutId: String): Result<Unit> {
        val path = "users/$userId/workouts/$workoutId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            require(workoutId.isNotBlank()) { "Geçersiz antrenman kimliği." }
            userDoc(uid).collection("workouts").document(workoutId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Body Measurements ---

    suspend fun addBodyMeasurement(
        userId: String,
        weightKg: Double,
        bodyFatPercent: Double?,
        chestCm: Double?,
        waistCm: Double?,
        armCm: Double?,
        thighCm: Double?,
        notes: String
    ): Result<Unit> {
        val path = "users/$userId/measurements"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            require(weightKg in 20.0..400.0) { "Kilo değeri 20 ile 400 kg arasında olmalıdır." }
            if (bodyFatPercent != null) require(bodyFatPercent in 1.0..70.0) { "Yağ oranı %1-%70 aralığında olmalıdır." }
            if (chestCm != null) require(chestCm in 30.0..250.0) { "Göğüs ölçüsü 30-250 cm aralığında olmalıdır." }
            if (waistCm != null) require(waistCm in 30.0..250.0) { "Bel ölçüsü 30-250 cm aralığında olmalıdır." }
            if (armCm != null) require(armCm in 10.0..100.0) { "Kol ölçüsü 10-100 cm aralığında olmalıdır." }
            if (thighCm != null) require(thighCm in 20.0..150.0) { "Bacak ölçüsü 20-150 cm aralığında olmalıdır." }

            val docRef = userDoc(uid).collection("measurements").document()
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "weightKg" to weightKg,
                "bodyFatPercent" to bodyFatPercent,
                "chestCm" to chestCm,
                "waistCm" to waistCm,
                "armCm" to armCm,
                "thighCm" to thighCm,
                "notes" to notes.trim().take(300).takeIf { it.isNotEmpty() },
                "measuredAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            @Suppress("UNCHECKED_CAST")
            docRef.set(payload as Map<String, Any>).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMeasurement(userId: String, measurementId: String): Result<Unit> {
        val path = "users/$userId/measurements/$measurementId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            require(measurementId.isNotBlank()) { "Geçersiz ölçüm kimliği." }
            userDoc(uid).collection("measurements").document(measurementId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Custom Exercises ---

    suspend fun addCustomExercise(
        userId: String,
        name: String,
        muscleGroup: MuscleGroup,
        equipment: String,
        description: String,
        secondaryMuscleGroups: List<MuscleGroup> = emptyList(),
        defaultSets: Int = 3,
        targetReps: String = "8-12",
        restSeconds: Int = 90,
        notes: String = ""
    ): Result<String> {
        val path = "users/$userId/custom_exercises"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val trimmedName = name.trim().take(80)
            require(trimmedName.isNotEmpty()) { "Egzersiz adı boş olamaz." }
            val docRef = userDoc(uid).collection("custom_exercises").document()
            val safeSecondary = secondaryMuscleGroups
                .filter { it != muscleGroup }
                .distinct()
                .take(6)
                .map { it.name }
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "name" to trimmedName,
                "muscleGroup" to muscleGroup.name,
                "secondaryMuscleGroups" to safeSecondary.takeIf { it.isNotEmpty() },
                "equipment" to equipment.trim().take(60).takeIf { it.isNotEmpty() },
                "description" to description.trim().take(500).takeIf { it.isNotEmpty() },
                "defaultSets" to defaultSets.coerceIn(1, 20).toLong(),
                "targetReps" to targetReps.trim().take(32).ifBlank { "8-12" },
                "restSeconds" to restSeconds.coerceIn(10, 600).toLong(),
                "notes" to notes.trim().take(400).takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            @Suppress("UNCHECKED_CAST")
            docRef.set(payload as Map<String, Any>).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCustomExercise(
        userId: String,
        exerciseId: String,
        name: String,
        muscleGroup: MuscleGroup,
        equipment: String,
        description: String,
        secondaryMuscleGroups: List<MuscleGroup>,
        defaultSets: Int,
        targetReps: String,
        restSeconds: Int,
        notes: String
    ): Result<Unit> {
        val path = "users/$userId/custom_exercises/$exerciseId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            require(exerciseId.isNotBlank()) { "Geçersiz egzersiz kimliği." }
            val trimmedName = name.trim().take(80)
            require(trimmedName.isNotEmpty()) { "Egzersiz adı boş olamaz." }
            val safeSecondary = secondaryMuscleGroups
                .filter { it != muscleGroup }
                .distinct()
                .take(6)
                .map { it.name }
            val updates = hashMapOf<String, Any?>(
                "name" to trimmedName,
                "muscleGroup" to muscleGroup.name,
                "secondaryMuscleGroups" to safeSecondary,
                "equipment" to equipment.trim().take(60),
                "description" to description.trim().take(500),
                "defaultSets" to defaultSets.coerceIn(1, 20).toLong(),
                "targetReps" to targetReps.trim().take(32).ifBlank { "8-12" },
                "restSeconds" to restSeconds.coerceIn(10, 600).toLong(),
                "notes" to notes.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).collection("custom_exercises").document(exerciseId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomExercise(userId: String, exerciseId: String): Result<Unit> {
        val path = "users/$userId/custom_exercises/$exerciseId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            require(exerciseId.isNotBlank()) { "Geçersiz egzersiz kimliği." }
            userDoc(uid).collection("custom_exercises").document(exerciseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun extractFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    companion object {
        fun generateSessionId(): String =
            "w_${UUID.randomUUID().toString().replace("-", "").take(20)}"
    }
}
