package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.GymFormatters
import com.example.core.UiState
import com.example.data.model.BodyMeasurement
import com.example.data.model.ExerciseHistoryPoint
import com.example.data.model.MuscleGroup
import com.example.data.model.PersonalRecord
import com.example.data.model.WorkoutSession
import com.example.ui.components.CalendarDayKey
import com.example.ui.components.GymCard
import com.example.ui.components.GymEmptyState
import com.example.ui.components.GymErrorState
import com.example.ui.components.GymLoadingState
import com.example.ui.components.MonthlyBarChart
import com.example.ui.components.MuscleTagChip
import com.example.ui.components.ProgressionLineChart
import com.example.ui.components.WeeklyBarChart
import com.example.ui.components.WorkoutCalendarCard
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSuccessContainer
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymWarning
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.DashboardSummary
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun ProgressScreen(
    workoutsState: UiState<List<WorkoutSession>>,
    recordsState: UiState<List<PersonalRecord>>,
    measurementsState: UiState<List<BodyMeasurement>>,
    summary: DashboardSummary,
    preferredUnit: String,
    getExerciseHistory: (String) -> List<ExerciseHistoryPoint>,
    onDeleteWorkout: (String) -> Unit,
    onAddMeasurement: (Double, Double?, Double?, Double?, Double?, Double?, String) -> Unit,
    onDeleteMeasurement: (String) -> Unit,
    onOpenSmartAnalysis: () -> Unit = {},
    initialTab: Int = 0,
    initialTabToken: Int = 0,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab, initialTabToken) { mutableIntStateOf(initialTab) }
    var selectedWorkout by remember { mutableStateOf<WorkoutSession?>(null) }
    var showAddMeasurementDialog by remember { mutableStateOf(false) }

    // Volume chart toggle (0 = Haftalık, 1 = Aylık)
    var volumePeriod by remember { mutableIntStateOf(0) }
    // PR filter (0 = Tümü, 1 = Ağırlık, 2 = Tekrar)
    var prFilter by remember { mutableIntStateOf(0) }
    // History view toggle (0 = Takvim, 1 = Liste)
    var historyViewMode by remember { mutableIntStateOf(0) }

    val initialCal = remember { Calendar.getInstance() }
    var displayedYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableStateOf<CalendarDayKey?>(null) }

    val tabLabels = listOf("Grafik", "Rekorlar", "Geçmiş", "Ölçümler")
    val workoutsList = (workoutsState as? UiState.Success)?.data ?: emptyList()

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "GELİŞİM VE ANALİZ",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Segmented Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GymSurfaceHigh, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabLabels.forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            onClick = { selectedTab = idx },
                            color = if (active) GymRed else GymSurfaceHigh,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("progress_tab_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) Color.White
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    // Akıllı Analiz quick entry card
                    item {
                        Surface(
                            onClick = onOpenSmartAnalysis,
                            color = GymSurfaceHigh,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("progress_open_smart_analysis_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = GymRed.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = "Akıllı Analiz",
                                            tint = GymRed,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Akıllı Analiz",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "AI Koç ile performans, kas dengesi ve raporları değerlendir",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = "Akıllı Analiz ekranını aç",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Total Training Overview Strip
                    item {
                        val avgDurationSec = if (summary.totalWorkouts > 0) {
                            summary.totalTrainingSeconds / summary.totalWorkouts
                        } else 0L
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OverviewPill("Toplam Seans", "${summary.totalWorkouts}", GymRed, Modifier.weight(1f))
                            OverviewPill("Toplam Hacim", GymFormatters.formatVolume(summary.totalVolumeKg, preferredUnit), GymSuccess, Modifier.weight(1.25f))
                            OverviewPill("Ort. Süre", GymFormatters.formatDurationHuman(avgDurationSec), GymWarning, Modifier.weight(1f))
                        }
                    }

                    // Weekly & Monthly Volume Chart Card
                    item {
                        VolumeComparisonCard(
                            summary = summary,
                            volumePeriod = volumePeriod,
                            preferredUnit = preferredUnit,
                            onSelectPeriod = { volumePeriod = it }
                        )
                    }

                    // Individual Exercise Weight Progression + Current vs Previous
                    when (recordsState) {
                        is UiState.Loading -> item { GymLoadingState("Grafik verileri yükleniyor...") }
                        is UiState.Error -> item { GymErrorState(recordsState.message) }
                        is UiState.Success -> {
                            val records = recordsState.data
                            if (records.isEmpty()) {
                                item {
                                    GymEmptyState(
                                        icon = Icons.Filled.ShowChart,
                                        title = "Henüz egzersiz grafiği yok",
                                        description = "Ağırlık gelişim eğrinizi ve önceki performans karşılaştırmasını görmek için antrenman tamamlayın."
                                    )
                                }
                            } else {
                                item {
                                    ExerciseProgressionCard(
                                        records = records,
                                        workoutsVersion = workoutsList.size to workoutsList.firstOrNull()?.id,
                                        preferredUnit = preferredUnit,
                                        getExerciseHistory = getExerciseHistory
                                    )
                                }
                            }
                        }
                    }

                    // Body weight trend
                    val measurements = (measurementsState as? UiState.Success)?.data ?: emptyList()
                    if (measurements.isNotEmpty()) {
                        item {
                            GymCard(contentPadding = PaddingValues(16.dp)) {
                                Text(
                                    text = "Vücut Ağırlığı Trendi",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                ProgressionLineChart(
                                    points = measurements.reversed().map { m ->
                                        GymFormatters.formatShortDate(m.measuredAt ?: m.createdAt) to m.weightKg
                                    },
                                    lineColor = GymSuccess,
                                    unitSuffix = preferredUnit
                                )
                            }
                        }
                    }
                }

                1 -> {
                    // PR Filter Chips
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MuscleTagChip("Tümü", prFilter == 0, onClick = { prFilter = 0 })
                            MuscleTagChip("Ağırlık", prFilter == 1, onClick = { prFilter = 1 })
                            MuscleTagChip("Tekrar", prFilter == 2, onClick = { prFilter = 2 })
                        }
                    }

                    when (recordsState) {
                        is UiState.Loading -> item { GymLoadingState("Kişisel rekorlar yükleniyor...") }
                        is UiState.Error -> item { GymErrorState(recordsState.message) }
                        is UiState.Success -> {
                            val sortedPrs = when (prFilter) {
                                1 -> recordsState.data.sortedByDescending { it.maxWeightKg }
                                2 -> recordsState.data.sortedByDescending { it.maxTotalReps }
                                else -> recordsState.data.sortedByDescending {
                                    (it.achievedAt ?: it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L
                                }
                            }
                            if (sortedPrs.isEmpty()) {
                                item {
                                    GymEmptyState(
                                        icon = Icons.Filled.EmojiEvents,
                                        title = "Kişisel rekorlarınız burada görünecek",
                                        description = "Ağırlık ve toplam tekrar rekorlarınız her antrenman sonunda otomatik hesaplanır."
                                    )
                                }
                            } else {
                                items(sortedPrs, key = { it.id }) { pr ->
                                    PersonalRecordCard(pr = pr, preferredUnit = preferredUnit)
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Calendar vs List toggle
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MuscleTagChip(
                                text = "Takvim",
                                selected = historyViewMode == 0,
                                onClick = { historyViewMode = 0 },
                                modifier = Modifier.testTag("history_mode_calendar")
                            )
                            MuscleTagChip(
                                text = "Liste",
                                selected = historyViewMode == 1,
                                onClick = { historyViewMode = 1 },
                                modifier = Modifier.testTag("history_mode_list")
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            if (historyViewMode == 0 && selectedDay != null) {
                                TextButton(
                                    onClick = { selectedDay = null },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = GymRed)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Tüm Ay", color = GymRed, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    when (workoutsState) {
                        is UiState.Loading -> item { GymLoadingState("Geçmiş yükleniyor...") }
                        is UiState.Error -> item { GymErrorState(workoutsState.message) }
                        is UiState.Success -> {
                            val allWorkouts = workoutsState.data
                            if (historyViewMode == 0) {
                                item {
                                    WorkoutCalendarCard(
                                        displayedYear = displayedYear,
                                        displayedMonth = displayedMonth,
                                        selectedDay = selectedDay,
                                        workouts = allWorkouts,
                                        preferredUnit = preferredUnit,
                                        onPreviousMonth = {
                                            if (displayedMonth == 0) {
                                                displayedMonth = 11
                                                displayedYear--
                                            } else {
                                                displayedMonth--
                                            }
                                            selectedDay = null
                                        },
                                        onNextMonth = {
                                            if (displayedMonth == 11) {
                                                displayedMonth = 0
                                                displayedYear++
                                            } else {
                                                displayedMonth++
                                            }
                                            selectedDay = null
                                        },
                                        onSelectDay = { key ->
                                            selectedDay = if (selectedDay == key) null else key
                                        }
                                    )
                                }

                                val filteredWorkouts = allWorkouts.filter { w ->
                                    val date = (w.completedAt ?: w.createdAt)?.toDate() ?: return@filter false
                                    val c = Calendar.getInstance().apply { time = date }
                                    val dayMatch = selectedDay == null || (
                                        c.get(Calendar.YEAR) == selectedDay!!.year &&
                                            c.get(Calendar.MONTH) == selectedDay!!.month &&
                                            c.get(Calendar.DAY_OF_MONTH) == selectedDay!!.dayOfMonth
                                        )
                                    val monthMatch = c.get(Calendar.YEAR) == displayedYear &&
                                        c.get(Calendar.MONTH) == displayedMonth
                                    dayMatch && monthMatch
                                }

                                if (filteredWorkouts.isEmpty()) {
                                    item {
                                        GymEmptyState(
                                            icon = Icons.Filled.CalendarMonth,
                                            title = if (selectedDay != null) "Bu tarihte antrenman yok" else "Bu ayda antrenman yok",
                                            description = if (selectedDay != null) {
                                                "Farklı bir gün seçin veya 'Tüm Ay' ile ayın tüm kayıtlarını görüntüleyin."
                                            } else {
                                                "Ok tuşlarıyla önceki aylara bakabilir veya yeni bir antrenman tamamlayabilirsiniz."
                                            }
                                        )
                                    }
                                } else {
                                    items(filteredWorkouts, key = { it.id }) { workout ->
                                        WorkoutSummaryRowCard(
                                            workout = workout,
                                            preferredUnit = preferredUnit,
                                            onClick = { selectedWorkout = workout }
                                        )
                                    }
                                }
                            } else {
                                if (allWorkouts.isEmpty()) {
                                    item {
                                        GymEmptyState(
                                            icon = Icons.Filled.History,
                                            title = "Antrenman geçmişiniz boş",
                                            description = "Tamamlanan tüm antrenmanlarınız tarih sırasıyla burada listelenir."
                                        )
                                    }
                                } else {
                                    items(allWorkouts, key = { it.id }) { workout ->
                                        WorkoutSummaryRowCard(
                                            workout = workout,
                                            preferredUnit = preferredUnit,
                                            onClick = { selectedWorkout = workout }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        Button(
                            onClick = { showAddMeasurementDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GymRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("add_measurement_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Yeni Vücut Ölçümü Ekle", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    when (measurementsState) {
                        is UiState.Loading -> item { GymLoadingState("Ölçümler yükleniyor...") }
                        is UiState.Error -> item { GymErrorState(measurementsState.message) }
                        is UiState.Success -> {
                            val list = measurementsState.data
                            if (list.isEmpty()) {
                                item {
                                    GymEmptyState(
                                        icon = Icons.Filled.MonitorWeight,
                                        title = "Henüz ölçüm kaydı yok",
                                        description = "Kilo, yağ oranı ve çevre ölçümlerinizi düzenli kaydederek değişiminizi görün."
                                    )
                                }
                            } else {
                                item {
                                    GymCard(contentPadding = PaddingValues(16.dp)) {
                                        Text(
                                            text = "Kilo Değişimi",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        ProgressionLineChart(
                                            points = list.reversed().map { m ->
                                                GymFormatters.formatShortDate(m.measuredAt ?: m.createdAt) to m.weightKg
                                            },
                                            lineColor = GymSuccess,
                                            unitSuffix = preferredUnit
                                        )
                                    }
                                }
                                items(list, key = { it.id }) { m ->
                                    MeasurementRowCard(
                                        measurement = m,
                                        preferredUnit = preferredUnit,
                                        onDelete = { onDeleteMeasurement(m.id) }
                                    )
                                }
                            }
                        }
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

    if (showAddMeasurementDialog) {
        AddMeasurementDialog(
            onSave = { w, bf, chest, waist, arm, thigh, notes ->
                onAddMeasurement(w, bf, chest, waist, arm, thigh, notes)
                showAddMeasurementDialog = false
            },
            onDismiss = { showAddMeasurementDialog = false }
        )
    }
}

@Composable
private fun OverviewPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GymSurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VolumeComparisonCard(
    summary: DashboardSummary,
    volumePeriod: Int,
    preferredUnit: String,
    onSelectPeriod: (Int) -> Unit
) {
    val currentVol = if (volumePeriod == 0) summary.weeklyVolumeKg else summary.monthlyVolumeKg
    val previousVol = if (volumePeriod == 0) summary.previousWeeklyVolumeKg else summary.previousMonthlyVolumeKg
    val periodCount = if (volumePeriod == 0) summary.weeklyWorkoutCount else summary.monthlyWorkoutCount
    val deltaText = when {
        previousVol <= 0.0 && currentVol > 0.0 -> "Yeni dönem"
        previousVol <= 0.0 -> "—"
        else -> {
            val pct = (((currentVol - previousVol) / previousVol) * 100.0).roundToInt()
            if (pct >= 0) "+%$pct" else "%$pct"
        }
    }
    val isPositive = previousVol <= 0.0 || currentVol >= previousVol

    GymCard(contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Antrenman Hacmi",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .background(GymSurfaceHigh, RoundedCornerShape(10.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Haftalık", "Aylık").forEachIndexed { idx, label ->
                    val selected = volumePeriod == idx
                    Surface(
                        onClick = { onSelectPeriod(idx) },
                        color = if (selected) GymRed else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("volume_period_$idx")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = GymFormatters.formatVolume(currentVol, preferredUnit),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$periodCount seans · Önceki: ${GymFormatters.formatVolume(previousVol, preferredUnit)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = (if (isPositive) GymSuccess else GymRed).copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (previousVol > 0.0) {
                        Icon(
                            imageVector = if (isPositive) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                            contentDescription = null,
                            tint = if (isPositive) GymSuccess else GymRed,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = deltaText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPositive) GymSuccess else GymRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (volumePeriod == 0) {
            WeeklyBarChart(
                dayVolumes = summary.weeklyDayVolumes,
                dayCounts = summary.weeklyDayCounts
            )
        } else {
            val buckets = summary.monthlyBars
            MonthlyBarChart(
                labels = buckets.map { it.label },
                volumes = buckets.map { it.volumeKg },
                counts = buckets.map { it.workoutCount },
                currentIndex = buckets.indexOfLast { it.isCurrentMonth }.takeIf { it >= 0 } ?: (buckets.size - 1)
            )
        }
    }
}

@Composable
private fun ExerciseProgressionCard(
    records: List<PersonalRecord>,
    workoutsVersion: Pair<Int, String?>,
    preferredUnit: String,
    getExerciseHistory: (String) -> List<ExerciseHistoryPoint>
) {
    var selectedId by remember(records.map { it.exerciseId }) { mutableStateOf(records.first().exerciseId) }
    val selectedRecord = records.firstOrNull { it.exerciseId == selectedId } ?: records.first()
    val history = remember(selectedRecord.exerciseId, workoutsVersion) {
        getExerciseHistory(selectedRecord.exerciseId)
    }

    GymCard(contentPadding = PaddingValues(16.dp)) {
        Text(
            text = "Egzersiz Ağırlık Gelişimi",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            records.take(15).forEach { pr ->
                MuscleTagChip(
                    text = pr.exerciseName,
                    selected = pr.exerciseId == selectedRecord.exerciseId,
                    onClick = { selectedId = pr.exerciseId }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (history.isEmpty()) {
            Text(
                text = "Bu egzersiz için yeterli veri yok.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            ProgressionLineChart(
                points = history.map { pt ->
                    GymFormatters.formatShortDate(pt.timestamp) to pt.maxWeightKg
                },
                unitSuffix = preferredUnit
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Current vs Previous Performance Comparison
            val latest = history.last()
            val prev = if (history.size >= 2) history[history.size - 2] else null
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Güncel vs Önceki Performans",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompareBox(
                    title = "Maks Ağırlık",
                    current = GymFormatters.formatWeight(latest.maxWeightKg, preferredUnit),
                    delta = prev?.let {
                        val diff = latest.maxWeightKg - it.maxWeightKg
                        val sign = if (diff >= 0) "+" else ""
                        "$sign${GymFormatters.formatWeightValue(diff, preferredUnit)} $preferredUnit"
                    } ?: "İlk kayıt",
                    positive = prev == null || latest.maxWeightKg >= prev.maxWeightKg,
                    modifier = Modifier.weight(1f)
                )
                CompareBox(
                    title = "Toplam Tekrar",
                    current = "${latest.totalReps} tk",
                    delta = prev?.let {
                        val diff = latest.totalReps - it.totalReps
                        val sign = if (diff >= 0) "+" else ""
                        "$sign$diff tk"
                    } ?: "İlk kayıt",
                    positive = prev == null || latest.totalReps >= prev.totalReps,
                    modifier = Modifier.weight(1f)
                )
                CompareBox(
                    title = "Seans Hacmi",
                    current = GymFormatters.formatVolume(latest.totalVolumeKg, preferredUnit),
                    delta = prev?.let {
                        val diff = latest.totalVolumeKg - it.totalVolumeKg
                        val sign = if (diff >= 0) "+" else ""
                        "$sign${GymFormatters.formatVolume(diff, preferredUnit)}"
                    } ?: "İlk kayıt",
                    positive = prev == null || latest.totalVolumeKg >= prev.totalVolumeKg,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CompareBox(
    title: String,
    current: String,
    delta: String,
    positive: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GymSurfaceHigh,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = current,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = delta,
                style = MaterialTheme.typography.labelSmall,
                color = if (positive) GymSuccess else GymRed,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PersonalRecordCard(
    pr: PersonalRecord,
    preferredUnit: String,
    modifier: Modifier = Modifier
) {
    val isRecent = remember(pr.achievedAt) {
        val achievedMs = pr.achievedAt?.toDate()?.time ?: return@remember false
        val weekAgo = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
        achievedMs >= weekAgo
    }

    GymCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pr_card_${pr.exerciseId}"),
        contentPadding = PaddingValues(14.dp)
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
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = GymWarning,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = pr.exerciseName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${MuscleGroup.fromKey(pr.muscleGroup).displayNameTr} · ${GymFormatters.formatShortDate(pr.achievedAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (isRecent) {
                Surface(
                    color = GymSuccessContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "YENİ REKOR",
                        style = MaterialTheme.typography.labelSmall,
                        color = GymSuccess,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = GymSurfaceHigh,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "En Yüksek Ağırlık",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${GymFormatters.formatWeight(pr.maxWeightKg, preferredUnit)} × ${pr.repsAtMaxWeight}",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = GymSuccess,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (pr.previousMaxWeightKg > 0.0) {
                            "Önceki: ${GymFormatters.formatWeight(pr.previousMaxWeightKg, preferredUnit)}"
                        } else {
                            "1RM ≈ ${GymFormatters.formatWeight(pr.estimatedOneRepMaxKg, preferredUnit)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                color = GymSurfaceHigh,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Maks Toplam Tekrar",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (pr.maxTotalReps > 0L) "${pr.maxTotalReps} tekrar" else "—",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (pr.previousMaxTotalReps > 0L) {
                            "Önceki: ${pr.previousMaxTotalReps} tekrar"
                        } else {
                            "Tek seans toplamı"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MeasurementRowCard(
    measurement: BodyMeasurement,
    preferredUnit: String,
    onDelete: () -> Unit
) {
    GymCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = GymFormatters.formatWeight(measurement.weightKg, preferredUnit),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = GymFormatters.formatFullDate(measurement.measuredAt ?: measurement.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Ölçümü sil",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val chips = buildList {
            measurement.bodyFatPercent?.let { add("Yağ: %${"%.1f".format(it)}") }
            measurement.chestCm?.let { add("Göğüs: ${"%.1f".format(it)} cm") }
            measurement.waistCm?.let { add("Bel: ${"%.1f".format(it)} cm") }
            measurement.armCm?.let { add("Kol: ${"%.1f".format(it)} cm") }
            measurement.thighCm?.let { add("Bacak: ${"%.1f".format(it)} cm") }
        }
        if (chips.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                chips.forEach { text ->
                    Surface(color = GymSurfaceHigh, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
        if (measurement.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = measurement.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddMeasurementDialog(
    onSave: (Double, Double?, Double?, Double?, Double?, Double?, String) -> Unit,
    onDismiss: () -> Unit
) {
    var weight by remember { mutableStateOf("") }
    var bodyFat by remember { mutableStateOf("") }
    var chest by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var arm by remember { mutableStateOf("") }
    var thigh by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun parseOpt(text: String): Double? = text.replace(",", ".").toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Vücut Ölçümü Ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it; error = null },
                    label = { Text("Kilo (kg) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bodyFat,
                        onValueChange = { bodyFat = it },
                        label = { Text("Yağ (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = chest,
                        onValueChange = { chest = it },
                        label = { Text("Göğüs (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = waist,
                        onValueChange = { waist = it },
                        label = { Text("Bel (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = arm,
                        onValueChange = { arm = it },
                        label = { Text("Kol (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = thigh,
                    onValueChange = { thigh = it },
                    label = { Text("Bacak (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(300) },
                    label = { Text("Not (isteğe bağlı)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = parseOpt(weight)
                    if (w == null || w !in 20.0..400.0) {
                        error = "Lütfen 20 ile 400 kg arasında geçerli bir kilo girin."
                    } else {
                        onSave(w, parseOpt(bodyFat), parseOpt(chest), parseOpt(waist), parseOpt(arm), parseOpt(thigh), notes)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = GymRed)
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}
