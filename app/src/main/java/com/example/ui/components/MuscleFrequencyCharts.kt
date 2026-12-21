package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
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
import com.example.data.analysis.FrequencyCalendarDay
import com.example.data.analysis.FrequencyLevel
import com.example.data.analysis.MuscleExerciseWeightPoint
import com.example.data.analysis.MuscleFrequencyEngine
import com.example.data.analysis.MuscleFrequencyStats
import com.example.data.analysis.MuscleWeeklyHistoryPoint
import com.example.data.model.AnatomicalMuscle
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceHighest
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning
import com.example.ui.theme.GymWarningContainer
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.max

fun frequencyLevelColor(level: FrequencyLevel): Color = when (level) {
    FrequencyLevel.FREQUENT -> GymRed
    FrequencyLevel.MODERATE -> GymWarning
    FrequencyLevel.UNTRAINED -> GymTextMuted
}

fun frequencyLevelContainerColor(level: FrequencyLevel): Color = when (level) {
    FrequencyLevel.FREQUENT -> GymRedContainer
    FrequencyLevel.MODERATE -> GymWarningContainer
    FrequencyLevel.UNTRAINED -> GymSurfaceHighest
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklyFrequencyCalendarCard(
    calendarWeeks: List<List<FrequencyCalendarDay>>,
    onSelectMuscle: (AnatomicalMuscle) -> Unit,
    modifier: Modifier = Modifier
) {
    val weekHeaders = remember { listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz") }
    var selectedDay by remember(calendarWeeks) {
        val allDays = calendarWeeks.flatten()
        mutableStateOf(allDays.lastOrNull { it.workoutCount > 0 } ?: allDays.firstOrNull { it.isToday })
    }

    GymCard(
        contentPadding = PaddingValues(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Haftalık Sıklık Takvimi",
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Son 4 hafta · Güne dokunarak çalışılan kasları görün",
                    style = MaterialTheme.typography.bodySmall,
                    color = GymTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weekHeaders.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            calendarWeeks.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    week.forEach { day ->
                        val isSelected = selectedDay?.dateKey == day.dateKey
                        val muscleCount = day.trainedMuscles.size
                        val cellBg = when {
                            day.isFuture -> Color.Transparent
                            muscleCount >= 5 -> GymRed
                            muscleCount in 3..4 -> GymRed.copy(alpha = 0.72f)
                            muscleCount in 1..2 -> GymWarning.copy(alpha = 0.8f)
                            else -> GymSurfaceHigh
                        }
                        val borderColor = when {
                            isSelected -> Color.White
                            day.isToday -> GymRed
                            day.isFuture -> GymOutline.copy(alpha = 0.35f)
                            else -> Color.Transparent
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(cellBg)
                                .border(
                                    width = if (isSelected || day.isToday) 1.5.dp else 1.dp,
                                    color = borderColor,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = !day.isFuture) {
                                    selectedDay = day
                                }
                                .testTag("freq_calendar_day_${day.dateKey}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = if (muscleCount > 0 || day.isToday) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    ),
                                    color = when {
                                        day.isFuture -> GymTextMuted.copy(alpha = 0.45f)
                                        muscleCount > 0 -> Color.White
                                        else -> GymTextSecondary
                                    }
                                )
                                if (day.completedSets > 0) {
                                    Text(
                                        text = "${day.completedSets}s",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontFamily = JetBrainsMonoFamily
                                        ),
                                        color = Color.White.copy(alpha = 0.9f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Compact legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CalendarLegendItem(color = GymSurfaceHigh, label = "Dinlenme")
            CalendarLegendItem(color = GymWarning, label = "1-2 kas")
            CalendarLegendItem(color = GymRed, label = "3+ kas")
        }

        AnimatedVisibility(visible = selectedDay != null) {
            selectedDay?.let { day ->
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = GymOutline.copy(alpha = 0.6f), thickness = 0.75.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = MuscleFrequencyEngine.formatShortDate(day.date),
                            style = MaterialTheme.typography.labelLarge,
                            color = GymTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (day.workoutCount > 0) {
                                "${day.workoutCount} antrenman · ${day.completedSets} set"
                            } else {
                                "Kayıtlı antrenman yok"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (day.workoutCount > 0) GymRed else GymTextMuted
                        )
                    }
                    if (day.trainedMuscles.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            day.trainedMuscles.entries
                                .sortedByDescending { it.value }
                                .forEach { (muscle, sets) ->
                                    Surface(
                                        onClick = { onSelectMuscle(muscle) },
                                        color = GymSurfaceHigh,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, GymOutline),
                                        modifier = Modifier.heightIn(min = 36.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(GymRed)
                                            )
                                            Text(
                                                text = "${muscle.shortLabelTr} ($sets set)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GymTextPrimary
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
}

@Composable
private fun CalendarLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GymTextMuted
        )
    }
}

@Composable
fun FrequencyComparisonChartCard(
    orderedStats: List<MuscleFrequencyStats>,
    maxFrequencyPerWeek: Double,
    maxTotalSets: Int,
    onSelectMuscle: (AnatomicalMuscle) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = Sıklık/Hf, 1 = Set Sayısı
    val sorted = remember(orderedStats, mode) {
        if (mode == 0) {
            orderedStats.sortedWith(
                compareByDescending<MuscleFrequencyStats> { it.frequencyPerWeek ?: 0.0 }
                    .thenByDescending { it.totalCompletedSets }
            )
        } else {
            orderedStats.sortedWith(
                compareByDescending<MuscleFrequencyStats> { it.totalCompletedSets }
                    .thenByDescending { it.directSets }
            )
        }
    }

    GymCard(
        contentPadding = PaddingValues(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Kas Grubu Karşılaştırması",
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (mode == 0) "Haftalık ortalama antrenman günü" else "Doğrudan (Kırmızı) ve İkincil (Turuncu) setler",
                    style = MaterialTheme.typography.bodySmall,
                    color = GymTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(GymSurfaceHigh)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Sıklık / Hafta", "Doğrudan / İkincil Set").forEachIndexed { idx, label ->
                val selected = mode == idx
                Surface(
                    onClick = { mode = idx },
                    color = if (selected) GymRed else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("freq_compare_mode_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) Color.White else GymTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            sorted.forEach { stat ->
                val freq = stat.frequencyPerWeek ?: 0.0
                val ratio = if (mode == 0) {
                    if (maxFrequencyPerWeek > 0.0) (freq / maxFrequencyPerWeek).toFloat().coerceIn(0f, 1f) else 0f
                } else {
                    if (maxTotalSets > 0) (stat.totalCompletedSets.toFloat() / maxTotalSets.toFloat()).coerceIn(0f, 1f) else 0f
                }
                val directRatio = if (mode == 1 && maxTotalSets > 0) {
                    (stat.directSets.toFloat() / maxTotalSets.toFloat()).coerceIn(0f, 1f)
                } else 0f
                val secondaryRatio = if (mode == 1 && maxTotalSets > 0) {
                    (stat.secondarySets.toFloat() / maxTotalSets.toFloat()).coerceIn(0f, 1f)
                } else 0f

                val animRatio by animateFloatAsState(
                    targetValue = ratio,
                    animationSpec = tween(durationMillis = 380),
                    label = "freq_bar_${stat.muscle.name}"
                )
                val barColor = frequencyLevelColor(stat.level)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectMuscle(stat.muscle) }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stat.muscle.shortLabelTr,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (stat.isTrained) GymTextPrimary else GymTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(74.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(GymSurfaceHigh)
                    ) {
                        if (mode == 0) {
                            if (animRatio > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(animRatio.coerceAtLeast(0.03f))
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(barColor)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((directRatio + secondaryRatio).coerceAtMost(1f))
                                    .clip(RoundedCornerShape(7.dp))
                            ) {
                                if (directRatio > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .weight(directRatio)
                                            .background(GymRed)
                                    )
                                }
                                if (secondaryRatio > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .weight(secondaryRatio)
                                            .background(GymWarning)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (mode == 0) {
                            "${MuscleFrequencyEngine.formatOneDecimal(freq)}/hf"
                        } else {
                            "${stat.directSets}+${stat.secondarySets}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (stat.isTrained) GymTextPrimary else GymTextMuted,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(54.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MuscleWeeklyHistoryBarChart(
    history: List<MuscleWeeklyHistoryPoint>,
    modifier: Modifier = Modifier
) {
    val maxSets = remember(history) { max(1, history.maxOfOrNull { it.totalSets } ?: 1) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            history.forEach { point ->
                val directFrac = (point.directSets.toFloat() / maxSets.toFloat()).coerceIn(0f, 1f)
                val secondaryFrac = (point.secondarySets.toFloat() / maxSets.toFloat()).coerceIn(0f, 1f)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = if (point.totalSets > 0) point.totalSets.toString() else "",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp
                        ),
                        color = GymTextSecondary,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .weight(1f),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (point.totalSets == 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(GymSurfaceHighest)
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight((directFrac + secondaryFrac).coerceIn(0.08f, 1f))
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)),
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                if (secondaryFrac > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(secondaryFrac)
                                            .background(GymWarning)
                                    )
                                }
                                if (directFrac > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(directFrac)
                                            .background(GymRed)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = point.weekLabel.substringBefore(" "),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = GymTextMuted,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CalendarLegendItem(color = GymRed, label = "Doğrudan set")
            CalendarLegendItem(color = GymWarning, label = "İkincil set")
        }
    }
}

@Composable
fun MuscleWeightProgressionChart(
    points: List<MuscleExerciseWeightPoint>,
    preferredUnit: String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(90.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(GymSurfaceHigh),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Bu hareket için henüz ağırlık verisi yok.",
                style = MaterialTheme.typography.bodySmall,
                color = GymTextMuted
            )
        }
        return
    }

    val minVal = remember(points) { (points.minOf { it.maxWeightKg } * 0.92).coerceAtLeast(0.0) }
    val maxVal = remember(points) {
        val rawMax = points.maxOf { it.maxWeightKg }
        if (rawMax <= minVal) minVal + 10.0 else rawMax * 1.05
    }
    val span = (maxVal - minVal).coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "En düşük: ${GymFormatters.formatWeight(points.minOf { it.maxWeightKg }, preferredUnit)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = GymTextMuted
            )
            Text(
                text = "En yüksek: ${GymFormatters.formatWeight(points.maxOf { it.maxWeightKg }, preferredUnit)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = GymRed,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(GymSurfaceHigh)
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                // Guide lines
                for (i in 0..2) {
                    val y = h * (i / 2f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.06f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val coords = points.mapIndexed { index, pt ->
                    val x = if (points.size == 1) w / 2f else (index.toFloat() / (points.size - 1).toFloat()) * w
                    val yNorm = ((pt.maxWeightKg - minVal) / span).toFloat().coerceIn(0f, 1f)
                    val y = h - (yNorm * h)
                    Offset(x, y)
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
                            colors = listOf(GymRed.copy(alpha = 0.32f), Color.Transparent)
                        )
                    )

                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) {
                            lineTo(coords[i].x, coords[i].y)
                        }
                    }
                    drawPath(
                        path = linePath,
                        color = GymRed,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                coords.forEach { pt ->
                    drawCircle(color = Color.Black, radius = 5.5.dp.toPx(), center = pt)
                    drawCircle(color = GymRed, radius = 3.8.dp.toPx(), center = pt)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().dateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = GymTextMuted
            )
            if (points.size > 1) {
                Text(
                    text = "${points.size} ölçüm günü",
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextSecondary
                )
                Text(
                    text = points.last().dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextMuted
                )
            }
        }
    }
}
