package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class AlarmPalette(
    val isLight: Boolean,
    val background: Color,
    val card: Color,
    val elevated: Color,
    val highest: Color,
    val outline: Color,
    val trackOff: Color,
    val accentPrimary: Color,
    val accentLight: Color,
    val accentGlow: Color,
    val accentContainer: Color,
    val accentContainerMuted: Color,
    val onAccentPrimary: Color,
    val switchThumbOff: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textDimDisabled: Color,
    val error: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val success: Color
)

// Pure AMOLED Black & Obsidian Surfaces (Dark Mode)
const val DefaultTextPrimaryHex = "#D0D0D0"
val DefaultTextPrimary = Color(0xFFD0D0D0)
val DefaultLightTextPrimary = Color(0xFF141820)

val DarkAlarmPalette = AlarmPalette(
    isLight = false,
    background = Color(0xFF000000),
    card = Color(0xFF121216),
    elevated = Color(0xFF1A1A22),
    highest = Color(0xFF22222D),
    outline = Color(0xFF262633),
    trackOff = Color(0xFF2E2E3B),
    accentPrimary = Color(0xFF2C405B),
    accentLight = Color(0xFF8BA7C9),
    accentGlow = Color(0xFF385275),
    accentContainer = Color(0xFF1D2A3D),
    accentContainerMuted = Color(0xFF131C29),
    onAccentPrimary = DefaultTextPrimary,
    switchThumbOff = DefaultTextPrimary.copy(alpha = 0.72f),
    textSecondary = Color(0xFFB4B4C6),
    textMuted = Color(0xFF68687A),
    textDimDisabled = Color(0xFF565666),
    error = Color(0xFFEF4444),
    errorContainer = Color(0xFF3A1618),
    onErrorContainer = Color(0xFFFCA5A5),
    success = Color(0xFF34D399)
)

// Crisp Slate-Tinted Surfaces (Temporary Light Mode)
val LightAlarmPalette = AlarmPalette(
    isLight = true,
    background = Color(0xFFF4F6FA),
    card = Color(0xFFFFFFFF),
    elevated = Color(0xFFEBF0F6),
    highest = Color(0xFFDFE6F0),
    outline = Color(0xFFD5DCE6),
    trackOff = Color(0xFFC5CEDB),
    accentPrimary = Color(0xFF2C405B),
    accentLight = Color(0xFF2C405B),
    accentGlow = Color(0xFF6B8BB3),
    accentContainer = Color(0xFFDDE6F2),
    accentContainerMuted = Color(0xFFEBF0F7),
    onAccentPrimary = Color(0xFFFFFFFF),
    switchThumbOff = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF475061),
    textMuted = Color(0xFF6B7587),
    textDimDisabled = Color(0xFF949DAD),
    error = Color(0xFFDC2626),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B),
    success = Color(0xFF059669)
)

val LocalAlarmPalette = compositionLocalOf { DarkAlarmPalette }
val LocalTextPrimary = compositionLocalOf { DefaultTextPrimary }

// Theme-reactive color accessors (backed by LocalAlarmPalette)
val AmoledBlack: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.background

val ObsidianCard: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.card

val ObsidianElevated: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.elevated

val ObsidianHighest: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.highest

val ObsidianOutline: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.outline

val ObsidianTrackOff: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.trackOff

// Signature Slate-Blue Accents (anchored at #2C405B)
val IndigoPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.accentPrimary

val IndigoLight: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.accentLight

val IndigoGlow: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.accentGlow

val IndigoContainer: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.accentContainer

val IndigoContainerMuted: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.accentContainerMuted

val OnIndigoPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.onAccentPrimary

val SwitchThumbOff: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.switchThumbOff

val TextPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalTextPrimary.current

val TextSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.textSecondary

val TextMuted: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.textMuted

val TextDimDisabled: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.textDimDisabled

// Status
val ErrorRed: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.error

val ErrorContainer: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.errorContainer

val SuccessTeal: Color
    @Composable @ReadOnlyComposable get() = LocalAlarmPalette.current.success

private val HEX_COLOR_REGEX = Regex("^#[0-9A-F]{6}$")

fun normalizeHexColor(raw: String): String? {
    val trimmed = raw.trim().uppercase()
    if (trimmed.isEmpty()) return null
    val withHash = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
    return withHash.takeIf { HEX_COLOR_REGEX.matches(it) }
}

fun parseHexColorOrDefault(
    hex: String,
    fallback: Color = DefaultTextPrimary
): Color {
    val normalized = normalizeHexColor(hex) ?: return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor(normalized))
    }.getOrDefault(fallback)
}
