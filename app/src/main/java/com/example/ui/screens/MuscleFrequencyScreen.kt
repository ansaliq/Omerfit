package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.analysis.FrequencyLevel
import com.example.data.analysis.FrequencyTimeFilter
import com.example.data.analysis.FrequencyWarning
import com.example.data.analysis.FrequencyWarningSeverity
import com.example.data.analysis.MuscleFrequencyEngine
import com.example.data.analysis.MuscleFrequencyStats
import com.example.data.model.AnatomicalMuscle
import com.example.data.model.WorkoutSession
import com.example.ui.components.FrequencyComparisonChartCard
import com.example.ui.components.GymCard
import com.example.ui.components.GymEmptyState
import com.example.ui.components.GymErrorState
import com.example.ui.components.GymLoadingState
import com.example.ui.components.SectionHeader
import com.example.ui.components.WeeklyFrequencyCalendarCard
import com.example.ui.components.frequencyLevelColor
import com.example.ui.components.frequencyLevelContainerColor
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning
import com.example.ui.theme.GymWarningContainer
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun MuscleFrequencyScreen(
    workoutsState: UiState<List<WorkoutSession>>,
    preferredUnit: String,
    onBack: () -> Unit,
    onOpenMuscleMap: () -> Unit,
    onOpenSmartAnalysis: () -> Unit,
    onStartWorkout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(FrequencyTimeFilter.DAYS_30) }
    var levelFilter by remember { mutableIntStateOf(0) } // 0=Tümü, 1=Sık, 2=Orta, 3=Çalışılmadı
    var selectedMuscle by remember { mutableStateOf<AnatomicalMuscle?>(null) }

    val workouts = (workoutsState as? UiState.Success)?.data ?: emptyList()
    val snapshot = remember(workouts, selectedFilter) {
        MuscleFrequencyEngine.calculate(workouts, selectedFilter)
    }

    val visibleMuscles = remember(snapshot.orderedStats, levelFilter) {
        when (levelFilter) {
            1 -> snapshot.orderedStats.filter { it.level == FrequencyLevel.FREQUENT }
            2 -> snapshot.orderedStats.filter { it.level == FrequencyLevel.MODERATE }
            3 -> snapshot.orderedStats.filter { it.level == FrequencyLevel.UNTRAINED }
            else -> snapshot.orderedStats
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("muscle_frequency_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = GymTextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kas Sıklığı",
                            style = MaterialTheme.typography.headlineSmall,
                            color = GymTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "15 kas grubu · ${selectedFilter.labelTr} · ${snapshot.totalWorkoutsInPeriod} antrenman",
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextSecondary
                        )
                    }
                }
            }

            // Cross-module links: Muscle Map & Smart Analysis
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenMuscleMap,
                        border = BorderStroke(1.dp, GymRed.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("freq_open_muscle_map_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccessibilityNew,
                            contentDescription = null,
                            tint = GymRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kas Haritası", color = GymTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenSmartAnalysis,
                        border = BorderStroke(1.dp, GymOutline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("freq_open_smart_analysis_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = GymWarning,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Akıllı Analiz", color = GymTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Time Filters (6 selectable windows)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FrequencyTimeFilter.entries.forEach { filter ->
                        val selected = selectedFilter == filter
                        Surface(
                            onClick = { selectedFilter = filter },
                            color = if (selected) GymRed else GymSurfaceLow,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) GymRed else GymOutline),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("freq_filter_${filter.name}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = filter.labelTr,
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

            when (workoutsState) {
                is UiState.Loading -> {
                    item { GymLoadingState("Kas grubu sıklıkları hesaplanıyor...") }
                }
                is UiState.Error -> {
                    item { GymErrorState(workoutsState.message) }
                }
                is UiState.Success -> {
                    // Summary KPIs + Color Legend
                    item {
                        GymCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FreqSummaryPill(
                                    label = "Sık",
                                    count = snapshot.frequentCount,
                                    color = GymRed,
                                    modifier = Modifier.weight(1f)
                                )
                                FreqSummaryPill(
                                    label = "Orta",
                                    count = snapshot.moderateCount,
                                    color = GymWarning,
                                    modifier = Modifier.weight(1f)
                                )
                                FreqSummaryPill(
                                    label = "Çalışılmadı",
                                    count = snapshot.untrainedCount,
                                    color = GymTextMuted,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${snapshot.totalUniqueTrainingDaysInPeriod} antrenman günü",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = GymTextSecondary
                                )
                                Text(
                                    text = "${snapshot.totalCompletedSetsInPeriod} tamamlanan set",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = GymTextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Empty state prompt if zero workouts overall
                    if (workouts.isEmpty()) {
                        item {
                            GymEmptyState(
                                icon = Icons.Filled.FitnessCenter,
                                title = "Henüz tamamlanan antrenman yok",
                                description = "Antrenman tamamladığınızda 15 kas grubunun gerçek çalışma sıklığı, dinlenme aralıkları ve ağırlık gelişimi otomatik olarak burada görünür.",
                                actionLabel = "Antrenmana Başla",
                                onAction = onStartWorkout
                            )
                        }
                    } else {
                        // Smart Warnings
                        if (snapshot.warnings.isNotEmpty()) {
                            item {
                                SectionHeader(title = "Akıllı Uyarılar (${snapshot.warnings.size})")
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Not: Sıklık verileri tek başına aşırı yüklenme (overtraining) teşhisi koymaz; toparlanma hissinizle birlikte değerlendirin.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GymTextMuted
                                )
                            }
                            items(snapshot.warnings, key = { it.id }) { warning ->
                                SmartFrequencyWarningCard(
                                    warning = warning,
                                    onClick = { warning.muscle?.let { selectedMuscle = it } }
                                )
                            }
                        }

                        // Weekly Frequency Calendar
                        item {
                            WeeklyFrequencyCalendarCard(
                                calendarWeeks = snapshot.calendarWeeks,
                                onSelectMuscle = { selectedMuscle = it }
                            )
                        }

                        // Comparison Bar Chart
                        item {
                            FrequencyComparisonChartCard(
                                orderedStats = snapshot.orderedStats,
                                maxFrequencyPerWeek = snapshot.maxFrequencyPerWeek,
                                maxTotalSets = snapshot.maxTotalSets,
                                onSelectMuscle = { selectedMuscle = it }
                            )
                        }

                        // Muscle Group Cards Filter Header
                        item {
                            SectionHeader(title = "Kas Grupları (${visibleMuscles.size}/15)")
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    0 to "Tümü (15)",
                                    1 to "Sık (${snapshot.frequentCount})",
                                    2 to "Orta (${snapshot.moderateCount})",
                                    3 to "Çalışılmadı (${snapshot.untrainedCount})"
                                ).forEach { (idx, label) ->
                                    val selected = levelFilter == idx
                                    Surface(
                                        onClick = { levelFilter = idx },
                                        color = if (selected) GymRedContainer else GymSurfaceLow,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (selected) GymRed else GymOutline),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("freq_level_filter_$idx")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) Color.White else GymTextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Interactive Muscle Group Cards
                        items(visibleMuscles, key = { it.muscle.name }) { stat ->
                            MuscleFrequencyCard(
                                stats = stat,
                                maxFrequencyPerWeek = snapshot.maxFrequencyPerWeek,
                                preferredUnit = preferredUnit,
                                onClick = { selectedMuscle = stat.muscle }
                            )
                        }

                        if (snapshot.totalWorkoutsInPeriod == 0) {
                            item {
                                GymCard(contentPadding = PaddingValues(16.dp)) {
                                    Text(
                                        text = "${selectedFilter.labelTr} döneminde tamamlanmış antrenman bulunamadı. Daha geniş bir zaman filtresi seçebilir veya yeni bir antrenman başlatabilirsiniz.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GymTextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = onStartWorkout,
                                        colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Antrenmana Başla")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedMuscle?.let { muscle ->
        snapshot.statsByMuscle[muscle]?.let { stat ->
            MuscleFrequencyDetailSheet(
                stats = stat,
                filter = selectedFilter,
                preferredUnit = preferredUnit,
                onDismiss = { selectedMuscle = null },
                onOpenMuscleMap = onOpenMuscleMap,
                onOpenSmartAnalysis = onOpenSmartAnalysis
            )
        }
    }
}

@Composable
private fun FreqSummaryPill(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GymSurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = color
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = GymTextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SmartFrequencyWarningCard(
    warning: FrequencyWarning,
    onClick: () -> Unit
) {
    val (accent, container, icon) = when (warning.severity) {
        FrequencyWarningSeverity.ATTENTION -> Triple(GymRed, GymRedContainer, Icons.Filled.WarningAmber)
        FrequencyWarningSeverity.CAUTION -> Triple(GymWarning, GymWarningContainer, Icons.Filled.Schedule)
        FrequencyWarningSeverity.INFO -> Triple(GymTextSecondary, GymSurfaceHigh, Icons.Filled.Info)
    }

    Surface(
        onClick = onClick,
        color = container.copy(alpha = 0.72f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("freq_warning_${warning.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = warning.type.labelTr,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = warning.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = warning.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = GymTextSecondary
                )
            }
        }
    }
}

@Composable
private fun MuscleFrequencyCard(
    stats: MuscleFrequencyStats,
    maxFrequencyPerWeek: Double,
    preferredUnit: String,
    onClick: () -> Unit
) {
    val levelColor = frequencyLevelColor(stats.level)
    val levelBg = frequencyLevelContainerColor(stats.level)
    val freq = stats.frequencyPerWeek ?: 0.0
    val compareRatio = if (maxFrequencyPerWeek > 0.0) (freq / maxFrequencyPerWeek).toFloat().coerceIn(0f, 1f) else 0f
    val animRatio by animateFloatAsState(
        targetValue = compareRatio,
        animationSpec = tween(durationMillis = 360),
        label = "card_freq_${stats.muscle.name}"
    )

    GymCard(
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("freq_muscle_card_${stats.muscle.name}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(levelColor)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stats.muscle.displayNameTr,
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stats.muscle.anatomicalName,
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(color = levelBg, shape = RoundedCornerShape(8.dp)) {
                Text(
                    text = stats.level.labelTr,
                    style = MaterialTheme.typography.labelSmall,
                    color = levelColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "${stats.muscle.displayNameTr} detaylarını aç",
                tint = GymTextMuted
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MetricMiniColumn(
                label = "Sıklık",
                value = stats.frequencyPerWeek?.let { "${MuscleFrequencyEngine.formatOneDecimal(it)}/hf" } ?: "—",
                color = levelColor
            )
            MetricMiniColumn(
                label = "Set (D/İ)",
                value = "${stats.directSets}/${stats.secondarySets}",
                color = GymTextPrimary
            )
            MetricMiniColumn(
                label = "Gün / Ort. Ara",
                value = "${stats.trainingDaysCount}g · ${stats.averageDaysBetweenSessions?.let { "${MuscleFrequencyEngine.formatOneDecimal(it)}g" } ?: "—"}",
                color = GymTextPrimary
            )
            MetricMiniColumn(
                label = "Son",
                value = MuscleFrequencyEngine.formatRelativeDateTr(stats.mostRecentTrainingDate ?: stats.lastTrainedOverallDate),
                color = GymTextSecondary,
                alignEnd = true
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Frequency comparison bar relative to most trained muscle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(GymSurfaceHigh)
        ) {
            if (animRatio > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animRatio.coerceAtLeast(0.03f))
                        .clip(RoundedCornerShape(4.dp))
                        .background(levelColor)
                )
            }
        }

        if (stats.directVolumeKg > 0.0 || stats.indirectVolumeKg > 0.0) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Doğrudan: ${GymFormatters.formatVolume(stats.directVolumeKg, preferredUnit)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 10.sp),
                    color = GymTextSecondary
                )
                Text(
                    text = "İkincil: ${GymFormatters.formatVolume(stats.indirectVolumeKg, preferredUnit)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 10.sp),
                    color = GymTextMuted
                )
            }
        }
    }
}

@Composable
private fun MetricMiniColumn(
    label: String,
    value: String,
    color: Color,
    alignEnd: Boolean = false
) {
    Column(
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = GymTextMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            ),
            color = color
        )
    }
}
