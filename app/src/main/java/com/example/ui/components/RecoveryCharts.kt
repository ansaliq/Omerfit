package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.analysis.DailyTrendPoint
import com.example.data.analysis.RecoveryEngine
import com.example.data.model.RecoveryStatus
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

fun recoveryStatusColor(status: RecoveryStatus): Color = when (status) {
    RecoveryStatus.FAVORABLE -> GymSuccess
    RecoveryStatus.MODERATE -> GymWarning
    RecoveryStatus.HIGH_FATIGUE -> GymRed
}

fun recoveryStatusContainerColor(status: RecoveryStatus): Color = when (status) {
    RecoveryStatus.FAVORABLE -> GymSuccessContainer
    RecoveryStatus.MODERATE -> GymWarningContainer
    RecoveryStatus.HIGH_FATIGUE -> GymRedContainer
}

@Composable
fun WeeklySleepTrendChartCard(
    dailyPoints: List<DailyTrendPoint>,
    averageSleepHours: Double?,
    loggedNights: Int,
    modifier: Modifier = Modifier
) {
    val maxSleep = remember(dailyPoints) {
        max(10.0, dailyPoints.mapNotNull { it.sleepHours }.maxOrNull() ?: 10.0)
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
                    text = "Haftalık Uyku Trendi",
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (loggedNights > 0) "$loggedNights gece kayıtlı (boş günler tahminlenmez)" else "Henüz uyku kaydı girilmedi",
                    style = MaterialTheme.typography.bodySmall,
                    color = GymTextSecondary
                )
            }
            if (averageSleepHours != null) {
                Text(
                    text = "${RecoveryEngine.formatOneDecimal(averageSleepHours)} sa ort",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (averageSleepHours >= 6.5) GymSuccess else GymWarning
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            dailyPoints.forEach { pt ->
                val hours = pt.sleepHours
                val frac = if (hours != null) (hours / maxSleep).toFloat().coerceIn(0f, 1f) else 0f
                val animFrac by animateFloatAsState(
                    targetValue = frac,
                    animationSpec = tween(360),
                    label = "sleep_${pt.dateKey}"
                )
                val barColor = when {
                    hours == null -> GymSurfaceHighest
                    hours >= 7.0 -> GymSuccess
                    hours >= 6.0 -> GymWarning
                    else -> GymRed
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = hours?.let { RecoveryEngine.formatOneDecimal(it) } ?: "—",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp
                        ),
                        color = if (hours != null) GymTextPrimary else GymTextMuted,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.70f)
                            .weight(1f),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(if (hours != null) animFrac.coerceAtLeast(0.08f) else 0.04f)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(barColor)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = pt.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = GymTextMuted,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RecLegendDot(GymSuccess, "7+ sa")
            RecLegendDot(GymWarning, "6-7 sa")
            RecLegendDot(GymRed, "< 6 sa")
        }
    }
}

@Composable
fun WeeklyTrainingLoadChartCard(
    dailyPoints: List<DailyTrendPoint>,
    restDaysCount: Int,
    modifier: Modifier = Modifier
) {
    val maxSets = remember(dailyPoints) {
        max(1, dailyPoints.maxOfOrNull { it.workoutSets } ?: 1)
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
                    text = "Haftalık Antrenman Yükü ve Dinlenme",
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Son 7 gün · Tamamlanan set sayısı ve dinlenme günleri",
                    style = MaterialTheme.typography.bodySmall,
                    color = GymTextSecondary
                )
            }
            Text(
                text = "$restDaysCount dinlenme",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (restDaysCount >= 1) GymSuccess else GymRed
            )
        }
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(114.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            dailyPoints.forEach { pt ->
                val frac = (pt.workoutSets.toFloat() / maxSets.toFloat()).coerceIn(0f, 1f)
                val animFrac by animateFloatAsState(
                    targetValue = frac,
                    animationSpec = tween(360),
                    label = "load_${pt.dateKey}"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = if (pt.isRestDay) "D" else "${pt.workoutSets}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (pt.isRestDay) GymSuccess else GymRed,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.70f)
                            .weight(1f),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(if (pt.isRestDay) 0.08f else animFrac.coerceAtLeast(0.10f))
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(if (pt.isRestDay) GymSuccess.copy(alpha = 0.45f) else GymRed)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = pt.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = GymTextMuted,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RecLegendDot(GymRed, "Antrenman seti")
            RecLegendDot(GymSuccess, "D: Dinlenme günü")
        }
    }
}

@Composable
private fun RecLegendDot(color: Color, label: String) {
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
