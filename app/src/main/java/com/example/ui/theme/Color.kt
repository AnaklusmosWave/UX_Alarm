package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

// Pure AMOLED Black & Obsidian Surfaces
val AmoledBlack = Color(0xFF000000)
val ObsidianCard = Color(0xFF121216)
val ObsidianElevated = Color(0xFF1A1A22)
val ObsidianHighest = Color(0xFF22222D)
val ObsidianOutline = Color(0xFF262633)
val ObsidianTrackOff = Color(0xFF2E2E3B)

// Signature Slate-Blue Accents (anchored at #2C405B)
val IndigoPrimary = Color(0xFF2C405B)
val IndigoLight = Color(0xFF8BA7C9)
val IndigoGlow = Color(0xFF385275)
val IndigoContainer = Color(0xFF1D2A3D)
val IndigoContainerMuted = Color(0xFF131C29)

// Customizable Primary Text / Foreground Color (defaults to #D0D0D0)
const val DefaultTextPrimaryHex = "#D0D0D0"
val DefaultTextPrimary = Color(0xFFD0D0D0)
val LocalTextPrimary = compositionLocalOf { DefaultTextPrimary }

val TextPrimary: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTextPrimary.current

val TextSecondary = Color(0xFFB4B4C6)
val TextMuted = Color(0xFF68687A)
val TextDimDisabled = Color(0xFF565666)

// Status
val ErrorRed = Color(0xFFEF4444)
val ErrorContainer = Color(0xFF3A1618)
val SuccessTeal = Color(0xFF34D399)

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
