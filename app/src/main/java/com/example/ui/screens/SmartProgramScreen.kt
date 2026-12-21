package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.GymFormatters
import com.example.core.UiState
import com.example.data.analysis.ProgramGenerationInput
import com.example.data.model.MuscleGroup
import com.example.data.model.ProgramCoachMessage
import com.example.data.model.ProgramDay
import com.example.data.model.ProgramExercise
import com.example.data.model.ProgramGenerationState
import com.example.data.model.ProgramStatus
import com.example.data.model.ProgressionActionType
import com.example.data.model.ProgressionSuggestion
import com.example.data.model.SmartProgram
import com.example.data.model.TrainingExperience
import com.example.data.model.UserProfile
import com.example.data.model.WeekDaysTr
import com.example.ui.components.GymCard
import com.example.ui.components.GymEmptyState
import com.example.ui.components.GymErrorState
import com.example.ui.components.GymLoadingState
import com.example.ui.components.SectionHeader
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymRedDark
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSuccessContainer
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning
import com.example.ui.theme.GymWarningContainer
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartProgramScreen(
    userId: String,
    profile: UserProfile?,
    preferredUnit: String,
    programsState: UiState<List<SmartProgram>>,
    selectedProgram: SmartProgram?,
    generationState: ProgramGenerationState,
    progressionSuggestions: List<ProgressionSuggestion>,
    coachMessages: List<ProgramCoachMessage>,
    isCoachLoading: Boolean,
    onBack: () -> Unit,
    onSelectProgram: (String) -> Unit,
    onGenerateProgram: (ProgramGenerationInput) -> Unit,
    onClearGenerationState: () -> Unit,
    onToggleDayCompleted: (SmartProgram, Int) -> Unit,
    onRescheduleDay: (SmartProgram, Int, Int) -> Unit,
    onSwapExercise: (SmartProgram, Int, String, String) -> Unit,
    onUpdateExercise: (SmartProgram, Int, ProgramExercise) -> Unit,
    onRenameProgram: (SmartProgram, String, String) -> Unit,
    onToggleStatus: (SmartProgram) -> Unit,
    onDuplicateProgram: (SmartProgram) -> Unit,
    onDeleteProgram: (String) -> Unit,
    onApproveProgression: (SmartProgram, ProgressionSuggestion) -> Unit,
    onDismissSuggestion: (String) -> Unit,
    onAskCoach: (String) -> Unit,
    onStartProgramDayWorkout: (SmartProgram, ProgramDay) -> Unit,
    onOpenMuscleMap: () -> Unit,
    onOpenSmartAnalysis: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showWizard by remember { mutableStateOf(false) }
    var showEditMeta by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showCoachSheet by remember { mutableStateOf(false) }
    var rescheduleFromIndex by remember { mutableStateOf<Int?>(null) }
    var editingExercise by remember { mutableStateOf<ProgramExercise?>(null) }

    // Default selected calendar weekday = today (Mon=0..Sun=6)
    val todayIndex = remember {
        when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
    }
    var selectedDayIndex by remember(selectedProgram?.id) { mutableIntStateOf(todayIndex) }

    LaunchedEffect(generationState) {
        if (generationState is ProgramGenerationState.Success) {
            showWizard = false
            onClearGenerationState()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GymBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("smart_program_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = GymTextPrimary)
                        }
                        Column {
                            Text(
                                text = "AKILLI PROGRAM",
                                style = MaterialTheme.typography.headlineMedium,
                                color = GymTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Kişiselleştirilmiş haftalık plan & AI koç",
                                style = MaterialTheme.typography.labelSmall,
                                color = GymTextSecondary
                            )
                        }
                    }
                    Button(
                        onClick = { showWizard = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("smart_program_new_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Yeni", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            when (programsState) {
                is UiState.Loading -> item { GymLoadingState("Programlarınız yükleniyor...") }
                is UiState.Error -> item { GymErrorState(programsState.message) }
                is UiState.Success -> {
                    val programs = programsState.data
                    if (programs.isEmpty()) {
                        item {
                            GymEmptyState(
                                icon = Icons.Filled.AutoAwesome,
                                title = "Henüz akıllı programınız yok",
                                description = "Profiliniz, hedefleriniz, ekipmanınız ve gerçek antrenman geçmişiniz analiz edilerek size özel haftalık program oluşturulsun.",
                                actionLabel = "Program Oluştur",
                                onAction = { showWizard = true }
                            )
                        }
                    } else {
                        // Program switcher strip
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                programs.forEach { prog ->
                                    val selected = prog.id == selectedProgram?.id
                                    Surface(
                                        onClick = { onSelectProgram(prog.id) },
                                        color = if (selected) GymRedContainer else GymSurfaceLow,
                                        border = BorderStroke(1.dp, if (selected) GymRed else GymOutline),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(
                                                        if (prog.statusEnum == ProgramStatus.ACTIVE) GymSuccess else GymWarning
                                                    )
                                            )
                                            Text(
                                                text = prog.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) Color.White else GymTextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        selectedProgram?.let { program ->
                            // Overview & management card
                            item {
                                val pct by animateFloatAsState(
                                    targetValue = (program.completionPercent / 100f).coerceIn(0f, 1f),
                                    animationSpec = tween(420),
                                    label = "program_completion"
                                )
                                GymCard(contentPadding = PaddingValues(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    color = if (program.statusEnum == ProgramStatus.ACTIVE) GymSuccessContainer else GymWarningContainer,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = program.statusEnum.labelTr,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (program.statusEnum == ProgramStatus.ACTIVE) GymSuccess else GymWarning,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "${TrainingExperience.fromKey(program.experienceLevel).labelTr} · ${program.daysPerWeek} gün/hf",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = GymTextMuted
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = program.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = GymTextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (program.goalSummary.isNotBlank()) {
                                                Text(
                                                    text = program.goalSummary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = GymTextSecondary
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Haftalık Tamamlanma", style = MaterialTheme.typography.labelSmall, color = GymTextSecondary)
                                        Text(
                                            text = "${program.completedWorkoutDaysCount}/${program.workoutDays.size} gün (%${program.completionPercent})",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = GymTextPrimary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(GymSurfaceHigh)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(pct)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Brush.horizontalGradient(listOf(GymRedDark, GymRed)))
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ProgramActionChip(
                                            icon = if (program.statusEnum == ProgramStatus.ACTIVE) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            label = if (program.statusEnum == ProgramStatus.ACTIVE) "Duraklat" else "Devam Et",
                                            onClick = { onToggleStatus(program) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        ProgramActionChip(
                                            icon = Icons.Filled.Edit,
                                            label = "Düzenle",
                                            onClick = { showEditMeta = true },
                                            modifier = Modifier.weight(1f)
                                        )
                                        ProgramActionChip(
                                            icon = Icons.Filled.ContentCopy,
                                            label = "Kopyala",
                                            onClick = { onDuplicateProgram(program) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { showDeleteConfirm = true },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Programı sil", tint = GymRed)
                                        }
                                    }
                                }
                            }

                            // AI Coach & module quick links
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { showCoachSheet = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("smart_program_ask_coach_button")
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("AI Koça Sor", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = onOpenMuscleMap,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.AccessibilityNew, contentDescription = null, tint = GymRed, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Kas", color = GymTextPrimary, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = onOpenSmartAnalysis,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = GymRed, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Analiz", color = GymTextPrimary, maxLines = 1)
                                    }
                                }
                            }

                            // Smart Progression Suggestions (requires explicit user approval!)
                            if (progressionSuggestions.isNotEmpty()) {
                                item {
                                    SectionHeader(title = "Akıllı İlerleme Önerileri")
                                }
                                items(progressionSuggestions.take(5), key = { it.key }) { sug ->
                                    ProgressionSuggestionCard(
                                        suggestion = sug,
                                        preferredUnit = preferredUnit,
                                        onApprove = { onApproveProgression(program, sug) },
                                        onDismiss = { onDismissSuggestion(sug.key) }
                                    )
                                }
                            }

                            // Interactive Weekly Calendar
                            item {
                                SectionHeader(title = "Haftalık Takvim")
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val daysSorted = program.days.sortedBy { it.dayIndex }
                                    (0..6).forEach { idx ->
                                        val day = daysSorted.firstOrNull { it.dayIndex.toInt() == idx }
                                        val selected = selectedDayIndex == idx
                                        val isDone = day?.completed == true
                                        val isRest = day?.isRestDay != false
                                        Surface(
                                            onClick = { selectedDayIndex = idx },
                                            color = when {
                                                selected -> GymRed
                                                isDone -> GymSuccessContainer
                                                else -> GymSurfaceLow
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                when {
                                                    selected -> GymRed
                                                    idx == todayIndex -> GymRed.copy(alpha = 0.6f)
                                                    isDone -> GymSuccess.copy(alpha = 0.5f)
                                                    else -> GymOutline
                                                }
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 64.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(vertical = 8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = WeekDaysTr.shortName(idx),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (selected) Color.White else GymTextSecondary
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Icon(
                                                    imageVector = when {
                                                        isDone -> Icons.Filled.CheckCircle
                                                        isRest -> Icons.Filled.Bedtime
                                                        else -> Icons.Filled.FitnessCenter
                                                    },
                                                    contentDescription = null,
                                                    tint = when {
                                                        selected -> Color.White
                                                        isDone -> GymSuccess
                                                        isRest -> GymTextMuted
                                                        else -> GymRed
                                                    },
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Selected Day Details
                            val selectedDay = program.days.firstOrNull { it.dayIndex.toInt() == selectedDayIndex }
                            if (selectedDay != null) {
                                item {
                                    GymCard(contentPadding = PaddingValues(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = WeekDaysTr.fullName(selectedDayIndex),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = GymRed,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = selectedDay.title.ifBlank { if (selectedDay.isRestDay) "Dinlenme Günü" else "Antrenman" },
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = GymTextPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { rescheduleFromIndex = selectedDayIndex },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Taşı", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }

                                        if (selectedDay.isRestDay) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = "Aktif dinlenme, esneme, hafif yürüyüş ve kaliteli uyku önerilir. Kaslarınız bugün toparlanıp güçlenir.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = GymTextSecondary
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                selectedDay.muscleGroups.forEach { mg ->
                                                    val muscleLabel = MuscleGroup.fromKey(mg).displayNameTr
                                                    Surface(
                                                        color = GymRedContainer,
                                                        shape = RoundedCornerShape(8.dp)
                                                    ) {
                                                        Text(
                                                            text = muscleLabel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = GymRed,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                                if (selectedDay.estimatedMinutes > 0) {
                                                    Surface(color = GymSurfaceHigh, shape = RoundedCornerShape(8.dp)) {
                                                        Text(
                                                            text = "~${selectedDay.estimatedMinutes} dk",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = GymTextSecondary,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = { onStartProgramDayWorkout(program, selectedDay) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.weight(1.3f).heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Antrenmanı Başlat", maxLines = 1)
                                                }
                                                OutlinedButton(
                                                    onClick = { onToggleDayCompleted(program, selectedDayIndex) },
                                                    border = BorderStroke(1.dp, if (selectedDay.completed) GymSuccess else GymOutline),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Check,
                                                        contentDescription = null,
                                                        tint = if (selectedDay.completed) GymSuccess else GymTextSecondary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = if (selectedDay.completed) "Tamamlandı" else "İşaretle",
                                                        color = if (selectedDay.completed) GymSuccess else GymTextPrimary,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!selectedDay.isRestDay) {
                                    items(selectedDay.exercises, key = { it.id }) { ex ->
                                        ProgramExerciseCard(
                                            exercise = ex,
                                            preferredUnit = preferredUnit,
                                            onEdit = { editingExercise = ex },
                                            onSwapAlternative = { altName ->
                                                onSwapExercise(program, selectedDayIndex, ex.id, altName)
                                            }
                                        )
                                    }
                                }
                            }

                            // Coach Notes & Recovery Guidance
                            if (program.coachNotes.isNotBlank() || program.recoveryNotes.isNotBlank() || program.progressionGuidance.isNotBlank()) {
                                item {
                                    GymCard(contentPadding = PaddingValues(16.dp)) {
                                        Text("Koç Notları ve Toparlanma", style = MaterialTheme.typography.titleMedium, color = GymTextPrimary, fontWeight = FontWeight.Bold)
                                        if (program.coachNotes.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(program.coachNotes, style = MaterialTheme.typography.bodySmall, color = GymTextSecondary)
                                        }
                                        if (program.recoveryNotes.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text("Toparlanma: ${program.recoveryNotes}", style = MaterialTheme.typography.bodySmall, color = GymTextSecondary)
                                        }
                                        if (program.progressionGuidance.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text("İlerleme: ${program.progressionGuidance}", style = MaterialTheme.typography.bodySmall, color = GymTextSecondary)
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

    if (showWizard) {
        ProgramWizardDialog(
            userId = userId,
            profile = profile,
            preferredUnit = preferredUnit,
            generationState = generationState,
            onGenerate = onGenerateProgram,
            onDismiss = {
                onClearGenerationState()
                showWizard = false
            }
        )
    }

    if (showEditMeta && selectedProgram != null) {
        EditProgramMetaDialog(
            program = selectedProgram,
            onSave = { name, goal ->
                onRenameProgram(selectedProgram, name, goal)
                showEditMeta = false
            },
            onDismiss = { showEditMeta = false }
        )
    }

    if (showDeleteConfirm && selectedProgram != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = GymSurfaceLow,
            title = { Text("Programı Sil", color = GymTextPrimary) },
            text = { Text("\"${selectedProgram.name}\" programını silmek istediğinize emin misiniz?", color = GymTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProgram(selectedProgram.id)
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White)
                ) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("İptal", color = GymTextSecondary) }
            }
        )
    }

    rescheduleFromIndex?.let { fromIdx ->
        selectedProgram?.let { program ->
            RescheduleDayDialog(
                days = program.days,
                fromDayIndex = fromIdx,
                onSelectTargetDay = { toIdx ->
                    onRescheduleDay(program, fromIdx, toIdx)
                    selectedDayIndex = toIdx
                    rescheduleFromIndex = null
                },
                onDismiss = { rescheduleFromIndex = null }
            )
        }
    }

    editingExercise?.let { ex ->
        selectedProgram?.let { program ->
            EditProgramExerciseDialog(
                exercise = ex,
                onSave = { updated ->
                    onUpdateExercise(program, selectedDayIndex, updated)
                    editingExercise = null
                },
                onDismiss = { editingExercise = null }
            )
        }
    }

    if (showCoachSheet && selectedProgram != null) {
        ProgramCoachBottomSheet(
            programName = selectedProgram.name,
            messages = coachMessages,
            isLoading = isCoachLoading,
            onAsk = onAskCoach,
            onDismiss = { showCoachSheet = false }
        )
    }
}

@Composable
private fun ProgramActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = GymSurfaceHigh,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = GymTextPrimary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = GymTextPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun ProgressionSuggestionCard(
    suggestion: ProgressionSuggestion,
    preferredUnit: String,
    onApprove: () -> Unit,
    onDismiss: () -> Unit
) {
    val isWarning = suggestion.actionType == ProgressionActionType.DELOAD_REVIEW
    val accent = if (isWarning) GymWarning else GymSuccess
    val bg = if (isWarning) GymWarningContainer else GymSuccessContainer

    Surface(
        color = GymSurfaceLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
                    Icon(
                        imageVector = if (isWarning) Icons.Filled.WarningAmber else Icons.Filled.TrendingUp,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.padding(6.dp).size(16.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(suggestion.exerciseName, style = MaterialTheme.typography.titleSmall, color = GymTextPrimary, fontWeight = FontWeight.Bold)
                    Text("${suggestion.actionType.labelTr} · ${suggestion.dayTitle}", style = MaterialTheme.typography.labelSmall, color = accent)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Reddet", tint = GymTextMuted, modifier = Modifier.size(18.dp))
                }
            }
            Text(suggestion.reasonTr, style = MaterialTheme.typography.bodySmall, color = GymTextSecondary)
            if (suggestion.actionType == ProgressionActionType.INCREASE_WEIGHT && suggestion.suggestedWeightKg != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${GymFormatters.formatWeight(suggestion.currentWeightKg ?: 0.0, preferredUnit)} → ${GymFormatters.formatWeight(suggestion.suggestedWeightKg, preferredUnit)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                        color = GymSuccess
                    )
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Onayla")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgramExerciseCard(
    exercise: ProgramExercise,
    preferredUnit: String,
    onEdit: () -> Unit,
    onSwapAlternative: (String) -> Unit
) {
    GymCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.exerciseName,
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = MuscleGroup.fromKey(exercise.muscleGroup).displayNameTr,
                    style = MaterialTheme.typography.labelSmall,
                    color = GymRed
                )
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.Edit, contentDescription = "Egzersizi düzenle", tint = GymTextSecondary, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ExMetricPill("Set", "${exercise.sets}", Modifier.weight(1f))
            ExMetricPill("Tekrar", exercise.repRange, Modifier.weight(1.1f))
            ExMetricPill("Dinlenme", "${exercise.restSeconds} sn", Modifier.weight(1.1f))
            ExMetricPill(
                "Önerilen",
                exercise.suggestedWeightKg?.takeIf { it > 0.0 }?.let { GymFormatters.formatWeight(it, preferredUnit) } ?: "—",
                Modifier.weight(1.2f)
            )
        }

        if (exercise.rationale.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = exercise.rationale,
                style = MaterialTheme.typography.bodySmall,
                color = GymTextSecondary
            )
        }

        if (exercise.alternatives.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Alternatifler (değiştirmek için dokunun):", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = GymTextMuted)
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                exercise.alternatives.forEach { alt ->
                    Surface(
                        onClick = { onSwapAlternative(alt) },
                        color = GymSurfaceHigh,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, GymOutline),
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = GymRed, modifier = Modifier.size(13.dp))
                            Text(alt, style = MaterialTheme.typography.labelSmall, color = GymTextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExMetricPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = GymSurfaceHigh, shape = RoundedCornerShape(8.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = GymTextMuted, maxLines = 1)
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                color = GymTextPrimary,
                maxLines = 1
            )
        }
    }
}
