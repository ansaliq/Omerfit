package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.analysis.DailyNutritionTrendPoint
import com.example.data.analysis.MacroDistribution
import com.example.ui.theme.GymInfo
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSurfaceHighest
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun CalorieProgressRing(
    currentKcal: Double,
    targetKcal: Long,
    modifier: Modifier = Modifier
) {
    val safeTarget = targetKcal.coerceAtLeast(1L).toDouble()
    val ratio = (currentKcal / safeTarget).toFloat().coerceIn(0f, 1f)
    val overTarget = currentKcal > safeTarget
    val ringColor = if (overTarget) GymWarning else GymRed

    Box(
        modifier = modifier.size(124.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(124.dp)) {
            val strokePx = 11.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = GymSurfaceHighest,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (ratio > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * ratio,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = currentKcal.roundToInt().toString(),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "/ $targetKcal kcal",
                style = MaterialTheme.typography.labelSmall,
                color = GymTextSecondary
            )
            val remaining = (targetKcal - currentKcal.roundToInt())
            Text(
                text = if (remaining >= 0) "$remaining kaldı" else "+${-remaining} üzeri",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (remaining >= 0) GymTextMuted else GymWarning
            )
        }
    }
}

@Composable
fun MacroProgressRow(
    label: String,
    currentG: Double,
    targetG: Long,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val ratio = if (targetG > 0L) (currentG / targetG.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${formatMacroValue(currentG)} / $targetG g",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = GymTextSecondary
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(GymSurfaceHighest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accentColor)
            )
        }
    }
}

@Composable
fun MacroDistributionBar(
    distribution: MacroDistribution,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (distribution.totalMacroKcal <= 0.0) {
            Text(
                text = "Makro dağılımını görmek için en az bir öğün kaydedin.",
                style = MaterialTheme.typography.bodySmall,
                color = GymTextMuted
            )
            return@Column
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
        ) {
            val totalW = size.width
            val pW = totalW * distribution.proteinPercent
            val cW = totalW * distribution.carbsPercent
            val fW = (totalW - pW - cW).coerceAtLeast(0f)
            drawRect(color = GymRed, topLeft = Offset.Zero, size = Size(pW, size.height))
            drawRect(color = GymInfo, topLeft = Offset(pW, 0f), size = Size(cW, size.height))
            drawRect(color = GymWarning, topLeft = Offset(pW + cW, 0f), size = Size(fW, size.height))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MacroLegendItem("Protein", "%${(distribution.proteinPercent * 100).roundToInt()}", GymRed)
            MacroLegendItem("Karb", "%${(distribution.carbsPercent * 100).roundToInt()}", GymInfo)
            MacroLegendItem("Yağ", "%${(distribution.fatPercent * 100).roundToInt()}", GymWarning)
        }
    }
}

@Composable
private fun MacroLegendItem(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$label $value",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = GymTextSecondary
        )
    }
}

@Composable
fun WeeklyNutritionBarChart(
    points: List<DailyNutritionTrendPoint>,
    valueSelector: (DailyNutritionTrendPoint) -> Double,
    targetValue: Double,
    barColor: Color,
    unitSuffix: String,
    selectedDateKey: String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val maxVal = max(points.maxOfOrNull { valueSelector(it) } ?: 0.0, targetValue).coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
        ) {
            val count = points.size
            val slotW = size.width / count.toFloat()
            val barW = (slotW * 0.56f).coerceAtMost(28.dp.toPx())
            val chartH = size.height - 8.dp.toPx()

            // Target dashed/subtle line
            val targetRatio = (targetValue / maxVal).toFloat().coerceIn(0f, 1f)
            val targetY = chartH * (1f - targetRatio)
            drawLine(
                color = Color.White.copy(alpha = 0.2f),
                start = Offset(0f, targetY),
                end = Offset(size.width, targetY),
                strokeWidth = 1.dp.toPx()
            )

            points.forEachIndexed { idx, pt ->
                val v = valueSelector(pt)
                val ratio = (v / maxVal).toFloat().coerceIn(0f, 1f)
                val x = idx * slotW + (slotW - barW) / 2f
                val bgTop = 0f
                drawRoundRect(
                    color = GymSurfaceHighest,
                    topLeft = Offset(x, bgTop),
                    size = Size(barW, chartH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                if (v > 0.0) {
                    val barH = (chartH * ratio).coerceAtLeast(4.dp.toPx())
                    val isSelected = pt.dateKey == selectedDateKey
                    drawRoundRect(
                        color = if (isSelected) barColor else barColor.copy(alpha = 0.62f),
                        topLeft = Offset(x, chartH - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
                if (pt.hadWorkout) {
                    drawCircle(
                        color = GymSuccess,
                        radius = 2.5.dp.toPx(),
                        center = Offset(x + barW / 2f, size.height - 2.dp.toPx())
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            points.forEach { pt ->
                val v = valueSelector(pt)
                val isSelected = pt.dateKey == selectedDateKey
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (v > 0.0) v.roundToInt().toString() else "-",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (isSelected) barColor else GymTextSecondary,
                        maxLines = 1
                    )
                    Text(
                        text = pt.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else GymTextMuted,
                        maxLines = 1
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Hedef çizgisi: ${targetValue.roundToInt()} $unitSuffix",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = GymTextMuted
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(GymSuccess)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Antrenman günü",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = GymTextMuted
                )
            }
        }
    }
}

fun formatMacroValue(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString()
    else String.format(java.util.Locale.US, "%.1f", value)
}
