package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AmoledIndigoColorScheme = darkColorScheme(
    primary = IndigoPrimary,
    onPrimary = TextPrimary,
    primaryContainer = IndigoContainer,
    onPrimaryContainer = IndigoLight,
    secondary = IndigoLight,
    onSecondary = AmoledBlack,
    secondaryContainer = IndigoContainerMuted,
    onSecondaryContainer = IndigoLight,
    tertiary = IndigoGlow,
    onTertiary = TextPrimary,
    background = AmoledBlack,
    onBackground = TextPrimary,
    surface = AmoledBlack,
    onSurface = TextPrimary,
    inverseSurface = TextPrimary,
    inverseOnSurface = AmoledBlack,
    inversePrimary = IndigoPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = ObsidianCard,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = ObsidianHighest,
    outline = ObsidianTrackOff,
    outlineVariant = ObsidianOutline,
    error = ErrorRed,
    onError = TextPrimary,
    errorContainer = ErrorContainer,
    onErrorContainer = Color(0xFFFCA5A5)
)

private val AlarmShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AmoledAlarmTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AmoledIndigoColorScheme,
        typography = AlarmTypography,
        shapes = AlarmShapes,
        content = content
    )
}
