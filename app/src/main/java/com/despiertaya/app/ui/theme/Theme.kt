package com.despiertaya.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColors = darkColorScheme(
    primary = Red,
    onPrimary = OnRed,
    primaryContainer = Red,
    onPrimaryContainer = OnRed,
    secondary = OnSurfaceMuted,
    onSecondary = Background,
    secondaryContainer = SurfaceHigh,
    onSecondaryContainer = OnBackground,
    tertiary = Red,
    background = Background,
    onBackground = OnBackground,
    surface = Background,
    onSurface = OnBackground,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = OnSurfaceMuted,
    surfaceContainerLowest = Background,
    surfaceContainerLow = Surface,
    surfaceContainer = Surface,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHigh,
    outline = Outline,
    outlineVariant = OutlineSubtle,
    error = Red,
    onError = OnRed,
)

/** Dark-only theme: the app is always dark, by design. */
@Composable
fun DespiertaYaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, typography = AppTypography, content = content)
}
