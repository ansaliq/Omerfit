package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.analysis.BadgeEvaluationResult
import com.example.data.model.BadgeCategory
import com.example.data.model.BadgeDisplayItem
import com.example.ui.components.BadgeMedallion
import com.example.ui.components.GymCard
import com.example.ui.components.badgePaletteFor
import com.example.ui.components.formatBadgeUnlockDate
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

private enum class BadgeStatusFilter(val labelTr: String) {
    ALL("Tümü"),
    UNLOCKED("Açılanlar"),
    LOCKED("Kilitli")
}

@Composable
fun AchievementsScreen(
    evaluation: BadgeEvaluationResult,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedCategory by remember { mutableStateOf<BadgeCategory?>(null) }
    var statusFilter by remember { mutableStateOf(BadgeStatusFilter.ALL) }
    var inspectedBadge by remember { mutableStateOf<BadgeDisplayItem?>(null) }

    val filtered = remember(evaluation.displayItems, selectedCategory, statusFilter) {
        evaluation.displayItems.filter { item ->
            val catOk = selectedCategory == null || item.definition.category == selectedCategory
            val statusOk = when (statusFilter) {
                BadgeStatusFilter.ALL -> true
                BadgeStatusFilter.UNLOCKED -> item.isUnlocked
                BadgeStatusFilter.LOCKED -> !item.isUnlocked
            }
            catOk && statusOk
        }.sortedWith(
            compareByDescending<BadgeDisplayItem> { it.isUnlocked }
                .thenByDescending { it.progressFraction }
        )
    }

    val completionRatio = if (evaluation.totalCount > 0) {
        (evaluation.unlockedCount.toFloat() / evaluation.totalCount.toFloat()).coerceIn(0f, 1f)
    } else 0f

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 40.dp),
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
                        modifier = Modifier.testTag("achievements_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = GymTextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ROZETLER & BAŞARIMLAR",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = GymTextPrimary
                        )
                        Text(
                            text = "Gerçek antrenman ve rekor kayıtlarına dayalı koleksiyon",
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextSecondary
                        )
                    }
                }
            }

            // Hero Summary Card
            item {
                GymCard(contentPadding = PaddingValues(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(GymRedContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = GymWarning,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${evaluation.unlockedCount} / ${evaluation.totalCount} Rozet Açıldı",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = GymTextPrimary
                            )
                            Text(
                                text = "%${(completionRatio * 100).toInt()} tamamlandı • Hesabınızla senkronize",
                                style = MaterialTheme.typography.bodySmall,
                                color = GymTextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LinearProgressIndicator(
                        progress = { completionRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = GymRed,
                        trackColor = GymSurfaceHigh
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatMiniPill(
                            label = "Benzersiz Antrenman",
                            value = "${evaluation.uniqueWorkoutCount}",
                            accent = GymRed,
                            modifier = Modifier.weight(1f)
                        )
                        StatMiniPill(
                            label = "Güncel Seri",
                            value = "${evaluation.currentDayStreak} gün",
                            accent = GymWarning,
                            modifier = Modifier.weight(1f)
                        )
                        StatMiniPill(
                            label = "En İyi Seri",
                            value = "${evaluation.bestDayStreak} gün",
                            accent = GymSuccess,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Status filter chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BadgeStatusFilter.entries.forEach { sf ->
                        val active = statusFilter == sf
                        Surface(
                            onClick = { statusFilter = sf },
                            color = if (active) GymRed else GymSurfaceHigh,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) GymRed else GymOutline),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("badge_status_filter_${sf.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = sf.labelTr,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) Color.White else GymTextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Category chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryChip(
                        label = "Tümü",
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        testTag = "badge_cat_all"
                    )
                    BadgeCategory.entries.forEach { cat ->
                        CategoryChip(
                            label = cat.labelTr,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            testTag = "badge_cat_${cat.key.lowercase()}"
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    GymCard(contentPadding = PaddingValues(24.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = GymTextMuted,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Bu filtreye uygun rozet bulunamadı.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = GymTextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                // 2-column responsive card rows
                val rows = filtered.chunked(2)
                items(rows, key = { pair -> pair.joinToString("_") { it.definition.id } }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { item ->
                            BadgeGridCard(
                                item = item,
                                onClick = { inspectedBadge = item },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    inspectedBadge?.let { item ->
        BadgeDetailDialog(
            item = item,
            onDismiss = { inspectedBadge = null }
        )
    }
}

@Composable
private fun StatMiniPill(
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
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = GymTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = if (selected) GymRedContainer else GymSurfaceLow,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, if (selected) GymRed else GymOutline),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else GymTextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BadgeGridCard(
    item: BadgeDisplayItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = badgePaletteFor(item.definition.rarityColor)
    val borderColor = if (item.isUnlocked) palette.primary.copy(alpha = 0.55f) else GymOutline
    val cardBg = if (item.isUnlocked) GymSurfaceLow else Color(0xFF131315)

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("badge_card_${item.definition.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BadgeMedallion(
                iconKey = item.definition.iconKey,
                rarityColor = item.definition.rarityColor,
                isUnlocked = item.isUnlocked,
                contentDescription = item.definition.nameTr,
                size = 64.dp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = item.definition.nameTr,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (item.isUnlocked) GymTextPrimary else Color(0xFF9E9EA4),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.definition.requirementTr,
                style = MaterialTheme.typography.bodySmall,
                color = if (item.isUnlocked) GymTextSecondary else GymTextMuted,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { item.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (item.isUnlocked) palette.primary else Color(0xFF5A5A60),
                trackColor = GymSurfaceHigh
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (item.isUnlocked) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formatBadgeUnlockDate(item.unlockedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = GymTextMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${item.progressCurrent} / ${item.progressTarget}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = GymTextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun BadgeDetailDialog(
    item: BadgeDisplayItem,
    onDismiss: () -> Unit
) {
    val palette = badgePaletteFor(item.definition.rarityColor)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BadgeMedallion(
                    iconKey = item.definition.iconKey,
                    rarityColor = item.definition.rarityColor,
                    isUnlocked = item.isUnlocked,
                    contentDescription = item.definition.nameTr,
                    size = 82.dp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = item.definition.nameTr,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = GymTextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = if (item.isUnlocked) palette.primary.copy(alpha = 0.16f) else GymSurfaceHigh,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = item.definition.category.labelTr,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isUnlocked) palette.primary else GymTextSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = item.definition.descriptionTr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = GymTextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    color = GymSurfaceHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Açılma Koşulu",
                            style = MaterialTheme.typography.labelSmall,
                            color = GymTextMuted
                        )
                        Text(
                            text = item.definition.requirementTr,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = GymTextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        LinearProgressIndicator(
                            progress = { item.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (item.isUnlocked) palette.primary else Color(0xFF6B6B72),
                            trackColor = Color(0xFF2B2B30)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "İlerleme: ${item.progressCurrent} / ${item.progressTarget}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = GymTextSecondary
                            )
                            Text(
                                text = if (item.isUnlocked) "Açıldı" else "Kilitli",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (item.isUnlocked) palette.primary else GymTextMuted
                            )
                        }
                    }
                }
                if (item.isUnlocked) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Açılma Tarihi: ${formatBadgeUnlockDate(item.unlockedAt)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Kapat")
            }
        }
    )
}
