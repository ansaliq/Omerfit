package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.GymFormatters
import com.example.data.model.WorkoutSession
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymSurfaceHigh
import java.util.Calendar

data class CalendarDayKey(
    val year: Int,
    val month: Int,
    val dayOfMonth: Int
)

private val turkishMonths = listOf(
    "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
    "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
)

private val turkishWeekHeaders = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")

@Composable
fun WorkoutCalendarCard(
    displayedYear: Int,
    displayedMonth: Int,
    selectedDay: CalendarDayKey?,
    workouts: List<WorkoutSession>,
    preferredUnit: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDay: (CalendarDayKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayKey = remember {
        val c = Calendar.getInstance()
        CalendarDayKey(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
    }

    val workoutsByDay = remember(workouts) {
        val map = mutableMapOf<CalendarDayKey, MutableList<WorkoutSession>>()
        val c = Calendar.getInstance()
        workouts.forEach { w ->
            val date = (w.completedAt ?: w.createdAt)?.toDate() ?: return@forEach
            c.time = date
            val key = CalendarDayKey(
                c.get(Calendar.YEAR),
                c.get(Calendar.MONTH),
                c.get(Calendar.DAY_OF_MONTH)
            )
            map.getOrPut(key) { mutableListOf() }.add(w)
        }
        map
    }

    val monthWorkouts = remember(workoutsByDay, displayedYear, displayedMonth) {
        workoutsByDay.entries
            .filter { it.key.year == displayedYear && it.key.month == displayedMonth }
            .flatMap { it.value }
    }
    val monthVolume = remember(monthWorkouts) { monthWorkouts.sumOf { it.totalVolumeKg } }
    val monthDuration = remember(monthWorkouts) { monthWorkouts.sumOf { it.durationSeconds } }

    val gridCells = remember(displayedYear, displayedMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOffset = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = MutableList<Int?>(firstDayOffset) { null }
        for (d in 1..daysInMonth) cells.add(d)
        while (cells.size % 7 != 0) cells.add(null)
        cells
    }

    GymCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("workout_calendar_card"),
        contentPadding = PaddingValues(14.dp)
    ) {
        // Month Header Navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPreviousMonth,
                modifier = Modifier.testTag("calendar_prev_month")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Önceki ay",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "${turkishMonths.getOrElse(displayedMonth) { "" }} $displayedYear",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = onNextMonth,
                modifier = Modifier.testTag("calendar_next_month")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Sonraki ay",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Monthly Mini Summary
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalendarStatPill("Bu Ay", "${monthWorkouts.size} seans", Modifier.weight(1f))
            CalendarStatPill("Hacim", GymFormatters.formatVolume(monthVolume, preferredUnit), Modifier.weight(1.2f))
            CalendarStatPill("Süre", GymFormatters.formatDurationHuman(monthDuration), Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Weekday Labels
        Row(modifier = Modifier.fillMaxWidth()) {
            turkishWeekHeaders.forEach { day ->
                Text(
                    text = day,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Calendar Weeks Grid
        val rows = gridCells.chunked(7)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    week.forEach { dayNum ->
                        if (dayNum == null) {
                            Spacer(modifier = Modifier.weight(1f).height(48.dp))
                        } else {
                            val key = CalendarDayKey(displayedYear, displayedMonth, dayNum)
                            val count = workoutsByDay[key]?.size ?: 0
                            val isSelected = selectedDay == key
                            val isToday = todayKey == key

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> GymRed
                                            count > 0 -> GymRed.copy(alpha = 0.14f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .then(
                                        if (isToday && !isSelected) {
                                            Modifier.border(1.dp, GymRed.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                        } else Modifier
                                    )
                                    .clickable { onSelectDay(key) }
                                    .testTag("calendar_day_${displayedYear}_${displayedMonth}_$dayNum"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "$dayNum",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = when {
                                            isSelected -> Color.White
                                            count > 0 -> MaterialTheme.colorScheme.onSurface
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        fontWeight = if (isSelected || count > 0 || isToday) FontWeight.Bold else FontWeight.Normal
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    if (count > 0) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            repeat(count.coerceAtMost(3)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSelected) Color.White else GymRed)
                                                )
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.height(5.dp))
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
private fun CalendarStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GymSurfaceHigh,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
