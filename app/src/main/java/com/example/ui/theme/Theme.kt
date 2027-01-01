package com.example.ui.theme

import androidx.compose.animation.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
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
    snapKey: Int
): Color {
    val animatable = remember { Animatable(target) }
    val lastSnapKey = remember { mutableIntStateOf(snapKey) }
    val needsSnap = lastSnapKey.intValue != snapKey || durationMs <= 0
    LaunchedEffect(target, snapKey, durationMs) {
        if (needsSnap) {
            lastSnapKey.intValue = snapKey
            animatable.snapTo(target)
        } else {
            animatable.animateTo(
                targetValue = target,
                animationSpec = tween(
                    durationMillis = durationMs,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }
    return if (needsSnap) target else animatable.value
}

@Composable
fun AmoledAlarmTheme(
    foregroundColorHex: String = DefaultTextPrimaryHex,
    isLightMode: Boolean = false,
    transitionDurationMs: Int = 1000,
    snapKey: Int = 0,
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

    val primaryTextColor = animateThemeColor(targetPrimaryTextColor, safeDurationMs, snapKey)
    val palette = AlarmPalette(
        isLight = targetPalette.isLight,
        background = animateThemeColor(targetPalette.background, safeDurationMs, snapKey),
        card = animateThemeColor(targetPalette.card, safeDurationMs, snapKey),
        elevated = animateThemeColor(targetPalette.elevated, safeDurationMs, snapKey),
        highest = animateThemeColor(targetPalette.highest, safeDurationMs, snapKey),
        outline = animateThemeColor(targetPalette.outline, safeDurationMs, snapKey),
        trackOff = animateThemeColor(targetPalette.trackOff, safeDurationMs, snapKey),
        accentPrimary = animateThemeColor(targetPalette.accentPrimary, safeDurationMs, snapKey),
        accentLight = animateThemeColor(targetPalette.accentLight, safeDurationMs, snapKey),
        accentGlow = animateThemeColor(targetPalette.accentGlow, safeDurationMs, snapKey),
        accentContainer = animateThemeColor(targetPalette.accentContainer, safeDurationMs, snapKey),
        accentContainerMuted = animateThemeColor(targetPalette.accentContainerMuted, safeDurationMs, snapKey),
        onAccentPrimary = animateThemeColor(targetPalette.onAccentPrimary, safeDurationMs, snapKey),
        switchThumbOff = animateThemeColor(targetPalette.switchThumbOff, safeDurationMs, snapKey),
        textSecondary = animateThemeColor(targetPalette.textSecondary, safeDurationMs, snapKey),
        textMuted = animateThemeColor(targetPalette.textMuted, safeDurationMs, snapKey),
        textDimDisabled = animateThemeColor(targetPalette.textDimDisabled, safeDurationMs, snapKey),
        error = animateThemeColor(targetPalette.error, safeDurationMs, snapKey),
        errorContainer = animateThemeColor(targetPalette.errorContainer, safeDurationMs, snapKey),
        onErrorContainer = animateThemeColor(targetPalette.onErrorContainer, safeDurationMs, snapKey),
        success = animateThemeColor(targetPalette.success, safeDurationMs, snapKey)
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
