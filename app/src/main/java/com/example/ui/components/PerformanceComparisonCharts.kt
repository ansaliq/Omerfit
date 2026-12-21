package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.GymFormatters
import com.example.data.analysis.ComparisonStatus
import com.example.data.analysis.ComparisonTimeBucket
import com.example.data.analysis.ExerciseSessionMetrics
import com.example.data.analysis.MuscleGroupPerformanceComparison
import com.example.data.analysis.PerformanceComparisonEngine
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSuccessContainer
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceHighest
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning
import com.example.ui.theme.GymWarningContainer
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.max

fun comparisonStatusColor(status: ComparisonStatus): Color = when (status) {
    ComparisonStatus.IMPROVING -> GymSuccess
    ComparisonStatus.PLATEAU -> GymWarning
    ComparisonStatus.DECLINING -> GymRed
    ComparisonStatus.STABLE -> GymTextSecondary
    ComparisonStatus.INSUFFICIENT_DATA -> GymTextMuted
}

fun comparisonStatusContainerColor(status: ComparisonStatus): Color = when (status) {
    ComparisonStatus.IMPROVING -> GymSuccessContainer
    ComparisonStatus.PLATEAU -> GymWarningContainer
    ComparisonStatus.DECLINING -> GymRedContainer
    ComparisonStatus.STABLE -> GymSurfaceHighest
    ComparisonStatus.INSUFFICIENT_DATA -> GymSurfaceHigh
}

