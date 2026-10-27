package com.despiertaya.app.ui.theme

import androidx.compose.ui.graphics.Color

// Contrast ratios against Background (#0E0E10) are documented in the README accessibility section.
val Background = Color(0xFF0E0E10)
val Surface = Color(0xFF18181B)
val SurfaceHigh = Color(0xFF232327)
/** Borders of interactive controls (switch off state, outlined buttons): ≥ 3:1 against every surface. */
val Outline = Color(0xFF75757E)

/** Decorative dividers only. */
val OutlineSubtle = Color(0xFF3A3A40)
val OnBackground = Color(0xFFF2F2F3)
val OnSurfaceMuted = Color(0xFFB4B4BB)

/** The single accent colour. Bright enough for text on the dark background (≈6:1). */
val Red = Color(0xFFFF5252)

/** Dark text used on top of [Red] fills (≈6.6:1). */
val OnRed = Color(0xFF140000)

/** Deep red used for the ringing screen flash. */
val FlashRed = Color(0xFFB00000)
val Success = Color(0xFF4CD07D)
