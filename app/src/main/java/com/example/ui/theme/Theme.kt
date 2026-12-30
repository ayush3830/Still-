package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val StillLightColorScheme = lightColorScheme(
    primary = CreamInkPrimary,
    onPrimary = CreamPaperBackground,
    secondary = CreamInkMuted,
    onSecondary = CreamPaperBackground,
    background = CreamPaperBackground,
    onBackground = CreamInkPrimary,
    surface = CreamPaperBackground,
    onSurface = CreamInkPrimary,
    surfaceVariant = CreamPaperBackground,
    onSurfaceVariant = CreamInkMuted,
    outline = CreamHairline,
    outlineVariant = CreamHairline,
)

private val StillDarkColorScheme = darkColorScheme(
    primary = AmoledInkPrimary,
    onPrimary = AmoledBackground,
    secondary = AmoledInkMuted,
    onSecondary = AmoledBackground,
    background = AmoledBackground,
    onBackground = AmoledInkPrimary,
    surface = AmoledBackground,
    onSurface = AmoledInkPrimary,
    surfaceVariant = AmoledBackground,
    onSurfaceVariant = AmoledInkMuted,
    outline = AmoledHairline,
    outlineVariant = AmoledHairline,
)

val LocalStillColors = staticCompositionLocalOf { LightStillPalette }

object StillThemeDefaults {
    val colors: StillColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalStillColors.current
}

@Composable
fun StillTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val stillPalette = if (darkTheme) DarkStillPalette else LightStillPalette
    val colorScheme = if (darkTheme) StillDarkColorScheme else StillLightColorScheme

    CompositionLocalProvider(LocalStillColors provides stillPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StillTypography,
            content = content,
        )
    }
}
