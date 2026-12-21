package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.analysis.ProgramGenerationInput
import com.example.data.model.GymEquipment
import com.example.data.model.ProgramCoachMessage
import com.example.data.model.ProgramDay
import com.example.data.model.ProgramExercise
import com.example.data.model.ProgramGenerationState
import com.example.data.model.SmartProgram
import com.example.data.model.TrainingExperience
import com.example.data.model.TrainingGoal
import com.example.data.model.UserProfile
import com.example.data.model.WeekDaysTr
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgramWizardDialog(
    userId: String,
    profile: UserProfile?,
    preferredUnit: String,
    generationState: ProgramGenerationState,
    onGenerate: (ProgramGenerationInput) -> Unit,
    onDismiss: () -> Unit
) {
    var programName by remember { mutableStateOf("") }
    var ageText by remember(profile) { mutableStateOf(profile?.age?.toString().orEmpty()) }
    var heightText by remember(profile) { mutableStateOf(profile?.heightCm?.let { formatNum(it) }.orEmpty()) }
    var weightText by remember(profile) { mutableStateOf(profile?.weightKg?.let { formatNum(it) }.orEmpty()) }
    var experience by remember(profile) {
        mutableStateOf(TrainingExperience.fromKey(profile?.experienceLevel?.ifBlank { "BEGINNER" }))
    }
    var daysPerWeek by remember(profile) {
        mutableIntStateOf((profile?.availableDaysPerWeek ?: profile?.weeklyGoalDays ?: 4L).toInt().coerceIn(2, 6))
    }
    var durationMin by remember(profile) {
        mutableIntStateOf((profile?.workoutDurationMinutes ?: 60L).toInt().coerceIn(25, 150))
    }
    var selectedGoals by remember(profile) {
        val init = profile?.trainingGoals?.mapNotNull { TrainingGoal.fromKey(it) }?.toSet()
        mutableStateOf(if (!init.isNullOrEmpty()) init else setOf(TrainingGoal.HYPERTROPHY))
    }
    var selectedEquipment by remember(profile) {
        val init = profile?.availableEquipment?.mapNotNull { GymEquipment.fromKey(it) }?.toSet()
        mutableStateOf(if (!init.isNullOrEmpty()) init else setOf(GymEquipment.FULL_GYM))
    }
    var injuriesNotes by remember(profile) { mutableStateOf(profile?.injuriesNotes.orEmpty()) }

    val isGenerating = generationState is ProgramGenerationState.Generating

    AlertDialog(
        onDismissRequest = { if (!isGenerating) onDismiss() },
        containerColor = GymSurfaceLow,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GymRed)
                Text("Akıllı Program Oluştur", color = GymTextPrimary, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (generationState is ProgramGenerationState.Error) {
                    Surface(color = GymRedContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = generationState.message,
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = programName,
                    onValueChange = { programName = it.take(80) },
                    label = { Text("Program Adı (isteğe bağlı)") },
                    placeholder = { Text("Örn: Güç ve Hipertrofi 4 Gün") },
                    singleLine = true,
                    enabled = !isGenerating,
                    modifier = Modifier.fillMaxWidth().testTag("wizard_program_name_input")
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Yaş") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        enabled = !isGenerating,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(6) },
                        label = { Text("Boy (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        enabled = !isGenerating,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(6) },
                        label = { Text("Kilo (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        enabled = !isGenerating,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Deneyim Seviyesi", style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TrainingExperience.entries.forEach { exp ->
                        val active = experience == exp
                        Surface(
                            onClick = { if (!isGenerating) experience = exp },
                            color = if (active) GymRed else GymSurfaceHigh,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = exp.labelTr,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) Color.White else GymTextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Text("Haftalık Antrenman Günü: $daysPerWeek gün", style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (2..6).forEach { d ->
                        val active = daysPerWeek == d
                        Surface(
                            onClick = { if (!isGenerating) daysPerWeek = d },
                            color = if (active) GymRed else GymSurfaceHigh,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$d",
                                    color = if (active) Color.White else GymTextSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Text("Seans Süresi: $durationMin dk", style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30, 45, 60, 75, 90).forEach { min ->
                        val active = durationMin == min
                        Surface(
                            onClick = { if (!isGenerating) durationMin = min },
                            color = if (active) GymRed else GymSurfaceHigh,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${min}d",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) Color.White else GymTextSecondary
                                )
                            }
                        }
                    }
                }

                Text("Antrenman Hedefleri", style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TrainingGoal.entries.forEach { goal ->
                        val active = goal in selectedGoals
                        Surface(
                            onClick = {
                                if (!isGenerating) {
                                    selectedGoals = if (active && selectedGoals.size > 1) selectedGoals - goal else selectedGoals + goal
                                }
                            },
                            color = if (active) GymRedContainer else GymSurfaceHigh,
                            border = BorderStroke(1.dp, if (active) GymRed else GymOutline),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = goal.labelTr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White else GymTextSecondary
                                )
                            }
                        }
                    }
                }

                Text("Mevcut Ekipman", style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GymEquipment.entries.forEach { eq ->
                        val active = eq in selectedEquipment
                        Surface(
                            onClick = {
                                if (!isGenerating) {
                                    selectedEquipment = if (active && selectedEquipment.size > 1) selectedEquipment - eq else selectedEquipment + eq
                                }
                            },
                            color = if (active) GymRedContainer else GymSurfaceHigh,
                            border = BorderStroke(1.dp, if (active) GymRed else GymOutline),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = eq.labelTr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White else GymTextSecondary
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = injuriesNotes,
                    onValueChange = { injuriesNotes = it.take(500) },
                    label = { Text("Sakatlık / Hareket Kısıtları (isteğe bağlı)") },
                    placeholder = { Text("Örn: Sağ omuzda hassasiyet, diz ağrısı") },
                    minLines = 2,
                    maxLines = 3,
                    enabled = !isGenerating,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isGenerating) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        CircularProgressIndicator(color = GymRed, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                        Text(
                            text = generationState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val age = ageText.toIntOrNull()?.coerceIn(13, 100)
                    val height = heightText.replace(',', '.').toDoubleOrNull()?.coerceIn(100.0, 250.0)
                    val weight = weightText.replace(',', '.').toDoubleOrNull()?.coerceIn(25.0, 300.0)
                    onGenerate(
                        ProgramGenerationInput(
                            userId = userId,
                            programNameHint = programName.trim(),
                            profile = profile ?: UserProfile(userId = userId),
                            age = age,
                            heightCm = height,
                            weightKg = weight,
                            experience = experience,
                            daysPerWeek = daysPerWeek,
                            sessionDurationMinutes = durationMin,
                            goals = selectedGoals.toList(),
                            equipment = selectedEquipment.toList(),
                            injuriesNotes = injuriesNotes.trim(),
                            preferredUnit = preferredUnit
                        )
                    )
                },
                enabled = !isGenerating,
                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp).testTag("wizard_generate_button")
            ) {
                Text(if (isGenerating) "Oluşturuluyor..." else "Programı Oluştur")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isGenerating) {
                Text("İptal", color = GymTextSecondary)
            }
        }
    )
}

@Composable
fun EditProgramMetaDialog(
    program: SmartProgram,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(program) { mutableStateOf(program.name) }
    var goal by remember(program) { mutableStateOf(program.goalSummary) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = { Text("Programı Düzenle", color = GymTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(120) },
                    label = { Text("Program Adı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = goal,
                    onValueChange = { goal = it.take(300) },
                    label = { Text("Hedef Özeti") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), goal.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                enabled = name.isNotBlank()
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal", color = GymTextSecondary) }
        }
    )
}

@Composable
fun EditProgramExerciseDialog(
    exercise: ProgramExercise,
    onSave: (ProgramExercise) -> Unit,
    onDismiss: () -> Unit
) {
    var setsText by remember(exercise) { mutableStateOf(exercise.sets.toString()) }
    var repsText by remember(exercise) { mutableStateOf(exercise.repRange) }
    var restText by remember(exercise) { mutableStateOf(exercise.restSeconds.toString()) }
    var weightText by remember(exercise) { mutableStateOf(exercise.suggestedWeightKg?.let { formatNum(it) }.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = { Text(exercise.exerciseName, color = GymTextPrimary, style = MaterialTheme.typography.titleMedium) },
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
                        value = repsText,
                        onValueChange = { repsText = it.take(16) },
                        label = { Text("Tekrar") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = restText,
                        onValueChange = { restText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Dinlenme (sn)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(6) },
                        label = { Text("Ağırlık (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sets = setsText.toLongOrNull()?.coerceIn(1L, 12L) ?: exercise.sets
                    val rest = restText.toLongOrNull()?.coerceIn(15L, 600L) ?: exercise.restSeconds
                    val weight = weightText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 && it <= 1500.0 }
                    onSave(
                        exercise.copy(
                            sets = sets,
                            repRange = repsText.trim().ifBlank { exercise.repRange },
                            restSeconds = rest,
                            suggestedWeightKg = weight
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White)
            ) { Text("Güncelle") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal", color = GymTextSecondary) }
        }
    )
}

@Composable
fun RescheduleDayDialog(
    days: List<ProgramDay>,
    fromDayIndex: Int,
    onSelectTargetDay: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = GymRed)
                Text("${WeekDaysTr.fullName(fromDayIndex)} Gününü Taşı", color = GymTextPrimary, style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Seçtiğiniz gün ile mevcut günün içeriği yer değiştirir:",
                    style = MaterialTheme.typography.bodySmall,
                    color = GymTextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                days.sortedBy { it.dayIndex }.forEach { day ->
                    val idx = day.dayIndex.toInt()
                    val isSame = idx == fromDayIndex
                    Surface(
                        onClick = { if (!isSame) onSelectTargetDay(idx) },
                        enabled = !isSame,
                        color = if (isSame) GymSurfaceLow else GymSurfaceHigh,
                        border = BorderStroke(1.dp, if (isSame) GymRed else GymOutline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = WeekDaysTr.fullName(idx),
                                color = if (isSame) GymRed else GymTextPrimary,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = if (isSame) "Mevcut gün" else day.title.ifBlank { if (day.isRestDay) "Dinlenme" else "Antrenman" },
                                color = GymTextSecondary,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat", color = GymTextSecondary) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramCoachBottomSheet(
    programName: String,
    messages: List<ProgramCoachMessage>,
    isLoading: Boolean,
    onAsk: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var input by remember { mutableStateOf("") }

    val quickQuestions = listOf(
        "Neden bu egzersizler seçildi?",
        "İlerleme önerilerini açıkla",
        "Toparlanma sürem yeterli mi?",
        "Hangi kas grupları öncelikli?"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GymRed)
                    Column {
                        Text("AI Program Koçu", style = MaterialTheme.typography.titleMedium, color = GymTextPrimary, fontWeight = FontWeight.Bold)
                        Text(programName, style = MaterialTheme.typography.labelSmall, color = GymTextSecondary, maxLines = 1)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Kapat", tint = GymTextSecondary)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickQuestions.forEach { q ->
                    Surface(
                        onClick = { if (!isLoading) onAsk(q) },
                        color = GymSurfaceHigh,
                        border = BorderStroke(1.dp, GymOutline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(q, style = MaterialTheme.typography.labelSmall, color = GymTextPrimary)
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Text(
                            text = "Programınız, egzersiz seçimleri, progresyon veya toparlanma hakkında istediğiniz soruyu sorabilirsiniz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextMuted,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                color = if (msg.isUser) GymRed else GymSurfaceHigh,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(0.86f)
                            ) {
                                Text(
                                    text = msg.text,
                                    color = if (msg.isUser) Color.White else GymTextPrimary,
                                    style = MaterialTheme.typography.bodySmall,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
                if (isLoading) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(4.dp)
                        ) {
                            CircularProgressIndicator(color = GymRed, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Text("AI koç düşünüyor...", style = MaterialTheme.typography.labelSmall, color = GymTextSecondary)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.take(500) },
                    placeholder = { Text("Sorunuzu yazın...") },
                    singleLine = true,
                    enabled = !isLoading,
                    modifier = Modifier.weight(1f).testTag("program_coach_input")
                )
                Surface(
                    onClick = {
                        if (input.isNotBlank() && !isLoading) {
                            onAsk(input.trim())
                            input = ""
                        }
                    },
                    enabled = input.isNotBlank() && !isLoading,
                    color = if (input.isNotBlank() && !isLoading) GymRed else GymSurfaceHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(48.dp).testTag("program_coach_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Gönder",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatNum(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString()
    else String.format(java.util.Locale.US, "%.1f", value)
