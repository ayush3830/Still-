package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light Mode — Warm Cream Paper
val CreamPaperBackground = Color(0xFFFAF6EA)
val CreamInkPrimary = Color(0xFF22211E)
val CreamInkMuted = Color(0xFF8C877B)
val CreamHairline = Color(0x1A22211E) // 10% charcoal
val CreamPressWash = Color(0x0D22211E) // 5% charcoal
val CreamScrim = Color(0x3D22211E) // 24% charcoal

// Dark Mode — True AMOLED Pure Black
val AmoledBackground = Color(0xFF000000)
val AmoledInkPrimary = Color(0xFFE6E6E6)
val AmoledInkMuted = Color(0xFF555555)
val AmoledHairline = Color(0x26E6E6E6) // 15% soft white
val AmoledPressWash = Color(0x14E6E6E6) // 8% soft white
val AmoledScrim = Color(0x8A000000) // 54% pure black

@Immutable
data class StillColorPalette(
    val background: Color,
    val inkPrimary: Color,
    val inkMuted: Color,
    val hairline: Color,
    val pressWash: Color,
    val scrim: Color,
    val isDark: Boolean,
)

val LightStillPalette = StillColorPalette(
    background = CreamPaperBackground,
    inkPrimary = CreamInkPrimary,
    inkMuted = CreamInkMuted,
    hairline = CreamHairline,
    pressWash = CreamPressWash,
    scrim = CreamScrim,
    isDark = false,
)

val DarkStillPalette = StillColorPalette(
    background = AmoledBackground,
    inkPrimary = AmoledInkPrimary,
    inkMuted = AmoledInkMuted,
    hairline = AmoledHairline,
    pressWash = AmoledPressWash,
    scrim = AmoledScrim,
    isDark = true,
)
