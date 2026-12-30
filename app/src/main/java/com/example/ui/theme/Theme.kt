package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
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
private fun animateThemeColor(
    target: Color,
    durationMs: Int,
    label: String
): Color {
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = tween(
            durationMillis = durationMs,
            easing = FastOutSlowInEasing
        ),
        label = label
    )
    return animated
}

@Composable
fun AmoledAlarmTheme(
    foregroundColorHex: String = DefaultTextPrimaryHex,
    isLightMode: Boolean = false,
    transitionDurationMs: Int = 1000,
    content: @Composable () -> Unit
) {
    val customDarkTextColor = remember(foregroundColorHex) {
        parseHexColorOrDefault(foregroundColorHex)
    }
    val targetPalette = remember(isLightMode, customDarkTextColor) {
        if (isLightMode) {
            LightAlarmPalette
        } else {
            DarkAlarmPalette.copy(
                onAccentPrimary = customDarkTextColor,
                switchThumbOff = customDarkTextColor.copy(alpha = 0.72f)
            )
        }
    }
    val targetPrimaryTextColor = if (isLightMode) DefaultLightTextPrimary else customDarkTextColor
    val safeDurationMs = transitionDurationMs.coerceIn(0, 3000)

    val primaryTextColor = animateThemeColor(targetPrimaryTextColor, safeDurationMs, "theme_text_primary")
    val palette = AlarmPalette(
        isLight = targetPalette.isLight,
        background = animateThemeColor(targetPalette.background, safeDurationMs, "theme_bg"),
        card = animateThemeColor(targetPalette.card, safeDurationMs, "theme_card"),
        elevated = animateThemeColor(targetPalette.elevated, safeDurationMs, "theme_elevated"),
        highest = animateThemeColor(targetPalette.highest, safeDurationMs, "theme_highest"),
        outline = animateThemeColor(targetPalette.outline, safeDurationMs, "theme_outline"),
        trackOff = animateThemeColor(targetPalette.trackOff, safeDurationMs, "theme_track_off"),
        accentPrimary = animateThemeColor(targetPalette.accentPrimary, safeDurationMs, "theme_accent_primary"),
        accentLight = animateThemeColor(targetPalette.accentLight, safeDurationMs, "theme_accent_light"),
        accentGlow = animateThemeColor(targetPalette.accentGlow, safeDurationMs, "theme_accent_glow"),
        accentContainer = animateThemeColor(targetPalette.accentContainer, safeDurationMs, "theme_accent_container"),
        accentContainerMuted = animateThemeColor(targetPalette.accentContainerMuted, safeDurationMs, "theme_accent_container_muted"),
        onAccentPrimary = animateThemeColor(targetPalette.onAccentPrimary, safeDurationMs, "theme_on_accent_primary"),
        switchThumbOff = animateThemeColor(targetPalette.switchThumbOff, safeDurationMs, "theme_switch_thumb_off"),
        textSecondary = animateThemeColor(targetPalette.textSecondary, safeDurationMs, "theme_text_secondary"),
        textMuted = animateThemeColor(targetPalette.textMuted, safeDurationMs, "theme_text_muted"),
        textDimDisabled = animateThemeColor(targetPalette.textDimDisabled, safeDurationMs, "theme_text_dim_disabled"),
        error = animateThemeColor(targetPalette.error, safeDurationMs, "theme_error"),
        errorContainer = animateThemeColor(targetPalette.errorContainer, safeDurationMs, "theme_error_container"),
        onErrorContainer = animateThemeColor(targetPalette.onErrorContainer, safeDurationMs, "theme_on_error_container"),
        success = animateThemeColor(targetPalette.success, safeDurationMs, "theme_success")
    )

    val colorScheme = if (palette.isLight) {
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
