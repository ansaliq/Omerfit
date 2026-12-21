package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.GymFormatters
import com.example.core.UiState
import com.example.data.analysis.ComparisonStatus
import com.example.data.analysis.ExerciseComparisonItem
import com.example.data.analysis.InsightCategory
import com.example.data.analysis.PerformanceComparisonEngine
import com.example.data.analysis.PerformanceInsight
import com.example.data.analysis.WeeklyComparisonSummary
import com.example.data.model.WorkoutSession
import com.example.ui.components.GymCard
import com.example.ui.components.GymEmptyState
import com.example.ui.components.GymErrorState
import com.example.ui.components.GymLoadingState
import com.example.ui.components.MonthlyVolumeTrendChartCard
import com.example.ui.components.MuscleGroupPerformanceComparisonCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.WeeklyPerformanceTrendChartCard
import com.example.ui.components.comparisonStatusColor
import com.example.ui.components.comparisonStatusContainerColor
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSuccessContainer
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning
import com.example.ui.theme.GymWarningContainer
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun PerformanceComparisonScreen(
    workoutsState: UiState<List<WorkoutSession>>,
    preferredUnit: String,
    onStartWorkout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var filterIndex by remember { mutableIntStateOf(0) } // 0=Tümü, 1=Gelişen, 2=Plato, 3=Düşüşte, 4=Yetersiz Veri
    var selectedExercise by remember { mutableStateOf<ExerciseComparisonItem?>(null) }

    val workouts = (workoutsState as? UiState.Success)?.data ?: emptyList()
    val snapshot = remember(workouts) {
        PerformanceComparisonEngine.calculate(workouts)
    }

    val filteredExercises = remember(snapshot.exerciseComparisons, filterIndex) {
        when (filterIndex) {
            1 -> snapshot.exerciseComparisons.filter { it.status == ComparisonStatus.IMPROVING }
            2 -> snapshot.exerciseComparisons.filter { it.status == ComparisonStatus.PLATEAU }
            3 -> snapshot.exerciseComparisons.filter { it.status == ComparisonStatus.DECLINING }
            4 -> snapshot.exerciseComparisons.filter { it.status == ComparisonStatus.INSUFFICIENT_DATA }
            else -> snapshot.exerciseComparisons
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GymBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "PERFORMANS",
                        style = MaterialTheme.typography.headlineMedium,
                        color = GymTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Performans Karşılaştırması · ${snapshot.totalCompletedWorkouts} antrenman · ${snapshot.totalComparableExercises} karşılaştırılabilir egzersiz",
                        style = MaterialTheme.typography.bodySmall,
                        color = GymTextSecondary
                    )
                }
            }

            when (workoutsState) {
                is UiState.Loading -> {
                    item { GymLoadingState("Performans verileri hesaplanıyor...") }
                }
                is UiState.Error -> {
                    item { GymErrorState(workoutsState.message) }
                }
                is UiState.Success -> {
                    if (!snapshot.hasAnyWorkouts) {
                        item {
                            GymEmptyState(
                                icon = Icons.Filled.FitnessCenter,
                                title = "Henüz tamamlanan antrenman yok",
                                description = "Tamamlanmış antrenmanlarınız burada haftalık, aylık ve egzersiz bazlı olarak otomatik karşılaştırılır.",
                                actionLabel = "Antrenmana Başla",
                                onAction = onStartWorkout
                            )
                        }
                    } else {
                        // 1. Weekly Comparison (Current vs Previous Week)
                        item {
                            SectionHeader(title = "Haftalık Karşılaştırma")
                            Spacer(modifier = Modifier.height(8.dp))
                            WeeklyComparisonGridCard(
                                summary = snapshot.weeklyComparison,
                                preferredUnit = preferredUnit
                            )
                        }

                        // 2. Smart Insights (Turkish grounded explanations)
                        if (snapshot.insights.isNotEmpty()) {
                            item {
                                SectionHeader(title = "Akıllı Çıkarımlar")
                            }
                            items(snapshot.insights, key = { it.id }) { insight ->
                                PerformanceInsightCard(insight = insight)
                            }
                        }

                        // 3. Top 5 Improvements
                        if (snapshot.topFiveImprovements.isNotEmpty()) {
                            item {
                                SectionHeader(title = "En Çok Gelişen İlk 5")
                                Spacer(modifier = Modifier.height(8.dp))
                                GymCard(contentPadding = PaddingValues(12.dp)) {
                                    snapshot.topFiveImprovements.forEachIndexed { idx, ex ->
                                        TopImprovementRow(
                                            rank = idx + 1,
                                            item = ex,
                                            preferredUnit = preferredUnit,
                                            onClick = { selectedExercise = ex }
                                        )
                                        if (idx < snapshot.topFiveImprovements.lastIndex) {
                                            HorizontalDivider(
                                                color = GymOutline.copy(alpha = 0.45f),
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Performance Plateaus (strictly 3+ sessions)
                        item {
                            SectionHeader(title = "Performans Platoları (${snapshot.plateauExercises.size})")
                            Spacer(modifier = Modifier.height(6.dp))
                            if (snapshot.plateauExercises.isEmpty()) {
                                GymCard(contentPadding = PaddingValues(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Info,
                                            contentDescription = null,
                                            tint = GymTextMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "3 veya daha fazla seansta sabit kalan egzersiz tespit edilmedi. Sadece 2 antrenman kaydı olan hareketler plato olarak işaretlenmez.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = GymTextSecondary
                                        )
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    snapshot.plateauExercises.forEach { ex ->
                                        PlateauExerciseCard(
                                            item = ex,
                                            preferredUnit = preferredUnit,
                                            onClick = { selectedExercise = ex }
                                        )
                                    }
                                }
                            }
                        }

                        // 5. Visual Charts
                        item {
                            WeeklyPerformanceTrendChartCard(
                                weeklyBuckets = snapshot.weeklyBuckets,
                                preferredUnit = preferredUnit
                            )
                        }

                        item {
                            MonthlyVolumeTrendChartCard(
                                monthlyBuckets = snapshot.monthlyBuckets,
                                preferredUnit = preferredUnit
                            )
                        }

                        item {
                            MuscleGroupPerformanceComparisonCard(
                                comparisons = snapshot.muscleGroupComparisons,
                                preferredUnit = preferredUnit
                            )
                        }

                        // 6. Exercise Comparison List + Filters
                        item {
                            SectionHeader(title = "Egzersiz Karşılaştırması (${filteredExercises.size})")
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    0 to "Tümü (${snapshot.exerciseComparisons.size})",
                                    1 to "Gelişen (${snapshot.exerciseComparisons.count { it.status == ComparisonStatus.IMPROVING }})",
                                    2 to "Plato (${snapshot.plateauExercises.size})",
                                    3 to "Düşüşte (${snapshot.decliningExercises.size})",
                                    4 to "Tek Kayıt (${snapshot.exerciseComparisons.count { it.status == ComparisonStatus.INSUFFICIENT_DATA }})"
                                ).forEach { (idx, label) ->
                                    val selected = filterIndex == idx
                                    Surface(
                                        onClick = { filterIndex = idx },
                                        color = if (selected) GymRed else GymSurfaceLow,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (selected) GymRed else GymOutline),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("perf_exercise_filter_$idx")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) Color.White else GymTextSecondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        items(filteredExercises, key = { it.canonicalKey }) { ex ->
                            ExerciseComparisonCard(
                                item = ex,
                                preferredUnit = preferredUnit,
                                onClick = { selectedExercise = ex }
                            )
                        }
                    }
                }
            }
        }
    }

    selectedExercise?.let { item ->
        PerformanceDetailSheet(
            item = item,
            preferredUnit = preferredUnit,
            onDismiss = { selectedExercise = null }
        )
    }
}

@Composable
private fun WeeklyComparisonGridCard(
    summary: WeeklyComparisonSummary,
    preferredUnit: String
) {
    GymCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Bu Hafta vs Önceki Hafta",
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${summary.currentWeekLabel}  •  Önceki: ${summary.previousWeekLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        // Top Volume Highlight
        Surface(
            color = GymSurfaceHigh,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Toplam Antrenman Hacmi",
                        style = MaterialTheme.typography.labelSmall,
                        color = GymTextSecondary
                    )
                    Text(
                        text = GymFormatters.formatVolume(summary.currentWeek.totalVolumeKg, preferredUnit),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = GymTextPrimary
                    )
                    Text(
                        text = "Önceki hafta: ${GymFormatters.formatVolume(summary.previousWeek.totalVolumeKg, preferredUnit)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = GymTextMuted
                    )
                }
                DeltaBadge(
                    text = summary.volumeDeltaPercent?.let { PerformanceComparisonEngine.formatSignedPercent(it) }
                        ?: if (summary.currentWeek.totalVolumeKg > 0.0) "Yeni" else "—",
                    positive = summary.volumeDeltaKg > 0.0,
                    negative = summary.volumeDeltaKg < 0.0
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2x2 Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PeriodComparisonMiniCard(
                label = "Antrenman",
                currentVal = "${summary.currentWeek.workouts}",
                prevVal = "Önceki: ${summary.previousWeek.workouts}",
                deltaText = formatSignedInt(summary.workoutsDelta),
                positive = summary.workoutsDelta > 0,
                negative = summary.workoutsDelta < 0,
                modifier = Modifier.weight(1f)
            )
            PeriodComparisonMiniCard(
                label = "Tamamlanan Set",
                currentVal = "${summary.currentWeek.completedSets}",
                prevVal = "Önceki: ${summary.previousWeek.completedSets}",
                deltaText = formatSignedInt(summary.setsDelta),
                positive = summary.setsDelta > 0,
                negative = summary.setsDelta < 0,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PeriodComparisonMiniCard(
                label = "Toplam Tekrar",
                currentVal = "${summary.currentWeek.totalReps}",
                prevVal = "Önceki: ${summary.previousWeek.totalReps}",
                deltaText = formatSignedInt(summary.repsDelta),
                positive = summary.repsDelta > 0,
                negative = summary.repsDelta < 0,
                modifier = Modifier.weight(1f)
            )
            PeriodComparisonMiniCard(
                label = "Ort. Süre",
                currentVal = PerformanceComparisonEngine.formatDurationShortTr(summary.currentWeek.avgDurationSeconds),
                prevVal = "Önceki: ${PerformanceComparisonEngine.formatDurationShortTr(summary.previousWeek.avgDurationSeconds)}",
                deltaText = if (summary.avgDurationDeltaSeconds == 0L) "0 dk" else {
                    val mins = (summary.avgDurationDeltaSeconds / 60L).toInt()
                    "${if (mins > 0) "+" else ""}$mins dk"
                },
                positive = summary.avgDurationDeltaSeconds > 0L,
                negative = false,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PeriodComparisonMiniCard(
    label: String,
    currentVal: String,
    prevVal: String,
    deltaText: String,
    positive: Boolean,
    negative: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GymSurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = GymTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    color = when {
                        positive -> GymSuccess
                        negative -> GymRed
                        else -> GymTextMuted
                    }
                )
            }
            Text(
                text = currentVal,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = GymTextPrimary
            )
            Text(
                text = prevVal,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = GymTextSecondary
            )
        }
    }
}

@Composable
private fun DeltaBadge(
    text: String,
    positive: Boolean,
    negative: Boolean
) {
    val bg = when {
        positive -> GymSuccessContainer
        negative -> GymRedContainer
        else -> GymSurfaceLow
    }
    val fg = when {
        positive -> GymSuccess
        negative -> GymRed
        else -> GymTextSecondary
    }
    Surface(color = bg, shape = RoundedCornerShape(10.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PerformanceInsightCard(insight: PerformanceInsight) {
    val (accent, container, icon) = when (insight.category) {
        InsightCategory.IMPROVING -> Triple(GymSuccess, GymSuccessContainer, Icons.AutoMirrored.Filled.TrendingUp)
        InsightCategory.OBSERVATION -> Triple(GymWarning, GymWarningContainer, Icons.Filled.WarningAmber)
        InsightCategory.MUSCLE_VOLUME -> Triple(GymRed, GymRedContainer, Icons.Filled.Speed)
        InsightCategory.CONSISTENCY -> Triple(GymTextPrimary, GymSurfaceHigh, Icons.Filled.CalendarToday)
        InsightCategory.DATA_QUALITY -> Triple(GymTextSecondary, GymSurfaceHigh, Icons.Filled.Lightbulb)
    }

    Surface(
        color = container.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("perf_insight_${insight.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = insight.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = insight.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = GymTextSecondary
                )
            }
        }
    }
}

@Composable
private fun TopImprovementRow(
    rank: Int,
    item: ExerciseComparisonItem,
    preferredUnit: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("perf_top_improvement_$rank")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (rank == 1) GymRed else GymSurfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                if (rank == 1) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "1. sıra",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        text = rank.toString(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = GymTextPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.exerciseName,
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (item.isBodyweightOnly) {
                        "${item.previousSession?.totalReps ?: 0} → ${item.latestSession.totalReps} toplam tekrar"
                    } else {
                        "1RM: ${GymFormatters.formatWeight(item.previousSession?.estimatedOneRepMaxKg ?: 0.0, preferredUnit)} → ${GymFormatters.formatWeight(item.latestSession.estimatedOneRepMaxKg, preferredUnit)}"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = GymTextSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            DeltaBadge(
                text = PerformanceComparisonEngine.formatSignedPercent(
                    item.strengthDeltaPercent ?: item.volumeDeltaPercent ?: item.improvementScorePercent
                ),
                positive = true,
                negative = false
            )
        }
    }
}

@Composable
private fun PlateauExerciseCard(
    item: ExerciseComparisonItem,
    preferredUnit: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = GymWarningContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GymWarning.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("perf_plateau_${item.canonicalKey}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Schedule,
                contentDescription = "Plato",
                tint = GymWarning,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.exerciseName} (${item.sessionCount} seans)",
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = item.plateauSummaryTr ?: "Son seanslarda sabit seyir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GymTextSecondary
                )
                Text(
                    text = "Son: ${GymFormatters.formatWeight(item.latestSession.bestWeightKg, preferredUnit)} × ${item.latestSession.repsAtBestWeight} · Hacim: ${GymFormatters.formatVolume(item.latestSession.volumeKg, preferredUnit)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = GymWarning
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Detayları aç",
                tint = GymWarning
            )
        }
    }
}

@Composable
private fun ExerciseComparisonCard(
    item: ExerciseComparisonItem,
    preferredUnit: String,
    onClick: () -> Unit
) {
    val statusColor = comparisonStatusColor(item.status)
    val statusBg = comparisonStatusContainerColor(item.status)
    val prev = item.previousSession
    val latest = item.latestSession

    GymCard(
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("perf_exercise_card_${item.canonicalKey}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.exerciseName,
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.muscleGroup.displayNameTr} · ${item.sessionCount} seans",
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextMuted
                )
            }
            Surface(color = statusBg, shape = RoundedCornerShape(8.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (item.status == ComparisonStatus.IMPROVING) {
                        Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = statusColor, modifier = Modifier.size(12.dp))
                    } else if (item.status == ComparisonStatus.DECLINING) {
                        Icon(Icons.AutoMirrored.Filled.TrendingDown, contentDescription = null, tint = statusColor, modifier = Modifier.size(12.dp))
                    }
                    Text(
                        text = item.status.labelTr,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = statusColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "${item.exerciseName} detaylarını aç",
                tint = GymTextMuted
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (prev == null) {
            Text(
                text = "İlk kayıt (${latest.dateLabel}): " +
                    if (item.isBodyweightOnly) "${latest.completedSets} set · ${latest.totalReps} toplam tekrar"
                    else "${GymFormatters.formatWeight(latest.bestWeightKg, preferredUnit)} × ${latest.repsAtBestWeight} · Hacim: ${GymFormatters.formatVolume(latest.volumeKg, preferredUnit)}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 11.sp),
                color = GymTextSecondary
            )
            Text(
                text = "Karşılaştırma için en az 1 tamamlanmış seans daha gereklidir.",
                style = MaterialTheme.typography.labelSmall,
                color = GymTextMuted
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = GymSurfaceHigh,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(9.dp)) {
                        Text("Önceki (${prev.dateLabel})", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = GymTextMuted)
                        Text(
                            text = if (item.isBodyweightOnly) "${prev.totalReps} tek (${prev.completedSets}s)"
                            else "${GymFormatters.formatWeight(prev.bestWeightKg, preferredUnit)} × ${prev.repsAtBestWeight}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = GymTextSecondary
                        )
                        Text(
                            text = "Hacim: ${GymFormatters.formatVolume(prev.volumeKg, preferredUnit)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 10.sp),
                            color = GymTextMuted
                        )
                    }
                }
                Surface(
                    color = GymSurfaceHigh,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(9.dp)) {
                        Text("Son (${latest.dateLabel})", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = GymRed)
                        Text(
                            text = if (item.isBodyweightOnly) "${latest.totalReps} tek (${latest.completedSets}s)"
                            else "${GymFormatters.formatWeight(latest.bestWeightKg, preferredUnit)} × ${latest.repsAtBestWeight}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = GymTextPrimary
                        )
                        Text(
                            text = "Hacim: ${GymFormatters.formatVolume(latest.volumeKg, preferredUnit)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 10.sp),
                            color = GymTextSecondary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hacim: ${PerformanceComparisonEngine.formatSignedPercent(item.volumeDeltaPercent)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = when {
                        (item.volumeDeltaPercent ?: 0.0) > 0.0 -> GymSuccess
                        (item.volumeDeltaPercent ?: 0.0) < 0.0 -> GymRed
                        else -> GymTextMuted
                    }
                )
                if (!item.isBodyweightOnly) {
                    Text(
                        text = "Tahmini Güç (1RM): ${PerformanceComparisonEngine.formatSignedPercent(item.strengthDeltaPercent)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = when {
                            (item.strengthDeltaPercent ?: 0.0) > 0.0 -> GymSuccess
                            (item.strengthDeltaPercent ?: 0.0) < 0.0 -> GymRed
                            else -> GymTextMuted
                        }
                    )
                }
            }
            item.structureChangeNote?.let { note ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = GymTextMuted
                )
            }
        }
    }
}

private fun formatSignedInt(value: Int): String = when {
    value > 0 -> "+$value"
    else -> value.toString()
}
