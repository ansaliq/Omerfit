package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.UiState
import com.example.data.analysis.AppKnowledgeRegistry
import com.example.data.model.AssistantAction
import com.example.data.model.AssistantConversation
import com.example.data.model.AssistantMessage
import com.example.ui.components.AssistantMessageBubble
import com.example.ui.components.AssistantTypingIndicator
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSurface
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.voice.VoiceInputHelper
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppAssistantScreen(
    conversationsState: UiState<List<AssistantConversation>>,
    messagesState: UiState<List<AssistantMessage>>,
    activeConversationId: String,
    lastContextRoute: String,
    shareStatsEnabled: Boolean,
    voiceLanguageTag: String,
    isSending: Boolean,
    errorMessage: String?,
    onSendMessage: (String) -> Unit,
    onStartNewConversation: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onToggleShareStats: () -> Unit,
    onToggleVoiceLanguage: () -> Unit,
    onClearError: () -> Unit,
    onRetry: () -> Unit,
    onNavigateRoute: (String) -> Unit,
    onConfirmAction: (AssistantMessage, AssistantAction) -> Unit,
    onDismissAction: (AssistantMessage, AssistantAction) -> Unit,
    onOpenExerciseBuilderFromAction: (AssistantMessage, AssistantAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var voiceNotice by remember { mutableStateOf<String?>(null) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<AssistantConversation?>(null) }

    val listState = rememberLazyListState()
    val contextTitle = remember(lastContextRoute) {
        AppKnowledgeRegistry.screenTitle(lastContextRoute)
    }
    val suggestions = remember(lastContextRoute) {
        AppKnowledgeRegistry.suggestedQuestionsForRoute(lastContextRoute)
    }

    val voiceHelper = remember(context) {
        VoiceInputHelper(
            context = context,
            onListeningChanged = { listening -> isListening = listening },
            onPartialText = { partial -> inputText = partial.take(1500) },
            onFinalText = { finalText ->
                inputText = finalText.take(1500)
                voiceNotice = null
            },
            onError = { err -> voiceNotice = err }
        )
    }

    DisposableEffect(voiceHelper) {
        onDispose { voiceHelper.stop() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceNotice = null
            voiceHelper.start(voiceLanguageTag)
        } else {
            voiceNotice = "Sesli giriş için mikrofon izni vermeniz gerekiyor."
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val activeConvTitle = (conversationsState as? UiState.Success)?.data
        ?.firstOrNull { it.id == activeConversationId }
        ?.title
        ?: "AI Uygulama Asistanı"

    LaunchedEffect(messages.size, isSending) {
        val totalItems = messages.size + (if (isSending) 1 else 0)
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GymBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // --- Header ---
            Surface(color = GymSurfaceLow, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GymRedContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SmartToy,
                                contentDescription = "AI Asistan",
                                tint = GymRed,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeConvTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = GymTextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Bağlam: $contextTitle",
                                style = MaterialTheme.typography.labelSmall,
                                color = GymRed,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { showHistorySheet = true },
                            modifier = Modifier.testTag("assistant_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = "Sohbet geçmişi",
                                tint = GymTextPrimary
                            )
                        }
                        IconButton(
                            onClick = {
                                onStartNewConversation()
                                inputText = ""
                                voiceNotice = null
                            },
                            modifier = Modifier.testTag("assistant_new_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddComment,
                                contentDescription = "Yeni sohbet",
                                tint = GymRed
                            )
                        }
                    }

                    // Context + Privacy strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (shareStatsEnabled) GymSuccess.copy(alpha = 0.14f) else GymSurfaceHigh,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(
                                1.dp,
                                if (shareStatsEnabled) GymSuccess.copy(alpha = 0.5f) else GymOutline
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onToggleShareStats)
                                .testTag("assistant_privacy_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = if (shareStatsEnabled) GymSuccess else GymTextMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (shareStatsEnabled) "İstatistik Paylaşımı: Açık" else "İstatistik Paylaşımı: Kapalı",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (shareStatsEnabled) GymSuccess else GymTextMuted,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Surface(
                            color = GymSurfaceHigh,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, GymOutline),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onToggleVoiceLanguage)
                                .testTag("assistant_voice_lang_toggle")
                        ) {
                            Text(
                                text = if (voiceLanguageTag == "tr-TR") "Ses: Türkçe" else "Voice: English",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = GymTextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = GymOutline, thickness = 0.75.dp)
                }
            }

            // --- Messages / Empty state ---
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (messagesState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = GymRed)
                        }
                    }
                    is UiState.Error -> {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = GymRed, modifier = Modifier.size(36.dp))
                                Text(messagesState.message, color = GymTextSecondary, textAlign = TextAlign.Center)
                            }
                        }
                    }
                    is UiState.Success -> {
                        if (messages.isEmpty() && !isSending) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item {
                                    Surface(
                                        color = GymSurface,
                                        shape = RoundedCornerShape(20.dp),
                                        border = BorderStroke(1.dp, GymRed.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(GymRedContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.SmartToy,
                                                        contentDescription = null,
                                                        tint = GymRed,
                                                        modifier = Modifier.size(26.dp)
                                                    )
                                                }
                                                Column {
                                                    Text(
                                                        text = "Merhaba! Ben AI Asistanın.",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = GymTextPrimary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "Türkçe & English • Gemini AI Logic",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = GymRed
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "Uygulamadaki tüm ekranları, ayarları ve antrenman verilerini anlarım. Sana adım adım yol gösterebilir, ekranlara doğrudan götürebilir, ayar güncellemesi önerebilir ve yeni özellik fikirleri için hazır Google AI Studio promptları üretebilirim.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = GymTextSecondary
                                            )
                                        }
                                    }
                                }

                                item {
                                    Text(
                                        text = "Hızlı Sorular ($contextTitle bağlamında)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = GymTextSecondary,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }

                                items(suggestions) { q ->
                                    Surface(
                                        color = GymSurfaceLow,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, GymOutline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSendMessage(q) }
                                            .testTag("assistant_suggestion_chip")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = q,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = GymTextPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Send,
                                                contentDescription = null,
                                                tint = GymRed,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(messages, key = { it.id.ifBlank { it.hashCode().toString() } }) { msg ->
                                    AssistantMessageBubble(
                                        message = msg,
                                        onNavigateAction = { m, act ->
                                            onConfirmAction(m, act)
                                            onNavigateRoute(act.route)
                                        },
                                        onConfirmAction = onConfirmAction,
                                        onDismissAction = onDismissAction,
                                        onOpenExerciseBuilder = onOpenExerciseBuilderFromAction
                                    )
                                }
                                if (isSending) {
                                    item(key = "typing_indicator") {
                                        AssistantTypingIndicator()
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // --- Error / Voice Notices ---
            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    color = GymRedContainer,
                    border = BorderStroke(1.dp, GymRed.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = GymRed, modifier = Modifier.size(18.dp))
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onRetry,
                            modifier = Modifier.testTag("assistant_retry_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Tekrar dene", tint = Color.White)
                        }
                        IconButton(onClick = onClearError) {
                            Icon(Icons.Filled.Close, contentDescription = "Kapat", tint = GymTextSecondary)
                        }
                    }
                }
            }

            if (!voiceNotice.isNullOrBlank()) {
                Surface(color = GymSurfaceHigh, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = voiceNotice.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = GymTextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { voiceNotice = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Kapat", tint = GymTextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // --- Input Bar ---
            Surface(color = GymSurfaceLow, modifier = Modifier.fillMaxWidth()) {
                Column {
                    HorizontalDivider(color = GymOutline, thickness = 0.75.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val micBg by animateColorAsState(
                            if (isListening) GymRed else GymSurfaceHigh,
                            label = "mic_bg"
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(micBg)
                                .clickable {
                                    if (isListening) {
                                        voiceHelper.stop()
                                    } else {
                                        val hasPerm = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasPerm) {
                                            voiceNotice = null
                                            voiceHelper.start(voiceLanguageTag)
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                }
                                .testTag("assistant_mic_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = if (isListening) "Dinlemeyi durdur" else "Sesli sor",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { if (it.length <= 1500) inputText = it },
                            placeholder = {
                                Text(
                                    text = if (isListening) "Dinleniyor..." else "Soru sor veya özellik fikri yaz...",
                                    color = GymTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = false,
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (inputText.isNotBlank() && !isSending) {
                                        onSendMessage(inputText)
                                        inputText = ""
                                    }
                                }
                            ),
                            shape = RoundedCornerShape(22.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GymRed,
                                unfocusedBorderColor = GymOutline,
                                focusedContainerColor = GymSurface,
                                unfocusedContainerColor = GymSurface,
                                focusedTextColor = GymTextPrimary,
                                unfocusedTextColor = GymTextPrimary,
                                cursorColor = GymRed
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("assistant_input_field")
                        )

                        val canSend = inputText.isNotBlank() && !isSending
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (canSend) GymRed else GymSurfaceHigh)
                                .clickable(enabled = canSend) {
                                    onSendMessage(inputText)
                                    inputText = ""
                                }
                                .testTag("assistant_send_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Gönder",
                                tint = if (canSend) Color.White else GymTextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // --- History Modal Sheet ---
    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val dateFormat = remember { SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("tr-TR")) }
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState,
            containerColor = GymSurfaceLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sohbet Geçmişi",
                        style = MaterialTheme.typography.titleLarge,
                        color = GymTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = {
                            onStartNewConversation()
                            showHistorySheet = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Yeni Sohbet")
                    }
                }

                when (conversationsState) {
                    is UiState.Loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GymRed)
                    }
                    is UiState.Error -> Text(conversationsState.message, color = GymRed)
                    is UiState.Success -> {
                        if (conversationsState.data.isEmpty()) {
                            Text(
                                text = "Henüz kayıtlı sohbet yok. İlk sorunu yazarak başlayabilirsin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = GymTextSecondary,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 380.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(conversationsState.data, key = { it.id }) { conv ->
                                    val isCurrent = conv.id == activeConversationId
                                    Surface(
                                        color = if (isCurrent) GymRedContainer else GymSurface,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, if (isCurrent) GymRed else GymOutline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                onSelectConversation(conv.id)
                                                showHistorySheet = false
                                            }
                                            .testTag("assistant_history_item")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = conv.title.ifBlank { "Sohbet" },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = GymTextPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (conv.lastMessagePreview.isNotBlank()) {
                                                    Text(
                                                        text = conv.lastMessagePreview,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = GymTextSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                val dateStr = conv.updatedAt?.toDate()?.let { dateFormat.format(it) }.orEmpty()
                                                Text(
                                                    text = "${conv.messageCount} mesaj${if (dateStr.isNotBlank()) " • $dateStr" else ""}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = GymTextMuted
                                                )
                                            }
                                            IconButton(onClick = { deleteCandidate = conv }) {
                                                Icon(
                                                    imageVector = Icons.Filled.DeleteOutline,
                                                    contentDescription = "Sohbeti sil",
                                                    tint = GymTextMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteCandidate?.let { conv ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = GymSurfaceLow,
            title = { Text("Sohbet Silinsin mi?", color = GymTextPrimary) },
            text = { Text("\"${conv.title}\" ve tüm mesajları kalıcı olarak silinecek.", color = GymTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteConversation(conv.id)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                    modifier = Modifier.testTag("assistant_delete_confirm_button")
                ) {
                    Text("Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("İptal", color = GymTextSecondary)
                }
            }
        )
    }
}
