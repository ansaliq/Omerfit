package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomPlanExercise
import com.example.data.model.CustomProgramHelpers
import com.example.data.model.ExerciseCatalogItem
import com.example.data.model.MuscleGroup
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary

private val commonEquipmentOptions = listOf(
    "Barbell", "Dumbbell", "Kablo", "Makine", "Vücut Ağırlığı", "Kettlebell", "Direnç Bandı"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomExerciseBuilderDialog(
    initialPrimaryMuscle: MuscleGroup = MuscleGroup.CHEST,
    initialName: String = "",
    initialEquipment: String = "Dumbbell",
    initialSets: Int = 3,
    initialTargetReps: String = "8-12",
    initialRestSeconds: Int = 90,
    initialNotes: String = "",
    isSaving: Boolean = false,
    onCreate: (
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
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var primary by remember { mutableStateOf(initialPrimaryMuscle) }
    var secondary by remember { mutableStateOf(setOf<MuscleGroup>()) }
    var equipment by remember { mutableStateOf(initialEquipment.ifBlank { "Dumbbell" }) }
    var description by remember { mutableStateOf("") }
    var setsText by remember { mutableStateOf(initialSets.coerceIn(1, 20).toString()) }
    var targetReps by remember { mutableStateOf(initialTargetReps.ifBlank { "8-12" }) }
    var restText by remember { mutableStateOf(initialRestSeconds.coerceIn(10, 600).toString()) }
    var notes by remember { mutableStateOf(initialNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = {
            Text("Yeni Özel Egzersiz", color = GymTextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("Egzersiz Adı *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_ex_name_input")
                )

                Text("Hedef Kas Grubu", style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MuscleGroup.entries.forEach { mg ->
                        val active = primary == mg
                        Surface(
                            onClick = {
                                primary = mg
                                secondary = secondary - mg
                            },
                            color = if (active) GymRed else GymSurfaceHigh,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) GymRed else GymOutline),
                            modifier = Modifier.heightIn(min = 40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(mg.shortNameTr, style = MaterialTheme.typography.labelSmall, color = if (active) Color.White else GymTextSecondary)
                            }
                        }
                    }
                }

                Text("İkincil Kas Grupları (isteğe bağlı)", style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MuscleGroup.entries.filter { it != primary }.forEach { mg ->
                        val active = mg in secondary
                        Surface(
                            onClick = { secondary = if (active) secondary - mg else secondary + mg },
                            color = if (active) GymRedContainer else GymSurfaceHigh,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) GymRed else GymOutline)
                        ) {
                            Text(
                                mg.shortNameTr,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.White else GymTextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Text("Ekipman Türü", style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    commonEquipmentOptions.forEach { eq ->
                        val active = equipment.equals(eq, ignoreCase = true)
                        Surface(
                            onClick = { equipment = eq },
                            color = if (active) GymRedContainer else GymSurfaceHigh,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) GymRed else GymOutline)
                        ) {
                            Text(eq, style = MaterialTheme.typography.labelSmall, color = if (active) Color.White else GymTextSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }
                OutlinedTextField(
                    value = equipment,
                    onValueChange = { equipment = it.take(60) },
                    label = { Text("Ekipman (elle düzenle)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = setsText,
                        onValueChange = { setsText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Set") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetReps,
                        onValueChange = { targetReps = it.take(20) },
                        label = { Text("Hedef Tekrar") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = restText,
                        onValueChange = { restText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Dinlenme (sn)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(500) },
                    label = { Text("Açıklama") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(400) },
                    label = { Text("Notlar (isteğe bağlı)") },
                    minLines = 1,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        name.trim(),
                        primary,
                        secondary.toList(),
                        equipment.trim(),
                        description.trim(),
                        setsText.toIntOrNull()?.coerceIn(1, 20) ?: 3,
                        targetReps.trim().ifBlank { "8-12" },
                        restText.toIntOrNull()?.coerceIn(10, 600) ?: 90,
                        notes.trim()
                    )
                },
                enabled = name.isNotBlank() && !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp).testTag("custom_ex_save_button")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Vazgeç", color = GymTextSecondary)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanExerciseEditDialog(
    exercise: CustomPlanExercise,
    onSave: (CustomPlanExercise) -> Unit,
    onDismiss: () -> Unit
) {
    var setsText by remember(exercise) { mutableStateOf(exercise.sets.toString()) }
    var targetReps by remember(exercise) { mutableStateOf(exercise.targetReps) }
    var restText by remember(exercise) { mutableStateOf(exercise.restSeconds.toString()) }
    var superset by remember(exercise) { mutableStateOf(exercise.supersetGroup) }
    var notes by remember(exercise) { mutableStateOf(exercise.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = {
            Text(exercise.exerciseName, color = GymTextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = setsText,
                        onValueChange = { setsText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Set") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetReps,
                        onValueChange = { targetReps = it.take(24) },
                        label = { Text("Tekrar") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = restText,
                        onValueChange = { restText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Dinlenme (sn)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }

                Text("Süperset / Grup Etiketi", style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CustomProgramHelpers.supersetGroupOptions.forEach { opt ->
                        val active = superset == opt
                        Surface(
                            onClick = { superset = opt },
                            color = if (active) GymRed else GymSurfaceHigh,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) GymRed else GymOutline),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    text = if (opt.isBlank()) "Yok" else "Grup $opt",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) Color.White else GymTextSecondary
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(400) },
                    label = { Text("Notlar (isteğe bağlı)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        exercise.copy(
                            sets = setsText.toLongOrNull()?.coerceIn(1L, 20L) ?: 3L,
                            targetReps = targetReps.trim().ifBlank { "8-12" },
                            restSeconds = restText.toLongOrNull()?.coerceIn(10L, 600L) ?: 90L,
                            supersetGroup = superset,
                            notes = notes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Güncelle") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Vazgeç", color = GymTextSecondary)
            }
        }
    )
}

@Composable
fun CopyToDayDialog(
    title: String,
    excludeDayIndex: Long,
    onSelectDay: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = { Text(title, color = GymTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Kopyalanacak hedef günü seçin:", style = MaterialTheme.typography.bodySmall, color = GymTextSecondary)
                (0L..6L).filter { it != excludeDayIndex }.forEach { idx ->
                    val label = CustomProgramHelpers.weekDayLabelsFullTr[idx.toInt()]
                    Surface(
                        onClick = {
                            onSelectDay(idx)
                            onDismiss()
                        },
                        color = GymSurfaceHigh,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, GymOutline),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(label, color = GymTextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Kapat", color = GymTextSecondary) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanLibraryPickerSheet(
    exercises: List<ExerciseCatalogItem>,
    onConfirmSelection: (List<ExerciseCatalogItem>) -> Unit,
    onCreateNewExerciseClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var selectedMuscle by remember { mutableStateOf<MuscleGroup?>(null) }
    val selectedIds = remember { mutableStateListOf<String>() }

    val filtered = remember(exercises, query, selectedMuscle) {
        exercises.filter { item ->
            val qOk = query.isBlank() || item.name.contains(query, ignoreCase = true) || item.equipment.contains(query, ignoreCase = true)
            val mOk = selectedMuscle == null || item.muscleGroup == selectedMuscle
            qOk && mOk
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF141416)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Egzersiz Seç", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = GymTextPrimary)
                OutlinedButton(
                    onClick = onCreateNewExerciseClick,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("picker_create_custom_ex_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = GymRed)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Yeni Oluştur", color = GymRed, style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Egzersiz veya ekipman ara...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { it.id }) { ex ->
                    val checked = ex.id in selectedIds
                    Surface(
                        color = if (checked) GymRedContainer.copy(alpha = 0.65f) else GymSurfaceHigh,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (checked) GymRed else GymOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) selectedIds.remove(ex.id) else selectedIds.add(ex.id)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (checked) selectedIds.remove(ex.id) else selectedIds.add(ex.id)
                                },
                                colors = CheckboxDefaults.colors(checkedColor = GymRed)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ex.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = GymTextPrimary)
                                Text(
                                    text = buildString {
                                        append(ex.muscleGroup.displayNameTr)
                                        if (ex.equipment.isNotBlank()) append(" • ${ex.equipment}")
                                        if (ex.custom) append(" • Özel")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GymTextMuted
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    val picked = exercises.filter { it.id in selectedIds }
                    onConfirmSelection(picked)
                    onDismiss()
                },
                enabled = selectedIds.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(bottom = 16.dp).testTag("picker_confirm_add_btn")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Seçilenleri Ekle (${selectedIds.size})")
            }
        }
    }
}
