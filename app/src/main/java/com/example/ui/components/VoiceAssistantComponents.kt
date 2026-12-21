package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.voice.VoiceAssistantSettings
import com.example.voice.VoiceLanguage
import com.example.voice.VoiceRunState
import com.example.voice.VoiceRuntimeStatus
import kotlin.math.roundToInt

/**
 * Helper composable that wraps starting the foreground Voice Assistant service
 * with a clean Android 13+ POST_NOTIFICATIONS runtime request (gracefully proceeds even if denied).
 */
@Composable
fun rememberVoiceStartLauncher(
    onStartConfirmed: () -> Unit
): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onStartConfirmed()
    }
    return {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                onStartConfirmed()
            }
        } else {
            onStartConfirmed()
        }
    }
}

/**
 * Compact obsidian-black + crimson control bar displayed during an active workout.
 */
@Composable
fun VoiceWorkoutControlBar(
    settings: VoiceAssistantSettings,
    status: VoiceRuntimeStatus,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onToggleSilent: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val startWithPermission = rememberVoiceStartLauncher(onStart)
    val stateColor = when {
        status.audioInterrupted -> GymWarning
        !settings.enabled || settings.silentMode -> GymTextMuted
        status.runState == VoiceRunState.ACTIVE -> GymSuccess
        status.runState == VoiceRunState.PAUSED -> GymWarning
        else -> GymRed
    }
    val stateLabel = when {
        status.audioInterrupted -> "Ses kesintisi"
        !settings.enabled -> "Asistan kapalı"
        settings.silentMode -> "Sessiz mod"
        status.runState == VoiceRunState.ACTIVE -> "Aktif (${settings.language.code})"
        status.runState == VoiceRunState.PAUSED -> "Duraklatıldı"
        else -> "Hazır (Kilitli ekran destekli)"
    }

    Surface(
        color = GymSurfaceLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (status.runState == VoiceRunState.ACTIVE && settings.canSpeakNow) {
                GymRed.copy(alpha = 0.55f)
            } else GymOutline
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_workout_control_bar")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (status.runState == VoiceRunState.ACTIVE) GymRedContainer else GymSurfaceHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.RecordVoiceOver,
                        contentDescription = "Sesli antrenman asistanı",
                        tint = stateColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sesli Asistan",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = GymTextPrimary
                    )
                    Text(
                        text = stateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = stateColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onToggleSilent,
                    modifier = Modifier.testTag("voice_bar_silent_button")
                ) {
                    Icon(
                        imageVector = if (settings.silentMode) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (settings.silentMode) "Sessiz modu kapat" else "Sessiz modu aç",
                        tint = if (settings.silentMode) GymWarning else GymTextSecondary
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("voice_bar_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Sesli asistan ayarları",
                        tint = GymTextSecondary
                    )
                }
            }

            if (status.lastAnnouncement.isNotBlank() && status.runState != VoiceRunState.STOPPED) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = GymSurfaceHigh,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "\"${status.lastAnnouncement}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = GymTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            status.warningMessage?.let { warn ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = warn,
                    style = MaterialTheme.typography.labelSmall,
                    color = GymWarning
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (status.runState) {
                    VoiceRunState.STOPPED -> {
                        Button(
                            onClick = startWithPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("voice_bar_start_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Başlat")
                        }
                    }
                    VoiceRunState.ACTIVE -> {
                        OutlinedButton(
                            onClick = onPause,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("voice_bar_pause_button")
                        ) {
                            Icon(Icons.Filled.Pause, contentDescription = null, tint = GymWarning, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Duraklat", color = GymTextPrimary)
                        }
                        Button(
                            onClick = onStop,
                            colors = ButtonDefaults.buttonColors(containerColor = GymRedContainer, contentColor = GymRed),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("voice_bar_stop_button")
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Durdur")
                        }
                    }
                    VoiceRunState.PAUSED -> {
                        Button(
                            onClick = onResume,
                            colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("voice_bar_resume_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Devam Et")
                        }
                        OutlinedButton(
                            onClick = onStop,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("voice_bar_stop_button")
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, tint = GymRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Durdur", color = GymRed)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full customizable Voice Assistant settings card used in ProfileScreen and bottom sheet.
 */
@Composable
fun VoiceAssistantSettingsCard(
    settings: VoiceAssistantSettings,
    status: VoiceRuntimeStatus,
    onUpdateSettings: ((VoiceAssistantSettings) -> VoiceAssistantSettings) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val startWithPermission = rememberVoiceStartLauncher(onStart)

    GymCard(
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.testTag("voice_assistant_settings_card")
    ) {
        // Master toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GymRedContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.RecordVoiceOver,
                        contentDescription = null,
                        tint = GymRed,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Sesli Antrenman Asistanı",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = GymTextPrimary
                    )
                    Text(
                        text = "Android yerleşik TTS • Kilitli ekran uyumlu",
                        style = MaterialTheme.typography.bodySmall,
                        color = GymTextSecondary
                    )
                }
            }
            Switch(
                checked = settings.enabled,
                onCheckedChange = { checked -> onUpdateSettings { it.copy(enabled = checked) } },
                colors = SwitchDefaults.colors(checkedTrackColor = GymRed, checkedThumbColor = Color.White),
                modifier = Modifier.testTag("voice_master_switch")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Silent mode toggle
        VoiceToggleRow(
            title = "Sessiz Mod",
            subtitle = "Bildirimleri kapatmadan sesi geçici olarak susturur",
            checked = settings.silentMode,
            onCheckedChange = { v -> onUpdateSettings { it.copy(silentMode = v) } },
            testTag = "voice_silent_mode_switch"
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Language selector
        Text(
            text = "Konuşma Dili",
            style = MaterialTheme.typography.labelMedium,
            color = GymTextSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VoiceLanguage.entries.forEach { lang ->
                val active = settings.language == lang
                Surface(
                    onClick = { onUpdateSettings { it.copy(language = lang) } },
                    color = if (active) GymRed else GymSurfaceHigh,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (active) GymRed else GymOutline),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("voice_lang_${lang.code.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = lang.labelTr,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color.White else GymTextSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Speech speed slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Konuşma Hızı", style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
            Text(
                text = String.format(java.util.Locale.US, "%.1fx", settings.speechRate),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = GymRed,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = settings.speechRate,
            onValueChange = { v -> onUpdateSettings { it.copy(speechRate = (v * 10f).roundToInt() / 10f) } },
            valueRange = 0.6f..1.5f,
            colors = SliderDefaults.colors(thumbColor = GymRed, activeTrackColor = GymRed, inactiveTrackColor = GymSurfaceHigh),
            modifier = Modifier.testTag("voice_speed_slider")
        )

        // Volume slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Ses Seviyesi", style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
            Text(
                text = "%${(settings.volume * 100f).roundToInt()}",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = GymRed,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = settings.volume,
            onValueChange = { v -> onUpdateSettings { it.copy(volume = v.coerceIn(0f, 1f)) } },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = GymRed, activeTrackColor = GymRed, inactiveTrackColor = GymSurfaceHigh),
            modifier = Modifier.testTag("voice_volume_slider")
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Test & live playback controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onPreview,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("voice_test_speak_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sesi Test Et", maxLines = 1)
            }
            when (status.runState) {
                VoiceRunState.STOPPED -> Button(
                    onClick = startWithPermission,
                    colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("voice_settings_start_btn")
                ) {
                    Text("Başlat")
                }
                VoiceRunState.ACTIVE -> Button(
                    onClick = onPause,
                    colors = ButtonDefaults.buttonColors(containerColor = GymWarning, contentColor = Color.Black),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("voice_settings_pause_btn")
                ) {
                    Text("Duraklat")
                }
                VoiceRunState.PAUSED -> Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("voice_settings_resume_btn")
                ) {
                    Text("Devam Et")
                }
            }
        }
        if (status.runState != VoiceRunState.STOPPED) {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onStop,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("voice_settings_stop_btn")
            ) {
                Icon(Icons.Filled.Stop, contentDescription = null, tint = GymRed, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sesli Asistanı Durdur", color = GymRed)
            }
        }

        status.warningMessage?.let { warn ->
            Spacer(modifier = Modifier.height(8.dp))
            Surface(color = GymWarning.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                Text(
                    text = warn,
                    style = MaterialTheme.typography.bodySmall,
                    color = GymWarning,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = GymOutline)
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Bildirim Tercihleri",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = GymTextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))

        VoiceToggleRow(
            title = "Yeni Egzersiz Adı",
            subtitle = "Egzersiz başladığında adı ve set sayısını okur",
            checked = settings.announceExerciseStart,
            onCheckedChange = { v -> onUpdateSettings { it.copy(announceExerciseStart = v) } },
            testTag = "voice_toggle_ex_start"
        )
        VoiceToggleRow(
            title = "Egzersiz Geçişleri",
            subtitle = "Mevcut egzersiz bitince sıradakini duyurur",
            checked = settings.announceExerciseTransition,
            onCheckedChange = { v -> onUpdateSettings { it.copy(announceExerciseTransition = v) } },
            testTag = "voice_toggle_ex_transition"
        )
        VoiceToggleRow(
            title = "Tamamlanan Setler",
            subtitle = "Set işaretlendiğinde sesli onay verir",
            checked = settings.announceSetCompleted,
            onCheckedChange = { v -> onUpdateSettings { it.copy(announceSetCompleted = v) } },
            testTag = "voice_toggle_set_done"
        )
        VoiceToggleRow(
            title = "Kalan Set Sayısı",
            subtitle = "Aynı egzersizde kaç set kaldığını söyler",
            checked = settings.announceRemainingSets,
            onCheckedChange = { v -> onUpdateSettings { it.copy(announceRemainingSets = v) } },
            testTag = "voice_toggle_set_remaining"
        )
        VoiceToggleRow(
            title = "Tekrar Sayısı (İsteğe Bağlı)",
            subtitle = "Girilen gerçek tekrar sayısını da okur",
            checked = settings.announceReps,
            onCheckedChange = { v -> onUpdateSettings { it.copy(announceReps = v) } },
            testTag = "voice_toggle_reps"
        )
        VoiceToggleRow(
            title = "Dinlenme Başlangıcı",
            subtitle = "Dinlenme sayacı başladığında süreyi bildirir",
            checked = settings.announceRestStart,
            onCheckedChange = { v -> onUpdateSettings { it.copy(announceRestStart = v) } },
            testTag = "voice_toggle_rest_start"
        )
        VoiceToggleRow(
            title = "Geri Sayım Uyarıları",
            subtitle = "10, 5 ve 3-2-1 saniye uyarılarını okur",
            checked = settings.announceCountdownWarnings,
            onCheckedChange = { v -> onUpdateSettings { it.copy(announceCountdownWarnings = v) } },
            testTag = "voice_toggle_countdown"
        )
        VoiceToggleRow(
            title = "Dinlenme Bitişi",
            subtitle = "Süre dolunca sonraki sete hazır olun mesajı",
            checked = settings.announceRestEnd,
            onCheckedChange = { v -> onUpdateSettings { it.copy(announceRestEnd = v) } },
            testTag = "voice_toggle_rest_end"
        )
        VoiceToggleRow(
            title = "Antrenman Tamamlandı",
            subtitle = "Antrenman kaydedildiğinde gerçek özet okunur",
            checked = settings.announceWorkoutCompleted,
            onCheckedChange = { v -> onUpdateSettings { it.copy(announceWorkoutCompleted = v) } },
            testTag = "voice_toggle_workout_done"
        )
    }
}

@Composable
private fun VoiceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = GymTextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = GymTextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = GymRed, checkedThumbColor = Color.White),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceSettingsBottomSheet(
    settings: VoiceAssistantSettings,
    status: VoiceRuntimeStatus,
    onUpdateSettings: ((VoiceAssistantSettings) -> VoiceAssistantSettings) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onPreview: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF121214)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 28.dp)
        ) {
            VoiceAssistantSettingsCard(
                settings = settings,
                status = status,
                onUpdateSettings = onUpdateSettings,
                onStart = onStart,
                onPause = onPause,
                onResume = onResume,
                onStop = onStop,
                onPreview = onPreview
            )
        }
    }
}
