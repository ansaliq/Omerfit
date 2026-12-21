package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.ProgramDay
import com.example.data.model.ProgramExercise
import com.example.data.model.ProgramStatus
import com.example.data.model.SmartProgram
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

class SmartProgramRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Firestore erişimi için Google hesabı ile giriş yapılmalıdır.")

    private fun programsCollection(uid: String) =
        db.collection("users").document(uid).collection("smart_programs")

    private fun safeId(raw: String): String =
        raw.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64).ifBlank {
            "prog_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        }

    fun observePrograms(userId: String): Flow<List<SmartProgram>> = flow {
        val uid = userId.ifBlank { requireUserId() }
        val path = "users/$uid/smart_programs"
        emitAll(
            programsCollection(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SmartProgram::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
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

    suspend fun createProgram(userId: String, program: SmartProgram): Result<String> {
        val docId = safeId(program.id.ifBlank { "prog_${UUID.randomUUID().toString().replace("-", "").take(14)}" })
        val path = "users/$userId/smart_programs/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val payload = serializeProgram(uid, program) + mapOf(
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            programsCollection(uid).document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProgram(userId: String, program: SmartProgram): Result<Unit> {
        val docId = safeId(program.id)
        val path = "users/$userId/smart_programs/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val updates = mapOf(
                "name" to program.name.trim().take(120).ifBlank { "Antrenman Programı" },
                "goalSummary" to program.goalSummary.trim().take(300),
                "experienceLevel" to program.experienceLevel.takeIf {
                    it in setOf("BEGINNER", "INTERMEDIATE", "ADVANCED")
                }.orEmpty().ifBlank { "BEGINNER" },
                "daysPerWeek" to program.daysPerWeek.coerceIn(1L, 7L),
                "sessionDurationMinutes" to program.sessionDurationMinutes.coerceIn(20L, 180L),
                "status" to program.status.takeIf { it in setOf("ACTIVE", "PAUSED", "ARCHIVED") }.orEmpty().ifBlank { "ACTIVE" },
                "coachNotes" to program.coachNotes.trim().take(1500),
                "recoveryNotes" to program.recoveryNotes.trim().take(1000),
                "progressionGuidance" to program.progressionGuidance.trim().take(1000),
                "days" to serializeDays(program.days),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            programsCollection(uid).document(docId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setProgramStatus(userId: String, programId: String, status: ProgramStatus): Result<Unit> {
        val docId = safeId(programId)
        val path = "users/$userId/smart_programs/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            programsCollection(uid).document(docId).update(
                mapOf(
                    "status" to status.key,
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

    suspend fun duplicateProgram(userId: String, source: SmartProgram): Result<String> {
        val resetDays = source.days.map { day ->
            day.copy(
                completed = false,
                completedAtMillis = null,
                completedWorkoutId = "",
                exercises = day.exercises.map { ex ->
                    ex.copy(id = "pe_${UUID.randomUUID().toString().replace("-", "").take(10)}")
                }
            )
        }
        val copy = source.copy(
            id = "",
            userId = userId,
            name = "${source.name} (Kopya)".take(120),
            status = ProgramStatus.PAUSED.key,
            days = resetDays
        )
        return createProgram(userId, copy)
    }

    suspend fun deleteProgram(userId: String, programId: String): Result<Unit> {
        val docId = safeId(programId)
        val path = "users/$userId/smart_programs/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            programsCollection(uid).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun serializeProgram(uid: String, program: SmartProgram): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to program.name.trim().take(120).ifBlank { "Antrenman Programı" },
        "goalSummary" to program.goalSummary.trim().take(300),
        "experienceLevel" to program.experienceLevel.takeIf {
            it in setOf("BEGINNER", "INTERMEDIATE", "ADVANCED")
        }.orEmpty().ifBlank { "BEGINNER" },
        "daysPerWeek" to program.daysPerWeek.coerceIn(1L, 7L),
        "sessionDurationMinutes" to program.sessionDurationMinutes.coerceIn(20L, 180L),
        "status" to program.status.takeIf { it in setOf("ACTIVE", "PAUSED", "ARCHIVED") }.orEmpty().ifBlank { "ACTIVE" },
        "coachNotes" to program.coachNotes.trim().take(1500),
        "recoveryNotes" to program.recoveryNotes.trim().take(1000),
        "progressionGuidance" to program.progressionGuidance.trim().take(1000),
        "days" to serializeDays(program.days)
    )

    private fun serializeDays(days: List<ProgramDay>): List<Map<String, Any?>> =
        days.sortedBy { it.dayIndex }.take(7).map { day ->
            mapOf(
                "dayIndex" to day.dayIndex.coerceIn(0L, 6L),
                "title" to day.title.trim().take(100),
                "isRestDay" to day.isRestDay,
                "muscleGroups" to day.muscleGroups.take(10),
                "estimatedMinutes" to day.estimatedMinutes.coerceIn(0L, 240L),
                "completed" to day.completed,
                "completedAtMillis" to day.completedAtMillis,
                "completedWorkoutId" to day.completedWorkoutId.take(128),
                "exercises" to day.exercises.take(20).map { serializeExercise(it) }
            )
        }

    private fun serializeExercise(ex: ProgramExercise): Map<String, Any?> = mapOf(
        "id" to ex.id.ifBlank { "pe_${UUID.randomUUID().toString().replace("-", "").take(10)}" }.take(64),
        "exerciseId" to ex.exerciseId.take(64),
        "exerciseName" to ex.exerciseName.trim().take(100),
        "muscleGroup" to ex.muscleGroup.take(32),
        "sets" to ex.sets.coerceIn(1L, 12L),
        "repRange" to ex.repRange.trim().take(32).ifBlank { "8-12" },
        "restSeconds" to ex.restSeconds.coerceIn(15L, 600L),
        "suggestedWeightKg" to ex.suggestedWeightKg?.takeIf { it >= 0.0 && it <= 1500.0 },
        "rationale" to ex.rationale.trim().take(400),
        "alternatives" to ex.alternatives.map { it.trim().take(100) }.filter { it.isNotEmpty() }.take(4)
    )

    private fun extractFsError(error: Throwable): FirebaseFirestoreException? {
        var cursor: Throwable? = error
        while (cursor != null) {
            if (cursor is FirebaseFirestoreException) return cursor
            cursor = cursor.cause
        }
        return null
    }
}
