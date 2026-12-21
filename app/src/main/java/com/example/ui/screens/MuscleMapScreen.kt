package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.LabelOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.GymFormatters
import com.example.core.UiState
import com.example.data.model.AnatomicalMuscle
import com.example.data.model.BodyViewSide
import com.example.data.model.MuscleActivityLevel
import com.example.data.model.MuscleActivityStats
import com.example.data.model.MuscleMappingEngine
import com.example.data.model.MuscleTimeFilter
import com.example.data.model.WorkoutSession
import com.example.ui.components.AnatomyBodyCanvas
import com.example.ui.components.GymCard
import com.example.ui.components.GymErrorState
import com.example.ui.components.GymLoadingState
import com.example.ui.components.MuscleFrequentColor
import com.example.ui.components.MuscleRecentColor
import com.example.ui.components.MuscleUntrainedColor
import com.example.ui.components.SectionHeader
import com.example.ui.components.muscleLevelColor
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning
import com.example.ui.theme.JetBrainsMonoFamily
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

@Composable
fun MuscleMapScreen(
    workoutsState: UiState<List<WorkoutSession>>,
    preferredUnit: String,
    onStartWorkout: () -> Unit,
    onOpenMuscleFrequency: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(MuscleTimeFilter.DAYS_7) }
    var selectedSide by remember { mutableStateOf(BodyViewSide.FRONT) }
    var selectedMuscle by remember { mutableStateOf<AnatomicalMuscle?>(null) }
    var showLabels by remember { mutableStateOf(true) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val workoutsList = (workoutsState as? UiState.Success)?.data ?: emptyList()

    val statsMap = remember(workoutsList, selectedFilter) {
        MuscleMappingEngine.calculateMuscleStats(workoutsList, selectedFilter)
    }
    val periodWorkoutCount = remember(workoutsList, selectedFilter) {
        MuscleMappingEngine.countWorkoutsInPeriod(workoutsList, selectedFilter)
    }
    val activeMuscleCount = remember(statsMap) {
        statsMap.values.count { it.isTrained }
    }
    val frequentMuscleCount = remember(statsMap) {
        statsMap.values.count { it.level == MuscleActivityLevel.FREQUENT }
    }
    val totalPrimarySets = remember(statsMap) {
        // Sum each workout's completed sets once across the period to avoid double-counting multi-muscle lifts
        val cutoffDays = selectedFilter.days
        val nowMs = System.currentTimeMillis()
        val cutoffMs = cutoffDays?.let { days ->
            java.util.Calendar.getInstance().apply {
                timeInMillis = nowMs
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
                if (days > 0) add(java.util.Calendar.DAY_OF_YEAR, -(days - 1))
            }.timeInMillis
        }
        workoutsList.sumOf { w ->
            val t = (w.completedAt ?: w.createdAt)?.toDate()?.time ?: 0L
            if (cutoffMs == null || t >= cutoffMs) {
                w.exercises.sumOf { ex -> ex.sets.count { it.completed } }
            } else 0
        }
    }
    val totalPeriodVolume = remember(workoutsList, selectedFilter) {
        val cutoffDays = selectedFilter.days
        val nowMs = System.currentTimeMillis()
        val cutoffMs = cutoffDays?.let { days ->
            java.util.Calendar.getInstance().apply {
                timeInMillis = nowMs
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
                if (days > 0) add(java.util.Calendar.DAY_OF_YEAR, -(days - 1))
            }.timeInMillis
        }
        workoutsList.sumOf { w ->
            val t = (w.completedAt ?: w.createdAt)?.toDate()?.time ?: 0L
            if (cutoffMs == null || t >= cutoffMs) {
                w.exercises.sumOf { ex ->
                    ex.sets.filter { it.completed }.sumOf { it.weightKg * it.reps.toDouble() }
                }
            } else 0.0
        }
    }

    fun selectMuscle(muscle: AnatomicalMuscle, switchSideIfHidden: Boolean = false, scrollToDetail: Boolean = false) {
        selectedMuscle = muscle
        if (switchSideIfHidden) {
            if (selectedSide == BodyViewSide.FRONT && !muscle.visibleOnFront && muscle.visibleOnBack) {
                selectedSide = BodyViewSide.BACK
            } else if (selectedSide == BodyViewSide.BACK && !muscle.visibleOnBack && muscle.visibleOnFront) {
                selectedSide = BodyViewSide.FRONT
            }
        }
        if (scrollToDetail) {
            scope.launch {
                listState.animateScrollToItem(index = 3)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(GymBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideScreen = maxWidth >= 680.dp

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kas Haritası",
                            style = MaterialTheme.typography.headlineMedium,
                            color = GymTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${selectedFilter.labelTr} · $periodWorkoutCount tamamlanan antrenman",
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextSecondary
                        )
                    }
                    Surface(
                        onClick = { showLabels = !showLabels },
                        color = if (showLabels) GymRedContainer else GymSurfaceHigh,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (showLabels) GymRed else GymOutline),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("muscle_map_toggle_labels")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (showLabels) Icons.Filled.Label else Icons.Filled.LabelOff,
                                contentDescription = if (showLabels) "Etiketleri gizle" else "Etiketleri göster",
                                tint = if (showLabels) GymRed else GymTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Etiketler",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (showLabels) Color.White else GymTextSecondary
                            )
                        }
                    }
                }
            }

            // Time Filters
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MuscleTimeFilter.entries.forEach { filter ->
                        val selected = selectedFilter == filter
                        Surface(
                            onClick = { selectedFilter = filter },
                            color = if (selected) GymRed else GymSurfaceLow,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) GymRed else GymOutline),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("muscle_filter_${filter.name}")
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

            // Quick link to Kas Sıklığı module
            item {
                Surface(
                    onClick = onOpenMuscleFrequency,
                    color = GymSurfaceLow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GymRed.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("muscle_map_open_frequency_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(GymRedContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = "Kas Sıklığı",
                                tint = GymRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kas Sıklığı Analizi",
                                style = MaterialTheme.typography.titleSmall,
                                color = GymTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Çalışma günleri, doğrudan/ikincil set ayrımı ve toparlanma uyarıları",
                                style = MaterialTheme.typography.labelSmall,
                                color = GymTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.CalendarToday,
                            contentDescription = "Kas Sıklığı ekranını aç",
                            tint = GymRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            when (workoutsState) {
                is UiState.Loading -> {
                    item { GymLoadingState("Kas haritası hesaplanıyor...") }
                }
                is UiState.Error -> {
                    item { GymErrorState(workoutsState.message) }
                }
                is UiState.Success -> {
                    // Anatomy Body Card + Legend + Period Overview
                    item {
                        GymCard(contentPadding = PaddingValues(14.dp)) {
                            // Front / Back toggle for compact screens
                            if (!isWideScreen) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(GymSurfaceHigh)
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    BodySideTab(
                                        label = "Ön Görünüm",
                                        selected = selectedSide == BodyViewSide.FRONT,
                                        onClick = { selectedSide = BodyViewSide.FRONT },
                                        testTag = "muscle_side_front",
                                        modifier = Modifier.weight(1f)
                                    )
                                    BodySideTab(
                                        label = "Arka Görünüm",
                                        selected = selectedSide == BodyViewSide.BACK,
                                        onClick = { selectedSide = BodyViewSide.BACK },
                                        testTag = "muscle_side_back",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            if (isWideScreen) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AnatomyBodyCanvas(
                                        side = BodyViewSide.FRONT,
                                        statsMap = statsMap,
                                        selectedMuscle = selectedMuscle,
                                        showLabels = showLabels,
                                        onSelectMuscle = { selectMuscle(it) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    AnatomyBodyCanvas(
                                        side = BodyViewSide.BACK,
                                        statsMap = statsMap,
                                        selectedMuscle = selectedMuscle,
                                        showLabels = showLabels,
                                        onSelectMuscle = { selectMuscle(it) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                AnimatedContent(
                                    targetState = selectedSide,
                                    transitionSpec = {
                                        fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                                    },
                                    label = "anatomy_side_switch"
                                ) { side ->
                                    AnatomyBodyCanvas(
                                        side = side,
                                        statsMap = statsMap,
                                        selectedMuscle = selectedMuscle,
                                        showLabels = showLabels,
                                        onSelectMuscle = { selectMuscle(it) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(10.dp))

                            // Legend Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LegendItem(color = MuscleUntrainedColor, label = "Çalışılmadı")
                                LegendItem(color = MuscleRecentColor, label = "Yakın Zamanda")
                                LegendItem(color = MuscleFrequentColor, label = "Sık Çalışıldı")
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Quick period overview pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MiniPeriodPill(
                                    label = "Aktif Kas",
                                    value = "$activeMuscleCount / ${AnatomicalMuscle.entries.size}",
                                    accent = if (activeMuscleCount > 0) GymRed else GymTextMuted,
                                    modifier = Modifier.weight(1f)
                                )
                                MiniPeriodPill(
                                    label = "Sık Çalışılan",
                                    value = "$frequentMuscleCount kas",
                                    accent = if (frequentMuscleCount > 0) MuscleFrequentColor else GymTextMuted,
                                    modifier = Modifier.weight(1f)
                                )
                                MiniPeriodPill(
                                    label = "Set / Hacim",
                                    value = if (totalPrimarySets > 0) {
                                        "$totalPrimarySets · ${GymFormatters.formatVolume(totalPeriodVolume, preferredUnit)}"
                                    } else "0 set",
                                    accent = GymTextPrimary,
                                    modifier = Modifier.weight(1.35f)
                                )
                            }
                        }
                    }

                    // Selected Muscle Detail Card
                    item {
                        val activeSelection = selectedMuscle
                        AnimatedVisibility(
                            visible = activeSelection != null,
                            enter = fadeIn(tween(220)) + expandVertically(tween(240)),
                            exit = fadeOut(tween(160)) + shrinkVertically(tween(180))
                        ) {
                            if (activeSelection != null) {
                                statsMap[activeSelection]?.let { detailStats ->
                                    MuscleDetailCard(
                                        stats = detailStats,
                                        filterLabel = selectedFilter.labelTr,
                                        preferredUnit = preferredUnit,
                                        onClose = { selectedMuscle = null },
                                        onStartWorkout = onStartWorkout
                                    )
                                }
                            }
                        }

                        if (activeSelection == null) {
                            Surface(
                                color = GymSurfaceLow,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, GymOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(GymRed.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.FitnessCenter,
                                            contentDescription = null,
                                            tint = GymRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (periodWorkoutCount == 0) {
                                                "Bu dönemde henüz kayıtlı antrenman yok"
                                            } else {
                                                "Detaylar için bir kas grubuna dokunun"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = GymTextPrimary
                                        )
                                        Text(
                                            text = if (periodWorkoutCount == 0) {
                                                "Antrenman tamamladığınızda çalıştırdığınız kaslar otomatik olarak kırmızıya döner."
                                            } else {
                                                "Vücut diyagramındaki herhangi bir bölgeye veya aşağıdaki listeden bir kasa tıklayın."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = GymTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // All 15 Muscles List Header
                    item {
                        SectionHeader(title = "Tüm Kas Grupları (${AnatomicalMuscle.entries.size})")
                    }

                    val orderedMuscles = AnatomicalMuscle.entries.sortedWith(
                        compareByDescending<AnatomicalMuscle> { statsMap[it]?.level?.ordinal ?: 0 }
                            .thenByDescending { statsMap[it]?.totalSets ?: 0 }
                            .thenBy { it.ordinal }
                    )

                    items(orderedMuscles, key = { it.name }) { muscle ->
                        val stats = statsMap[muscle] ?: return@items
                        MuscleListRowCard(
                            stats = stats,
                            selected = selectedMuscle == muscle,
                            preferredUnit = preferredUnit,
                            onClick = {
                                selectMuscle(
                                    muscle = muscle,
                                    switchSideIfHidden = !isWideScreen,
                                    scrollToDetail = true
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BodySideTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) GymRed else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) Color.White else GymTextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GymTextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniPeriodPill(
    label: String,
    value: String,
    accent: Color,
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
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = GymTextMuted,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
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
private fun MuscleDetailCard(
    stats: MuscleActivityStats,
    filterLabel: String,
    preferredUnit: String,
    onClose: () -> Unit,
    onStartWorkout: () -> Unit
) {
    val levelColor = muscleLevelColor(stats.level)
    val freqFormatter = remember {
        DecimalFormat("0.#", DecimalFormatSymbols(Locale.forLanguageTag("tr-TR")))
    }

    GymCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("muscle_detail_card_${stats.muscle.name}"),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stats.muscle.displayNameTr,
                        style = MaterialTheme.typography.headlineSmall,
                        color = GymTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = levelColor.copy(alpha = if (stats.isTrained) 0.22f else 0.5f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = stats.level.labelTr,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (stats.isTrained) Color.White else GymTextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = stats.muscle.anatomicalName,
                    style = MaterialTheme.typography.labelSmall,
                    color = GymRed
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stats.muscle.descriptionTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = GymTextSecondary
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("muscle_detail_close")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Detayı kapat",
                    tint = GymTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 4 Core Metrics Grid (2x2)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DetailMetricTile(
                icon = Icons.Filled.Repeat,
                label = "Tamamlanan Set",
                value = "${stats.totalSets}",
                subValue = when {
                    stats.totalSets == 0 -> "Kayıt yok"
                    stats.secondarySets == 0 -> "${stats.primarySets} birincil set"
                    stats.primarySets == 0 -> "${stats.secondarySets} yardımcı set"
                    else -> "${stats.primarySets} birincil · ${stats.secondarySets} yardımcı"
                },
                accent = if (stats.totalSets > 0) GymRed else GymTextMuted,
                modifier = Modifier.weight(1f)
            )
            DetailMetricTile(
                icon = Icons.Filled.Whatshot,
                label = "Toplam Hacim",
                value = if (stats.totalVolumeKg > 0.0) GymFormatters.formatVolume(stats.totalVolumeKg, preferredUnit) else "0 $preferredUnit",
                subValue = filterLabel,
                accent = if (stats.totalVolumeKg > 0.0) GymWarning else GymTextMuted,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DetailMetricTile(
                icon = Icons.Filled.CalendarToday,
                label = "Son Antrenman",
                value = stats.lastTrainedAt?.let { GymFormatters.formatShortDate(it) } ?: "—",
                subValue = stats.lastTrainedAt?.let { relativeTurkishDate(it) } ?: "Çalışılmadı",
                accent = if (stats.lastTrainedAt != null) GymSuccess else GymTextMuted,
                modifier = Modifier.weight(1f)
            )
            DetailMetricTile(
                icon = Icons.Filled.Speed,
                label = "Antrenman Sıklığı",
                value = "${stats.sessionCount} seans",
                subValue = stats.frequencyPerWeek?.let { "Haftada ~${freqFormatter.format(it)} seans" } ?: filterLabel,
                accent = if (stats.sessionCount > 0) levelColor else GymTextMuted,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Yapılan Egzersizler (${stats.exercises.size})",
            style = MaterialTheme.typography.titleSmall,
            color = GymTextPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (stats.exercises.isEmpty()) {
            Surface(
                color = GymSurfaceHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$filterLabel döneminde bu kas grubu için tamamlanmış egzersiz kaydı yok.",
                        style = MaterialTheme.typography.bodySmall,
                        color = GymTextSecondary
                    )
                    Button(
                        onClick = onStartWorkout,
                        colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("muscle_detail_start_workout_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Antrenmana Başla")
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                stats.exercises.forEach { ex ->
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = ex.exerciseName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = GymTextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        color = if (ex.isPrimary) GymRed.copy(alpha = 0.2f) else GymSurfaceLow,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (ex.isPrimary) "Birincil" else "Yardımcı",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = if (ex.isPrimary) GymRed else GymTextMuted,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Son: ${GymFormatters.formatShortDate(ex.lastTrainedAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GymTextMuted
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${ex.completedSets} set",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = GymTextPrimary
                                )
                                if (ex.totalVolumeKg > 0.0) {
                                    Text(
                                        text = GymFormatters.formatVolume(ex.totalVolumeKg, preferredUnit),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily
                                        ),
                                        color = GymTextSecondary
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

@Composable
private fun DetailMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    subValue: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GymSurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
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
                text = subValue,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = GymTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MuscleListRowCard(
    stats: MuscleActivityStats,
    selected: Boolean,
    preferredUnit: String,
    onClick: () -> Unit
) {
    val dotColor = muscleLevelColor(stats.level)
    Surface(
        onClick = onClick,
        color = if (selected) GymRedContainer.copy(alpha = 0.6f) else GymSurfaceLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) GymRed else GymOutline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag("muscle_list_row_${stats.muscle.name}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stats.muscle.displayNameTr,
                        style = MaterialTheme.typography.titleSmall,
                        color = GymTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (stats.isTrained) {
                            "${stats.sessionCount} seans · Son: ${relativeTurkishDate(stats.lastTrainedAt)}"
                        } else {
                            stats.muscle.anatomicalName
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = GymTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (stats.totalSets > 0) "${stats.totalSets} set" else "—",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (stats.isTrained) Color.White else GymTextMuted
                )
                Text(
                    text = if (stats.totalVolumeKg > 0.0) {
                        GymFormatters.formatVolume(stats.totalVolumeKg, preferredUnit)
                    } else stats.level.labelTr,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (stats.level == MuscleActivityLevel.FREQUENT) MuscleFrequentColor else GymTextMuted
                )
            }
        }
    }
}

private fun relativeTurkishDate(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "—"
    val nowCal = java.util.Calendar.getInstance()
    val targetCal = java.util.Calendar.getInstance().apply { time = date }
    if (nowCal.get(java.util.Calendar.YEAR) == targetCal.get(java.util.Calendar.YEAR) &&
        nowCal.get(java.util.Calendar.DAY_OF_YEAR) == targetCal.get(java.util.Calendar.DAY_OF_YEAR)
    ) {
        return "Bugün"
    }
    val diffDays = abs(((nowCal.timeInMillis - targetCal.timeInMillis) / (24L * 3600L * 1000L)).toInt())
    return when {
        diffDays <= 1 -> "Dün"
        diffDays < 30 -> "$diffDays gün önce"
        diffDays < 365 -> "${diffDays / 30} ay önce"
        else -> "${diffDays / 365} yıl önce"
    }
}