@Composable
fun WeeklyPerformanceTrendChartCard(
    weeklyBuckets: List<ComparisonTimeBucket>,
    preferredUnit: String,
    modifier: Modifier = Modifier
) {
    var metricIndex by remember { mutableIntStateOf(0) } // 0=Hacim, 1=Set, 2=Antrenman, 3=Süre
    var selectedKey by remember(weeklyBuckets) {
        mutableStateOf(weeklyBuckets.lastOrNull()?.key)
    }
    val selectedBucket = weeklyBuckets.firstOrNull { it.key == selectedKey }

    fun valueOf(b: ComparisonTimeBucket): Double = when (metricIndex) {
        0 -> b.volumeKg
        1 -> b.completedSets.toDouble()
        2 -> b.workouts.toDouble()
        else -> (b.avgDurationSeconds / 60L).toDouble()
    }

    val maxVal = remember(weeklyBuckets, metricIndex) {
        max(1.0, weeklyBuckets.maxOfOrNull { valueOf(it) } ?: 1.0)
    }

    GymCard(
        contentPadding = PaddingValues(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = "Haftalık Performans Grafiği",
            style = MaterialTheme.typography.titleSmall,
            color = GymTextPrimary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Son 6 hafta · Çubuğa dokunarak detayı görün",
            style = MaterialTheme.typography.bodySmall,
            color = GymTextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(GymSurfaceHigh)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            listOf("Hacim", "Set", "Seans", "Süre").forEachIndexed { idx, label ->
                val selected = metricIndex == idx
                Surface(
                    onClick = { metricIndex = idx },
                    color = if (selected) GymRed else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("perf_weekly_metric_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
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

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            weeklyBuckets.forEachIndexed { index, bucket ->
                val v = valueOf(bucket)
                val targetFrac = (v / maxVal).toFloat().coerceIn(0f, 1f)
                val animFrac by animateFloatAsState(
                    targetValue = targetFrac,
                    animationSpec = tween(360),
                    label = "weekly_bar_${bucket.key}"
                )
                val isPrevWeek = index == weeklyBuckets.size - 2
                val isSelected = selectedKey == bucket.key
                val barColor = when {
                    bucket.isCurrent -> GymRed
                    isPrevWeek -> GymWarning
                    else -> GymTextMuted.copy(alpha = 0.65f)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedKey = bucket.key }
                        .padding(horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = when {
                            v <= 0.0 -> ""
                            metricIndex == 0 -> "${(v / 1000.0).let { if (it >= 1.0) "${PerformanceComparisonEngine.formatOneDecimal(it)}t" else "${v.toInt()}" }}"
                            else -> v.toInt().toString()
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            fontWeight = if (bucket.isCurrent || isSelected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (bucket.isCurrent) GymRed else GymTextSecondary,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .weight(1f),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(if (v > 0.0) animFrac.coerceAtLeast(0.08f) else 0.04f)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(
                                    when {
                                        v <= 0.0 -> GymSurfaceHighest
                                        isSelected -> barColor
                                        else -> barColor.copy(alpha = 0.85f)
                                    }
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = bucket.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (bucket.isCurrent || isSelected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (bucket.isCurrent) GymTextPrimary else GymTextMuted,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PerfLegendDot(GymRed, "Bu hafta")
            PerfLegendDot(GymWarning, "Önceki hafta")
            PerfLegendDot(GymTextMuted, "Geçmiş haftalar")
        }

        AnimatedVisibility(visible = selectedBucket != null) {
            selectedBucket?.let { b ->
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    HorizontalDivider(color = GymOutline.copy(alpha = 0.55f), thickness = 0.75.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = b.detailLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = GymTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${b.workouts} seans · ${b.completedSets} set · ${GymFormatters.formatVolume(b.volumeKg, preferredUnit)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (b.isCurrent) GymRed else GymTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MonthlyVolumeTrendChartCard(
    monthlyBuckets: List<ComparisonTimeBucket>,
    preferredUnit: String,
    modifier: Modifier = Modifier
) {
    var selectedKey by remember(monthlyBuckets) {
        mutableStateOf(monthlyBuckets.lastOrNull()?.key)
    }
    val selectedBucket = monthlyBuckets.firstOrNull { it.key == selectedKey }
    val maxVol = remember(monthlyBuckets) {
        max(1.0, monthlyBuckets.maxOfOrNull { it.volumeKg } ?: 1.0)
    }

    GymCard(
        contentPadding = PaddingValues(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = "Aylık Antrenman Hacmi",
            style = MaterialTheme.typography.titleSmall,
            color = GymTextPrimary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Son 6 takvim ayı · Toplam tamamlanan set hacmi",
            style = MaterialTheme.typography.bodySmall,
            color = GymTextSecondary
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            monthlyBuckets.forEach { bucket ->
                val frac = (bucket.volumeKg / maxVol).toFloat().coerceIn(0f, 1f)
                val animFrac by animateFloatAsState(
                    targetValue = frac,
                    animationSpec = tween(380),
                    label = "monthly_vol_${bucket.key}"
                )
                val isSelected = selectedKey == bucket.key
                val barColor = when {
                    bucket.volumeKg <= 0.0 -> GymSurfaceHighest
                    bucket.isCurrent -> GymRed
                    isSelected -> GymWarning
                    else -> GymRed.copy(alpha = 0.45f)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedKey = bucket.key },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = if (bucket.volumeKg > 0.0) {
                            val tons = bucket.volumeKg / 1000.0
                            if (tons >= 1.0) "${PerformanceComparisonEngine.formatOneDecimal(tons)}t" else "${bucket.volumeKg.toInt()}"
                        } else "",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp
                        ),
                        color = if (bucket.isCurrent) GymRed else GymTextSecondary,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .weight(1f),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(if (bucket.volumeKg > 0.0) animFrac.coerceAtLeast(0.08f) else 0.04f)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(barColor)
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = bucket.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (bucket.isCurrent || isSelected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (bucket.isCurrent) GymTextPrimary else GymTextMuted,
                        maxLines = 1
                    )
                }
            }
        }

        AnimatedVisibility(visible = selectedBucket != null) {
            selectedBucket?.let { b ->
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    HorizontalDivider(color = GymOutline.copy(alpha = 0.55f), thickness = 0.75.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = b.detailLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = GymTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${GymFormatters.formatVolume(b.volumeKg, preferredUnit)} · ${b.workouts} seans",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = GymRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MuscleGroupPerformanceComparisonCard(
    comparisons: List<MuscleGroupPerformanceComparison>,
    preferredUnit: String,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = Haftalık, 1 = Son 30 Gün
    val maxVol = remember(comparisons, mode) {
        max(
            1.0,
            comparisons.maxOfOrNull {
                if (mode == 0) max(it.currentWeekVolumeKg, it.previousWeekVolumeKg)
                else max(it.currentMonthVolumeKg, it.previousMonthVolumeKg)
            } ?: 1.0
        )
    }

    GymCard(
        contentPadding = PaddingValues(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = "Kas Grubu Performans Karşılaştırması",
            style = MaterialTheme.typography.titleSmall,
            color = GymTextPrimary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Mevcut dönem (Kırmızı) ve önceki dönem (Gri) hacim karşılaştırması",
            style = MaterialTheme.typography.bodySmall,
            color = GymTextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(GymSurfaceHigh)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Haftalık", "Son 30 Gün").forEachIndexed { idx, label ->
                val selected = mode == idx
                Surface(
                    onClick = { mode = idx },
                    color = if (selected) GymRed else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("perf_muscle_compare_mode_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) Color.White else GymTextSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            comparisons.forEach { item ->
                val cur = if (mode == 0) item.currentWeekVolumeKg else item.currentMonthVolumeKg
                val prev = if (mode == 0) item.previousWeekVolumeKg else item.previousMonthVolumeKg
                val deltaPct = if (mode == 0) item.weekVolumeDeltaPercent else item.monthVolumeDeltaPercent
                val curSets = if (mode == 0) item.currentWeekSets else item.currentMonthSets
                val prevSets = if (mode == 0) item.previousWeekSets else item.previousMonthSets

                val curRatio by animateFloatAsState(
                    targetValue = (cur / maxVol).toFloat().coerceIn(0f, 1f),
                    animationSpec = tween(360),
                    label = "mg_cur_${item.muscleGroup.name}"
                )
                val prevRatio by animateFloatAsState(
                    targetValue = (prev / maxVol).toFloat().coerceIn(0f, 1f),
                    animationSpec = tween(360),
                    label = "mg_prev_${item.muscleGroup.name}"
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.muscleGroup.displayNameTr,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (cur > 0.0 || prev > 0.0) GymTextPrimary else GymTextMuted,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$prevSets→$curSets set",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp
                                ),
                                color = GymTextMuted
                            )
                            Text(
                                text = when {
                                    deltaPct != null -> PerformanceComparisonEngine.formatSignedPercent(deltaPct)
                                    cur > 0.0 && prev == 0.0 -> "Yeni"
                                    else -> "—"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = when {
                                    deltaPct == null && cur > 0.0 -> GymSuccess
                                    (deltaPct ?: 0.0) > 0.0 -> GymSuccess
                                    (deltaPct ?: 0.0) < 0.0 -> GymRed
                                    else -> GymTextMuted
                                }
                            )
                        }
                    }
                    // Current period bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(GymSurfaceHigh)
                    ) {
                        if (cur > 0.0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(curRatio.coerceAtLeast(0.03f))
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(GymRed)
                            )
                        }
                    }
                    // Previous period bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(GymSurfaceHigh.copy(alpha = 0.6f))
                    ) {
                        if (prev > 0.0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(prevRatio.coerceAtLeast(0.03f))
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(GymTextMuted.copy(alpha = 0.75f))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExerciseComparisonProgressChart(
    history: List<ExerciseSessionMetrics>,
    isBodyweightOnly: Boolean,
    preferredUnit: String,
    modifier: Modifier = Modifier
) {
    // 0 = Ağırlık, 1 = Tahmini 1RM, 2 = Hacim (for bodyweight, default to Hacim / Tekrar)
    var metric by remember(isBodyweightOnly) { mutableIntStateOf(if (isBodyweightOnly) 2 else 0) }

    val values = remember(history, metric, isBodyweightOnly) {
        history.map { s ->
            when {
                isBodyweightOnly -> s.totalReps.toDouble()
                metric == 0 -> s.bestWeightKg
                metric == 1 -> s.estimatedOneRepMaxKg
                else -> s.volumeKg
            }
        }
    }

    val labels = remember(metric, isBodyweightOnly) {
        if (isBodyweightOnly) listOf("Toplam Tekrar")
        else listOf("Ağırlık", "Tahmini 1RM", "Hacim")
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (!isBodyweightOnly) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(GymSurfaceHigh)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                labels.forEachIndexed { idx, label ->
                    val selected = metric == idx
                    Surface(
                        onClick = { metric = idx },
                        color = if (selected) GymRed else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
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
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (values.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GymSurfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Text("Grafik için veri bulunamadı.", color = GymTextMuted, style = MaterialTheme.typography.bodySmall)
            }
            return
        }

        val minV = (values.minOrNull() ?: 0.0) * 0.92
        val rawMax = values.maxOrNull() ?: 0.0
        val maxV = if (rawMax <= minV) minV + 10.0 else rawMax * 1.06
        val span = (maxV - minV).coerceAtLeast(1.0)
        val lineColor = if (metric == 1 && !isBodyweightOnly) GymWarning else GymRed

        fun formatVal(v: Double): String = when {
            isBodyweightOnly -> "${v.toInt()} tek"
            metric == 2 -> GymFormatters.formatVolume(v, preferredUnit)
            else -> GymFormatters.formatWeight(v, preferredUnit)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Min: ${formatVal(values.minOrNull() ?: 0.0)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = GymTextMuted
            )
            Text(
                text = "Maks: ${formatVal(rawMax)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = lineColor,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(GymSurfaceHigh)
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                for (i in 0..2) {
                    val y = h * (i / 2f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.07f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val coords = values.mapIndexed { idx, v ->
                    val x = if (values.size == 1) w / 2f else (idx.toFloat() / (values.size - 1).toFloat()) * w
                    val yNorm = ((v - minV) / span).toFloat().coerceIn(0f, 1f)
                    Offset(x, h - (yNorm * h))
                }

                if (coords.size >= 2) {
                    val areaPath = Path().apply {
                        moveTo(coords.first().x, h)
                        coords.forEach { lineTo(it.x, it.y) }
                        lineTo(coords.last().x, h)
                        close()
                    }
                    drawPath(
                        path = areaPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent)
                        )
                    )
                    val path = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) lineTo(coords[i].x, coords[i].y)
                    }
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                coords.forEach { pt ->
                    drawCircle(color = Color.Black, radius = 5.5.dp.toPx(), center = pt)
                    drawCircle(color = lineColor, radius = 3.6.dp.toPx(), center = pt)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = history.first().dateLabel, style = MaterialTheme.typography.labelSmall, color = GymTextMuted)
            if (history.size > 1) {
                Text(
                    text = "${history.size} seans",
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextSecondary,
                    textAlign = TextAlign.Center
                )
                Text(text = history.last().dateLabel, style = MaterialTheme.typography.labelSmall, color = GymTextMuted)
            }
        }
    }
}

@Composable
private fun PerfLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = GymTextMuted)
    }
}
