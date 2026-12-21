package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.GymFormatters
import com.example.data.model.ActiveExerciseDraft
import com.example.data.model.ActiveSetDraft
import com.example.data.model.ActiveWorkoutDraft
import com.example.data.model.DraftSyncState
import com.example.data.model.ExerciseCatalog
import com.example.data.model.ExerciseCatalogItem
import com.example.data.model.ExerciseSet
import com.example.data.model.MuscleGroup
import com.example.data.model.WorkoutTemplate
import com.example.ui.components.GymCard
import com.example.ui.components.GymEmptyState
import com.example.ui.components.GymLoadingState
import com.example.ui.components.MuscleTagChip
import com.example.ui.components.RestTimerBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.VoiceSettingsBottomSheet
import com.example.ui.components.VoiceWorkoutControlBar
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSuccessContainer
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymWarning
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.RestTimerState
import com.example.voice.VoiceAssistantSettings
import com.example.voice.VoiceRuntimeStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    activeWorkout: ActiveWorkoutDraft?,
    isRestoringDraft: Boolean,
    draftSyncState: DraftSyncState,
    elapsedSeconds: Long,
    restTimer: RestTimerState,
    exercises: List<ExerciseCatalogItem>,
    preferredUnit: String,
    isSaving: Boolean,
    latestSetsByExercise: Map<String, List<ExerciseSet>>,
    onOpenWorkoutCreator: () -> Unit,
    onStartTemplate: (WorkoutTemplate) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onAddExercises: (List<ExerciseCatalogItem>) -> Unit,
    onApplyPreviousWeights: (String) -> Unit,
    onRemoveExercise: (String) -> Unit,
    onAddSet: (String) -> Unit,
    onUpdateSet: (String, String, String?, String?, Boolean?) -> Unit,
    onDeleteSet: (String, String) -> Unit,
    onStartRestPreset: (Int) -> Unit,
    onAdjustRest: (Int) -> Unit,
    onStopRest: () -> Unit,
    onSaveWorkout: () -> Unit,
    onDiscardWorkout: () -> Unit,
    voiceSettings: VoiceAssistantSettings = VoiceAssistantSettings(),
    voiceStatus: VoiceRuntimeStatus = VoiceRuntimeStatus(),
    onVoiceStart: () -> Unit = {},
    onVoicePause: () -> Unit = {},
    onVoiceResume: () -> Unit = {},
    onVoiceStop: () -> Unit = {},
    onVoiceToggleSilent: () -> Unit = {},
    onVoiceUpdateSettings: ((VoiceAssistantSettings) -> VoiceAssistantSettings) -> Unit = {},
    onVoicePreview: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showExercisePicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showVoiceSettings by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GymBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        if (activeWorkout == null && isRestoringDraft) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                GymLoadingState("Yarım kalan antrenman kontrol ediliyor...")
            }
        } else if (activeWorkout == null) {
            WorkoutHubContent(
                onOpenWorkoutCreator = onOpenWorkoutCreator,
                onStartTemplate = onStartTemplate
            )
        } else {
            val completedSetsCount = activeWorkout.exercises.sumOf { ex -> ex.sets.count { it.completed } }
            val totalSetsCount = activeWorkout.exercises.sumOf { ex -> ex.sets.size }
            val currentVolumeKg = activeWorkout.exercises.sumOf { ex ->
                ex.sets.filter { it.completed }.sumOf { s ->
                    val w = s.weightText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val r = s.repsText.toIntOrNull() ?: 0
                    w * r
                }
            }
            val progressFraction = if (totalSetsCount > 0) {
                completedSetsCount.toFloat() / totalSetsCount.toFloat()
            } else 0f

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Session Header Card
                    item {
                        GymCard(contentPadding = PaddingValues(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "AKTİF ANTRENMAN SEANSI",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                                    color = GymRed,
                                    fontWeight = FontWeight.Bold
                                )
                                DraftSyncBadge(syncState = draftSyncState)
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedTextField(
                                value = activeWorkout.title,
                                onValueChange = onUpdateTitle,
                                placeholder = { Text("Antrenman başlığı") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GymRed,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    focusedContainerColor = GymSurfaceHigh,
                                    unfocusedContainerColor = Color.Transparent
                                ),
                                textStyle = MaterialTheme.typography.titleLarge,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("active_workout_title_input")
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Live Stats Strip: Duration, Total Volume, Completed/Total Sets
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SessionMetricBox(
                                    label = "SÜRE",
                                    value = GymFormatters.formatDurationSeconds(elapsedSeconds),
                                    accentColor = GymRed,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("session_duration_metric")
                                )
                                SessionMetricBox(
                                    label = "TOPLAM HACİM",
                                    value = GymFormatters.formatVolume(currentVolumeKg, "kg"),
                                    accentColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .testTag("session_volume_metric")
                                )
                                SessionMetricBox(
                                    label = "SETLER",
                                    value = "$completedSetsCount / $totalSetsCount",
                                    accentColor = if (completedSetsCount > 0 && completedSetsCount == totalSetsCount) GymSuccess else GymWarning,
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .testTag("session_sets_metric")
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            LinearProgressIndicator(
                                progress = { progressFraction },
                                color = if (completedSetsCount > 0 && completedSetsCount == totalSetsCount) GymSuccess else GymRed,
                                trackColor = GymSurfaceHigh,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = activeWorkout.notes,
                                onValueChange = onUpdateNotes,
                                placeholder = { Text("Seans notu ekle (isteğe bağlı)...") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("active_workout_notes_input")
                            )
                        }
                    }

                    // Rest Timer Banner (30, 60, 90, 120, Özel)
                    item {
                        AnimatedVisibility(visible = true) {
                            RestTimerBanner(
                                state = restTimer,
                                onStartPreset = onStartRestPreset,
                                onAdjust = onAdjustRest,
                                onStop = onStopRest
                            )
                        }
                    }

                    // Voice Workout Assistant Control Bar
                    item {
                        VoiceWorkoutControlBar(
                            settings = voiceSettings,
                            status = voiceStatus,
                            onStart = onVoiceStart,
                            onPause = onVoicePause,
                            onResume = onVoiceResume,
                            onStop = onVoiceStop,
                            onToggleSilent = onVoiceToggleSilent,
                            onOpenSettings = { showVoiceSettings = true }
                        )
                    }

                    // Exercise List
                    if (activeWorkout.exercises.isEmpty()) {
                        item {
                            GymEmptyState(
                                icon = Icons.Filled.FitnessCenter,
                                title = "Henüz egzersiz eklenmedi",
                                description = "Kas grubuna göre birden fazla egzersiz seçip sınırsız set ve ağırlık ekleyebilirsiniz.",
                                actionLabel = "Egzersiz Ekle",
                                onAction = { showExercisePicker = true }
                            )
                        }
                    } else {
                        items(activeWorkout.exercises, key = { it.localId }) { exercise ->
                            val previousSets = latestSetsByExercise[exercise.exerciseId].orEmpty()
                            ActiveExerciseCard(
                                exercise = exercise,
                                previousSets = previousSets,
                                onApplyPrevious = { onApplyPreviousWeights(exercise.localId) },
                                onAddSet = { onAddSet(exercise.localId) },
                                onUpdateSet = { setId, weight, reps, done ->
                                    onUpdateSet(exercise.localId, setId, weight, reps, done)
                                },
                                onDeleteSet = { setId -> onDeleteSet(exercise.localId, setId) },
                                onRemoveExercise = { onRemoveExercise(exercise.localId) }
                            )
                        }
                    }

                    // Add Multiple Exercises Button
                    item {
                        Button(
                            onClick = { showExercisePicker = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GymSurfaceHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .border(1.dp, GymRed.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                .testTag("add_exercise_to_workout_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = GymRed)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Egzersiz Ekle (Çoklu Seçim)", style = MaterialTheme.typography.titleSmall, color = GymRed)
                        }
                    }
                }

                // Sticky Bottom End Workout Bar
                Surface(
                    color = GymSurfaceLow,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showDiscardDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("discard_workout_button")
                            ) {
                                Text("İptal Et", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(
                                onClick = { showSaveDialog = true },
                                enabled = !isSaving && activeWorkout.exercises.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = GymRed),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("finish_workout_button")
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Filled.StopCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Antrenmanı Bitir ($completedSetsCount/$totalSetsCount)", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExercisePicker) {
        MultiExercisePickerSheet(
            exercises = exercises,
            preferredUnit = preferredUnit,
            latestSetsByExercise = latestSetsByExercise,
            onConfirmSelection = { items ->
                onAddExercises(items)
                showExercisePicker = false
            },
            onDismiss = { showExercisePicker = false }
        )
    }

    if (showVoiceSettings) {
        VoiceSettingsBottomSheet(
            settings = voiceSettings,
            status = voiceStatus,
            onUpdateSettings = onVoiceUpdateSettings,
            onStart = onVoiceStart,
            onPause = onVoicePause,
            onResume = onVoiceResume,
            onStop = onVoiceStop,
            onPreview = onVoicePreview,
            onDismiss = { showVoiceSettings = false }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Antrenmanı iptal et?") },
            text = { Text("Devam eden bu antrenman ve kaydedilmiş taslak verileri kalıcı olarak silinecek.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onDiscardWorkout()
                    }
                ) {
                    Text("Evet, Sil", color = GymRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    if (showSaveDialog && activeWorkout != null) {
        val completedSets = activeWorkout.exercises.sumOf { ex -> ex.sets.count { it.completed } }
        val totalAnySets = activeWorkout.exercises.sumOf { ex -> ex.sets.size }
        val totalVol = activeWorkout.exercises.sumOf { ex ->
            ex.sets.filter { it.completed }.sumOf { s ->
                (s.weightText.replace(",", ".").toDoubleOrNull() ?: 0.0) * (s.repsText.toIntOrNull() ?: 0)
            }
        }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Antrenmanı Bitir") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${activeWorkout.title.ifBlank { "Özel Antrenman" }}\n" +
                            "Süre: ${GymFormatters.formatDurationHuman(elapsedSeconds)}\n" +
                            "Egzersiz: ${activeWorkout.exercises.size}\n" +
                            "Tamamlanan set: $completedSets / $totalAnySets\n" +
                            "Toplam hacim: ${GymFormatters.formatVolume(totalVol, "kg")}"
                    )
                    if (completedSets == 0) {
                        Surface(
                            color = GymRed.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Kaydetmek için en az bir seti tamamlandı olarak işaretleyin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = GymRed,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "Antrenman Firebase hesabınıza kaydedilecek, panel istatistikleri ve kişisel rekorlarınız otomatik güncellenecektir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSaveDialog = false
                        onSaveWorkout()
                    },
                    enabled = completedSets > 0 && !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = GymRed),
                    modifier = Modifier.testTag("confirm_complete_workout_dialog_button")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bitir ve Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Devam Et")
                }
            }
        )
    }
}

@Composable
private fun WorkoutHubContent(
    onOpenWorkoutCreator: () -> Unit,
    onStartTemplate: (WorkoutTemplate) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_workout_header_1797700190119),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.25f),
                                1.0f to GymBlack.copy(alpha = 0.94f)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = "ANTRENMAN MERKEZİ",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                        color = GymRed
                    )
                    Text(
                        text = "Yeni Seans Oluştur",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White
                    )
                    Text(
                        text = "Kas gruplarını ve egzersizleri seçerek kişisel antrenmanını başlat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        }

        item {
            GymCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "Özel Antrenman Planla",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Göğüs, Sırt, Omuz, Biceps, Triceps, Bacak ve Karın gruplarından çoklu egzersiz seçimi yapın.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onOpenWorkoutCreator,
                    colors = ButtonDefaults.buttonColors(containerColor = GymRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("open_workout_creator_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Antrenman Oluştur", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item { SectionHeader(title = "Hızlı Şablonlar") }

        items(ExerciseCatalog.quickTemplates, key = { it.id }) { template ->
            GymCard(
                onClick = { onStartTemplate(template) },
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.testTag("template_${template.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = template.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = template.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            template.muscleGroups.take(4).forEach { mg ->
                                Surface(
                                    color = GymRed.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = mg.shortNameTr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GymRed,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(GymRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "${template.title} başlat",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DraftSyncBadge(syncState: DraftSyncState) {
    val (label, color, icon) = when (syncState) {
        DraftSyncState.SAVING -> Triple("Kaydediliyor...", GymWarning, null)
        DraftSyncState.SAVED -> Triple("Otomatik kaydedildi", GymSuccess, Icons.Filled.CloudDone)
        DraftSyncState.ERROR -> Triple("Eşitlenemedi", GymRed, Icons.Filled.CloudOff)
        DraftSyncState.IDLE -> return
    }

    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.testTag("draft_sync_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon == null) {
                CircularProgressIndicator(
                    color = color,
                    strokeWidth = 1.5.dp,
                    modifier = Modifier.size(12.dp)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = color,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun SessionMetricBox(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GymSurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.6.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActiveExerciseCard(
    exercise: ActiveExerciseDraft,
    previousSets: List<ExerciseSet>,
    onApplyPrevious: () -> Unit,
    onAddSet: () -> Unit,
    onUpdateSet: (String, String?, String?, Boolean?) -> Unit,
    onDeleteSet: (String) -> Unit,
    onRemoveExercise: () -> Unit
) {
    val completedSets = exercise.sets.count { it.completed }
    val exerciseVolumeKg = exercise.sets.filter { it.completed }.sumOf { s ->
        val w = s.weightText.replace(",", ".").toDoubleOrNull() ?: 0.0
        val r = s.repsText.toIntOrNull() ?: 0
        w * r
    }
    val previousMaxWeight = previousSets.maxOfOrNull { it.weightKg }

    GymCard(contentPadding = PaddingValues(12.dp)) {
        // Exercise Name + Muscle Group + Set Count + Volume + Remove
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = GymRed.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = exercise.muscleGroup.displayNameTr,
                            style = MaterialTheme.typography.labelSmall,
                            color = GymRed,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "${exercise.sets.size} set · $completedSets tamam",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (exerciseVolumeKg > 0.0) {
                        Text(
                            text = GymFormatters.formatVolume(exerciseVolumeKg, "kg"),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = GymSuccess,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            IconButton(onClick = onRemoveExercise) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Egzersizi kaldır",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Previous Performance Banner
        if (previousSets.isNotEmpty()) {
            val summary = previousSets.take(4).mapIndexed { idx, s ->
                "${idx + 1}. ${GymFormatters.formatWeightValue(s.weightKg, "kg")} kg × ${s.reps}"
            }.joinToString("  ·  ")
            Surface(
                color = GymSuccessContainer.copy(alpha = 0.4f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = GymSuccess,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Önceki: Maks ${GymFormatters.formatWeightValue(previousMaxWeight ?: 0.0, "kg")} kg",
                                style = MaterialTheme.typography.labelSmall,
                                color = GymSuccess,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    TextButton(
                        onClick = onApplyPrevious,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Uygula", color = GymSuccess, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Önceki ağırlık: Henüz kayıt yok",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Column headers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SET",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(42.dp)
            )
            Text(
                text = "AĞIRLIK (KG)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1.1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "TEKRAR",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(0.85f)
            )
            Spacer(modifier = Modifier.width(96.dp))
        }

        Spacer(modifier = Modifier.height(4.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            exercise.sets.forEachIndexed { idx, set ->
                val prevForSet = previousSets.getOrNull(idx)
                ActiveSetRow(
                    exerciseLocalId = exercise.localId,
                    set = set,
                    previousSet = prevForSet,
                    onWeightChange = { onUpdateSet(set.localId, it, null, null) },
                    onRepsChange = { onUpdateSet(set.localId, null, it, null) },
                    onToggleComplete = { onUpdateSet(set.localId, null, null, !set.completed) },
                    onDelete = { onDeleteSet(set.localId) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onAddSet,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("add_set_${exercise.exerciseId}")
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = GymRed)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Set Ekle", color = GymRed, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ActiveSetRow(
    exerciseLocalId: String,
    set: ActiveSetDraft,
    previousSet: ExerciseSet?,
    onWeightChange: (String) -> Unit,
    onRepsChange: (String) -> Unit,
    onToggleComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val rowBg = if (set.completed) GymSuccessContainer.copy(alpha = 0.55f) else GymSurfaceHigh
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(rowBg)
            .padding(start = 8.dp, end = 2.dp, top = 6.dp, bottom = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Set ${set.setNumber}",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                ),
                color = if (set.completed) GymSuccess else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.width(42.dp)
            )
            CompactSetNumberField(
                value = set.weightText,
                placeholder = "0",
                suffix = "kg",
                keyboardType = KeyboardType.Decimal,
                onValueChange = { raw ->
                    onWeightChange(raw.filter { it.isDigit() || it == '.' || it == ',' }.take(7))
                },
                modifier = Modifier
                    .weight(1.1f)
                    .testTag("set_weight_${exerciseLocalId}_${set.setNumber}")
            )
            Spacer(modifier = Modifier.width(6.dp))
            CompactSetNumberField(
                value = set.repsText,
                placeholder = "0",
                suffix = null,
                keyboardType = KeyboardType.Number,
                onValueChange = { raw ->
                    onRepsChange(raw.filter { it.isDigit() }.take(3))
                },
                modifier = Modifier
                    .weight(0.85f)
                    .testTag("set_reps_${exerciseLocalId}_${set.setNumber}")
            )
            Checkbox(
                checked = set.completed,
                onCheckedChange = { onToggleComplete() },
                colors = CheckboxDefaults.colors(
                    checkedColor = GymSuccess,
                    checkmarkColor = Color.Black,
                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("set_checkbox_${exerciseLocalId}_${set.setNumber}")
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("set_delete_${exerciseLocalId}_${set.setNumber}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Set ${set.setNumber} sil",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (previousSet != null) {
            Text(
                text = "Önceki performans: ${GymFormatters.formatWeightValue(previousSet.weightKg, "kg")} kg × ${previousSet.reps} tekrar",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 42.dp, top = 2.dp, bottom = 2.dp)
            )
        }
    }
}

@Composable
private fun CompactSetNumberField(
    value: String,
    placeholder: String,
    suffix: String?,
    keyboardType: KeyboardType,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = if (focused) GymRed else MaterialTheme.colorScheme.outlineVariant
    val bgColor = GymBlack.copy(alpha = 0.55f)

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        ),
        cursorBrush = SolidColor(GymRed),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier
            .heightIn(min = 48.dp)
            .onFocusChanged { focused = it.isFocused },
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bgColor)
                    .border(if (focused) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                    innerTextField()
                }
                if (suffix != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = suffix,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MultiExercisePickerSheet(
    exercises: List<ExerciseCatalogItem>,
    preferredUnit: String,
    latestSetsByExercise: Map<String, List<ExerciseSet>>,
    onConfirmSelection: (List<ExerciseCatalogItem>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf<MuscleGroup?>(null) }
    val selectedIds = remember { mutableStateListOf<String>() }

    val filtered = remember(exercises, query, selectedGroup) {
        exercises.filter { ex ->
            val matchesGroup = selectedGroup == null || ex.muscleGroup == selectedGroup
            val matchesQuery = query.isBlank() ||
                ex.name.contains(query, ignoreCase = true) ||
                ex.muscleGroup.displayNameTr.contains(query, ignoreCase = true) ||
                ex.equipment.contains(query, ignoreCase = true)
            matchesGroup && matchesQuery
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Egzersiz Seç (Çoklu)",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Egzersiz veya ekipman ara...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MuscleTagChip("Tümü", selectedGroup == null, onClick = { selectedGroup = null })
                MuscleGroup.entries.forEach { mg ->
                    MuscleTagChip(mg.displayNameTr, selectedGroup == mg, onClick = { selectedGroup = mg })
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    val checked = item.id in selectedIds
                    val previousSets = latestSetsByExercise[item.id].orEmpty()
                    Surface(
                        color = if (checked) GymRed.copy(alpha = 0.14f) else GymSurfaceHigh,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (checked) GymRed else Color.Transparent,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                if (checked) selectedIds.remove(item.id)
                                else selectedIds.add(item.id)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (checked) selectedIds.remove(item.id)
                                    else selectedIds.add(item.id)
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = GymRed,
                                    checkmarkColor = Color.White
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${item.muscleGroup.displayNameTr} · ${item.equipment}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (previousSets.isNotEmpty()) {
                                    val prev = previousSets.take(2).joinToString(" · ") { s ->
                                        "${GymFormatters.formatWeightValue(s.weightKg, preferredUnit)} $preferredUnit × ${s.reps}"
                                    }
                                    Text(
                                        text = "Önceki: $prev",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GymSuccess
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val chosen = selectedIds.mapNotNull { id -> exercises.firstOrNull { it.id == id } }
                    onConfirmSelection(chosen)
                },
                enabled = selectedIds.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = GymRed),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_add_selected_exercises_button")
            ) {
                Text(
                    text = if (selectedIds.isEmpty()) "Egzersiz Seçin"
                    else "Seçilenleri Ekle (${selectedIds.size})"
                )
            }
        }
    }
}
