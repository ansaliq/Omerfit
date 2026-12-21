package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.model.CustomPlanExercise
import com.example.data.model.CustomProgramHelpers
import com.example.data.model.CustomWorkoutProgram
import com.example.data.model.ExerciseCatalogItem
import com.example.data.model.MuscleGroup
import com.example.ui.components.CopyToDayDialog
import com.example.ui.components.CustomExerciseBuilderDialog
import com.example.ui.components.GymCard
import com.example.ui.components.PlanExerciseEditDialog
import com.example.ui.components.PlanLibraryPickerSheet
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.roundToInt

@Composable
fun CustomProgramEditorScreen(
    program: CustomWorkoutProgram?,
    selectedDayIndex: Long,
    exercisesLibrary: List<ExerciseCatalogItem>,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSelectDay: (Long) -> Unit,
    onUpdateName: (String) -> Unit,
    onUpdateDescription: (String) -> Unit,
    onUpdateDayTitle: (Long, String) -> Unit,
    onToggleDayRest: (Long, Boolean) -> Unit,
    onAddExercisesToDay: (Long, List<ExerciseCatalogItem>) -> Unit,
    onUpdateDayExercise: (Long, CustomPlanExercise) -> Unit,
    onRemoveDayExercise: (Long, String) -> Unit,
    onReorderDayExercises: (Long, Int, Int) -> Unit,
    onToggleSupersetWithNext: (Long, Int) -> Unit,
    onCopyExerciseToDay: (CustomPlanExercise, Long) -> Unit,
    onCopyAllExercisesToDay: (Long, Long) -> Unit,
    onCreateCustomExerciseAndAdd: (
        name: String,
        primary: MuscleGroup,
        secondary: List<MuscleGroup>,
        equipment: String,
        description: String,
        sets: Int,
        targetReps: String,
        restSeconds: Int,
        notes: String,
        addToDay: Long
    ) -> Unit,
    onSaveProgram: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    if (program == null) {
        Box(modifier = modifier.fillMaxSize().background(GymBlack), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = GymRed)
        }
        return
    }

    val normalizedDays = remember(program.days) { CustomProgramHelpers.normalizeWeekDays(program.days) }
    val activeDay = normalizedDays.firstOrNull { it.dayIndex == selectedDayIndex } ?: normalizedDays.first()

    var showPicker by remember { mutableStateOf(false) }
    var showCreateCustomEx by remember { mutableStateOf(false) }
    var editingExercise by remember { mutableStateOf<CustomPlanExercise?>(null) }
    var copySingleExercise by remember { mutableStateOf<CustomPlanExercise?>(null) }
    var showCopyAllDialog by remember { mutableStateOf(false) }

    // Drag & drop reorder state
    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val dragThresholdPx = with(LocalDensity.current) { 92.dp.toPx() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GymBlack),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("program_editor_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = GymTextPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (program.id.isBlank()) "YENİ PROGRAM" else "PROGRAMI DÜZENLE",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = GymTextPrimary
                        )
                        Text(
                            text = "Haftalık plan, egzersiz sırası ve süperset düzenleyici",
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextSecondary
                        )
                    }
                }
            }

            // Name & Description
            item {
                GymCard(contentPadding = PaddingValues(14.dp)) {
                    OutlinedTextField(
                        value = program.name,
                        onValueChange = onUpdateName,
                        label = { Text("Program Adı * (örn. Push, Pull, Legs)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("program_name_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = program.description,
                        onValueChange = onUpdateDescription,
                        label = { Text("Açıklama (isteğe bağlı)") },
                        minLines = 1,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Weekly Day Selector
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    normalizedDays.forEach { day ->
                        val selected = day.dayIndex == selectedDayIndex
                        val hasWork = !day.isRestDay && day.exercises.isNotEmpty()
                        Surface(
                            onClick = { onSelectDay(day.dayIndex) },
                            color = if (selected) GymRed else GymSurfaceLow,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) GymRed else if (hasWork) GymRed.copy(alpha = 0.45f) else GymOutline),
                            modifier = Modifier.heightIn(min = 52.dp).widthIn(min = 58.dp).testTag("editor_day_${day.dayIndex}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = CustomProgramHelpers.weekDayLabelsShortTr[day.dayIndex.toInt()],
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else GymTextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (day.isRestDay) "Din." else "${day.exercises.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color.White.copy(alpha = 0.9f) else if (hasWork) GymRed else GymTextMuted
                                )
                            }
                        }
                    }
                }
            }

            // Active Day Configuration Card
            item {
                GymCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = CustomProgramHelpers.weekDayLabelsFullTr[activeDay.dayIndex.toInt()],
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = GymTextPrimary
                            )
                            Text(
                                text = if (activeDay.isRestDay) "Dinlenme günü" else "${activeDay.exercises.size} egzersiz planlandı",
                                style = MaterialTheme.typography.labelSmall,
                                color = GymTextSecondary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Dinlenme", style = MaterialTheme.typography.labelSmall, color = GymTextSecondary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(
                                checked = activeDay.isRestDay,
                                onCheckedChange = { rest -> onToggleDayRest(activeDay.dayIndex, rest) },
                                colors = SwitchDefaults.colors(checkedTrackColor = GymRed, checkedThumbColor = Color.White),
                                modifier = Modifier.testTag("editor_day_rest_switch")
                            )
                        }
                    }
                    if (!activeDay.isRestDay) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = activeDay.title,
                            onValueChange = { onUpdateDayTitle(activeDay.dayIndex, it) },
                            label = { Text("Gün Başlığı (örn. Push - Göğüs & Omuz)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("editor_day_title_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showPicker = true },
                                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("editor_add_exercise_btn")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Egzersiz Ekle", maxLines = 1)
                            }
                            if (activeDay.exercises.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { showCopyAllDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("editor_copy_day_btn")
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Güne Kopyala", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            if (!activeDay.isRestDay && activeDay.exercises.isEmpty()) {
                item {
                    GymCard(contentPadding = PaddingValues(20.dp)) {
                        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Bu günde henüz egzersiz yok.", style = MaterialTheme.typography.bodyMedium, color = GymTextSecondary)
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { showCreateCustomEx = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = GymRed, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Yeni Özel Egzersiz Oluştur", color = GymRed)
                            }
                        }
                    }
                }
            }

            if (!activeDay.isRestDay) {
                itemsIndexed(activeDay.exercises, key = { _, ex -> ex.id }) { idx, ex ->
                    val isDragging = draggedIndex == idx
                    val elevationPadding by animateDpAsState(if (isDragging) 4.dp else 0.dp, label = "drag_elev")
                    val nextEx = activeDay.exercises.getOrNull(idx + 1)
                    val linkedWithNext = ex.supersetGroup.isNotBlank() && nextEx?.supersetGroup == ex.supersetGroup

                    Column(
                        modifier = Modifier
                            .zIndex(if (isDragging) 10f else 0f)
                            .offset { IntOffset(0, if (isDragging) dragOffsetY.roundToInt() else 0) }
                    ) {
                        Surface(
                            color = if (isDragging) GymSurfaceHigh else GymSurfaceLow,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = if (isDragging || ex.supersetGroup.isNotBlank()) 1.5.dp else 1.dp,
                                color = if (isDragging) GymRed else if (ex.supersetGroup.isNotBlank()) GymWarning.copy(alpha = 0.7f) else GymOutline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = elevationPadding)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    // Long-press drag handle for reordering
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(GymSurfaceHigh)
                                            .pointerInput(ex.id, activeDay.exercises.size) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        draggedIndex = idx
                                                        dragOffsetY = 0f
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        val cur = draggedIndex ?: return@detectDragGesturesAfterLongPress
                                                        dragOffsetY += dragAmount.y
                                                        if (dragOffsetY > dragThresholdPx && cur < activeDay.exercises.lastIndex) {
                                                            onReorderDayExercises(activeDay.dayIndex, cur, cur + 1)
                                                            draggedIndex = cur + 1
                                                            dragOffsetY -= dragThresholdPx
                                                        } else if (dragOffsetY < -dragThresholdPx && cur > 0) {
                                                            onReorderDayExercises(activeDay.dayIndex, cur, cur - 1)
                                                            draggedIndex = cur - 1
                                                            dragOffsetY += dragThresholdPx
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        draggedIndex = null
                                                        dragOffsetY = 0f
                                                    },
                                                    onDragCancel = {
                                                        draggedIndex = null
                                                        dragOffsetY = 0f
                                                    }
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DragHandle,
                                            contentDescription = "Sürükleyerek sırala",
                                            tint = if (isDragging) GymRed else GymTextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "${idx + 1}. ${ex.exerciseName}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = GymTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (ex.supersetGroup.isNotBlank()) {
                                                Surface(
                                                    color = GymWarning.copy(alpha = 0.2f),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = "SS ${ex.supersetGroup}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = GymWarning,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${ex.sets} set • ${ex.targetReps} tekrar • ${ex.restSeconds} sn dinlenme",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = GymRed
                                        )
                                        if (ex.notes.isNotBlank()) {
                                            Text(
                                                text = ex.notes,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GymTextMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row {
                                        IconButton(
                                            onClick = { onReorderDayExercises(activeDay.dayIndex, idx, idx - 1) },
                                            enabled = idx > 0
                                        ) {
                                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Yukarı taşı", tint = if (idx > 0) GymTextSecondary else GymTextMuted.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { onReorderDayExercises(activeDay.dayIndex, idx, idx + 1) },
                                            enabled = idx < activeDay.exercises.lastIndex
                                        ) {
                                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Aşağı taşı", tint = if (idx < activeDay.exercises.lastIndex) GymTextSecondary else GymTextMuted.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
                                        }
                                        if (nextEx != null) {
                                            IconButton(onClick = { onToggleSupersetWithNext(activeDay.dayIndex, idx) }) {
                                                Icon(
                                                    imageVector = if (linkedWithNext) Icons.Filled.LinkOff else Icons.Filled.Link,
                                                    contentDescription = if (linkedWithNext) "Süperseti çöz" else "Sonraki ile süperset yap",
                                                    tint = if (linkedWithNext) GymWarning else GymTextSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = { copySingleExercise = ex }) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = "Başka güne kopyala", tint = GymTextSecondary, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { editingExercise = ex }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Egzersizi düzenle", tint = GymTextPrimary, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onRemoveDayExercise(activeDay.dayIndex, ex.id) }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Egzersizi kaldır", tint = GymRed, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }

                        if (linkedWithNext) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(color = GymWarning.copy(alpha = 0.16f), shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        text = "Süperset ${ex.supersetGroup} bağlantısı",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GymWarning,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Save Bar
        Surface(color = GymSurfaceLow, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("İptal", color = GymTextSecondary)
                    }
                    Button(
                        onClick = onSaveProgram,
                        enabled = !isSaving && program.name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("editor_save_program_btn")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Programı Kaydet")
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        PlanLibraryPickerSheet(
            exercises = exercisesLibrary,
            onConfirmSelection = { picked -> onAddExercisesToDay(activeDay.dayIndex, picked) },
            onCreateNewExerciseClick = {
                showPicker = false
                showCreateCustomEx = true
            },
            onDismiss = { showPicker = false }
        )
    }

    if (showCreateCustomEx) {
        CustomExerciseBuilderDialog(
            isSaving = isSaving,
            onCreate = { name, primary, secondary, eq, desc, sets, reps, rest, notes ->
                onCreateCustomExerciseAndAdd(name, primary, secondary, eq, desc, sets, reps, rest, notes, activeDay.dayIndex)
                showCreateCustomEx = false
            },
            onDismiss = { showCreateCustomEx = false }
        )
    }

    editingExercise?.let { target ->
        PlanExerciseEditDialog(
            exercise = target,
            onSave = { updated ->
                onUpdateDayExercise(activeDay.dayIndex, updated)
                editingExercise = null
            },
            onDismiss = { editingExercise = null }
        )
    }

    copySingleExercise?.let { target ->
        CopyToDayDialog(
            title = "\"${target.exerciseName}\" Kopyala",
            excludeDayIndex = activeDay.dayIndex,
            onSelectDay = { toDay -> onCopyExerciseToDay(target, toDay) },
            onDismiss = { copySingleExercise = null }
        )
    }

    if (showCopyAllDialog) {
        CopyToDayDialog(
            title = "Günün Egzersizlerini Kopyala",
            excludeDayIndex = activeDay.dayIndex,
            onSelectDay = { toDay -> onCopyAllExercisesToDay(activeDay.dayIndex, toDay) },
            onDismiss = { showCopyAllDialog = false }
        )
    }
}
