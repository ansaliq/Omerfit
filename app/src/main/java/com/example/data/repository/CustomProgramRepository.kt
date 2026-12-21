package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.CustomPlanDay
import com.example.data.model.CustomPlanExercise
import com.example.data.model.CustomProgramHelpers
import com.example.data.model.CustomWorkoutProgram
import com.google.firebase.Firebase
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
import java.util.UUID

class CustomProgramRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Firestore erişimi için Google hesabı ile giriş yapılmalıdır.")

    private fun programsCol(uid: String) =
        db.collection("users").document(uid).collection("custom_programs")

    private fun safeId(raw: String): String =
        raw.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64).ifBlank {
            "cp_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        }

    fun observePrograms(userId: String): Flow<List<CustomWorkoutProgram>> = flow {
        val uid = userId.ifBlank { requireUserId() }
        val path = "users/$uid/custom_programs"
        emitAll(
            programsCol(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomWorkoutProgram::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<CustomWorkoutProgram> { it.isActive }
                                .thenBy { it.archived }
                                .thenByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                        )
                }
                .catch { error ->
                    val fsError = extractFsError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createProgram(userId: String, program: CustomWorkoutProgram): Result<String> {
        val docId = safeId(program.id)
        val path = "users/$userId/custom_programs/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val payload = serializeProgram(uid, program) + mapOf(
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            programsCol(uid).document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProgram(userId: String, program: CustomWorkoutProgram): Result<Unit> {
        val docId = safeId(program.id)
        val path = "users/$userId/custom_programs/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val updates = mapOf<String, Any>(
                "name" to program.name.trim().take(100).ifBlank { "Özel Program" },
                "description" to program.description.trim().take(500),
                "isActive" to program.isActive,
                "archived" to program.archived,
                "days" to serializeDays(program.days),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            programsCol(uid).document(docId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically marks the selected program as active (and unarchives it if needed)
     * while clearing `isActive` on all other custom programs for the user.
     */
    suspend fun setActiveProgram(
        userId: String,
        targetProgramId: String,
        allPrograms: List<CustomWorkoutProgram>
    ): Result<Unit> {
        val path = "users/$userId/custom_programs/$targetProgramId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val batch = db.batch()
            allPrograms.forEach { prog ->
                val ref = programsCol(uid).document(safeId(prog.id))
                if (prog.id == targetProgramId) {
                    batch.update(
                        ref,
                        mapOf(
                            "isActive" to true,
                            "archived" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else if (prog.isActive) {
                    batch.update(
                        ref,
                        mapOf(
                            "isActive" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setArchived(userId: String, program: CustomWorkoutProgram, archived: Boolean): Result<Unit> {
        val docId = safeId(program.id)
        val path = "users/$userId/custom_programs/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val updates = mapOf<String, Any>(
                "archived" to archived,
                "isActive" to if (archived) false else program.isActive,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            programsCol(uid).document(docId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun duplicateProgram(userId: String, source: CustomWorkoutProgram): Result<String> {
        val clonedDays = CustomProgramHelpers.normalizeWeekDays(source.days).map { day ->
            day.copy(
                exercises = day.exercises.map { ex ->
                    ex.copy(id = "cpe_${UUID.randomUUID().toString().replace("-", "").take(10)}")
                }
            )
        }
        val copy = source.copy(
            id = "",
            userId = userId,
            name = "${source.name} (Kopya)".take(100),
            isActive = false,
            archived = false,
            days = clonedDays
        )
        return createProgram(userId, copy)
    }

    suspend fun deleteProgram(userId: String, programId: String): Result<Unit> {
        val docId = safeId(programId)
        val path = "users/$userId/custom_programs/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            programsCol(uid).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun serializeProgram(uid: String, program: CustomWorkoutProgram): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to program.name.trim().take(100).ifBlank { "Özel Program" },
        "description" to program.description.trim().take(500),
        "isActive" to program.isActive,
        "archived" to program.archived,
        "days" to serializeDays(program.days)
    )

    private fun serializeDays(days: List<CustomPlanDay>): List<Map<String, Any>> =
        CustomProgramHelpers.normalizeWeekDays(days).map { day ->
            mapOf(
                "dayIndex" to day.dayIndex.coerceIn(0L, 6L),
                "title" to day.title.trim().take(100),
                "isRestDay" to day.isRestDay,
                "exercises" to day.exercises.take(30).map { serializeExercise(it) }
            )
        }

    private fun serializeExercise(ex: CustomPlanExercise): Map<String, Any> = mapOf(
        "id" to ex.id.ifBlank { "cpe_${UUID.randomUUID().toString().replace("-", "").take(10)}" }.take(64),
        "exerciseId" to ex.exerciseId.take(64),
        "exerciseName" to ex.exerciseName.trim().take(100),
        "muscleGroup" to ex.muscleGroup.take(32),
        "secondaryMuscleGroups" to ex.secondaryMuscleGroups.distinct().take(6),
        "equipment" to ex.equipment.trim().take(60),
        "sets" to ex.sets.coerceIn(1L, 20L),
        "targetReps" to ex.targetReps.trim().take(32).ifBlank { "8-12" },
        "restSeconds" to ex.restSeconds.coerceIn(10L, 600L),
        "notes" to ex.notes.trim().take(400),
        "supersetGroup" to ex.supersetGroup.trim().take(12)
    )

    private fun extractFsError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
