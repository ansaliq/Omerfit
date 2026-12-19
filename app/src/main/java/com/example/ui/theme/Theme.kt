package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GymDarkColorScheme = darkColorScheme(
    primary = GymRed,
    onPrimary = GymTextPrimary,
    primaryContainer = GymRedContainer,
    onPrimaryContainer = GymOnRedContainer,
    secondary = GymRedLight,
    onSecondary = GymBlack,
    secondaryContainer = GymSurfaceHighest,
    onSecondaryContainer = GymTextPrimary,
    tertiary = GymSuccess,
    onTertiary = GymBlack,
    tertiaryContainer = GymSuccessContainer,
    onTertiaryContainer = GymSuccess,
    background = GymBlack,
    onBackground = GymTextPrimary,
    surface = GymSurface,
    onSurface = GymTextPrimary,
    surfaceVariant = GymSurfaceHigh,
    onSurfaceVariant = GymTextSecondary,
    surfaceContainerLowest = GymSurfaceLowest,
    surfaceContainerLow = GymSurfaceLow,
    surfaceContainer = GymSurface,
    surfaceContainerHigh = GymSurfaceHigh,
    surfaceContainerHighest = GymSurfaceHighest,
    outline = GymOutline,
    outlineVariant = GymOutlineVariant,
    error = GymRedLight,
    onError = GymBlack,
    errorContainer = GymRedContainer,
    onErrorContainer = GymOnRedContainer
)

val GymShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun GymTrackerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GymDarkColorScheme,
        typography = GymTypography,
        shapes = GymShapes,
        content = content
    )
}
