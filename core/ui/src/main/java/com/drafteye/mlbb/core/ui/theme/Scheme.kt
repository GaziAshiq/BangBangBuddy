package com.drafteye.mlbb.core.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

internal val CyberDarkColors = darkColorScheme(
    primary = CyberCyan,
    onPrimary = CyberCyanDark,
    primaryContainer = CyberCyanContainer,
    onPrimaryContainer = CyberCyanFixed,
    secondary = CyberCrimson,
    onSecondary = Color.White,
    secondaryContainer = CyberCrimsonDark,
    onSecondaryContainer = CyberCrimsonLight,
    tertiary = CyberGold,
    onTertiary = CyberGoldDark,
    tertiaryContainer = CyberGoldContainer,
    onTertiaryContainer = Color(0xFFFFDEA8),
    background = CyberBackground,
    onBackground = CyberTextPrimary,
    surface = CyberSurfaceLow,
    onSurface = CyberTextPrimary,
    surfaceVariant = CyberSurfaceHigh,
    onSurfaceVariant = CyberTextMuted,
    outline = CyberOutline,
    outlineVariant = CyberNeonTrace,
)
