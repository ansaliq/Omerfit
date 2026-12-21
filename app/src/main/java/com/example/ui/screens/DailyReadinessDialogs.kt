package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.analysis.RecoveryEngine
import com.example.data.model.DailyReadinessEntry
import com.example.data.model.RecoveryMuscleGroup
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyReadinessEntryDialog(
    initialEntry: DailyReadinessEntry?,
    defaultDateKey: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        dateKey: String,
        sleepHours: Double?,
        fatigueLevel: Int?,
        sorenessLevel: Int?,
        energyLevel: Int?,
        soreMuscles: List<String>,
        notes: String
    ) -> Unit
) {
    val dateOptions = remember {
        (0..6).map { offset ->
            val key = RecoveryEngine.daysAgoKey(offset)
            val label = when (offset) {
                0 -> "Bugün"
                1 -> "Dün"
                else -> RecoveryEngine.formatDateKeyShort(key)
            }
            key to label
        }
    }

    var selectedDateKey by remember { mutableStateOf(initialEntry?.dateKey?.ifBlank { defaultDateKey } ?: defaultDateKey) }
    var sleepText by remember { mutableStateOf(initialEntry?.sleepHours?.let { RecoveryEngine.formatOneDecimal(it).replace(",", ".") } ?: "") }
    var fatigueLevel by remember { mutableStateOf(initialEntry?.fatigueLevel?.toInt()) }
    var sorenessLevel by remember { mutableStateOf(initialEntry?.sorenessLevel?.toInt()) }
    var energyLevel by remember { mutableStateOf(initialEntry?.energyLevel?.toInt()) }
    var soreMuscles by remember { mutableStateOf(initialEntry?.soreMuscles?.toSet().orEmpty()) }
    var notes by remember { mutableStateOf(initialEntry?.notes.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = {
            Text(
                text = "Günlük Hazırlık ve Uyku Kaydı",
                style = MaterialTheme.typography.titleLarge,
                color = GymTextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Tarih Seçimi",
                    style = MaterialTheme.typography.labelMedium,
                    color = GymTextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dateOptions.forEach { (key, label) ->
                        val selected = selectedDateKey == key
                        Surface(
                            onClick = { selectedDateKey = key },
                            color = if (selected) GymRed else GymSurfaceHigh,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) GymRed else GymOutline),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) Color.White else GymTextSecondary
                                )
                            }
                        }
                    }
                }

                // Sleep input
                OutlinedTextField(
                    value = sleepText,
                    onValueChange = { sleepText = it.replace(",", "."); validationError = null },
                    label = { Text("Uyku Süresi (saat, isteğe bağlı)") },
                    placeholder = { Text("Örn: 7.5") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GymRed,
                        unfocusedBorderColor = GymOutline,
                        focusedLabelColor = GymRed,
                        unfocusedLabelColor = GymTextSecondary,
                        focusedTextColor = GymTextPrimary,
                        unfocusedTextColor = GymTextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("readiness_sleep_input")
                )

                ScaleSelectorRow(
                    title = "Yorgunluk Hissi (1 = Dinç, 5 = Çok Yorgun)",
                    selectedValue = fatigueLevel,
                    onSelect = { fatigueLevel = if (fatigueLevel == it) null else it },
                    tagPrefix = "readiness_fatigue"
                )

                ScaleSelectorRow(
                    title = "Kas Ağrısı (1 = Yok, 5 = Yüksek)",
                    selectedValue = sorenessLevel,
                    onSelect = { sorenessLevel = if (sorenessLevel == it) null else it },
                    tagPrefix = "readiness_soreness"
                )

                ScaleSelectorRow(
                    title = "Enerji Seviyesi (1 = Düşük, 5 = Yüksek)",
                    selectedValue = energyLevel,
                    onSelect = { energyLevel = if (energyLevel == it) null else it },
                    tagPrefix = "readiness_energy"
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Hassas / Ağrılı Kas Grupları (isteğe bağlı)",
                        style = MaterialTheme.typography.labelMedium,
                        color = GymTextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RecoveryMuscleGroup.entries.forEach { mg ->
                            val selected = mg.name in soreMuscles
                            Surface(
                                onClick = {
                                    soreMuscles = if (selected) soreMuscles - mg.name else soreMuscles + mg.name
                                },
                                color = if (selected) GymRedContainer else GymSurfaceHigh,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) GymRed else GymOutline),
                                modifier = Modifier.heightIn(min = 42.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mg.displayNameTr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) GymRed else GymTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 500) notes = it },
                    label = { Text("Not (isteğe bağlı)") },
                    placeholder = { Text("Uyku kalitesi, gün içindeki hissiyatınız...") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GymRed,
                        unfocusedBorderColor = GymOutline,
                        focusedLabelColor = GymRed,
                        unfocusedLabelColor = GymTextSecondary,
                        focusedTextColor = GymTextPrimary,
                        unfocusedTextColor = GymTextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                validationError?.let { err ->
                    Text(text = err, style = MaterialTheme.typography.bodySmall, color = GymRed)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    val trimmedSleep = sleepText.trim()
                    val parsedSleep = if (trimmedSleep.isEmpty()) null else trimmedSleep.toDoubleOrNull()
                    if (trimmedSleep.isNotEmpty() && (parsedSleep == null || parsedSleep < 0.5 || parsedSleep > 24.0)) {
                        validationError = "Lütfen 0.5 ile 24 arasında geçerli bir uyku saati girin."
                        return@Button
                    }
                    if (parsedSleep == null && fatigueLevel == null && sorenessLevel == null && energyLevel == null && soreMuscles.isEmpty()) {
                        validationError = "Kaydetmek için en az bir değer (uyku, yorgunluk, ağrı veya enerji) girin."
                        return@Button
                    }
                    onSave(
                        selectedDateKey,
                        parsedSleep,
                        fatigueLevel,
                        sorenessLevel,
                        energyLevel,
                        soreMuscles.toList(),
                        notes
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("readiness_save_button")
            ) {
                Text(if (isSaving) "Kaydediliyor..." else "Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("İptal", color = GymTextMuted)
            }
        }
    )
}

@Composable
private fun ScaleSelectorRow(
    title: String,
    selectedValue: Int?,
    onSelect: (Int) -> Unit,
    tagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = title, style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (1..5).forEach { value ->
                val selected = selectedValue == value
                Surface(
                    onClick = { onSelect(value) },
                    color = if (selected) GymRed else GymSurfaceHigh,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (selected) GymRed else GymOutline),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("${tagPrefix}_$value")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = value.toString(),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            ),
                            color = if (selected) Color.White else GymTextSecondary
                        )
                    }
                }
            }
        }
    }
}
