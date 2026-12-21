package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Sync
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
import com.example.data.analysis.DailyReadinessOverview
import com.example.data.analysis.MuscleRecoveryItem
import com.example.data.analysis.RecoveryAdviceItem
import com.example.data.analysis.RecoveryEngine
import com.example.data.analysis.RecoverySnapshot
import com.example.data.model.DailyReadinessEntry
import com.example.data.model.RecoveryStatus
import com.example.data.model.WorkoutSession
import com.example.ui.components.GymCard
import com.example.ui.components.GymErrorState
import com.example.ui.components.GymLoadingState
import com.example.ui.components.SectionHeader
import com.example.ui.components.WeeklySleepTrendChartCard
import com.example.ui.components.WeeklyTrainingLoadChartCard
import com.example.ui.components.recoveryStatusColor
import com.example.ui.components.recoveryStatusContainerColor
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecoveryScreen(
    workoutsState: UiState<List<WorkoutSession>>,
    readinessLogsState: UiState<List<DailyReadinessEntry>>,
    snapshot: RecoverySnapshot,
    isSaving: Boolean,
    huaweiSleepNotice: String?,
    preferredUnit: String,
    onSaveReadiness: (
        dateKey: String,
        sleepHours: Double?,
        fatigueLevel: Int?,
        sorenessLevel: Int?,
        energyLevel: Int?,
        soreMuscles: List<String>,
        notes: String,
        onSaved: () -> Unit
    ) -> Unit,
    onDeleteReadiness: (String) -> Unit,
    onAttemptHuaweiSleepSync: () -> Unit,
    onDismissHuaweiNotice: () -> Unit,
    onOpenMuscleFrequency: () -> Unit,
    onOpenMuscleMap: () -> Unit,
    onOpenSmartAnalysis: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showReadinessDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<DailyReadinessEntry?>(null) }
    var expandedGroupKey by remember { mutableStateOf<String?>(null) }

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
                        text = "TOPARLANMA",
                        style = MaterialTheme.typography.headlineMedium,
                        color = GymTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Akıllı Dinlenme ve Toparlanma · Kayıtlı verilere dayalı tahminler",
                        style = MaterialTheme.typography.bodySmall,
                        color = GymTextSecondary
                    )
                }
            }

            // Honest non-medical estimate notice
            item {
                Surface(
                    color = GymSurfaceLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GymOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = GymWarning,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Bu göstergeler biyolojik ölçüm değildir; antrenman geçmişiniz, uyku ve öznel yorgunluk kayıtlarınızdan hesaplanan tahminlerdir. Tıbbi teşhis amaçlamaz.",
                            style = MaterialTheme.typography.labelSmall,
                            color = GymTextSecondary
                        )
                    }
                }
            }

            // Quick cross-module navigation pills
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CrossLinkChip("Kas Sıklığı", Icons.Filled.CalendarToday, GymWarning, onOpenMuscleFrequency, "recovery_open_freq")
                    CrossLinkChip("Kas Haritası", Icons.Filled.AccessibilityNew, GymRed, onOpenMuscleMap, "recovery_open_map")
                    CrossLinkChip("Akıllı Analiz", Icons.Filled.AutoAwesome, GymSuccess, onOpenSmartAnalysis, "recovery_open_ai")
                }
            }

            when {
                workoutsState is UiState.Loading && readinessLogsState is UiState.Loading -> {
                    item { GymLoadingState("Toparlanma tahminleri hesaplanıyor...") }
                }
                workoutsState is UiState.Error -> {
                    item { GymErrorState(workoutsState.message) }
                }
                else -> {
                    // 1. Daily Readiness Overview Card
                    item {
                        DailyReadinessOverviewCard(
                            readiness = snapshot.readiness,
                            onLogReadiness = {
                                editingEntry = snapshot.readiness.todayEntry
                                showReadinessDialog = true
                            }
                        )
                    }

                    // 2. Smart Recovery Advice
                    if (snapshot.adviceList.isNotEmpty()) {
                        item {
                            SectionHeader(title = "Akıllı Toparlanma Önerileri")
                        }
                        items(snapshot.adviceList, key = { it.id }) { advice ->
                            RecoveryAdviceCard(advice = advice)
                        }
                    }

                    // 3. Recovery Summary & 10 Muscle Group Cards
                    item {
                        SectionHeader(title = "Kas Grubu Toparlanma Tahminleri (10)")
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RecoveryCountPill("Olumlu", snapshot.weeklyReport.favorableCount, GymSuccess, Modifier.weight(1f))
                            RecoveryCountPill("Orta", snapshot.weeklyReport.moderateCount, GymWarning, Modifier.weight(1f))
                            RecoveryCountPill("Dinlen", snapshot.weeklyReport.highFatigueCount, GymRed, Modifier.weight(1f))
                        }
                    }

                    items(snapshot.muscleItems, key = { it.group.name }) { item ->
                        MuscleRecoveryCard(
                            item = item,
                            expanded = expandedGroupKey == item.group.name,
                            preferredUnit = preferredUnit,
                            onToggle = {
                                expandedGroupKey = if (expandedGroupKey == item.group.name) null else item.group.name
                            }
                        )
                    }

                    // 4. Sleep Tracking Section (Huawei Health prep + manual entry)
                    item {
                        SectionHeader(title = "Uyku Takibi")
                        Spacer(modifier = Modifier.height(8.dp))
                        GymCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        editingEntry = snapshot.readiness.todayEntry
                                        showReadinessDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("recovery_add_sleep_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Manuel Giriş", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = onAttemptHuaweiSleepSync,
                                    border = BorderStroke(1.dp, GymOutline),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("recovery_huawei_sleep_button")
                                ) {
                                    Icon(Icons.Filled.Sync, contentDescription = null, tint = GymWarning, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Huawei Health", color = GymTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            AnimatedVisibility(visible = !huaweiSleepNotice.isNullOrBlank()) {
                                huaweiSleepNotice?.let { notice ->
                                    Surface(
                                        color = GymSurfaceHigh,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = notice,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GymTextSecondary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(onClick = onDismissHuaweiNotice) {
                                                Text("OK", style = MaterialTheme.typography.labelSmall, color = GymRed, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        WeeklySleepTrendChartCard(
                            dailyPoints = snapshot.weeklyReport.dailyPoints7d,
                            averageSleepHours = snapshot.weeklyReport.averageSleepHours7d,
                            loggedNights = snapshot.weeklyReport.loggedSleepNights7d
                        )
                    }

                    if (snapshot.sleepHistory.isNotEmpty()) {
                        item {
                            Text(
                                text = "Uyku Geçmişi (${snapshot.sleepHistory.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = GymTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(snapshot.sleepHistory, key = { "sleep_${it.dateKey}" }) { entry ->
                            SleepHistoryRow(
                                entry = entry,
                                onEdit = {
                                    editingEntry = entry
                                    showReadinessDialog = true
                                },
                                onDelete = { onDeleteReadiness(entry.dateKey) }
                            )
                        }
                    }

                    // 5. Weekly Recovery Report
                    item {
                        SectionHeader(title = "Haftalık Toparlanma Raporu")
                        Spacer(modifier = Modifier.height(8.dp))
                        WeeklyTrainingLoadChartCard(
                            dailyPoints = snapshot.weeklyReport.dailyPoints7d,
                            restDaysCount = snapshot.weeklyReport.restDays7d
                        )
                    }

                    item {
                        GymCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ReportStatCol("Haftalık Yük", "${snapshot.weeklyReport.totalWorkouts7d} seans")
                                ReportStatCol("Tamamlanan Set", "${snapshot.weeklyReport.totalSets7d} set")
                                ReportStatCol("Dinlenme Günü", "${snapshot.weeklyReport.restDays7d} gün")
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Toplam Haftalık Hacim: ${GymFormatters.formatVolume(snapshot.weeklyReport.totalVolume7dKg, preferredUnit)}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = GymTextPrimary
                            )
                            if (snapshot.weeklyReport.mostFrequentGroups.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "En Sık Çalışılan Bölgeler (7 gün)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GymTextMuted
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    snapshot.weeklyReport.mostFrequentGroups.forEach { (rg, days) ->
                                        Surface(color = GymSurfaceHigh, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                text = "${rg.displayNameTr} · $days gün",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GymTextSecondary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
    }

    if (showReadinessDialog) {
        DailyReadinessEntryDialog(
            initialEntry = editingEntry,
            defaultDateKey = snapshot.todayDateKey,
            isSaving = isSaving,
            onDismiss = { showReadinessDialog = false },
            onSave = { dateKey, sleepHours, fatigue, soreness, energy, soreMuscles, notes ->
                onSaveReadiness(dateKey, sleepHours, fatigue, soreness, energy, soreMuscles, notes) {
                    showReadinessDialog = false
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyReadinessOverviewCard(
    readiness: DailyReadinessOverview,
    onLogReadiness: () -> Unit
) {
    val accent = if (readiness.readinessScore == null) GymTextSecondary else recoveryStatusColor(readiness.status)
    val bg = if (readiness.readinessScore == null) GymSurfaceHigh else recoveryStatusContainerColor(readiness.status)

    GymCard(contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Günlük Hazırlık Tahmini",
                    style = MaterialTheme.typography.titleMedium,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = readiness.summaryTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = GymTextSecondary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = readiness.readinessScore?.toString() ?: "—",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = accent
                )
            }
        }

        if (readiness.activeFactorLabels.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                readiness.activeFactorLabels.forEach { label ->
                    Surface(color = GymSurfaceHigh, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = GymTextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onLogReadiness,
            colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("recovery_log_readiness_button")
        ) {
            Icon(Icons.Filled.Bedtime, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (readiness.todayEntry == null) "Bugünkü Hazırlık & Uyku Bilgisini Gir" else "Bugünkü Kaydı Güncelle",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MuscleRecoveryCard(
    item: MuscleRecoveryItem,
    expanded: Boolean,
    preferredUnit: String,
    onToggle: () -> Unit
) {
    val accent = recoveryStatusColor(item.status)
    val bg = recoveryStatusContainerColor(item.status)
    val animPct by animateFloatAsState(
        targetValue = (item.estimatedRecoveryPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(360),
        label = "rec_bar_${item.group.name}"
    )

    GymCard(
        onClick = onToggle,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recovery_muscle_${item.group.name}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.group.displayNameTr,
                    style = MaterialTheme.typography.titleSmall,
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (item.lastTrainedDate != null) {
                        "Son: ${RecoveryEngine.formatDaysSince(item.lastTrainedDate)} (${RecoveryEngine.formatElapsedTr(item.hoursSinceLastTrained ?: 0.0)} önce)"
                    } else "Kayıtlı antrenman yok",
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextMuted
                )
            }
            Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
                Text(
                    text = if (item.lastTrainedDate == null) "Veri Yok" else "%${item.estimatedRecoveryPercent}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = "Detayları aç/kapat",
                tint = GymTextMuted
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(GymSurfaceHigh)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(if (item.lastTrainedDate == null) 0f else animPct.coerceAtLeast(0.05f))
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "7g Sıklık: ${item.trainingDays7d} gün",
                style = MaterialTheme.typography.labelSmall,
                color = GymTextSecondary
            )
            Text(
                text = "7g Set: ${item.recentDirectSets7d}D/${item.recentSecondarySets7d}İ",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = GymTextSecondary
            )
            Text(
                text = GymFormatters.formatVolume(item.recentVolume7dKg, preferredUnit),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = GymTextMuted
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                Surface(
                    color = GymSurfaceHigh,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Durum: ${item.status.labelTr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = item.explanationTr,
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecoveryAdviceCard(advice: RecoveryAdviceItem) {
    val accent = recoveryStatusColor(advice.status)
    val bg = recoveryStatusContainerColor(advice.status)

    Surface(
        color = bg.copy(alpha = 0.6f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Lightbulb,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = advice.title, style = MaterialTheme.typography.titleSmall, color = GymTextPrimary, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = advice.message, style = MaterialTheme.typography.bodySmall, color = GymTextSecondary)
            }
        }
    }
}

@Composable
private fun SleepHistoryRow(
    entry: DailyReadinessEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    GymCard(
        onClick = onEdit,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Bedtime, contentDescription = null, tint = GymWarning, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${RecoveryEngine.formatDateKeyShort(entry.dateKey)} · ${entry.sleepHours?.let { RecoveryEngine.formatOneDecimal(it) } ?: "—"} saat",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = GymTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                val meta = buildList {
                    entry.fatigueLevel?.let { add("Yorgunluk $it/5") }
                    entry.sorenessLevel?.let { add("Ağrı $it/5") }
                    entry.energyLevel?.let { add("Enerji $it/5") }
                }.joinToString(" · ")
                Text(
                    text = meta.ifBlank { if (entry.sleepSource == "HUAWEI_HEALTH") "Huawei Health" else "Manuel kayıt" },
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextMuted
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Uyku kaydını sil", tint = GymTextMuted, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun RecoveryCountPill(label: String, count: Int, color: Color, modifier: Modifier = Modifier) {
    Surface(color = GymSurfaceLow, shape = RoundedCornerShape(12.dp), modifier = modifier) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                color = color
            )
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = GymTextSecondary)
        }
    }
}

@Composable
private fun ReportStatCol(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = GymTextMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
            color = GymTextPrimary
        )
    }
}

@Composable
private fun CrossLinkChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = GymSurfaceLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GymOutline),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = GymTextPrimary, maxLines = 1)
        }
    }
}
