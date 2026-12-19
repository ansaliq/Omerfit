package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnatomicalMuscle
import com.example.data.model.BodyViewSide
import com.example.data.model.MuscleActivityLevel
import com.example.data.model.MuscleActivityStats
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedLight
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextPrimary
import kotlin.math.min
import kotlin.math.roundToInt

// Muscle heatmap color palette honoring the black & red theme
val MuscleUntrainedColor = Color(0xFF2B2B32)
val MuscleRecentColor = Color(0xFFA8121B)
val MuscleFrequentColor = Color(0xFFFF2430)
private val BodySilhouetteFill = Color(0xFF19191E)
private val BodySilhouetteStroke = Color(0xFF3A3A44)
private val MuscleInnerStroke = Color(0xFF141418)
private val AnatomyStriationColor = Color(0xFF0E0E11).copy(alpha = 0.55f)

fun muscleLevelColor(level: MuscleActivityLevel): Color = when (level) {
    MuscleActivityLevel.UNTRAINED -> MuscleUntrainedColor
    MuscleActivityLevel.RECENT -> MuscleRecentColor
    MuscleActivityLevel.FREQUENT -> MuscleFrequentColor
}

@Composable
fun AnatomyBodyCanvas(
    side: BodyViewSide,
    statsMap: Map<AnatomicalMuscle, MuscleActivityStats>,
    selectedMuscle: AnatomicalMuscle?,
    showLabels: Boolean,
    onSelectMuscle: (AnatomicalMuscle) -> Unit,
    modifier: Modifier = Modifier
) {
    val geometry = remember(side) { AnatomyBodyPaths.geometryFor(side) }

    // Smoothly animate each muscle's fill color when time filter or workout data changes
    val animatedColors: Map<AnatomicalMuscle, Color> = geometry.muscles.associate { shape ->
        val level = statsMap[shape.muscle]?.level ?: MuscleActivityLevel.UNTRAINED
        val targetColor = muscleLevelColor(level)
        val color by animateColorAsState(
            targetValue = targetColor,
            animationSpec = tween(durationMillis = 360),
            label = "muscle_color_${shape.muscle.name}"
        )
        shape.muscle to color
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(420.dp)
            .semantics {
                contentDescription = if (side == BodyViewSide.FRONT) {
                    "İnteraktif ön vücut kas haritası"
                } else {
                    "İnteraktif arka vücut kas haritası"
                }
            }
            .testTag(if (side == BodyViewSide.FRONT) "anatomy_canvas_front" else "anatomy_canvas_back")
    ) {
        val density = LocalDensity.current
        val boxWidthPx = with(density) { maxWidth.toPx() }
        val boxHeightPx = with(density) { maxHeight.toPx() }

        // Reserve subtle side margins for labels when enabled
        val horizontalMarginPx = if (showLabels) boxWidthPx * 0.23f else 16f
        val availW = (boxWidthPx - horizontalMarginPx * 2f).coerceAtLeast(100f)
        val availH = (boxHeightPx - 24f).coerceAtLeast(100f)

        val scale = min(availW / ANATOMY_CANONICAL_WIDTH, availH / ANATOMY_CANONICAL_HEIGHT)
        val translateX = (boxWidthPx - ANATOMY_CANONICAL_WIDTH * scale) / 2f
        val translateY = (boxHeightPx - ANATOMY_CANONICAL_HEIGHT * scale) / 2f

        // Subtle atmospheric crimson vignette behind the figure
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(geometry, scale, translateX, translateY) {
                    detectTapGestures { tapOffset ->
                        val cx = (tapOffset.x - translateX) / scale
                        val cy = (tapOffset.y - translateY) / scale
                        AnatomyBodyPaths.hitTest(geometry, cx, cy)?.let(onSelectMuscle)
                    }
                }
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GymRed.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height * 0.44f),
                    radius = size.minDimension * 0.55f
                ),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width / 2f, size.height * 0.44f)
            )

            withTransform({
                translate(left = translateX, top = translateY)
                scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            }) {
                // 1. Base human muscular silhouette
                geometry.baseSilhouette.forEach { path ->
                    drawPath(
                        path = path,
                        color = BodySilhouetteFill
                    )
                    drawPath(
                        path = path,
                        color = BodySilhouetteStroke,
                        style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // 2. Soft glow beneath frequently trained or selected muscles
                geometry.muscles.forEach { shape ->
                    val stats = statsMap[shape.muscle]
                    val isFrequent = stats?.level == MuscleActivityLevel.FREQUENT
                    val isSelected = selectedMuscle == shape.muscle
                    if (isFrequent || isSelected) {
                        shape.paths.forEach { path ->
                            drawPath(
                                path = path,
                                color = if (isSelected) GymRedLight.copy(alpha = 0.28f) else MuscleFrequentColor.copy(alpha = 0.22f),
                                style = Stroke(width = if (isSelected) 7f else 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                }

                // 3. Filled selectable muscle polygons
                geometry.muscles.forEach { shape ->
                    val isSelected = selectedMuscle == shape.muscle
                    val fillColor = animatedColors[shape.muscle] ?: MuscleUntrainedColor
                    val strokeColor = if (isSelected) Color.White else MuscleInnerStroke
                    val strokeWidth = if (isSelected) 2.6f else 1.2f

                    shape.paths.forEach { path ->
                        drawPath(path = path, color = fillColor)
                        drawPath(
                            path = path,
                            color = strokeColor,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }

                // 4. Anatomical muscle fiber / striation lines
                geometry.anatomicalLines.forEach { linePath ->
                    drawPath(
                        path = linePath,
                        color = AnatomyStriationColor,
                        style = Stroke(width = 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            // 5. Crisp leader lines to margin labels (drawn in screen coords for hairline sharpness)
            if (showLabels) {
                geometry.muscles.forEach { shape ->
                    val isSelected = selectedMuscle == shape.muscle
                    val stats = statsMap[shape.muscle]
                    val dotColor = if (isSelected) Color.White else muscleLevelColor(stats?.level ?: MuscleActivityLevel.UNTRAINED)
                    val anchorX = translateX + shape.anchor.x * scale
                    val anchorY = translateY + shape.anchor.y * scale
                    val labelCenterY = translateY + shape.labelY * scale
                    val edgeX = if (shape.labelOnLeft) (horizontalMarginPx - 4f) else (boxWidthPx - horizontalMarginPx + 4f)

                    drawLine(
                        color = if (isSelected) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.22f),
                        start = Offset(anchorX, anchorY),
                        end = Offset(edgeX, labelCenterY),
                        strokeWidth = if (isSelected) 2.2f else 1.1f
                    )
                    drawCircle(
                        color = dotColor,
                        radius = if (isSelected) 4.2f else 2.8f,
                        center = Offset(anchorX, anchorY)
                    )
                }
            }
        }

        // Interactive margin label chips (clickable!)
        if (showLabels) {
            geometry.muscles.forEach { shape ->
                val isSelected = selectedMuscle == shape.muscle
                val stats = statsMap[shape.muscle]
                val level = stats?.level ?: MuscleActivityLevel.UNTRAINED
                val chipColor = when {
                    isSelected -> GymRed
                    level == MuscleActivityLevel.FREQUENT -> GymRed.copy(alpha = 0.24f)
                    level == MuscleActivityLevel.RECENT -> MuscleRecentColor.copy(alpha = 0.22f)
                    else -> GymSurfaceHigh.copy(alpha = 0.85f)
                }
                val textColor = when {
                    isSelected -> Color.White
                    level != MuscleActivityLevel.UNTRAINED -> GymTextPrimary
                    else -> GymTextMuted
                }

                val labelCenterYPx = translateY + shape.labelY * scale
                val offsetY = (labelCenterYPx - with(density) { 14.dp.toPx() }).roundToInt()

                Box(
                    modifier = Modifier
                        .align(if (shape.labelOnLeft) Alignment.TopStart else Alignment.TopEnd)
                        .offset { IntOffset(0, offsetY) }
                        .heightIn(min = 28.dp)
                        .widthIn(max = with(density) { (horizontalMarginPx + 10f).toDp() })
                        .clip(RoundedCornerShape(8.dp))
                        .background(chipColor)
                        .clickable { onSelectMuscle(shape.muscle) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("anatomy_label_${shape.muscle.name}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = shape.muscle.shortLabelTr,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (isSelected || level != MuscleActivityLevel.UNTRAINED) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Subtle view badge at bottom center
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(GymSurfaceHigh.copy(alpha = 0.85f))
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            Text(
                text = if (side == BodyViewSide.FRONT) "ÖN GÖRÜNÜM" else "ARKA GÖRÜNÜM",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.sp,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = GymTextMuted
            )
        }
    }
}
