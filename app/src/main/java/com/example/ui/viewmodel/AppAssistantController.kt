package com.example.ui.viewmodel

import android.util.Log
import com.example.core.UiState
import com.example.core.mapFirestoreErrorToTurkish
import com.example.data.analysis.AppAssistantAiService
import com.example.data.analysis.AppKnowledgeRegistry
import com.example.data.analysis.mapAssistantErrorToTurkish
import com.example.data.model.AssistantAction
import com.example.data.model.AssistantActionStatus
import com.example.data.model.AssistantActionType
import com.example.data.model.AssistantContextSnapshot
import com.example.data.model.AssistantConversation
import com.example.data.model.AssistantMessage
import com.example.data.model.AssistantRateLimiter
import com.example.data.repository.AssistantRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject

@OptIn(ExperimentalCoroutinesApi::class)
class AppAssistantController(
    private val scope: CoroutineScope,
    private val repository: AssistantRepository,
    private val aiService: AppAssistantAiService,
    private val userId: String,
    private val buildContextSnapshot: (currentRoute: String, shareStats: Boolean) -> AssistantContextSnapshot,
    private val onApplyPreferences: (
        weeklyGoalDays: Int?,
        preferredUnit: String?,
        defaultRestSeconds: Int?
    ) -> Unit,
    private val emitEvent: (String) -> Unit
) {
    private val rateLimiter = AssistantRateLimiter(maxRequestsPerWindow = 10, windowMillis = 60_000L)

    val conversationsState: StateFlow<UiState<List<AssistantConversation>>> =
        repository.observeConversations(userId)
            .map<List<AssistantConversation>, UiState<List<AssistantConversation>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = extractFsError(error)
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Conversations stream error", fsError ?: error)
                emit(UiState.Error(mapFirestoreErrorToTurkish(fsError ?: error)))
            }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _activeConversationId = MutableStateFlow("")
    val activeConversationId: StateFlow<String> = _activeConversationId.asStateFlow()

    val messagesState: StateFlow<UiState<List<AssistantMessage>>> =
        _activeConversationId
            .flatMapLatest { convId ->
                if (convId.isBlank()) flowOf(UiState.Success(emptyList()))
                else repository.observeMessages(userId, convId)
                    .map<List<AssistantMessage>, UiState<List<AssistantMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsError = extractFsError(error)
                        if (fsError == null && error is CancellationException) throw error
                        Log.w(TAG, "Messages stream error", fsError ?: error)
                        emit(UiState.Error(mapFirestoreErrorToTurkish(fsError ?: error)))
                    }
            }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private val _lastContextRoute = MutableStateFlow("dashboard")
    val lastContextRoute: StateFlow<String> = _lastContextRoute.asStateFlow()

    private val _shareStatsEnabled = MutableStateFlow(true)
    val shareStatsEnabled: StateFlow<Boolean> = _shareStatsEnabled.asStateFlow()

    private val _voiceLanguageTag = MutableStateFlow("tr-TR")
    val voiceLanguageTag: StateFlow<String> = _voiceLanguageTag.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _lastFailedPrompt = MutableStateFlow<String?>(null)

    fun updateContextRoute(route: String) {
        if (route != "ai_assistant" && route in AppKnowledgeRegistry.validNavigationRoutes) {
            _lastContextRoute.value = route
        }
    }

    fun toggleShareStats() {
        _shareStatsEnabled.value = !_shareStatsEnabled.value
        val msg = if (_shareStatsEnabled.value) {
            "Antrenman istatistikleri asistanla paylaşılacak."
        } else {
            "İstatistik paylaşımı kapatıldı. Asistan yalnızca uygulama rehberi olarak yanıt verir."
        }
        emitEvent(msg)
    }

    fun toggleVoiceLanguage() {
        _voiceLanguageTag.value = if (_voiceLanguageTag.value == "tr-TR") "en-US" else "tr-TR"
    }

    fun startNewConversation() {
        _activeConversationId.value = ""
        _errorMessage.value = null
        _lastFailedPrompt.value = null
    }

    fun selectConversation(conversationId: String) {
        _activeConversationId.value = conversationId
        _errorMessage.value = null
        _lastFailedPrompt.value = null
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun retryLastPrompt() {
        val last = _lastFailedPrompt.value ?: return
        sendMessage(last, skipUserWriteIfLastMatches = true)
    }

    fun deleteConversation(conversationId: String) {
        scope.launch {
            repository.deleteConversation(userId, conversationId)
                .onSuccess {
                    if (_activeConversationId.value == conversationId) {
                        _activeConversationId.value = ""
                    }
                    emitEvent("Sohbet silindi.")
                }
                .onFailure { emitEvent(mapFirestoreErrorToTurkish(it)) }
        }
    }

    fun sendMessage(rawText: String, skipUserWriteIfLastMatches: Boolean = false) {
        val text = rawText.trim().take(MAX_INPUT_CHARS)
        if (text.isEmpty() || _isSending.value) return

        val waitSeconds = rateLimiter.checkAndRecord()
        if (waitSeconds > 0) {
            _errorMessage.value = "Çok hızlı istek gönderildi. Lütfen $waitSeconds saniye bekleyin."
            return
        }

        _errorMessage.value = null
        _lastFailedPrompt.value = null

        val contextRoute = _lastContextRoute.value
        val ctx = buildContextSnapshot(contextRoute, _shareStatsEnabled.value)
        val existingMessages = (messagesState.value as? UiState.Success)?.data.orEmpty()

        scope.launch {
            _isSending.value = true
            try {
                var convId = _activeConversationId.value
                var messageCount = existingMessages.size.toLong()
                val historyForAi = if (skipUserWriteIfLastMatches && existingMessages.lastOrNull()?.isUser == true) {
                    existingMessages.dropLast(1)
                } else {
                    existingMessages
                }

                if (convId.isBlank()) {
                    val newId = repository.generateConversationId()
                    val title = text.replace("\n", " ").take(48).ifBlank { "Yeni Sohbet" }
                    repository.createConversationWithUserMessage(
                        userId = userId,
                        conversationId = newId,
                        title = title,
                        lastScreenRoute = contextRoute,
                        userText = text
                    ).getOrElse { err ->
                        _errorMessage.value = mapFirestoreErrorToTurkish(err)
                        _lastFailedPrompt.value = text
                        return@launch
                    }
                    convId = newId
                    _activeConversationId.value = newId
                    messageCount = 1L
                } else if (!(skipUserWriteIfLastMatches && existingMessages.lastOrNull()?.let { it.isUser && it.text == text } == true)) {
                    repository.appendMessage(
                        userId = userId,
                        conversationId = convId,
                        role = "user",
                        text = text,
                        nextMessageCount = messageCount + 1L,
                        lastScreenRoute = contextRoute
                    ).getOrElse { err ->
                        _errorMessage.value = mapFirestoreErrorToTurkish(err)
                        _lastFailedPrompt.value = text
                        return@launch
                    }
                    messageCount += 1L
                }

                val reply = aiService.sendMessage(
                    userText = text,
                    historyMessages = historyForAi,
                    contextSnapshot = ctx
                )

                repository.appendMessage(
                    userId = userId,
                    conversationId = convId,
                    role = "assistant",
                    text = reply.text,
                    actions = reply.actions,
                    sourceModel = reply.sourceModel,
                    nextMessageCount = messageCount + 1L,
                    lastScreenRoute = contextRoute
                ).onFailure { err ->
                    _errorMessage.value = mapFirestoreErrorToTurkish(err)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI assistant request failed", e)
                _errorMessage.value = mapAssistantErrorToTurkish(e)
                _lastFailedPrompt.value = text
            } finally {
                _isSending.value = false
            }
        }
    }

    fun confirmAction(message: AssistantMessage, action: AssistantAction) {
        if (action.actionStatus != AssistantActionStatus.PENDING) return
        when (action.actionType) {
            AssistantActionType.UPDATE_PREFERENCES -> {
                val json = try {
                    JSONObject(action.payloadJson)
                } catch (_: Exception) {
                    null
                }
                if (json == null) {
                    emitEvent("Tercih verisi okunamadı.")
                    return
                }
                val weeklyGoal = if (json.has("weeklyGoalDays")) json.optInt("weeklyGoalDays").coerceIn(1, 7) else null
                val unit = if (json.has("preferredUnit")) json.optString("preferredUnit").takeIf { it == "kg" || it == "lb" } else null
                val restSec = if (json.has("defaultRestSeconds")) json.optInt("defaultRestSeconds").coerceIn(15, 600) else null
                onApplyPreferences(weeklyGoal, unit, restSec)
                markActionStatus(message, action.id, AssistantActionStatus.EXECUTED)
            }
            AssistantActionType.NAVIGATE,
            AssistantActionType.OPEN_EXERCISE_BUILDER -> {
                markActionStatus(message, action.id, AssistantActionStatus.EXECUTED)
            }
            AssistantActionType.UNSUPPORTED -> Unit
        }
    }

    fun dismissAction(message: AssistantMessage, action: AssistantAction) {
        if (action.actionStatus != AssistantActionStatus.PENDING) return
        markActionStatus(message, action.id, AssistantActionStatus.DISMISSED)
    }

    private fun markActionStatus(
        message: AssistantMessage,
        actionId: String,
        newStatus: AssistantActionStatus
    ) {
        val convId = _activeConversationId.value
        if (convId.isBlank() || message.id.isBlank()) return
        val updated = message.actions.map { act ->
            if (act.id == actionId) act.copy(status = newStatus.wire) else act
        }
        scope.launch {
            repository.updateMessageActions(userId, convId, message.id, updated)
                .onFailure { Log.w(TAG, "Failed to update action status: ${it.message}") }
        }
    }

    private fun extractFsError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "AppAssistantController"
        const val MAX_INPUT_CHARS = 1500
    }
}
