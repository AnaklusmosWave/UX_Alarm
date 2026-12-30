package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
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
    isLightMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val customDarkTextColor = remember(foregroundColorHex) {
        parseHexColorOrDefault(foregroundColorHex)
    }
    val palette = remember(isLightMode, customDarkTextColor) {
        if (isLightMode) {
            LightAlarmPalette
        } else {
            DarkAlarmPalette.copy(
                onAccentPrimary = customDarkTextColor,
                switchThumbOff = customDarkTextColor.copy(alpha = 0.72f)
            )
        }
    }
    val primaryTextColor = if (isLightMode) DefaultLightTextPrimary else customDarkTextColor
    val colorScheme = remember(palette, primaryTextColor) {
        if (palette.isLight) {
            lightColorScheme(
                primary = palette.accentPrimary,
                onPrimary = palette.onAccentPrimary,
                primaryContainer = palette.accentContainer,
                onPrimaryContainer = palette.accentLight,
                secondary = palette.accentLight,
                onSecondary = palette.onAccentPrimary,
                secondaryContainer = palette.accentContainerMuted,
                onSecondaryContainer = palette.accentLight,
                tertiary = palette.accentGlow,
                onTertiary = palette.onAccentPrimary,
                background = palette.background,
                onBackground = primaryTextColor,
                surface = palette.background,
                onSurface = primaryTextColor,
                inverseSurface = primaryTextColor,
                inverseOnSurface = palette.background,
                inversePrimary = palette.accentLight,
                surfaceVariant = palette.elevated,
                onSurfaceVariant = palette.textMuted,
                surfaceContainerLowest = palette.card,
                surfaceContainerLow = palette.card,
                surfaceContainer = palette.card,
                surfaceContainerHigh = palette.elevated,
                surfaceContainerHighest = palette.highest,
                outline = palette.trackOff,
                outlineVariant = palette.outline,
                error = palette.error,
                onError = palette.onAccentPrimary,
                errorContainer = palette.errorContainer,
                onErrorContainer = palette.onErrorContainer
            )
        } else {
            darkColorScheme(
                primary = palette.accentPrimary,
                onPrimary = primaryTextColor,
                primaryContainer = palette.accentContainer,
                onPrimaryContainer = palette.accentLight,
                secondary = palette.accentLight,
                onSecondary = palette.background,
                secondaryContainer = palette.accentContainerMuted,
                onSecondaryContainer = palette.accentLight,
                tertiary = palette.accentGlow,
                onTertiary = primaryTextColor,
                background = palette.background,
                onBackground = primaryTextColor,
                surface = palette.background,
                onSurface = primaryTextColor,
                inverseSurface = primaryTextColor,
                inverseOnSurface = palette.background,
                inversePrimary = palette.accentPrimary,
                surfaceVariant = palette.elevated,
                onSurfaceVariant = palette.textMuted,
                surfaceContainerLowest = palette.background,
                surfaceContainerLow = palette.card,
                surfaceContainer = palette.card,
                surfaceContainerHigh = palette.elevated,
                surfaceContainerHighest = palette.highest,
                outline = palette.trackOff,
                outlineVariant = palette.outline,
                error = palette.error,
                onError = primaryTextColor,
                errorContainer = palette.errorContainer,
                onErrorContainer = palette.onErrorContainer
            )
        }
    }

    CompositionLocalProvider(
        LocalAlarmPalette provides palette,
        LocalTextPrimary provides primaryTextColor
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AlarmTypography,
            shapes = AlarmShapes,
            content = content
        )
    }
}
