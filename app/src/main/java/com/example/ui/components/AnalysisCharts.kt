package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.GymFormatters
import com.example.data.analysis.MuscleGroupAnalysisItem
import com.example.data.analysis.PeriodTrendBucket
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedDark
import com.example.ui.theme.GymRedLight
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.roundToInt

@Composable
fun TrendComparisonBarChart(
    buckets: List<PeriodTrendBucket>,
    preferredUnit: String,
    modifier: Modifier = Modifier
) {
    if (buckets.isEmpty()) return
    var selectedIndex by remember(buckets) {
        mutableIntStateOf(buckets.indexOfFirst { it.isCurrent }.takeIf { it >= 0 } ?: buckets.lastIndex)
    }
    val safeIndex = selectedIndex.coerceIn(0, buckets.lastIndex)
    val selected = buckets[safeIndex]
    val maxVolume = buckets.maxOfOrNull { it.volumeKg }?.coerceAtLeast(1.0) ?: 1.0

    Column(modifier = modifier.fillMaxWidth()) {
        // Selected bucket live tooltip strip
        Surface(
            color = GymSurfaceHigh,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selected.detailLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = GymTextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${selected.workoutCount} seans · ${selected.totalSets} set · ${GymFormatters.formatDurationHuman(selected.durationSeconds)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GymTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = GymFormatters.formatVolume(selected.volumeKg, preferredUnit),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (selected.volumeKg > 0.0) GymRed else GymTextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Interactive bar columns
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            buckets.forEachIndexed { idx, bucket ->
                val isSelected = idx == safeIndex
                val targetRatio = if (bucket.volumeKg <= 0.0) 0.04f else (bucket.volumeKg / maxVolume).toFloat().coerceIn(0.1f, 1f)
                val animatedRatio by animateFloatAsState(
                    targetValue = targetRatio,
                    animationSpec = tween(durationMillis = 360),
                    label = "trend_bar_$idx"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedIndex = idx }
                        .padding(horizontal = 2.dp)
                        .testTag("analysis_trend_bar_$idx"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = if (bucket.workoutCount > 0) "${bucket.workoutCount}" else "",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isSelected) Color.White else GymTextMuted,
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
                                .fillMaxHeight(animatedRatio)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                .background(
                                    when {
                                        bucket.volumeKg <= 0.0 -> Brush.verticalGradient(listOf(GymSurfaceHigh, GymSurfaceHigh))
                                        isSelected -> Brush.verticalGradient(listOf(GymRedLight, GymRed))
                                        bucket.isCurrent -> Brush.verticalGradient(listOf(GymRed.copy(alpha = 0.85f), GymRedDark))
                                        else -> Brush.verticalGradient(listOf(GymRed.copy(alpha = 0.45f), GymRedDark.copy(alpha = 0.5f)))
                                    }
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = bucket.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (isSelected) Color.White else GymTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun MuscleDistributionBarChart(
    items: List<MuscleGroupAnalysisItem>,
    preferredUnit: String,
    modifier: Modifier = Modifier
) {
    val maxShare = items.maxOfOrNull { it.sharePercent }?.coerceAtLeast(1.0) ?: 1.0
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.forEach { item ->
            val ratio = (item.sharePercent / maxShare).toFloat().coerceIn(0f, 1f)
            val animRatio by animateFloatAsState(
                targetValue = ratio,
                animationSpec = tween(durationMillis = 380),
                label = "mg_share_${item.muscleGroup.name}"
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        item.isNeglected -> GymWarning
                                        item.monthlySessionCount > 0 -> GymRed
                                        else -> GymTextMuted
                                    }
                                )
                        )
                        Text(
                            text = item.muscleGroup.displayNameTr,
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.isNeglected) {
                            Surface(
                                color = GymWarning.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "İhmal",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = GymWarning,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${item.weeklySets} set · ${item.weeklySessionCount}/hf · ${GymFormatters.formatVolume(item.weeklyVolumeKg, preferredUnit)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 10.sp),
                            color = GymTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "%${item.sharePercent.roundToInt()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                            color = if (item.sharePercent > 0.0) GymTextPrimary else GymTextMuted
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(GymSurfaceHigh)
                ) {
                    if (animRatio > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animRatio)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (item.isNeglected) {
                                        Brush.horizontalGradient(listOf(GymWarning.copy(alpha = 0.7f), GymWarning))
                                    } else {
                                        Brush.horizontalGradient(listOf(GymRedDark, GymRedLight))
                                    }
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExerciseSparklineMini(
    values: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .width(64.dp)
            .heightIn(min = 24.dp)
            .height(28.dp)
    ) {
        if (values.size < 2) return@Canvas
        val minV = values.minOrNull() ?: 0.0
        val maxV = values.maxOrNull() ?: 1.0
        val range = (maxV - minV).takeIf { it > 0.01 } ?: 1.0
        val stepX = size.width / (values.size - 1).coerceAtLeast(1)
        val path = Path()
        values.forEachIndexed { idx, v ->
            val x = idx * stepX
            val normalizedY = ((v - minV) / range).toFloat()
            val y = size.height - 4f - (normalizedY * (size.height - 8f))
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val lastY = size.height - 4f - (((values.last() - minV) / range).toFloat() * (size.height - 8f))
        drawCircle(color = lineColor, radius = 3.5f, center = Offset(size.width, lastY))
    }
}

@Composable
fun WeekdayConsistencyBarChart(
    weekdayCounts: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val maxCount = weekdayCounts.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        weekdayCounts.forEach { (dayLabel, count) ->
            val targetRatio = if (count <= 0) 0.08f else (count.toFloat() / maxCount.toFloat()).coerceIn(0.18f, 1f)
            val animRatio by animateFloatAsState(
                targetValue = targetRatio,
                animationSpec = tween(durationMillis = 360),
                label = "weekday_bar_$dayLabel"
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = if (count > 0) "$count" else "0",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = if (count > 0) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (count > 0) GymTextPrimary else GymTextMuted,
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
                            .fillMaxHeight(animRatio)
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                            .background(
                                if (count > 0) {
                                    Brush.verticalGradient(listOf(GymRedLight, GymRedDark))
                                } else {
                                    Brush.verticalGradient(listOf(GymSurfaceHigh, GymSurfaceHigh))
                                }
                            )
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = dayLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (count > 0) GymTextPrimary else GymTextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ExerciseDetailLineChart(
    valuesKg: List<Double>,
    labels: List<String>,
    preferredUnit: String,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    val factor = if (preferredUnit == "lb") 2.20462 else 1.0
    val displayValues = valuesKg.map { it * factor }
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
        ) {
            if (displayValues.size < 2) return@Canvas
            val minV = displayValues.minOrNull() ?: 0.0
            val maxV = displayValues.maxOrNull() ?: 1.0
            val range = (maxV - minV).takeIf { it > 0.1 } ?: 1.0
            val padX = 14f
            val padY = 14f
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
            val stepX = usableW / (displayValues.size - 1).coerceAtLeast(1)

            // Subtle baseline grid lines
            drawLine(
                color = Color.White.copy(alpha = 0.08f),
                start = Offset(padX, padY),
                end = Offset(size.width - padX, padY),
                strokeWidth = 1f
            )
            drawLine(
                color = Color.White.copy(alpha = 0.08f),
                start = Offset(padX, size.height - padY),
                end = Offset(size.width - padX, size.height - padY),
                strokeWidth = 1f
            )

            val path = Path()
            val fillPath = Path()
            val points = displayValues.mapIndexed { idx, v ->
                val x = padX + idx * stepX
                val y = size.height - padY - (((v - minV) / range).toFloat() * usableH)
                Offset(x, y)
            }
            points.forEachIndexed { idx, pt ->
                if (idx == 0) {
                    path.moveTo(pt.x, pt.y)
                    fillPath.moveTo(pt.x, size.height - padY)
                    fillPath.lineTo(pt.x, pt.y)
                } else {
                    path.lineTo(pt.x, pt.y)
                    fillPath.lineTo(pt.x, pt.y)
                }
            }
            fillPath.lineTo(points.last().x, size.height - padY)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.25f), Color.Transparent))
            )
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            points.forEachIndexed { idx, pt ->
                drawCircle(
                    color = if (idx == points.lastIndex) Color.White else lineColor,
                    radius = if (idx == points.lastIndex) 5.5f else 4f,
                    center = pt
                )
            }
        }
        if (labels.size >= 2) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${labels.first()} · ${GymFormatters.formatWeight(valuesKg.first(), preferredUnit)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFamily = JetBrainsMonoFamily),
                    color = GymTextMuted
                )
                Text(
                    text = "${labels.last()} · ${GymFormatters.formatWeight(valuesKg.last(), preferredUnit)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                    color = lineColor
                )
            }
        }
    }
}

