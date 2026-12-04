package com.despiertaya.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** The accent colour chosen in Settings → Appearance (clock digits, buttons, highlights). */
val LocalAccent = staticCompositionLocalOf { Color(AccentColors.DEFAULT) }

private fun colors(accent: Color) = darkColorScheme(
    primary = accent,
    onPrimary = Background,
    primaryContainer = accent,
    onPrimaryContainer = Background,
    secondary = OnSurfaceMuted,
    onSecondary = Background,
    secondaryContainer = SurfaceHigh,
    onSecondaryContainer = OnBackground,
    tertiary = accent,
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
    // Errors stay red whatever the accent.
    error = Red,
    onError = OnRed,
)

/** Dark-only theme: the app is always dark, by design. The accent follows the user's choice. */
@Composable
fun DespiertaYaTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val flow = remember { AccentStore.flow(context) }
    val accentArgb by flow.collectAsState()
    val accent = Color(accentArgb)
    val scheme = remember(accentArgb) { colors(accent) }
    CompositionLocalProvider(LocalAccent provides accent) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
    }
}
