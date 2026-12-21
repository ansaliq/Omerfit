package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AssistantAction
import com.example.data.model.AssistantConversation
import com.example.data.model.AssistantMessage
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

class AssistantRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Firestore erişimi için Google hesabı ile giriş yapılmalıdır.")

    private fun conversationsCol(uid: String) =
        db.collection("users").document(uid).collection("assistant_conversations")

    private fun messagesCol(uid: String, convId: String) =
        conversationsCol(uid).document(convId).collection("messages")

    fun generateConversationId(): String =
        "conv_${UUID.randomUUID().toString().replace("-", "").take(14)}"

    private fun generateMessageId(): String =
        "msg_${UUID.randomUUID().toString().replace("-", "").take(14)}"

    fun observeConversations(userId: String): Flow<List<AssistantConversation>> = flow {
        val uid = userId.ifBlank { requireUserId() }
        val path = "users/$uid/assistant_conversations"
        emitAll(
            conversationsCol(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AssistantConversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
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

    fun observeMessages(userId: String, conversationId: String): Flow<List<AssistantMessage>> = flow {
        if (conversationId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val uid = userId.ifBlank { requireUserId() }
        val path = "users/$uid/assistant_conversations/$conversationId/messages"
        emitAll(
            messagesCol(uid, conversationId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AssistantMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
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

    suspend fun createConversationWithUserMessage(
        userId: String,
        conversationId: String,
        title: String,
        lastScreenRoute: String,
        userText: String
    ): Result<AssistantMessage> {
        val msgId = generateMessageId()
        val path = "users/$userId/assistant_conversations/$conversationId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val cleanTitle = title.trim().take(100).ifBlank { "Yeni Sohbet" }
            val cleanPreview = userText.trim().take(200)
            val cleanText = userText.trim().take(8000)

            val convPayload = mapOf<String, Any>(
                "userId" to uid,
                "title" to cleanTitle,
                "lastMessagePreview" to cleanPreview,
                "messageCount" to 1L,
                "lastScreenRoute" to lastScreenRoute.take(64),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val msgPayload = mapOf<String, Any>(
                "userId" to uid,
                "role" to "user",
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(conversationsCol(uid).document(conversationId), convPayload)
            batch.set(messagesCol(uid, conversationId).document(msgId), msgPayload)
            batch.commit().await()

            Result.success(
                AssistantMessage(id = msgId, userId = uid, role = "user", text = cleanText)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendMessage(
        userId: String,
        conversationId: String,
        role: String,
        text: String,
        actions: List<AssistantAction> = emptyList(),
        sourceModel: String = "",
        nextMessageCount: Long,
        lastScreenRoute: String = ""
    ): Result<AssistantMessage> {
        val msgId = generateMessageId()
        val path = "users/$userId/assistant_conversations/$conversationId/messages/$msgId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val cleanText = text.trim().take(8000).ifBlank { " " }
            val safeRole = if (role == "assistant") "assistant" else "user"
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("role", safeRole)
                put("text", cleanText)
                if (actions.isNotEmpty()) {
                    put("actions", serializeActions(actions.take(6)))
                }
                if (sourceModel.isNotBlank()) {
                    put("sourceModel", sourceModel.take(80))
                }
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val convUpdates = buildMap<String, Any> {
                put("lastMessagePreview", cleanText.replace("\n", " ").take(200))
                put("messageCount", nextMessageCount.coerceIn(0L, 2000L))
                if (lastScreenRoute.isNotBlank()) {
                    put("lastScreenRoute", lastScreenRoute.take(64))
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val batch = db.batch()
            batch.set(messagesCol(uid, conversationId).document(msgId), payload)
            batch.update(conversationsCol(uid).document(conversationId), convUpdates)
            batch.commit().await()

            Result.success(
                AssistantMessage(
                    id = msgId,
                    userId = uid,
                    role = safeRole,
                    text = cleanText,
                    actions = actions.take(6),
                    sourceModel = sourceModel.take(80)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMessageActions(
        userId: String,
        conversationId: String,
        messageId: String,
        actions: List<AssistantAction>
    ): Result<Unit> {
        val path = "users/$userId/assistant_conversations/$conversationId/messages/$messageId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            messagesCol(uid, conversationId).document(messageId)
                .update(
                    mapOf(
                        "actions" to serializeActions(actions.take(6)),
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

    suspend fun deleteConversation(userId: String, conversationId: String): Result<Unit> {
        val path = "users/$userId/assistant_conversations/$conversationId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val msgs = messagesCol(uid, conversationId).get().await()
            val chunks = msgs.documents.chunked(400)
            if (chunks.isEmpty()) {
                conversationsCol(uid).document(conversationId).delete().await()
            } else {
                chunks.forEachIndexed { idx, chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    if (idx == chunks.lastIndex) {
                        batch.delete(conversationsCol(uid).document(conversationId))
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun serializeActions(actions: List<AssistantAction>): List<Map<String, Any>> =
        actions.map { a ->
            mapOf(
                "id" to a.id.take(64),
                "type" to a.type.take(40),
                "label" to a.label.take(80),
                "route" to a.route.take(64),
                "detail" to a.detail.take(240),
                "payloadJson" to a.payloadJson.take(1000),
                "requiresConfirmation" to a.requiresConfirmation,
                "status" to a.status.take(24)
            )
        }

    private fun extractFsError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
