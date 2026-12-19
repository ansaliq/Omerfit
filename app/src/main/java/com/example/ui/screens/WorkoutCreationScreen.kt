package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.GymFormatters
import com.example.data.model.ExerciseCatalogItem
import com.example.data.model.ExerciseSet
import com.example.data.model.MuscleGroup
import com.example.ui.components.GymCard
import com.example.ui.components.GymEmptyState
import com.example.ui.components.SectionHeader
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSurface
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutCreationScreen(
    exercises: List<ExerciseCatalogItem>,
    preferredUnit: String,
    getPreviousSets: (String) -> List<ExerciseSet>,
    onBack: () -> Unit,
    onCreateWorkout: (String, List<ExerciseCatalogItem>) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedGroups = remember { mutableStateListOf<MuscleGroup>() }
    val selectedExerciseIds = remember { mutableStateListOf<String>() }
    var searchQuery by remember { mutableStateOf("") }
    var customTitle by remember { mutableStateOf("") }

    val suggestedTitle = remember(selectedGroups.size, selectedGroups.toList()) {
        if (selectedGroups.isEmpty()) "Özel Antrenman"
        else selectedGroups.joinToString(" & ") { it.shortNameTr }
    }

    val filteredExercises = remember(exercises, selectedGroups.toList(), searchQuery) {
        exercises.filter { ex ->
            val groupMatch = selectedGroups.isEmpty() || ex.muscleGroup in selectedGroups
            val queryMatch = searchQuery.isBlank() ||
                ex.name.contains(searchQuery, ignoreCase = true) ||
                ex.muscleGroup.displayNameTr.contains(searchQuery, ignoreCase = true) ||
                ex.equipment.contains(searchQuery, ignoreCase = true)
            groupMatch && queryMatch
        }
    }

    val selectedExerciseItems = remember(exercises, selectedExerciseIds.toList()) {
        selectedExerciseIds.mapNotNull { id -> exercises.firstOrNull { it.id == id } }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GymBlack)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("workout_create_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Geri",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ANTRENMAN OLUŞTUR",
                        style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 0.8.sp),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Kas gruplarını ve egzersizleri seç",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Workout Title Input
                item {
                    GymCard(contentPadding = PaddingValues(14.dp)) {
                        Text(
                            text = "Antrenman Adı",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = customTitle,
                            onValueChange = { customTitle = it.take(80) },
                            placeholder = { Text("Örn: $suggestedTitle") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_workout_name_input")
                        )
                    }
                }

                // Muscle Group Multi-Select (All 7 required groups)
                item {
                    SectionHeader(
                        title = "Kas Grupları (${selectedGroups.size})",
                        actionLabel = if (selectedGroups.isNotEmpty()) "Temizle" else null,
                        onAction = { selectedGroups.clear() }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MuscleGroup.entries.forEach { group ->
                            val isSelected = group in selectedGroups
                            val count = exercises.count { it.muscleGroup == group }
                            Surface(
                                onClick = {
                                    if (isSelected) selectedGroups.remove(group)
                                    else selectedGroups.add(group)
                                },
                                color = if (isSelected) GymRed else GymSurface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) GymRed else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .testTag("select_muscle_${group.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = group.displayNameTr,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "($count)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) Color.White.copy(alpha = 0.85f)
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Selected Exercises Preview Strip
                item {
                    AnimatedVisibility(visible = selectedExerciseItems.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(
                                title = "Seçilen Egzersizler (${selectedExerciseItems.size})",
                                actionLabel = "Tümünü Kaldır",
                                onAction = { selectedExerciseIds.clear() }
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                selectedExerciseItems.forEachIndexed { idx, item ->
                                    Surface(
                                        onClick = { selectedExerciseIds.remove(item.id) },
                                        color = GymRed.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .border(1.dp, GymRed.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(GymRed),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${idx + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Kaldır",
                                                tint = GymRed,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Multi-select Exercise Search & List
                item {
                    SectionHeader(title = "Egzersiz Seç (${filteredExercises.size})")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Egzersiz veya ekipman ara...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_workout_search_input")
                    )
                }

                if (filteredExercises.isEmpty()) {
                    item {
                        GymEmptyState(
                            icon = Icons.Filled.FitnessCenter,
                            title = "Egzersiz bulunamadı",
                            description = "Arama metnini veya seçili kas grubu filtresini değiştirin."
                        )
                    }
                } else {
                    items(filteredExercises, key = { it.id }) { item ->
                        val isSelected = item.id in selectedExerciseIds
                        val previousSets = getPreviousSets(item.id)
                        SelectableExerciseCard(
                            item = item,
                            isSelected = isSelected,
                            previousSets = previousSets,
                            preferredUnit = preferredUnit,
                            onToggle = {
                                if (isSelected) selectedExerciseIds.remove(item.id)
                                else selectedExerciseIds.add(item.id)
                            }
                        )
                    }
                }
            }

            // Sticky Bottom CTA Bar
            Surface(
                color = GymSurfaceLow,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                onCreateWorkout(customTitle.ifBlank { suggestedTitle }, emptyList())
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("create_empty_workout_button")
                        ) {
                            Text("Boş Başlat", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = {
                                onCreateWorkout(customTitle.ifBlank { suggestedTitle }, selectedExerciseItems)
                            },
                            enabled = selectedExerciseItems.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GymRed,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("confirm_start_workout_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (selectedExerciseItems.isEmpty()) "Egzersiz Seçin"
                                else "Antrenmanı Başlat (${selectedExerciseItems.size})",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectableExerciseCard(
    item: ExerciseCatalogItem,
    isSelected: Boolean,
    previousSets: List<ExerciseSet>,
    preferredUnit: String,
    onToggle: () -> Unit
) {
    val borderColor = if (isSelected) GymRed else MaterialTheme.colorScheme.outlineVariant
    val bgColor = if (isSelected) GymRed.copy(alpha = 0.12f) else GymSurface

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .testTag("selectable_exercise_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = GymRed,
                    checkmarkColor = Color.White,
                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.muscleGroup.displayNameTr} · ${item.equipment}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (previousSets.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val preview = previousSets.take(3).joinToString(" · ") { s ->
                        "${GymFormatters.formatWeightValue(s.weightKg, preferredUnit)} $preferredUnit × ${s.reps}"
                    }
                    Surface(
                        color = GymSurfaceHigh,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = GymSuccess,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Önceki: $preview",
                                style = MaterialTheme.typography.labelSmall,
                                color = GymSuccess,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
