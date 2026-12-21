package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Unarchive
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.model.CustomPlanDay
import com.example.data.model.CustomProgramHelpers
import com.example.data.model.CustomWorkoutProgram
import com.example.data.model.MuscleGroup
import com.example.ui.components.CustomExerciseBuilderDialog
import com.example.ui.components.GymCard
import com.example.ui.components.GymEmptyState
import com.example.ui.components.GymLoadingState
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSuccessContainer
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning

private enum class ProgramFilter(val labelTr: String) {
    ACTIVE("Güncel"),
    ALL("Tümü"),
    ARCHIVED("Arşiv")
}

@Composable
fun MyProgramsScreen(
    programsState: UiState<List<CustomWorkoutProgram>>,
    isSaving: Boolean,
    onCreateProgram: () -> Unit,
    onEditProgram: (CustomWorkoutProgram) -> Unit,
    onStartDayWorkout: (CustomWorkoutProgram, CustomPlanDay) -> Unit,
    onSetActive: (CustomWorkoutProgram) -> Unit,
    onDuplicate: (CustomWorkoutProgram) -> Unit,
    onSetArchived: (CustomWorkoutProgram, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onCreateCustomExercise: (
        name: String,
        primary: MuscleGroup,
        secondary: List<MuscleGroup>,
        equipment: String,
        description: String,
        sets: Int,
        targetReps: String,
        restSeconds: Int,
        notes: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(ProgramFilter.ACTIVE) }
    var deleteCandidate by remember { mutableStateOf<CustomWorkoutProgram?>(null) }
    var dayPickerProgram by remember { mutableStateOf<CustomWorkoutProgram?>(null) }
    var showCreateExerciseDialog by remember { mutableStateOf(false) }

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PROGRAMLARIM",
                            style = MaterialTheme.typography.headlineLarge,
                            color = GymTextPrimary
                        )
                        Text(
                            text = "Kendi haftalık programlarını ve egzersizlerini oluştur",
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextSecondary
                        )
                    }
                }
            }

            // Primary Action Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onCreateProgram,
                        colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.2f).heightIn(min = 48.dp).testTag("my_programs_create_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Yeni Program", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showCreateExerciseDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("my_programs_create_ex_btn")
                    ) {
                        Icon(Icons.Filled.FitnessCenter, contentDescription = null, tint = GymRed, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Özel Egzersiz", color = GymTextPrimary, maxLines = 1)
                    }
                }
            }

            // Filter chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProgramFilter.entries.forEach { pf ->
                        val active = filter == pf
                        Surface(
                            onClick = { filter = pf },
                            color = if (active) GymRed else GymSurfaceHigh,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) GymRed else GymOutline),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("programs_filter_${pf.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = pf.labelTr,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) Color.White else GymTextSecondary
                                )
                            }
                        }
                    }
                }
            }

            when (programsState) {
                is UiState.Loading -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                            GymLoadingState("Programlarınız yükleniyor...")
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        GymCard(contentPadding = PaddingValues(18.dp)) {
                            Text("Programlar yüklenemedi", style = MaterialTheme.typography.titleMedium, color = GymRed, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(programsState.message, style = MaterialTheme.typography.bodySmall, color = GymTextSecondary)
                        }
                    }
                }
                is UiState.Success -> {
                    val allPrograms = programsState.data
                    val filtered = allPrograms.filter { p ->
                        when (filter) {
                            ProgramFilter.ACTIVE -> !p.archived
                            ProgramFilter.ALL -> true
                            ProgramFilter.ARCHIVED -> p.archived
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            GymEmptyState(
                                icon = Icons.Filled.FitnessCenter,
                                title = if (filter == ProgramFilter.ARCHIVED) "Arşivlenmiş program yok" else "Henüz özel programınız yok",
                                description = if (filter == ProgramFilter.ARCHIVED) {
                                    "Arşivlediğiniz programlar burada güvenle saklanır."
                                } else {
                                    "Push, Pull, Legs veya Upper Body gibi sınırsız özel program oluşturup haftalık düzenleyebilirsiniz."
                                },
                                actionLabel = if (filter == ProgramFilter.ARCHIVED) null else "İlk Programı Oluştur",
                                onAction = if (filter == ProgramFilter.ARCHIVED) null else onCreateProgram
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { prog ->
                            CustomProgramCard(
                                program = prog,
                                isBusy = isSaving,
                                onStartWorkout = {
                                    val trainingDays = CustomProgramHelpers.normalizeWeekDays(prog.days)
                                        .filter { !it.isRestDay && it.exercises.isNotEmpty() }
                                    if (trainingDays.size == 1) {
                                        onStartDayWorkout(prog, trainingDays.first())
                                    } else if (trainingDays.isNotEmpty()) {
                                        dayPickerProgram = prog
                                    } else {
                                        onEditProgram(prog)
                                    }
                                },
                                onEdit = { onEditProgram(prog) },
                                onSetActive = { onSetActive(prog) },
                                onDuplicate = { onDuplicate(prog) },
                                onToggleArchive = { onSetArchived(prog, !prog.archived) },
                                onDelete = { deleteCandidate = prog }
                            )
                        }
                    }
                }
            }
        }
    }

    dayPickerProgram?.let { prog ->
        val trainingDays = CustomProgramHelpers.normalizeWeekDays(prog.days)
            .filter { !it.isRestDay && it.exercises.isNotEmpty() }
        AlertDialog(
            onDismissRequest = { dayPickerProgram = null },
            containerColor = GymSurfaceLow,
            title = { Text("${prog.name} • Gün Seç", color = GymTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    trainingDays.forEach { day ->
                        Surface(
                            onClick = {
                                dayPickerProgram = null
                                onStartDayWorkout(prog, day)
                            },
                            color = GymSurfaceHigh,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GymRed.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${CustomProgramHelpers.weekDayLabelsFullTr[day.dayIndex.toInt()]} • ${day.title.ifBlank { "Antrenman" }}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = GymTextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${day.exercises.size} egzersiz",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GymTextSecondary
                                    )
                                }
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Başlat", tint = GymRed)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { dayPickerProgram = null }) { Text("Kapat", color = GymTextSecondary) }
            }
        )
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = GymSurfaceLow,
            title = { Text("Program silinsin mi?", color = GymTextPrimary) },
            text = { Text("\"${target.name}\" kalıcı olarak silinecek. Geçmiş antrenman kayıtlarınız etkilenmez.", color = GymTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(target.id)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Vazgeç", color = GymTextSecondary)
                }
            }
        )
    }

    if (showCreateExerciseDialog) {
        CustomExerciseBuilderDialog(
            isSaving = isSaving,
            onCreate = { name, primary, secondary, eq, desc, sets, reps, rest, notes ->
                onCreateCustomExercise(name, primary, secondary, eq, desc, sets, reps, rest, notes)
                showCreateExerciseDialog = false
            },
            onDismiss = { showCreateExerciseDialog = false }
        )
    }
}

