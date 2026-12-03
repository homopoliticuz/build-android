package com.fingrad.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import com.fingrad.app.data.prefs.ThemeMode

private val LightColors = lightColorScheme(
    primary = Palette.Ink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9E9E6),
    onPrimaryContainer = Palette.Ink,
    secondary = Palette.Savings,
    onSecondary = Color.White,
    tertiary = Palette.Income,
    onTertiary = Color.White,
    error = Palette.Red,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFAF8),
    surfaceContainer = Color(0xFFF3F3F0),
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFE9E9E6),
    outline = LightOutline,
    outlineVariant = Color(0xFFEAEAE6),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF1F2F4),
    onPrimary = Color(0xFF111214),
    primaryContainer = Color(0xFF2C2E33),
    onPrimaryContainer = Color(0xFFF1F2F4),
    secondary = Color(0xFF6E9FDB),
    onSecondary = Color(0xFF0B1E35),
    tertiary = Color(0xFF4CC082),
    onTertiary = Color(0xFF062615),
    error = Color(0xFFEF6B6B),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF0B0C0E),
    surfaceContainerLow = Color(0xFF151618),
    surfaceContainer = Color(0xFF1D1E21),
    surfaceContainerHigh = Color(0xFF222326),
    surfaceContainerHighest = Color(0xFF2A2C30),
    outline = DarkOutline,
    outlineVariant = Color(0xFF2A2C30),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** True when the dark palette is active. */
val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
fun FinGradTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalDarkTheme provides dark) {
        val colors = if (dark) DarkColors else LightColors
        MaterialTheme(colorScheme = colors, typography = AppTypography, shapes = AppShapes) {
            // Text outside a Surface/Scaffold (e.g. onboarding) must follow the theme, not default to black.
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides colors.onBackground,
                content = content,
            )
        }
    }
}
