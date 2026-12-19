package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedLight
import com.example.ui.theme.GymSuccess

@Composable
fun WeeklyBarChart(
    dayVolumes: List<Double>,
    dayCounts: List<Int>,
    modifier: Modifier = Modifier
) {
    val labels = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
    val safeVolumes = if (dayVolumes.size == 7) dayVolumes else List(7) { 0.0 }
    val safeCounts = if (dayCounts.size == 7) dayCounts else List(7) { 0 }
    val maxVal = safeVolumes.maxOrNull()?.takeIf { it > 0.0 }
        ?: safeCounts.maxOrNull()?.toDouble()?.takeIf { it > 0.0 }
        ?: 1.0

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .padding(horizontal = 4.dp)
        ) {
            val barCount = 7
            val slotWidth = size.width / barCount
            val barWidth = (slotWidth * 0.48f).coerceAtMost(28.dp.toPx())
            val chartHeight = size.height - 12.dp.toPx()

            // Subtle horizontal guide lines
            for (i in 0..2) {
                val y = chartHeight * (i / 2f) + 6.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.06f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            for (i in 0 until barCount) {
                val raw = if (safeVolumes.any { it > 0.0 }) safeVolumes[i] else safeCounts[i].toDouble()
                val ratio = (raw / maxVal).toFloat().coerceIn(0f, 1f)
                val x = slotWidth * i + (slotWidth - barWidth) / 2f

                // Track bar
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.07f),
                    topLeft = Offset(x, 6.dp.toPx()),
                    size = Size(barWidth, chartHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                if (ratio > 0f) {
                    val barHeight = (chartHeight * ratio).coerceAtLeast(10.dp.toPx())
                    val topY = 6.dp.toPx() + chartHeight - barHeight
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(GymRedLight, GymRed)
                        ),
                        topLeft = Offset(x, topY),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEachIndexed { idx, label ->
                val active = (safeCounts.getOrNull(idx) ?: 0) > 0
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun MonthlyBarChart(
    labels: List<String>,
    volumes: List<Double>,
    counts: List<Int>,
    currentIndex: Int,
    modifier: Modifier = Modifier
) {
    if (labels.isEmpty() || volumes.isEmpty()) return
    val maxVal = volumes.maxOrNull()?.takeIf { it > 0.0 }
        ?: counts.maxOrNull()?.toDouble()?.takeIf { it > 0.0 }
        ?: 1.0

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = 4.dp)
        ) {
            val barCount = labels.size
            val slotWidth = size.width / barCount
            val barWidth = (slotWidth * 0.52f).coerceAtMost(34.dp.toPx())
            val chartHeight = size.height - 12.dp.toPx()

            for (i in 0..2) {
                val y = chartHeight * (i / 2f) + 6.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.06f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            for (i in 0 until barCount) {
                val raw = if (volumes.any { it > 0.0 }) volumes[i] else counts.getOrElse(i) { 0 }.toDouble()
                val ratio = (raw / maxVal).toFloat().coerceIn(0f, 1f)
                val x = slotWidth * i + (slotWidth - barWidth) / 2f

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.07f),
                    topLeft = Offset(x, 6.dp.toPx()),
                    size = Size(barWidth, chartHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                if (ratio > 0f) {
                    val barHeight = (chartHeight * ratio).coerceAtLeast(10.dp.toPx())
                    val topY = 6.dp.toPx() + chartHeight - barHeight
                    val isCurrent = i == currentIndex
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = if (isCurrent) listOf(GymRedLight, GymRed)
                            else listOf(Color(0xFFB52B31), Color(0xFF7D191E))
                        ),
                        topLeft = Offset(x, topY),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEachIndexed { idx, label ->
                val count = counts.getOrElse(idx) { 0 }
                val isCurrent = idx == currentIndex
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCurrent) GymRedLight
                        else if (count > 0) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isCurrent || count > 0) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (count > 0) "$count" else "—",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun ProgressionLineChart(
    points: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    lineColor: Color = GymRed,
    unitSuffix: String = "kg"
) {
    if (points.isEmpty()) return

    val values = points.map { it.second }
    val minVal = values.minOrNull() ?: 0.0
    val maxVal = values.maxOrNull() ?: 0.0
    val range = (maxVal - minVal).takeIf { it > 0.001 } ?: maxOf(maxVal * 0.2, 1.0)
    val paddedMin = (minVal - range * 0.15).coerceAtLeast(0.0)
    val paddedMax = maxVal + range * 0.15
    val span = (paddedMax - paddedMin).coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "En düşük: ${"%.1f".format(minVal)} $unitSuffix",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Zirve: ${"%.1f".format(maxVal)} $unitSuffix",
                style = MaterialTheme.typography.labelSmall,
                color = if (lineColor == GymSuccess) GymSuccess else GymRedLight,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .padding(horizontal = 8.dp)
        ) {
            val topPad = 12.dp.toPx()
            val bottomPad = 12.dp.toPx()
            val usableHeight = size.height - topPad - bottomPad

            for (i in 0..3) {
                val y = topPad + usableHeight * (i / 3f)
                drawLine(
                    color = Color.White.copy(alpha = 0.06f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val coords = points.mapIndexed { index, pair ->
                val x = if (points.size == 1) size.width / 2f
                else (index.toFloat() / (points.size - 1)) * size.width
                val normalized = ((pair.second - paddedMin) / span).toFloat().coerceIn(0f, 1f)
                val y = topPad + usableHeight * (1f - normalized)
                Offset(x, y)
            }

            if (coords.size > 1) {
                val areaPath = Path().apply {
                    moveTo(coords.first().x, size.height - bottomPad)
                    coords.forEach { lineTo(it.x, it.y) }
                    lineTo(coords.last().x, size.height - bottomPad)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent)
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
                    color = lineColor,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            val peakIndex = values.indexOfFirst { it == maxVal }
            coords.forEachIndexed { idx, pt ->
                val isPeak = idx == peakIndex
                drawCircle(
                    color = Color(0xFF101010),
                    radius = if (isPeak) 7.dp.toPx() else 5.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = if (isPeak) GymSuccess else lineColor,
                    radius = if (isPeak) 5.dp.toPx() else 3.5.dp.toPx(),
                    center = pt
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().first,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (points.size > 2) {
                Text(
                    text = points[points.size / 2].first,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (points.size > 1) {
                Text(
                    text = points.last().first,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