@Composable
private fun CustomProgramCard(
    program: CustomWorkoutProgram,
    isBusy: Boolean,
    onStartWorkout: () -> Unit,
    onEdit: () -> Unit,
    onSetActive: () -> Unit,
    onDuplicate: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val normalizedDays = remember(program.days) { CustomProgramHelpers.normalizeWeekDays(program.days) }
    val borderColor = when {
        program.isActive -> GymRed
        program.archived -> GymOutline.copy(alpha = 0.6f)
        else -> GymOutline
    }

    Surface(
        color = GymSurfaceLow,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (program.isActive) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth().testTag("custom_program_card_${program.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = program.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = GymTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (program.isActive) {
                            Surface(color = GymSuccessContainer, shape = RoundedCornerShape(999.dp)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = GymSuccess, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Aktif Plan", style = MaterialTheme.typography.labelSmall, color = GymSuccess, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else if (program.archived) {
                            Surface(color = GymSurfaceHigh, shape = RoundedCornerShape(999.dp)) {
                                Text("Arşiv", style = MaterialTheme.typography.labelSmall, color = GymTextMuted, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                    }
                    if (program.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(program.description, style = MaterialTheme.typography.bodySmall, color = GymTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${program.trainingDaysCount} antrenman günü • ${program.totalExercisesCount} egzersiz",
                        style = MaterialTheme.typography.labelSmall,
                        color = GymRed
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Weekly Schedule Strip
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                normalizedDays.forEach { day ->
                    val hasWork = !day.isRestDay && day.exercises.isNotEmpty()
                    Surface(
                        color = if (hasWork) GymRedContainer else GymSurfaceHigh,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (hasWork) GymRed.copy(alpha = 0.5f) else Color.Transparent)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = CustomProgramHelpers.weekDayLabelsShortTr[day.dayIndex.toInt()],
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (hasWork) Color.White else GymTextMuted
                            )
                            Text(
                                text = if (hasWork) "${day.exercises.size}" else "—",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasWork) GymWarning else GymTextMuted
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Primary actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onStartWorkout,
                    enabled = !isBusy && program.totalExercisesCount > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Başlat", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Düzenle", maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Secondary actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!program.isActive && !program.archived) {
                    TextButton(onClick = onSetActive, enabled = !isBusy, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = GymWarning, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Aktif Yap", color = GymWarning)
                    }
                } else {
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Row {
                    IconButton(onClick = onDuplicate, enabled = !isBusy) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Programı kopyala", tint = GymTextSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onToggleArchive, enabled = !isBusy) {
                        Icon(
                            imageVector = if (program.archived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                            contentDescription = if (program.archived) "Arşivden çıkar" else "Arşivle",
                            tint = GymTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, enabled = !isBusy) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Programı sil", tint = GymRed, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
