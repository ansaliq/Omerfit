package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.BadgeDisplayItem
import com.example.data.model.BadgeIconKey
import com.example.data.model.BadgeRarityColor
import com.example.ui.theme.GymInfo
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedDark
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

data class BadgeColorPalette(
    val primary: Color,
    val secondary: Color,
    val glow: Color
)

fun badgeIconFor(key: BadgeIconKey): ImageVector = when (key) {
    BadgeIconKey.FIRST_STEP -> Icons.AutoMirrored.Filled.DirectionsRun
    BadgeIconKey.MEDAL_10 -> Icons.Filled.MilitaryTech
    BadgeIconKey.MEDAL_25 -> Icons.Filled.Shield
    BadgeIconKey.MEDAL_50 -> Icons.Filled.WorkspacePremium
    BadgeIconKey.CROWN_100 -> Icons.Filled.EmojiEvents
    BadgeIconKey.WEEKLY_TARGET -> Icons.Filled.Flag
    BadgeIconKey.WEEKLY_STREAK -> Icons.Filled.CalendarMonth
    BadgeIconKey.MUSCLE_3 -> Icons.Filled.FitnessCenter
    BadgeIconKey.MUSCLE_6 -> Icons.Filled.AccessibilityNew
    BadgeIconKey.FULL_BODY -> Icons.Filled.AutoAwesome
    BadgeIconKey.BALANCED_MONTH -> Icons.Filled.Star
    BadgeIconKey.PR_FIRST -> Icons.Filled.Star
    BadgeIconKey.PR_5 -> Icons.Filled.MilitaryTech
    BadgeIconKey.PR_15 -> Icons.Filled.EmojiEvents
    BadgeIconKey.STREAK_3 -> Icons.Filled.LocalFireDepartment
    BadgeIconKey.STREAK_7 -> Icons.Filled.Whatshot
    BadgeIconKey.ACTIVE_WEEKS_4 -> Icons.Filled.CalendarMonth
}

fun badgePaletteFor(rarity: BadgeRarityColor): BadgeColorPalette = when (rarity) {
    BadgeRarityColor.CRIMSON -> BadgeColorPalette(
        primary = GymRed,
        secondary = GymRedDark,
        glow = GymRed.copy(alpha = 0.42f)
    )
    BadgeRarityColor.GOLD -> BadgeColorPalette(
        primary = Color(0xFFFFD54F),
        secondary = Color(0xFFF57C00),
        glow = Color(0xFFFFC107).copy(alpha = 0.42f)
    )
    BadgeRarityColor.EMERALD -> BadgeColorPalette(
        primary = GymSuccess,
        secondary = Color(0xFF0A8738),
        glow = GymSuccess.copy(alpha = 0.38f)
    )
    BadgeRarityColor.AMBER -> BadgeColorPalette(
        primary = GymWarning,
        secondary = Color(0xFFD97706),
        glow = GymWarning.copy(alpha = 0.38f)
    )
    BadgeRarityColor.BLUE -> BadgeColorPalette(
        primary = GymInfo,
        secondary = Color(0xFF1E88E5),
        glow = GymInfo.copy(alpha = 0.38f)
    )
}

fun formatBadgeUnlockDate(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "—"
    return SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("tr-TR")).format(date)
}

/**
 * Displays a badge medallion in vivid full color when unlocked,
 * and strictly grayscale when locked.
 */
@Composable
fun BadgeMedallion(
    iconKey: BadgeIconKey,
    rarityColor: BadgeRarityColor,
    isUnlocked: Boolean,
    contentDescription: String,
    size: Dp = 60.dp,
    modifier: Modifier = Modifier
) {
    val palette = badgePaletteFor(rarityColor)
    val icon = badgeIconFor(iconKey)

    val outerBrush = if (isUnlocked) {
        Brush.linearGradient(listOf(palette.primary, palette.secondary))
    } else {
        Brush.linearGradient(listOf(Color(0xFF4A4A4F), Color(0xFF28282C)))
    }
    val innerBg = if (isUnlocked) {
        Brush.radialGradient(listOf(palette.primary.copy(alpha = 0.28f), Color(0xFF151517)))
    } else {
        Brush.radialGradient(listOf(Color(0xFF2F2F33), Color(0xFF1B1B1E)))
    }
    val borderColor = if (isUnlocked) palette.primary else Color(0xFF4F4F55)
    val iconTint = if (isUnlocked) palette.primary else Color(0xFF8C8C92)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Outer glow halo (unlocked only)
        if (isUnlocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(palette.glow.copy(alpha = 0.22f))
            )
        }
        // Main ring & fill
        Box(
            modifier = Modifier
                .size(size * 0.90f)
                .clip(CircleShape)
                .background(innerBg)
                .border(width = if (isUnlocked) 2.5.dp else 1.5.dp, brush = outerBrush, shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(size * 0.44f)
            )
        }
        // Subtle lock indicator on locked badges
        if (!isUnlocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.34f)
                    .clip(CircleShape)
                    .background(Color(0xFF1E1E22))
                    .border(1.dp, borderColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Kilitli rozet",
                    tint = Color(0xFF9E9EA4),
                    modifier = Modifier.size(size * 0.19f)
                )
            }
        }
    }
}

