package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.GymFormatters
import com.example.core.UiState
import com.example.data.model.ExerciseCatalogItem
import com.example.data.model.ExerciseHistoryPoint
import com.example.data.model.MuscleGroup
import com.example.data.model.PersonalRecord
import com.example.ui.components.GymCard
import com.example.ui.components.GymEmptyState
import com.example.ui.components.MuscleTagChip
import com.example.ui.components.ProgressionLineChart
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymWarning

@Composable
fun ExercisesScreen(
    exercises: List<ExerciseCatalogItem>,
    recordsState: UiState<List<PersonalRecord>>,
    preferredUnit: String,
    getExerciseHistory: (String) -> List<ExerciseHistoryPoint>,
    onAddToWorkout: (ExerciseCatalogItem) -> Unit,
    onAddCustomExercise: (String, MuscleGroup, String, String) -> Unit,
    onDeleteCustomExercise: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf<MuscleGroup?>(null) }
    var selectedExercise by remember { mutableStateOf<ExerciseCatalogItem?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val recordMap = remember(recordsState) {
        (recordsState as? UiState.Success)?.data?.associateBy { it.exerciseId } ?: emptyMap()
    }

    val filtered = remember(exercises, searchQuery, selectedGroup) {
        exercises.filter { ex ->
            val groupMatch = selectedGroup == null || ex.muscleGroup == selectedGroup
            val queryMatch = searchQuery.isBlank() ||
                ex.name.contains(searchQuery, ignoreCase = true) ||
                ex.description.contains(searchQuery, ignoreCase = true) ||
                ex.equipment.contains(searchQuery, ignoreCase = true) ||
                ex.muscleGroup.displayNameTr.contains(searchQuery, ignoreCase = true)
            groupMatch && queryMatch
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
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "EGZERSİZ KÜTÜPHANESİ",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${exercises.size} hareket · 7 kas grubu",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GymRed),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("create_custom_exercise_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Özel Ekle", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Egzersiz, kas grubu veya ekipman ara...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exercise_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MuscleTagChip("Tümü", selectedGroup == null, onClick = { selectedGroup = null })
                    MuscleGroup.entries.forEach { mg ->
                        MuscleTagChip(
                            text = mg.displayNameTr,
                            selected = selectedGroup == mg,
                            onClick = { selectedGroup = mg }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    GymEmptyState(
                        icon = Icons.Filled.FitnessCenter,
                        title = "Sonuç bulunamadı",
                        description = "Arama filtresini değiştirin veya kendi özel egzersizinizi ekleyin.",
                        actionLabel = "Özel Egzersiz Ekle",
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val pr = recordMap[item.id]
                    GymCard(
                        onClick = { selectedExercise = item },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GymRed.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FitnessCenter,
                                    contentDescription = null,
                                    tint = GymRed,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (item.custom) {
                                        Surface(
                                            color = GymWarning.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "Özel",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GymWarning,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${item.muscleGroup.displayNameTr} · ${item.equipment}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (pr != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Rekor: ${GymFormatters.formatWeight(pr.maxWeightKg, preferredUnit)} × ${pr.repsAtMaxWeight}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GymSuccess,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Detay",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    selectedExercise?.let { exercise ->
        ExerciseDetailSheet(
            exercise = exercise,
            pr = recordMap[exercise.id],
            history = getExerciseHistory(exercise.id),
            preferredUnit = preferredUnit,
            onAddToWorkout = {
                onAddToWorkout(exercise)
                selectedExercise = null
            },
            onDeleteCustom = if (exercise.custom) {
                {
                    onDeleteCustomExercise(exercise.id)
                    selectedExercise = null
                }
            } else null,
            onDismiss = { selectedExercise = null }
        )
    }

    if (showCreateDialog) {
        CreateCustomExerciseDialog(
            onCreate = { name, group, equipment, desc ->
                onAddCustomExercise(name, group, equipment, desc)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseDetailSheet(
    exercise: ExerciseCatalogItem,
    pr: PersonalRecord?,
    history: List<ExerciseHistoryPoint>,
    preferredUnit: String,
    onAddToWorkout: () -> Unit,
    onDeleteCustom: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.muscleGroup.displayNameTr.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = GymRed
                    )
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${exercise.equipment} · ${exercise.targetMuscles}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onDeleteCustom != null) {
                    IconButton(onClick = onDeleteCustom) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Özel egzersizi sil",
                            tint = GymRed
                        )
                    }
                }
            }

            Text(
                text = exercise.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                color = GymSurfaceHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "FORM İPUCU",
                        style = MaterialTheme.typography.labelSmall,
                        color = GymRed
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = exercise.formTips,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (pr != null) {
                Surface(
                    color = GymSuccess.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GymSuccess)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Kişisel Rekor: ${GymFormatters.formatWeight(pr.maxWeightKg, preferredUnit)} × ${pr.repsAtMaxWeight}",
                                style = MaterialTheme.typography.titleSmall,
                                color = GymSuccess
                            )
                            Text(
                                text = "Tahmini 1RM: ${GymFormatters.formatWeight(pr.estimatedOneRepMaxKg, preferredUnit)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.History, contentDescription = null, tint = GymRed, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Egzersiz Geçmişi (${history.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (history.isEmpty()) {
                Text(
                    text = "Bu egzersiz için henüz kayıtlı set geçmişi yok.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                if (history.size >= 2) {
                    ProgressionLineChart(
                        points = history.map { pt ->
                            GymFormatters.formatShortDate(pt.timestamp) to pt.maxWeightKg
                        },
                        unitSuffix = preferredUnit
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(history.reversed()) { pt ->
                        Surface(
                            color = GymSurfaceHigh,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = pt.workoutTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = GymFormatters.formatShortDate(pt.timestamp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${GymFormatters.formatWeight(pt.maxWeightKg, preferredUnit)} × ${pt.bestSetReps}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = GymRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${pt.sets.size} set · ${GymFormatters.formatVolume(pt.totalVolumeKg, preferredUnit)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onAddToWorkout,
                colors = ButtonDefaults.buttonColors(containerColor = GymRed),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Aktif Antrenmana Ekle")
            }
        }
    }
}

@Composable
private fun CreateCustomExerciseDialog(
    onCreate: (String, MuscleGroup, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var equipment by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var group by remember { mutableStateOf(MuscleGroup.CHEST) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Özel Egzersiz Ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(80)
                        validationError = null
                    },
                    label = { Text("Egzersiz adı *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MuscleGroup.entries.forEach { mg ->
                        MuscleTagChip(mg.shortNameTr, group == mg, onClick = { group = mg })
                    }
                }
                OutlinedTextField(
                    value = equipment,
                    onValueChange = { equipment = it.take(60) },
                    label = { Text("Ekipman (isteğe bağlı)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(500) },
                    label = { Text("Açıklama (isteğe bağlı)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (validationError != null) {
                    Text(
                        text = validationError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        validationError = "Lütfen bir egzersiz adı girin."
                    } else {
                        onCreate(name, group, equipment, description)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = GymRed)
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}
