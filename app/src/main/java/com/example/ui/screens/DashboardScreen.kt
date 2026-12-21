package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.GymFormatters
import com.example.core.UiState
import com.example.data.model.ActiveWorkoutDraft
import com.example.data.model.MuscleGroup
import com.example.data.model.PersonalRecord
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutSession
import com.example.ui.components.GoalProgressRing
import com.example.ui.components.GymCard
import com.example.ui.components.GymEmptyState
import com.example.ui.components.GymErrorState
import com.example.ui.components.GymLoadingState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile
import com.example.ui.components.WeeklyBarChart
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSuccessContainer
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymWarning
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.DashboardSummary
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    profileState: UiState<UserProfile?>,
    workoutsState: UiState<List<WorkoutSession>>,
    recordsState: UiState<List<PersonalRecord>>,
    summary: DashboardSummary,
    activeWorkout: ActiveWorkoutDraft?,
    elapsedSeconds: Long,
    preferredUnit: String,
    onStartWorkout: () -> Unit,
    onSeeAllWorkouts: () -> Unit,
    onSeeExercises: () -> Unit,
    onDeleteWorkout: (String) -> Unit,
    recentPersonalRecords: List<PersonalRecord> = emptyList(),
    onSeeRecords: () -> Unit = {},
    onOpenSmartAnalysis: () -> Unit = {},
    onOpenSmartProgram: () -> Unit = {},
    onOpenMuscleFrequency: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data
    val displayName = profile?.displayName?.ifBlank { "Sporcu" } ?: "Sporcu"
    val firstName = displayName.substringBefore(" ")
    val weeklyGoal = (profile?.weeklyGoalDays ?: 4L).toInt().coerceIn(1, 7)
    val weeklyCompletionRatio = (summary.weeklyWorkoutCount.toFloat() / weeklyGoal.toFloat()).coerceIn(0f, 1f)
    val weeklyCompletionPct = (weeklyCompletionRatio * 100f).roundToInt()
    val prCount = (recordsState as? UiState.Success)?.data?.size ?: 0
    var selectedWorkout by remember { mutableStateOf<WorkoutSession?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_gym_hero_1797700189540),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to GymBlack.copy(alpha = 0.94f),
                                    0.58f to GymBlack.copy(alpha = 0.72f),
                                    1.0f to Color.Transparent
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "${GymFormatters.turkishGreeting().uppercase()}, ${firstName.uppercase()}",
                                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                                color = GymRed
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (activeWorkout != null) "ANTRENMAN DEVAM EDİYOR"
                                else if (summary.todayWorkoutCount > 0) "BUGÜNKÜ HEDEF TAMAM"
                                else "BUGÜN GÜÇ GÜNÜ",
                                style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp),
                                color = Color.White,
                                maxLines = 2
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (activeWorkout != null) {
                                    "${activeWorkout.title} · ${GymFormatters.formatDurationSeconds(elapsedSeconds)}"
                                } else {
                                    "Bu hafta ${summary.weeklyWorkoutCount}/$weeklyGoal antrenman tamamlandı"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = onStartWorkout,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GymRed,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_start_workout_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (activeWorkout != null) "Antrenmana Dön" else "Antrenmana Başla",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Daily Workout Summary Card
            item {
                SectionHeader(title = "Günlük Özet")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatTile(
                        label = "Bugün Hacim",
                        value = GymFormatters.formatVolume(summary.todayVolumeKg, preferredUnit),
                        subtitle = "${summary.todaySets} tamamlanan set",
                        icon = Icons.Filled.LocalFireDepartment,
                        accentColor = GymRed,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Bugün Süre",
                        value = GymFormatters.formatDurationHuman(summary.todayDurationSeconds),
                        subtitle = "${summary.todayWorkoutCount} seans",
                        icon = Icons.Filled.AccessTime,
                        accentColor = GymWarning,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Akıllı Analiz (AI Coach) compact entry card
            item {
                GymCard(
                    onClick = onOpenSmartAnalysis,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_smart_analysis_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GymRed.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Akıllı Analiz",
                                tint = GymRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Akıllı Analiz",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "AI koç yorumları, trendler ve ihmal edilen kas raporu",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Akıllı Analiz ekranını aç",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Akıllı Program Oluşturucu compact entry card
            item {
                GymCard(
                    onClick = onOpenSmartProgram,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_smart_program_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GymRed.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FitnessCenter,
                                contentDescription = "Akıllı Program Oluşturucu",
                                tint = GymRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Akıllı Program Oluşturucu",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "AI destekli haftalık program, takvim ve progresyon",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Akıllı Program Oluşturucu ekranını aç",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Kas Grubu Çalışma Sıklığı compact entry card
            item {
                GymCard(
                    onClick = onOpenMuscleFrequency,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_muscle_frequency_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GymWarning.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarToday,
                                contentDescription = "Kas Sıklığı",
                                tint = GymWarning,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kas Sıklığı",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "15 kas grubu frekansı, dinlenme aralığı ve akıllı uyarılar",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Kas Sıklığı ekranını aç",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Weekly Goal + Total Training Time Stats
            item {
                SectionHeader(title = "Haftalık İstatistikler")
                Spacer(modifier = Modifier.height(8.dp))
                GymCard(contentPadding = PaddingValues(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GoalProgressRing(
                            progress = summary.weeklyWorkoutCount.toFloat() / weeklyGoal.toFloat(),
                            label = "${summary.weeklyWorkoutCount}/$weeklyGoal",
                            subLabel = "gün hedef",
                            ringColor = if (summary.weeklyWorkoutCount >= weeklyGoal) GymSuccess else GymRed
                        )
                        Spacer(modifier = Modifier.width(18.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiniStatRow(
                                label = "Haftalık Hacim",
                                value = GymFormatters.formatVolume(summary.weeklyVolumeKg, preferredUnit)
                            )
                            MiniStatRow(
                                label = "Haftalık Süre",
                                value = GymFormatters.formatDurationHuman(summary.weeklyDurationSeconds)
                            )
                            MiniStatRow(
                                label = "Toplam Süre",
                                value = GymFormatters.formatDurationHuman(summary.totalTrainingSeconds)
                            )
                            MiniStatRow(
                                label = "Kişisel Rekor",
                                value = "$prCount hareket"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Haftalık Hedef Tamamlama",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = if (weeklyCompletionPct >= 100) GymSuccessContainer else GymRed.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "%$weeklyCompletionPct tamamlandı",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (weeklyCompletionPct >= 100) GymSuccess else GymRed,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { weeklyCompletionRatio },
                        color = if (weeklyCompletionPct >= 100) GymSuccess else GymRed,
                        trackColor = GymSurfaceHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Haftalık Antrenman Hacmi (Pzt – Paz)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    WeeklyBarChart(
                        dayVolumes = summary.weeklyDayVolumes,
                        dayCounts = summary.weeklyDayCounts
                    )
                }
            }

            // Total Overview Tiles
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatTile(
                        label = "Toplam Seans",
                        value = "${summary.totalWorkouts}",
                        subtitle = "Kayıtlı antrenman",
                        icon = Icons.Filled.CalendarToday,
                        accentColor = GymSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Toplam Hacim",
                        value = GymFormatters.formatVolume(summary.totalVolumeKg, preferredUnit),
                        subtitle = "Tüm zamanlar",
                        icon = Icons.Filled.EmojiEvents,
                        accentColor = GymWarning,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Recent Personal Records Section
            if (recentPersonalRecords.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Yeni Kişisel Rekorlar",
                        actionLabel = "Tümünü Gör",
                        onAction = onSeeRecords
                    )
                }
                items(recentPersonalRecords.take(3), key = { "pr_${it.id}" }) { pr ->
                    DashboardPrCard(
                        record = pr,
                        preferredUnit = preferredUnit,
                        onClick = onSeeRecords
                    )
                }
            }

            // Recent Workouts Header
            item {
                SectionHeader(
                    title = "Son Antrenmanlar",
                    actionLabel = if ((workoutsState as? UiState.Success)?.data?.isNotEmpty() == true) "Tümünü Gör" else null,
                    onAction = onSeeAllWorkouts
                )
            }

            when (workoutsState) {
                is UiState.Loading -> {
                    item { GymLoadingState("Antrenmanlarınız yükleniyor...") }
                }
                is UiState.Error -> {
                    item { GymErrorState(workoutsState.message) }
                }
                is UiState.Success -> {
                    val recent = workoutsState.data.take(5)
                    if (recent.isEmpty()) {
                        item {
                            GymEmptyState(
                                icon = Icons.Filled.FitnessCenter,
                                title = "Henüz antrenman kaydınız yok",
                                description = "İlk antrenmanınızı başlatın, set ve ağırlıklarınızı kaydederek gelişiminizi takip edin.",
                                actionLabel = "İlk Antrenmanı Başlat",
                                onAction = onStartWorkout
                            )
                        }
                    } else {
                        items(recent, key = { it.id }) { workout ->
                            WorkoutSummaryRowCard(
                                workout = workout,
                                preferredUnit = preferredUnit,
                                onClick = { selectedWorkout = workout }
                            )
                        }
                    }
                }
            }

            // Quick Exercise Library shortcut
            item {
                GymCard(
                    onClick = onSeeExercises,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GymRed.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FitnessCenter,
                                contentDescription = null,
                                tint = GymRed
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Egzersiz Kütüphanesini Keşfet",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "7 kas grubunda açıklamalı hareketler ve özel egzersiz ekleme",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    selectedWorkout?.let { workout ->
        WorkoutDetailBottomSheet(
            workout = workout,
            preferredUnit = preferredUnit,
            onDismiss = { selectedWorkout = null },
            onDelete = {
                onDeleteWorkout(workout.id)
                selectedWorkout = null
            }
        )
    }
}

@Composable
private fun MiniStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun WorkoutSummaryRowCard(
    workout: WorkoutSession,
    preferredUnit: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GymCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("workout_history_card_${workout.id}"),
        onClick = onClick,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = workout.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = GymFormatters.formatDayAndDate(workout.completedAt ?: workout.createdAt) +
                        " · " + GymFormatters.formatDurationHuman(workout.durationSeconds),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Detayları gör",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            workout.muscleGroups.take(3).forEach { key ->
                Surface(
                    color = GymRed.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = MuscleGroup.fromKey(key).shortNameTr,
                        style = MaterialTheme.typography.labelSmall,
                        color = GymRed,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "${workout.totalSets} set · ${GymFormatters.formatVolume(workout.totalVolumeKg, preferredUnit)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDetailBottomSheet(
    workout: WorkoutSession,
    preferredUnit: String,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = workout.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = GymFormatters.formatFullDate(workout.completedAt ?: workout.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Antrenmanı sil",
                        tint = GymRed
                    )
                }
            }

            val totalRepsCount = remember(workout) {
                workout.exercises.sumOf { ex -> ex.sets.sumOf { it.reps.toInt() } }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryBadge("Süre", GymFormatters.formatDurationHuman(workout.durationSeconds), Modifier.weight(1f))
                SummaryBadge("Hacim", GymFormatters.formatVolume(workout.totalVolumeKg, preferredUnit), Modifier.weight(1f))
                SummaryBadge("Set", "${workout.totalSets}", Modifier.weight(1f))
                SummaryBadge("Tekrar", "$totalRepsCount", Modifier.weight(1f))
            }

            if (workout.notes.isNotBlank()) {
                Surface(
                    color = GymSurfaceHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = workout.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(workout.exercises) { ex ->
                    val exTotalReps = ex.sets.sumOf { it.reps.toInt() }
                    val exVolumeKg = ex.sets.sumOf { it.weightKg * it.reps.toDouble() }
                    Surface(
                        color = GymSurfaceHigh,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ex.exerciseName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = MuscleGroup.fromKey(ex.muscleGroup).displayNameTr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GymRed
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${ex.sets.size} set · $exTotalReps tekrar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (exVolumeKg > 0.0) {
                                        Text(
                                            text = GymFormatters.formatVolume(exVolumeKg, preferredUnit),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            ex.sets.forEach { set ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = if (set.completed) "Tamamlandı" else "Kaydedildi",
                                            tint = if (set.completed) GymSuccess else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Set ${set.setNumber}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${GymFormatters.formatWeight(set.weightKg, preferredUnit)} × ${set.reps} tekrar",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JetBrainsMonoFamily
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardPrCard(
    record: PersonalRecord,
    preferredUnit: String,
    onClick: () -> Unit
) {
    val isRecent = remember(record.achievedAt) {
        val achievedMs = record.achievedAt?.toDate()?.time ?: 0L
        achievedMs > 0L && (System.currentTimeMillis() - achievedMs) <= 7L * 24L * 3600L * 1000L
    }
    val showRepsRecord = record.lastRecordKind == "REPS" || record.lastRecordKind == "BOTH"

    GymCard(
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_pr_card_${record.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(GymWarning.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = GymWarning,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = record.exerciseName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isRecent) {
                            Surface(
                                color = GymRed.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "YENİ",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = GymRed,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    val detailText = buildString {
                        append(MuscleGroup.fromKey(record.muscleGroup).shortNameTr)
                        if (record.achievedAt != null) {
                            append(" · ")
                            append(GymFormatters.formatShortDate(record.achievedAt))
                        }
                    }
                    Text(
                        text = detailText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                if (showRepsRecord && record.maxTotalReps > 0L) {
                    Text(
                        text = "${record.maxTotalReps} tekrar",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = GymSuccess
                    )
                    if (record.previousMaxTotalReps > 0L) {
                        Text(
                            text = "Önce: ${record.previousMaxTotalReps}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = GymFormatters.formatWeight(record.maxWeightKg, preferredUnit),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = GymWarning
                    )
                    if (record.previousMaxWeightKg > 0.0) {
                        Text(
                            text = "Önce: ${GymFormatters.formatWeight(record.previousMaxWeightKg, preferredUnit)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (record.repsAtMaxWeight > 0L) {
                        Text(
                            text = "${record.repsAtMaxWeight} tekrar",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryBadge(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = GymSurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
