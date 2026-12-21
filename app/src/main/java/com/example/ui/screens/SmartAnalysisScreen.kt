package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.GymFormatters
import com.example.core.UiState
import com.example.data.analysis.ExercisePerformanceComparison
import com.example.data.analysis.ExerciseTrendStatus
import com.example.data.analysis.WorkoutAnalyticsSnapshot
import com.example.data.model.AiCoachReport
import com.example.data.model.AiReportUiState
import com.example.data.model.PersonalRecord
import com.example.data.model.SmartReportType
import com.example.data.model.WorkoutSession
import com.example.ui.components.ExerciseDetailLineChart
import com.example.ui.components.ExerciseSparklineMini
import com.example.ui.components.GymCard
import com.example.ui.components.GymEmptyState
import com.example.ui.components.GymErrorState
import com.example.ui.components.GymLoadingState
import com.example.ui.components.MuscleDistributionBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrendComparisonBarChart
import com.example.ui.components.WeekdayConsistencyBarChart
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymRedDark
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
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartAnalysisScreen(
    workoutsState: UiState<List<WorkoutSession>>,
    snapshot: WorkoutAnalyticsSnapshot,
    selectedReportType: SmartReportType,
    activeReportState: AiReportUiState,
    preferredUnit: String,
    personalRecords: List<PersonalRecord> = emptyList(),
    showBackButton: Boolean = true,
    onBack: () -> Unit = {},
    onSelectReportType: (SmartReportType) -> Unit,
    onGenerateReport: (SmartReportType, Boolean) -> Unit,
    onOpenMuscleMap: () -> Unit = {},
    onOpenMuscleFrequency: () -> Unit = {},
    onStartWorkout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var exerciseFilter by remember { mutableIntStateOf(0) } // 0=Tümü, 1=Gelişiyor, 2=Plato, 3=Sabit, 4=Düşüşte
    var expandedExerciseId by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GymBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (showBackButton) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("ai_analysis_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Geri",
                                    tint = GymTextPrimary
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "AKILLI ANALİZ",
                                style = MaterialTheme.typography.headlineLarge,
                                color = GymTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${snapshot.totalCompletedWorkouts} tamamlanan antrenman üzerinden gerçek veri analizi",
                                style = MaterialTheme.typography.labelSmall,
                                color = GymTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = { onGenerateReport(selectedReportType, true) },
                        enabled = activeReportState !is AiReportUiState.Loading && workoutsState is UiState.Success,
                        modifier = Modifier.testTag("ai_analysis_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Analizi yenile",
                            tint = if (activeReportState is AiReportUiState.Loading) GymTextMuted else GymRed
                        )
                    }
                }
            }

            // Smart Report Type Selector Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmartReportType.entries.forEach { type ->
                        val selected = selectedReportType == type
                        Surface(
                            onClick = { onSelectReportType(type) },
                            color = if (selected) GymRed else GymSurfaceLow,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) GymRed else GymOutline),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("ai_report_tab_${type.key}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = type.shortLabelTr,
                                    style = MaterialTheme.typography.labelLarge.copy(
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
                    item { GymLoadingState("Antrenman kayıtlarınız yükleniyor...") }
                }
                is UiState.Error -> {
                    item { GymErrorState(workoutsState.message) }
                }
                is UiState.Success -> {
                    if (!snapshot.hasAnyWorkouts) {
                        item {
                            GymEmptyState(
                                icon = Icons.Filled.AutoAwesome,
                                title = "Analiz için tamamlanmış antrenman yok",
                                description = "Akıllı Analiz yalnızca gerçek tamamlanan antrenman verilerinizi kullanır. İlk antrenmanınızı kaydedin; performans trendleriniz, kas grubu dengeniz ve AI koç yorumlarınız otomatik olarak oluşturulsun.",
                                actionLabel = "Antrenmana Başla",
                                onAction = onStartWorkout
                            )
                        }
                    } else {
                        // Insufficient data honest notice when only 1 completed workout exists
                        if (!snapshot.hasSufficientData) {
                            item {
                                Surface(
                                    color = GymWarningContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, GymWarning.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Info,
                                            contentDescription = null,
                                            tint = GymWarning
                                        )
                                        Text(
                                            text = "Şu anda yalnızca ${snapshot.totalCompletedWorkouts} tamamlanmış antrenmanınız var. Ağırlık ve hacim karşılaştırmalarının anlamlı olması için en az 2 antrenman kaydı önerilir.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = GymTextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        // 1. PERFORMANCE OVERVIEW (Real Firestore KPIs + PRs)
                        item {
                            PerformanceOverviewSection(
                                snapshot = snapshot,
                                personalRecords = personalRecords,
                                preferredUnit = preferredUnit
                            )
                        }

                        // 2. AI COACH CARD (strictly separated from statistical engine)
                        item {
                            AiCoachSectionCard(
                                reportType = selectedReportType,
                                state = activeReportState,
                                onGenerate = { force -> onGenerateReport(selectedReportType, force) }
                            )
                        }

                        // When CONSISTENCY report is selected, show Consistency Card right after AI Coach
                        if (selectedReportType == SmartReportType.CONSISTENCY) {
                            item {
                                TrainingConsistencyCard(snapshot = snapshot)
                            }
                        }

                        // 2. STATISTICAL OVERVIEW & TREND CHART (Weekly or Monthly focus)
                        item {
                            val showMonthly = selectedReportType == SmartReportType.MONTHLY
                            SectionHeader(
                                title = if (showMonthly) "Aylık Trend ve Karşılaştırma" else "Haftalık Trend ve Karşılaştırma"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            GymCard(contentPadding = PaddingValues(16.dp)) {
                                if (showMonthly) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StatDeltaTile(
                                            label = "Aylık Hacim",
                                            value = GymFormatters.formatVolume(snapshot.monthlyVolumeKg, preferredUnit),
                                            deltaPercent = snapshot.monthlyVolumeDeltaPercent,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatDeltaTile(
                                            label = "Seans / Set",
                                            value = "${snapshot.monthlyWorkouts} / ${snapshot.monthlySets}",
                                            subLabel = "Önceki ay: ${snapshot.prevMonthlyWorkouts} seans",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "Son 6 Aylık Antrenman Hacmi (çubuğa dokunun)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GymTextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TrendComparisonBarChart(
                                        buckets = snapshot.monthlyTrendBuckets,
                                        preferredUnit = preferredUnit
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StatDeltaTile(
                                            label = "Haftalık Hacim",
                                            value = GymFormatters.formatVolume(snapshot.weeklyVolumeKg, preferredUnit),
                                            deltaPercent = snapshot.weeklyVolumeDeltaPercent,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatDeltaTile(
                                            label = "Seans / Set",
                                            value = "${snapshot.weeklyWorkouts} / ${snapshot.weeklySets}",
                                            subLabel = "Önceki hafta: ${snapshot.prevWeeklyWorkouts} seans",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "Son 4 Haftalık Antrenman Hacmi (çubuğa dokunun)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GymTextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TrendComparisonBarChart(
                                        buckets = snapshot.weeklyTrendBuckets,
                                        preferredUnit = preferredUnit
                                    )
                                }
                            }
                        }

                        // 3. MUSCLE GROUP ANALYSIS & NEGLECTED MUSCLES
                        item {
                            SectionHeader(title = "Kas Grubu Dağılımı ve Sıklık")
                            Spacer(modifier = Modifier.height(8.dp))
                            GymCard(contentPadding = PaddingValues(16.dp)) {
                                MuscleDistributionBarChart(
                                    items = snapshot.muscleGroupItems,
                                    preferredUnit = preferredUnit
                                )

                                if (snapshot.neglectedAnatomicalMuscles.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.WarningAmber,
                                            contentDescription = null,
                                            tint = GymWarning,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Az Çalışılmış / İhmal Edilen Kaslar (Son 30 Gün)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GymWarning,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        snapshot.neglectedAnatomicalMuscles.take(10).forEach { nm ->
                                            val note = when {
                                                nm.daysSinceLastTrained == null -> "Hiç kayıt yok"
                                                else -> "${nm.daysSinceLastTrained} gün önce"
                                            }
                                            Surface(
                                                color = GymWarningContainer,
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, GymWarning.copy(alpha = 0.35f))
                                            ) {
                                                Text(
                                                    text = "${nm.muscle.displayNameTr} · $note",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = GymTextPrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Direct connection to the existing Muscle Map
                                Spacer(modifier = Modifier.height(14.dp))
                                OutlinedButton(
                                    onClick = onOpenMuscleMap,
                                    border = BorderStroke(1.dp, GymRed.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("ai_open_muscle_map_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AccessibilityNew,
                                        contentDescription = null,
                                        tint = GymRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Kas Haritasında Gör",
                                        color = GymTextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                    Icon(
                                        imageVector = Icons.Filled.ChevronRight,
                                        contentDescription = null,
                                        tint = GymRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = onOpenMuscleFrequency,
                                    border = BorderStroke(1.dp, GymOutline),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("ai_open_muscle_frequency_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = null,
                                        tint = GymWarning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Kas Sıklığı Analizini Aç",
                                        color = GymTextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                    Icon(
                                        imageVector = Icons.Filled.ChevronRight,
                                        contentDescription = null,
                                        tint = GymWarning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Consistency & Recovery Card (if not already shown above)
                        if (selectedReportType != SmartReportType.CONSISTENCY) {
                            item {
                                TrainingConsistencyCard(snapshot = snapshot)
                            }
                        }

                        // 4. EXERCISE PERFORMANCE COMPARISONS
                        item {
                            SectionHeader(title = "Egzersiz Performans Karşılaştırması")
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val filters = listOf(
                                    0 to "Tümü (${snapshot.exerciseComparisons.size})",
                                    1 to "Gelişiyor (${snapshot.improvingCount})",
                                    2 to "Plato (${snapshot.plateauCount})",
                                    3 to "Sabit (${snapshot.stableCount})",
                                    4 to "Düşüşte (${snapshot.decliningCount})"
                                )
                                filters.forEach { (id, label) ->
                                    val selected = exerciseFilter == id
                                    Surface(
                                        onClick = { exerciseFilter = id },
                                        color = if (selected) GymRedContainer else GymSurfaceLow,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (selected) GymRed else GymOutline),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("ai_exercise_filter_$id")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) Color.White else GymTextSecondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val filteredExercises = snapshot.exerciseComparisons.filter { ex ->
                            when (exerciseFilter) {
                                1 -> ex.trend == ExerciseTrendStatus.IMPROVING
                                2 -> ex.isPlateau
                                3 -> ex.trend == ExerciseTrendStatus.STABLE
                                4 -> ex.trend == ExerciseTrendStatus.DECLINING
                                else -> true
                            }
                        }

                        if (filteredExercises.isEmpty()) {
                            item {
                                Surface(
                                    color = GymSurfaceLow,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Bu filtreye uygun egzersiz kaydı bulunmuyor.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GymTextSecondary,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(filteredExercises.take(20), key = { it.exerciseId }) { ex ->
                                val isExpanded = expandedExerciseId == ex.exerciseId
                                ExerciseComparisonCard(
                                    comparison = ex,
                                    preferredUnit = preferredUnit,
                                    expanded = isExpanded,
                                    onToggleExpand = {
                                        expandedExerciseId = if (isExpanded) null else ex.exerciseId
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiCoachSectionCard(
    reportType: SmartReportType,
    state: AiReportUiState,
    onGenerate: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = GymSurfaceLow,
        border = BorderStroke(1.dp, GymRed.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_coach_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            GymRedContainer.copy(alpha = 0.42f),
                            GymSurfaceLow
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(GymRed, GymRedDark))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "AI Koç Analizi",
                            style = MaterialTheme.typography.titleMedium,
                            color = GymTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = reportType.titleTr,
                            style = MaterialTheme.typography.labelSmall,
                            color = GymRed
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = state,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "ai_coach_state"
            ) { current ->
                when (current) {
                    is AiReportUiState.Idle -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "${reportType.subtitleTr}. Gemini AI koç gerçek antrenman kayıtlarınızı inceleyerek Türkçe performans yorumu, güvenli ayarlama önerileri ve dinlenme tavsiyesi oluşturur.",
                                style = MaterialTheme.typography.bodySmall,
                                color = GymTextSecondary
                            )
                            Button(
                                onClick = { onGenerate(false) },
                                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_generate_report_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("AI Koç Analizini Oluştur", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    is AiReportUiState.Loading -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = GymRed,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = current.message,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = GymTextPrimary
                                )
                                Text(
                                    text = "Sadece gerçek Firestore kayıtlarınız değerlendiriliyor...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GymTextSecondary
                                )
                            }
                        }
                    }
                    is AiReportUiState.Error -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                color = GymRedContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = GymRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = current.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GymTextPrimary
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { onGenerate(true) },
                                border = BorderStroke(1.dp, GymRed),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_retry_report_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = GymRed, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tekrar Dene", color = Color.White)
                            }
                        }
                    }
                    is AiReportUiState.Success -> {
                        AiCoachReportContent(
                            report = current.report,
                            fromCache = current.fromCache,
                            isStale = current.isStale,
                            onRefresh = { onGenerate(true) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiCoachReportContent(
    report: AiCoachReport,
    fromCache: Boolean,
    isStale: Boolean,
    onRefresh: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Cache / freshness badge row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = if (isStale) GymWarningContainer else GymSurfaceHigh,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = when {
                        isStale -> "Yeni antrenman eklendi · Güncelle"
                        fromCache -> "Önbellekten · ${GymFormatters.formatShortDate(report.generatedAt)}"
                        else -> "Şimdi oluşturuldu"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isStale) GymWarning else GymTextSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Surface(
                onClick = onRefresh,
                color = if (isStale) GymRed else GymSurfaceHigh,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .testTag("ai_report_regenerate_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Raporu güncelle",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isStale) "Güncelle" else "Yenile",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Text(
            text = report.headline,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = report.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = GymTextPrimary.copy(alpha = 0.92f)
        )

        if (report.dataQualityNote.isNotBlank()) {
            Surface(
                color = GymWarningContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, GymWarning.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = GymWarning, modifier = Modifier.size(16.dp))
                    Text(
                        text = report.dataQualityNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = GymTextPrimary
                    )
                }
            }
        }

        if (report.positiveTrends.isNotEmpty()) {
            BulletBlock(
                title = "Olumlu Eğilimler",
                items = report.positiveTrends,
                accent = GymSuccess,
                icon = Icons.Filled.CheckCircle
            )
        }

        if (report.negativeTrends.isNotEmpty()) {
            BulletBlock(
                title = "Dikkat Edilmesi Gerekenler",
                items = report.negativeTrends,
                accent = GymWarning,
                icon = Icons.Filled.WarningAmber
            )
        }

        if (report.trainingAdjustments.isNotEmpty()) {
            BulletBlock(
                title = "Önerilen Antrenman Ayarları",
                items = report.trainingAdjustments,
                accent = GymRed,
                icon = Icons.Filled.Lightbulb
            )
        }

        if (report.recoveryAdvice.isNotBlank()) {
            Surface(
                color = GymSurfaceHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.Bedtime, contentDescription = null, tint = GymSuccess, modifier = Modifier.size(18.dp))
                    Column {
                        Text(
                            text = "Toparlanma ve Dinlenme",
                            style = MaterialTheme.typography.labelMedium,
                            color = GymSuccess,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = report.recoveryAdvice,
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextPrimary
                        )
                    }
                }
            }
        }

        if (report.focusMuscles.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Odak Önerilen Kas Grupları",
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    report.focusMuscles.forEach { muscle ->
                        Surface(
                            color = GymRedContainer,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, GymRed.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = muscle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Bu analiz genel fitness rehberliğidir; tıbbi tavsiye yerine geçmez.",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = GymTextMuted
        )
    }
}

@Composable
private fun BulletBlock(
    title: String,
    items: List<String>,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Surface(
        color = GymSurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
            items.forEach { line ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        color = GymTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatDeltaTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    deltaPercent: Double? = null,
    subLabel: String? = null
) {
    Surface(
        color = GymSurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = GymTextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (deltaPercent != null) {
                val sign = if (deltaPercent > 0) "+" else ""
                val badgeColor = when {
                    deltaPercent > 0.5 -> GymSuccess
                    deltaPercent < -0.5 -> GymRed
                    else -> GymTextMuted
                }
                Text(
                    text = "Önceki döneme göre $sign%${deltaPercent.roundToInt()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                    color = badgeColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else if (subLabel != null) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = GymTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PerformanceOverviewSection(
    snapshot: WorkoutAnalyticsSnapshot,
    personalRecords: List<PersonalRecord>,
    preferredUnit: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = "Performans Özeti")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OverviewKpiCard(
                label = "Toplam Antrenman",
                value = "${snapshot.totalCompletedWorkouts}",
                sub = "${snapshot.weeklyWorkouts} bu hafta",
                accent = GymRed,
                modifier = Modifier.weight(1f)
            )
            OverviewKpiCard(
                label = "Haftalık Hacim",
                value = GymFormatters.formatVolume(snapshot.weeklyVolumeKg, preferredUnit),
                sub = snapshot.weeklyVolumeDeltaPercent?.let {
                    val s = if (it > 0) "+" else ""
                    "Geçen haftaya $s%${it.roundToInt()}"
                } ?: "${snapshot.weeklySets} set",
                accent = GymSuccess,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OverviewKpiCard(
                label = "Ort. Süre",
                value = GymFormatters.formatDurationHuman(snapshot.avgWorkoutDurationSeconds),
                sub = snapshot.avgRestDaysBetweenWorkouts?.let { "Ort. ${String.format("%.1f", it)} gün ara" } ?: "Tek seans",
                accent = GymWarning,
                modifier = Modifier.weight(1f)
            )
            OverviewKpiCard(
                label = "Kişisel Rekor",
                value = "${personalRecords.size}",
                sub = "${snapshot.improvingCount} gelişen · ${snapshot.plateauCount} plato",
                accent = GymWarning,
                modifier = Modifier.weight(1f)
            )
        }

        if (personalRecords.isNotEmpty()) {
            val topPrs = personalRecords.sortedByDescending { it.achievedAt?.toDate()?.time ?: 0L }.take(3)
            GymCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = GymWarning,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Öne Çıkan Kişisel Rekorlar",
                        style = MaterialTheme.typography.labelMedium,
                        color = GymTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    topPrs.forEach { pr ->
                        Surface(
                            color = GymSurfaceHigh,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, GymWarning.copy(alpha = 0.25f))
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = pr.exerciseName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GymTextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${GymFormatters.formatWeight(pr.maxWeightKg, preferredUnit)} × ${pr.repsAtMaxWeight}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = GymWarning
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewKpiCard(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GymSurfaceLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GymOutline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = GymTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = GymTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = GymTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TrainingConsistencyCard(
    snapshot: WorkoutAnalyticsSnapshot
) {
    val scoreRatio by animateFloatAsState(
        targetValue = (snapshot.consistencyScore / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 480),
        label = "consistency_score"
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = "Antrenman İstikrarı ve Gün Dağılımı")
        GymCard(contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = GymRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "İstikrar Puanı",
                            style = MaterialTheme.typography.labelSmall,
                            color = GymTextSecondary
                        )
                        Text(
                            text = "${snapshot.consistencyScore} / 100",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = GymTextPrimary
                        )
                    }
                }
                Surface(color = GymRedContainer, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = "${snapshot.activeWeekStreak} hafta seri",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(GymSurfaceHigh)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(scoreRatio)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Brush.horizontalGradient(listOf(GymRedDark, GymRed)))
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(color = GymSurfaceHigh, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Ort. Haftalık", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = GymTextMuted)
                        Text(
                            text = "${String.format("%.1f", snapshot.avgWorkoutsPerWeekLast4Weeks)} seans",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                            color = GymTextPrimary
                        )
                    }
                }
                Surface(color = GymSurfaceHigh, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("En Aktif Gün", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = GymTextMuted)
                        Text(
                            text = snapshot.mostActiveWeekdayTr ?: "—",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = GymTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (snapshot.weekdayCounts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Haftanın Günlerine Göre Antrenmanlar",
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                WeekdayConsistencyBarChart(weekdayCounts = snapshot.weekdayCounts)
            }
        }
    }
}

@Composable
private fun ExerciseComparisonCard(
    comparison: ExercisePerformanceComparison,
    preferredUnit: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val (trendColor, trendBg, trendIcon) = when (comparison.trend) {
        ExerciseTrendStatus.IMPROVING -> Triple(GymSuccess, GymSuccessContainer, Icons.Filled.TrendingUp)
        ExerciseTrendStatus.DECLINING -> Triple(GymRed, GymRedContainer, Icons.Filled.TrendingDown)
        ExerciseTrendStatus.STABLE -> Triple(GymWarning, GymWarningContainer, Icons.Filled.TrendingFlat)
        ExerciseTrendStatus.SINGLE_SESSION -> Triple(GymTextMuted, GymSurfaceHigh, Icons.Filled.FitnessCenter)
    }

    GymCard(
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = comparison.historyMaxWeightsKg.size >= 2, onClick = onToggleExpand)
            .testTag("analysis_ex_card_${comparison.exerciseId}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = comparison.exerciseName,
                        style = MaterialTheme.typography.titleSmall,
                        color = GymTextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (comparison.isPlateau) {
                        Surface(
                            color = GymWarning.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "PLATO",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = GymWarning,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${comparison.muscleGroup.shortNameTr} · ${comparison.sessionCount} seans",
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (comparison.historyMaxWeightsKg.size >= 2) {
                ExerciseSparklineMini(
                    values = comparison.historyMaxWeightsKg,
                    lineColor = trendColor
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Surface(color = trendBg, shape = RoundedCornerShape(8.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(trendIcon, contentDescription = null, tint = trendColor, modifier = Modifier.size(13.dp))
                    Text(
                        text = comparison.trend.labelTr,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = trendColor
                    )
                }
            }
            if (comparison.historyMaxWeightsKg.size >= 2) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Grafiği gizle" else "Grafiği göster",
                    tint = GymTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (comparison.sessionCount >= 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompareMiniCell(
                    label = "Ağırlık",
                    current = GymFormatters.formatWeight(comparison.latestMaxWeightKg, preferredUnit),
                    deltaText = formatSignedWeight(comparison.weightDeltaKg, preferredUnit),
                    positive = comparison.weightDeltaKg > 0.0,
                    negative = comparison.weightDeltaKg < 0.0,
                    modifier = Modifier.weight(1.1f)
                )
                CompareMiniCell(
                    label = "Tekrar",
                    current = "${comparison.latestTotalReps}",
                    deltaText = "${if (comparison.repsDelta > 0) "+" else ""}${comparison.repsDelta}",
                    positive = comparison.repsDelta > 0,
                    negative = comparison.repsDelta < 0,
                    modifier = Modifier.weight(0.85f)
                )
                CompareMiniCell(
                    label = "Set",
                    current = "${comparison.latestSetCount}",
                    deltaText = "${if (comparison.setsDelta > 0) "+" else ""}${comparison.setsDelta}",
                    positive = comparison.setsDelta > 0,
                    negative = comparison.setsDelta < 0,
                    modifier = Modifier.weight(0.75f)
                )
                CompareMiniCell(
                    label = "Hacim",
                    current = GymFormatters.formatVolume(comparison.latestVolumeKg, preferredUnit),
                    deltaText = formatSignedVolume(comparison.volumeDeltaKg, preferredUnit),
                    positive = comparison.volumeDeltaKg > 0.0,
                    negative = comparison.volumeDeltaKg < 0.0,
                    modifier = Modifier.weight(1.1f)
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "İlk kayıt: ${GymFormatters.formatShortDate(comparison.latestDate)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextMuted
                )
                Text(
                    text = "${GymFormatters.formatWeight(comparison.latestMaxWeightKg, preferredUnit)} · ${comparison.latestSetCount} set · ${comparison.latestTotalReps} tekrar",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                    color = GymTextPrimary
                )
            }
        }

        AnimatedVisibility(visible = expanded && comparison.historyMaxWeightsKg.size >= 2) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Ağırlık Gelişim Grafiği (Son ${comparison.historyMaxWeightsKg.size} Seans)",
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                ExerciseDetailLineChart(
                    valuesKg = comparison.historyMaxWeightsKg,
                    labels = comparison.historyLabels,
                    preferredUnit = preferredUnit,
                    lineColor = trendColor
                )
            }
        }
    }
}

@Composable
private fun CompareMiniCell(
    label: String,
    current: String,
    deltaText: String,
    positive: Boolean,
    negative: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GymSurfaceHigh,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = GymTextMuted,
                maxLines = 1
            )
            Text(
                text = current,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = GymTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = deltaText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = when {
                    positive -> GymSuccess
                    negative -> GymRed
                    else -> GymTextMuted
                },
                maxLines = 1
            )
        }
    }
}

private fun formatSignedWeight(deltaKg: Double, preferredUnit: String): String {
    if (abs(deltaKg) < 0.05) return "0 $preferredUnit"
    val sign = if (deltaKg > 0) "+" else "-"
    return "$sign${GymFormatters.formatWeight(abs(deltaKg), preferredUnit)}"
}

private fun formatSignedVolume(deltaKg: Double, preferredUnit: String): String {
    if (abs(deltaKg) < 1.0) return "0"
    val sign = if (deltaKg > 0) "+" else "-"
    return "$sign${GymFormatters.formatVolume(abs(deltaKg), preferredUnit)}"
}
