package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AlarmShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AmoledAlarmTheme(
    foregroundColorHex: String = DefaultTextPrimaryHex,
    content: @Composable () -> Unit
) {
    val primaryTextColor = remember(foregroundColorHex) {
        parseHexColorOrDefault(foregroundColorHex)
    }
    val colorScheme = remember(primaryTextColor) {
        darkColorScheme(
            primary = IndigoPrimary,
            onPrimary = primaryTextColor,
            primaryContainer = IndigoContainer,
            onPrimaryContainer = IndigoLight,
            secondary = IndigoLight,
            onSecondary = AmoledBlack,
            secondaryContainer = IndigoContainerMuted,
            onSecondaryContainer = IndigoLight,
            tertiary = IndigoGlow,
            onTertiary = primaryTextColor,
            background = AmoledBlack,
            onBackground = primaryTextColor,
            surface = AmoledBlack,
            onSurface = primaryTextColor,
            inverseSurface = primaryTextColor,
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
            onError = primaryTextColor,
            errorContainer = ErrorContainer,
            onErrorContainer = Color(0xFFFCA5A5)
        )
    }

    CompositionLocalProvider(LocalTextPrimary provides primaryTextColor) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AlarmTypography,
            shapes = AlarmShapes,
            content = content
        )
    }
}
