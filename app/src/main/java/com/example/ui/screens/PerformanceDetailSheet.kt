package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.data.analysis.ExerciseComparisonItem
import com.example.data.analysis.PerformanceComparisonEngine
import com.example.ui.components.ExerciseComparisonProgressChart
import com.example.ui.components.GymCard
import com.example.ui.components.comparisonStatusColor
import com.example.ui.components.comparisonStatusContainerColor
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PerformanceDetailSheet(
    item: ExerciseComparisonItem,
    preferredUnit: String,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val statusColor = comparisonStatusColor(item.status)
    val statusBg = comparisonStatusContainerColor(item.status)
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("tr-TR")) }
    val prev = item.previousSession
    val latest = item.latestSession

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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.exerciseName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = GymTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${item.muscleGroup.displayNameTr} · ${item.sessionCount} seans",
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextSecondary
                        )
                        Surface(color = statusBg, shape = RoundedCornerShape(8.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                                Text(
                                    text = item.status.labelTr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("perf_detail_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Kapat",
                        tint = GymTextSecondary
                    )
                }
            }

            // Side-by-side Previous vs Latest Comparison
            GymCard(contentPadding = PaddingValues(14.dp)) {
                Text(
                    text = "Önceki vs Son Performans",
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Antrenman hacmi ile tahmini güç (Epley 1RM) birbirinden ayrı hesaplanır.",
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextMuted
                )
                Spacer(modifier = Modifier.height(10.dp))

                SideBySideMetricRow(
                    label = "En İyi Set (Ağırlık × Tekrar)",
                    previousValue = prev?.let {
                        if (item.isBodyweightOnly) "Vücut ağı. × ${it.repsAtBestWeight}"
                        else "${GymFormatters.formatWeight(it.bestWeightKg, preferredUnit)} × ${it.repsAtBestWeight}"
                    } ?: "—",
                    latestValue = if (item.isBodyweightOnly) "Vücut ağı. × ${latest.repsAtBestWeight}"
                    else "${GymFormatters.formatWeight(latest.bestWeightKg, preferredUnit)} × ${latest.repsAtBestWeight}",
                    deltaLabel = item.weightDeltaKg?.let { d ->
                        val sign = if (d > 0) "+" else ""
                        "$sign${GymFormatters.formatWeight(d, preferredUnit)}"
                    },
                    deltaPositive = (item.weightDeltaKg ?: 0.0) > 0.0,
                    deltaNegative = (item.weightDeltaKg ?: 0.0) < 0.0
                )
                HorizontalDivider(color = GymOutline.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))
                SideBySideMetricRow(
                    label = "Set & Toplam Tekrar",
                    previousValue = prev?.let { "${it.completedSets} set · ${it.totalReps} tek" } ?: "—",
                    latestValue = "${latest.completedSets} set · ${latest.totalReps} tek",
                    deltaLabel = item.repsDelta?.let { r -> "${if (r > 0) "+" else ""}$r tek" },
                    deltaPositive = (item.repsDelta ?: 0) > 0,
                    deltaNegative = (item.repsDelta ?: 0) < 0
                )
                HorizontalDivider(color = GymOutline.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))
                SideBySideMetricRow(
                    label = "Toplam Antrenman Hacmi",
                    previousValue = prev?.let { GymFormatters.formatVolume(it.volumeKg, preferredUnit) } ?: "—",
                    latestValue = GymFormatters.formatVolume(latest.volumeKg, preferredUnit),
                    deltaLabel = PerformanceComparisonEngine.formatSignedPercent(item.volumeDeltaPercent),
                    deltaPositive = (item.volumeDeltaPercent ?: 0.0) > 0.0,
                    deltaNegative = (item.volumeDeltaPercent ?: 0.0) < 0.0
                )
                if (!item.isBodyweightOnly) {
                    HorizontalDivider(color = GymOutline.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))
                    SideBySideMetricRow(
                        label = "Tahmini Güç (1RM)",
                        previousValue = prev?.let { GymFormatters.formatWeight(it.estimatedOneRepMaxKg, preferredUnit) } ?: "—",
                        latestValue = GymFormatters.formatWeight(latest.estimatedOneRepMaxKg, preferredUnit),
                        deltaLabel = PerformanceComparisonEngine.formatSignedPercent(item.strengthDeltaPercent),
                        deltaPositive = (item.strengthDeltaPercent ?: 0.0) > 0.0,
                        deltaNegative = (item.strengthDeltaPercent ?: 0.0) < 0.0
                    )
                }

                item.structureChangeNote?.let { note ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(color = GymSurfaceHigh, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = "Yapı değişikliği: $note",
                            style = MaterialTheme.typography.labelSmall,
                            color = GymWarning,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                item.plateauSummaryTr?.let { pNote ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(color = statusBg, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = pNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Progression Chart
            GymCard(contentPadding = PaddingValues(14.dp)) {
                Text(
                    text = "Gelişim Grafiği",
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                ExerciseComparisonProgressChart(
                    history = item.history,
                    isBodyweightOnly = item.isBodyweightOnly,
                    preferredUnit = preferredUnit
                )
            }

            // Session History
            Text(
                text = "Seans Geçmişi (${item.history.size})",
                style = MaterialTheme.typography.titleSmall,
                color = GymTextPrimary,
                fontWeight = FontWeight.Bold
            )
            item.history.reversed().take(10).forEach { session ->
                Surface(
                    color = GymSurfaceHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${dateFmt.format(session.date)} · ${session.workoutTitle}",
                                style = MaterialTheme.typography.labelMedium,
                                color = GymTextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = GymFormatters.formatVolume(session.volumeKg, preferredUnit),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = GymRed
                            )
                        }
                        if (!item.isBodyweightOnly) {
                            Text(
                                text = "En iyi: ${GymFormatters.formatWeight(session.bestWeightKg, preferredUnit)} × ${session.repsAtBestWeight} · Tahmini 1RM: ${GymFormatters.formatWeight(session.estimatedOneRepMaxKg, preferredUnit)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = GymTextSecondary
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            session.setSummaryPairs.take(8).forEach { (w, r) ->
                                Text(
                                    text = if (item.isBodyweightOnly) "${r} tek"
                                    else "${GymFormatters.formatWeight(w, preferredUnit)}×$r",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp
                                    ),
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

@Composable
private fun SideBySideMetricRow(
    label: String,
    previousValue: String,
    latestValue: String,
    deltaLabel: String?,
    deltaPositive: Boolean,
    deltaNegative: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = GymTextSecondary)
            deltaLabel?.let { d ->
                val col: Color = when {
                    deltaPositive -> GymSuccess
                    deltaNegative -> GymRed
                    else -> GymTextMuted
                }
                Text(
                    text = d,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = col
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Önceki", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = GymTextMuted)
                Text(
                    text = previousValue,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = GymTextSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Son", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = GymTextMuted)
                Text(
                    text = latestValue,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = GymTextPrimary
                )
            }
        }
    }
}
