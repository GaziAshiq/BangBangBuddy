package com.drafteye.mlbb.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Minimal, deterministic seed-based scheme builder.
 *
 * Phase 0 placeholder: derives tonal variants by blending the seed toward pure
 * white / pure black. Later phases can swap this for Material's full HCT tonal
 * palette (via `dynamicColorScheme` on Android 12+ or a proper HCT library).
 */
internal fun darkColorsFromSeed(seed: Color): ColorScheme {
    val primary = seed.lighten(0.15f)
    val onPrimary = if (primary.luminance() > 0.5f) Color.Black else Color.White
    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = seed.darken(0.35f),
        onPrimaryContainer = seed.lighten(0.55f),
        secondary = seed.shift(hueShiftDegrees = 30f).lighten(0.1f),
        background = Color(0xFF0B1220),
        onBackground = Color(0xFFE6EBF5),
        surface = Color(0xFF111A2C),
        onSurface = Color(0xFFE6EBF5),
        surfaceVariant = Color(0xFF1C2740),
        onSurfaceVariant = Color(0xFFB8C2D6),
    )
}

internal fun lightColorsFromSeed(seed: Color): ColorScheme {
    val primary = seed.darken(0.1f)
    val onPrimary = if (primary.luminance() > 0.5f) Color.Black else Color.White
    return lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = seed.lighten(0.6f),
        onPrimaryContainer = seed.darken(0.55f),
        secondary = seed.shift(hueShiftDegrees = 30f).darken(0.1f),
        background = Color(0xFFFBFCFE),
        onBackground = Color(0xFF0B1220),
        surface = Color.White,
        onSurface = Color(0xFF0B1220),
    )
}

private fun Color.lighten(fraction: Float): Color = blend(Color.White, fraction)

private fun Color.darken(fraction: Float): Color = blend(Color.Black, fraction)

private fun Color.blend(other: Color, fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return Color(
        red = red + (other.red - red) * f,
        green = green + (other.green - green) * f,
        blue = blue + (other.blue - blue) * f,
        alpha = alpha,
    )
}

// Rough hue shift in RGB space. Good enough for a Phase 0 secondary accent.
private fun Color.shift(hueShiftDegrees: Float): Color {
    val t = (hueShiftDegrees / 360f).coerceIn(0f, 1f)
    return Color(
        red = ((green + blue) / 2f) * t + red * (1 - t),
        green = ((red + blue) / 2f) * t + green * (1 - t),
        blue = ((red + green) / 2f) * t + blue * (1 - t),
        alpha = alpha,
    )
}
