package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AssistantAction
import com.example.data.model.AssistantActionStatus
import com.example.data.model.AssistantActionType
import com.example.data.model.AssistantMessage
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSuccessContainer
import com.example.ui.theme.GymSurface
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymSurfaceLowest
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning
import com.example.ui.theme.JetBrainsMonoFamily

private sealed interface MessageSegment {
    data class Prose(val text: String) : MessageSegment
    data class CodeBlock(val language: String, val code: String) : MessageSegment
}

private fun parseMessageSegments(raw: String): List<MessageSegment> {
    if (!raw.contains("```")) return listOf(MessageSegment.Prose(raw))
    val result = mutableListOf<MessageSegment>()
    val regex = Regex("```([a-zA-Z0-9_-]*)\\s*\\n?([\\s\\S]*?)```")
    var cursor = 0
    for (match in regex.findAll(raw)) {
        if (match.range.first > cursor) {
            val prose = raw.substring(cursor, match.range.first).trim()
            if (prose.isNotEmpty()) result.add(MessageSegment.Prose(prose))
        }
        val lang = match.groupValues[1].ifBlank { "prompt" }
        val code = match.groupValues[2].trim()
        if (code.isNotEmpty()) result.add(MessageSegment.CodeBlock(lang, code))
        cursor = match.range.last + 1
    }
    if (cursor < raw.length) {
        val tail = raw.substring(cursor).trim()
        if (tail.isNotEmpty()) result.add(MessageSegment.Prose(tail))
    }
    return if (result.isEmpty()) listOf(MessageSegment.Prose(raw)) else result
}

@Composable
fun AssistantMessageBubble(
    message: AssistantMessage,
    onNavigateAction: (AssistantMessage, AssistantAction) -> Unit,
    onConfirmAction: (AssistantMessage, AssistantAction) -> Unit,
    onDismissAction: (AssistantMessage, AssistantAction) -> Unit,
    onOpenExerciseBuilder: (AssistantMessage, AssistantAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val segments = remember(message.text) {
        if (message.isUser) listOf(MessageSegment.Prose(message.text))
        else parseMessageSegments(message.text)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!message.isUser) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(GymRedContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SmartToy,
                    contentDescription = "AI Asistan",
                    tint = GymRed,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.widthIn(max = if (message.isUser) 300.dp else 340.dp),
            horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = if (message.isUser) GymRedContainer else GymSurface,
                shape = RoundedCornerShape(
                    topStart = if (message.isUser) 18.dp else 6.dp,
                    topEnd = if (message.isUser) 6.dp else 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (message.isUser) GymRed.copy(alpha = 0.45f) else GymOutline
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    segments.forEach { seg ->
                        when (seg) {
                            is MessageSegment.Prose -> {
                                Text(
                                    text = seg.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                    color = GymTextPrimary
                                )
                            }
                            is MessageSegment.CodeBlock -> {
                                Surface(
                                    color = GymSurfaceLowest,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, GymOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = seg.language.uppercase(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = GymRed,
                                                fontWeight = FontWeight.Bold
                                            )
                                            TextButton(
                                                onClick = { copyToClipboard(context, seg.code) },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 36.dp)
                                                    .testTag("assistant_copy_prompt_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.ContentCopy,
                                                    contentDescription = "Kopyala",
                                                    tint = GymTextSecondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Kopyala",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = GymTextSecondary
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                            Text(
                                                text = seg.code,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    lineHeight = 18.sp
                                                ),
                                                color = GymTextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (message.actions.isNotEmpty()) {
                message.actions.forEach { action ->
                    AssistantActionCard(
                        action = action,
                        onNavigate = { onNavigateAction(message, action) },
                        onConfirm = { onConfirmAction(message, action) },
                        onDismiss = { onDismissAction(message, action) },
                        onOpenExerciseBuilder = { onOpenExerciseBuilder(message, action) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistantActionCard(
    action: AssistantAction,
    onNavigate: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onOpenExerciseBuilder: () -> Unit
) {
    when (action.actionType) {
        AssistantActionType.NAVIGATE -> {
            OutlinedButton(
                onClick = onNavigate,
                border = BorderStroke(1.dp, GymRed.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = GymSurfaceLow,
                    contentColor = GymTextPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("assistant_nav_action_${action.route}")
            ) {
                Text(
                    text = action.label.ifBlank { "Ekrana Git" },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = GymRed,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        AssistantActionType.OPEN_EXERCISE_BUILDER -> {
            Surface(
                color = GymSurfaceHigh,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GymRed.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Build,
                            contentDescription = null,
                            tint = GymRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = action.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = GymTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (action.detail.isNotBlank()) {
                        Text(
                            text = action.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextSecondary
                        )
                    }
                    Button(
                        onClick = onOpenExerciseBuilder,
                        colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("assistant_open_exercise_builder")
                    ) {
                        Text("Oluşturucuyu Aç", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        AssistantActionType.UPDATE_PREFERENCES -> {
            val status = action.actionStatus
            Surface(
                color = GymSurfaceHigh,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    when (status) {
                        AssistantActionStatus.EXECUTED -> GymSuccess.copy(alpha = 0.6f)
                        AssistantActionStatus.DISMISSED -> GymOutline
                        AssistantActionStatus.PENDING -> GymWarning.copy(alpha = 0.7f)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = if (status == AssistantActionStatus.EXECUTED) GymSuccess else GymWarning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = action.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = GymTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (action.detail.isNotBlank()) {
                        Text(
                            text = action.detail,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = GymTextSecondary
                        )
                    }
                    when (status) {
                        AssistantActionStatus.PENDING -> {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = onConfirm,
                                    colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("assistant_confirm_action_button")
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Onayla")
                                }
                                OutlinedButton(
                                    onClick = onDismiss,
                                    border = BorderStroke(1.dp, GymOutline),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("assistant_dismiss_action_button")
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = GymTextSecondary)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("İptal", color = GymTextSecondary)
                                }
                            }
                        }
                        AssistantActionStatus.EXECUTED -> {
                            Surface(color = GymSuccessContainer, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "Onaylandı ve uygulandı",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GymSuccess,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        AssistantActionStatus.DISMISSED -> {
                            Text(
                                text = "İptal edildi",
                                style = MaterialTheme.typography.labelSmall,
                                color = GymTextMuted
                            )
                        }
                    }
                }
            }
        }

        AssistantActionType.UNSUPPORTED -> {
            Surface(
                color = GymSurfaceLow,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, GymOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = GymWarning,
                        modifier = Modifier.size(16.dp)
                    )
                    Column {
                        Text(
                            text = action.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = GymTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (action.detail.isNotBlank()) {
                            Text(
                                text = action.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = GymTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AssistantTypingIndicator(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "typing_dots")
    val a1 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse), label = "d1"
    )
    val a2 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(550, delayMillis = 150), RepeatMode.Reverse), label = "d2"
    )
    val a3 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(550, delayMillis = 300), RepeatMode.Reverse), label = "d3"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(GymRedContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.SmartToy, contentDescription = null, tint = GymRed, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            color = GymSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, GymOutline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(a1, a2, a3).forEach { alphaVal ->
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(alphaVal)
                            .clip(CircleShape)
                            .background(GymRed)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Düşünüyor...",
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextMuted
                )
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("AI Studio Prompt", text))
    Toast.makeText(context, "Kopyalandı", Toast.LENGTH_SHORT).show()
}
