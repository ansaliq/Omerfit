package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.GymFormatters
import com.example.data.analysis.FrequencyTimeFilter
import com.example.data.analysis.MuscleExerciseFrequencyDetail
import com.example.data.analysis.MuscleFrequencyEngine
import com.example.data.analysis.MuscleFrequencyStats
import com.example.ui.components.GymCard
import com.example.ui.components.MuscleWeeklyHistoryBarChart
import com.example.ui.components.MuscleWeightProgressionChart
import com.example.ui.components.frequencyLevelColor
import com.example.ui.components.frequencyLevelContainerColor
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning
import com.example.ui.theme.GymWarningContainer
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MuscleFrequencyDetailSheet(
    stats: MuscleFrequencyStats,
    filter: FrequencyTimeFilter,
    preferredUnit: String,
    onDismiss: () -> Unit,
    onOpenMuscleMap: () -> Unit,
    onOpenSmartAnalysis: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val levelColor = frequencyLevelColor(stats.level)
    val levelBg = frequencyLevelContainerColor(stats.level)
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("tr-TR")) }
    var selectedExerciseId by remember(stats.muscle, stats.exercises) {
        mutableStateOf(stats.exercises.firstOrNull { it.weightProgression.isNotEmpty() }?.exerciseId ?: stats.exercises.firstOrNull()?.exerciseId)
    }
    val selectedExercise = stats.exercises.firstOrNull { it.exerciseId == selectedExerciseId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GymSurfaceLow,
        contentColor = GymTextPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sheet Header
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
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(levelColor)
                        )
                        Text(
                            text = stats.muscle.displayNameTr,
                            style = MaterialTheme.typography.headlineSmall,
                            color = GymTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = levelBg,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = stats.level.labelTr,
                                style = MaterialTheme.typography.labelSmall,
                                color = levelColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${stats.muscle.anatomicalName} · ${filter.labelTr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = GymTextSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("freq_detail_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Kapat",
                        tint = GymTextSecondary
                    )
                }
            }

            // Core Frequency & Recovery KPIs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailKpiBox(
                    label = "Antrenman Günü",
                    value = "${stats.trainingDaysCount} gün",
                    sub = "${stats.directTrainingDaysCount} doğrudan",
                    modifier = Modifier.weight(1f)
                )
                DetailKpiBox(
                    label = "Haftalık Sıklık",
                    value = stats.frequencyPerWeek?.let { "${MuscleFrequencyEngine.formatOneDecimal(it)}/hf" } ?: "—",
                    sub = "ortalama",
                    accentColor = levelColor,
                    modifier = Modifier.weight(1f)
                )
                DetailKpiBox(
                    label = "Ort. Ara",
                    value = stats.averageDaysBetweenSessions?.let { "${MuscleFrequencyEngine.formatOneDecimal(it)} gün" } ?: "—",
                    sub = "seans arası",
                    modifier = Modifier.weight(1f)
                )
            }

            // Direct vs Indirect Separate Breakdown
            GymCard(contentPadding = PaddingValues(14.dp)) {
                Text(
                    text = "Doğrudan & İkincil Hacim Ayrımı",
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "İkincil kas katkıları çift sayımı önlemek için ayrı hesaplanır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GymTextMuted
                )
                Spacer(modifier = Modifier.height(10.dp))

                InvolvementBreakdownRow(
                    label = "Tamamlanan Set",
                    directValue = "${stats.directSets} set",
                    indirectValue = "${stats.secondarySets} set"
                )
                HorizontalDivider(
                    color = GymOutline.copy(alpha = 0.5f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                InvolvementBreakdownRow(
                    label = "Toplam Tekrar",
                    directValue = "${stats.directReps} tek",
                    indirectValue = "${stats.secondaryReps} tek"
                )
                HorizontalDivider(
                    color = GymOutline.copy(alpha = 0.5f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                InvolvementBreakdownRow(
                    label = "Toplam Hacim",
                    directValue = GymFormatters.formatVolume(stats.directVolumeKg, preferredUnit),
                    indirectValue = GymFormatters.formatVolume(stats.indirectVolumeKg, preferredUnit)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Son çalışma: ${MuscleFrequencyEngine.formatShortDate(stats.mostRecentTrainingDate ?: stats.lastTrainedOverallDate)} (${MuscleFrequencyEngine.formatRelativeDateTr(stats.mostRecentTrainingDate ?: stats.lastTrainedOverallDate)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextSecondary
                )
            }

            // Weekly Training History Chart
            GymCard(contentPadding = PaddingValues(14.dp)) {
                Text(
                    text = "Haftalık Çalışma Geçmişi",
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                MuscleWeeklyHistoryBarChart(history = stats.weeklyHistory)
            }

            // Exercise Weight Progression Chart
            if (stats.exercises.isNotEmpty()) {
                GymCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = "Ağırlık Gelişim Grafiği",
                        style = MaterialTheme.typography.titleSmall,
                        color = GymTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        stats.exercises.forEach { ex ->
                            val selected = ex.exerciseId == selectedExerciseId
                            Surface(
                                onClick = { selectedExerciseId = ex.exerciseId },
                                color = if (selected) GymRed else GymSurfaceHigh,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) GymRed else GymOutline),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ex.exerciseName,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) Color.White else GymTextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    MuscleWeightProgressionChart(
                        points = selectedExercise?.weightProgression.orEmpty(),
                        preferredUnit = preferredUnit
                    )
                }

                // All Exercises Targeting This Muscle
                Text(
                    text = "Egzersiz Detayları (${stats.exercises.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                stats.exercises.forEach { ex ->
                    MuscleExerciseDetailCard(
                        detail = ex,
                        preferredUnit = preferredUnit,
                        dateFormat = dateFmt
                    )
                }
            } else {
                GymCard(contentPadding = PaddingValues(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FitnessCenter,
                            contentDescription = null,
                            tint = GymTextMuted
                        )
                        Text(
                            text = "${filter.labelTr} döneminde bu kas grubunu hedefleyen tamamlanmış set bulunmuyor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextSecondary
                        )
                    }
                }
            }

            // Cross-module navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenMuscleMap()
                    },
                    border = BorderStroke(1.dp, GymRed.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("freq_detail_open_muscle_map")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccessibilityNew,
                        contentDescription = null,
                        tint = GymRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kas Haritası", color = GymTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenSmartAnalysis()
                    },
                    border = BorderStroke(1.dp, GymOutline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("freq_detail_open_smart_analysis")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = GymWarning,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Akıllı Analiz", color = GymTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun DetailKpiBox(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
    accentColor: Color = GymTextPrimary
) {
    Surface(
        color = GymSurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = GymTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor,
                maxLines = 1
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = GymTextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InvolvementBreakdownRow(
    label: String,
    directValue: String,
    indirectValue: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = GymTextSecondary,
            modifier = Modifier.weight(1.1f)
        )
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = directValue,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = GymRed
            )
            Text(
                text = "Doğrudan",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = GymTextMuted
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = indirectValue,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = GymWarning
            )
            Text(
                text = "İkincil",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = GymTextMuted
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MuscleExerciseDetailCard(
    detail: MuscleExerciseFrequencyDetail,
    preferredUnit: String,
    dateFormat: SimpleDateFormat
) {
    val badgeColor = if (detail.hasDirectInvolvement) GymRed else GymWarning
    val badgeBg = if (detail.hasDirectInvolvement) GymRedContainer else GymWarningContainer

    GymCard(contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = detail.exerciseName,
                style = MaterialTheme.typography.titleSmall,
                color = GymTextPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(color = badgeBg, shape = RoundedCornerShape(8.dp)) {
                Text(
                    text = detail.involvementLabelTr,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = badgeColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${detail.directSets} doğrudan set · ${detail.secondarySets} ikincil set · ${detail.totalReps} toplam tekrar",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 11.sp),
            color = GymTextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            detail.sessions.take(5).forEach { session ->
                Surface(
                    color = GymSurfaceHigh,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${dateFormat.format(session.date)} · ${session.workoutTitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GymTextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${session.completedSets} set · ${GymFormatters.formatVolume(session.volumeKg, preferredUnit)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = if (session.isDirect) GymRed else GymWarning
                            )
                        }
                        if (session.setDetails.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                session.setDetails.take(6).forEach { (w, r) ->
                                    Text(
                                        text = "${GymFormatters.formatWeight(w, preferredUnit)}×$r",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp
                                        ),
                                        color = GymTextSecondary
                                    )
                                }
                                if (session.setDetails.size > 6) {
                                    Text(
                                        text = "+${session.setDetails.size - 6} set",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = GymTextMuted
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
