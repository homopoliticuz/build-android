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
    primary = Palette.Blue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE6FF),
    onPrimaryContainer = Color(0xFF0A2A8A),
    secondary = Palette.Orange,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE3CC),
    onSecondaryContainer = Color(0xFF5A2600),
    tertiary = Palette.Teal,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC8F5EC),
    onTertiaryContainer = Color(0xFF00382F),
    error = Palette.Red,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7FAFF),
    surfaceContainer = Color(0xFFF1F6FF),
    surfaceContainerHigh = Color(0xFFEAF1FE),
    surfaceContainerHighest = Color(0xFFE2EBFC),
    outline = LightOutline,
    outlineVariant = Color(0xFFDCE5F6),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6E95FF),
    onPrimary = Color(0xFF001A66),
    primaryContainer = Color(0xFF243B8F),
    onPrimaryContainer = Color(0xFFDDE6FF),
    secondary = Color(0xFFFF9A3D),
    onSecondary = Color(0xFF3A1700),
    secondaryContainer = Color(0xFF5C2D00),
    onSecondaryContainer = Color(0xFFFFE3CC),
    tertiary = Color(0xFF3FE0C5),
    onTertiary = Color(0xFF00382F),
    error = Color(0xFFFF6B78),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF0B1020),
    surfaceContainerLow = Color(0xFF141C32),
    surfaceContainer = Color(0xFF1A2340),
    surfaceContainerHigh = Color(0xFF212B4A),
    surfaceContainerHighest = Color(0xFF283356),
    outline = DarkOutline,
    outlineVariant = Color(0xFF2A3558),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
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