/**
 * Animated congratulatory overlay shown whenever a new badge is unlocked live.
 */
@Composable
fun BadgeUnlockCelebrationOverlay(
    unlockedItems: List<BadgeDisplayItem>,
    onViewCollection: () -> Unit,
    onDismiss: () -> Unit
) {
    val visible = unlockedItems.isNotEmpty()
    val infinite = rememberInfiniteTransition(label = "badge_celebration_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val burstProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "burst_progress"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)),
        exit = fadeOut(tween(180))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = scaleIn(
                    initialScale = 0.78f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                ) + fadeIn(tween(220)),
                exit = scaleOut(targetScale = 0.9f) + fadeOut(tween(150))
            ) {
                val primaryBadge = unlockedItems.firstOrNull() ?: return@AnimatedVisibility
                val palette = badgePaletteFor(primaryBadge.definition.rarityColor)

                Surface(
                    color = GymSurfaceLow,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, palette.primary.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .testTag("badge_celebration_overlay")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 22.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            color = palette.primary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (unlockedItems.size == 1) "TEBRİKLER! YENİ ROZET" else "TEBRİKLER! ${unlockedItems.size} YENİ ROZET",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Animated burst halo + badge medallion
                        Box(
                            modifier = Modifier.size(136.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val baseR = size.minDimension * 0.34f
                                val maxR = size.minDimension * 0.49f
                                val dotColors = listOf(palette.primary, GymWarning, Color.White, GymRed)
                                drawCircle(
                                    color = palette.glow.copy(alpha = 0.28f),
                                    radius = baseR * pulse,
                                    center = center
                                )
                                for (i in 0 until 12) {
                                    val angle = Math.toRadians((i * 30.0) + burstProgress * 22.0)
                                    val dist = baseR + (maxR - baseR) * ((burstProgress + (i % 3) * 0.25f) % 1f)
                                    val px = center.x + (cos(angle) * dist).toFloat()
                                    val py = center.y + (sin(angle) * dist).toFloat()
                                    val alpha = (1f - ((burstProgress + (i % 3) * 0.25f) % 1f)).coerceIn(0.15f, 0.95f)
                                    drawCircle(
                                        color = dotColors[i % dotColors.size].copy(alpha = alpha),
                                        radius = if (i % 2 == 0) 4.dp.toPx() else 2.8.dp.toPx(),
                                        center = Offset(px, py)
                                    )
                                }
                            }
                            BadgeMedallion(
                                iconKey = primaryBadge.definition.iconKey,
                                rarityColor = primaryBadge.definition.rarityColor,
                                isUnlocked = true,
                                contentDescription = primaryBadge.definition.nameTr,
                                size = 86.dp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = primaryBadge.definition.nameTr,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = GymTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = primaryBadge.definition.descriptionTr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = GymTextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Açılma Tarihi: ${formatBadgeUnlockDate(primaryBadge.unlockedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary
                        )

                        if (unlockedItems.size > 1) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                unlockedItems.drop(1).forEach { extra ->
                                    Surface(
                                        color = GymSurfaceHigh,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, GymOutline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            BadgeMedallion(
                                                iconKey = extra.definition.iconKey,
                                                rarityColor = extra.definition.rarityColor,
                                                isUnlocked = true,
                                                contentDescription = extra.definition.nameTr,
                                                size = 42.dp
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = extra.definition.nameTr,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = GymTextPrimary
                                                )
                                                Text(
                                                    text = extra.definition.requirementTr,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = GymTextMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("badge_celebration_dismiss_button")
                            ) {
                                Text("Harika!", color = GymTextPrimary)
                            }
                            Button(
                                onClick = onViewCollection,
                                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .heightIn(min = 48.dp)
                                    .testTag("badge_celebration_view_all_button")
                            ) {
                                Text("Koleksiyonu Gör", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
