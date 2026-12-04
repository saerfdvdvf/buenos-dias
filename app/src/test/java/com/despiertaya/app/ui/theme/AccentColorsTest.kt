package com.despiertaya.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentColorsTest {
    private val darkest = AccentColors.CARD

    @Test
    fun everyPresetIsReadableOnEverySurface() {
        for (preset in AccentColors.PRESETS) {
            assertTrue("$preset on card", AccentColors.contrast(preset, darkest) >= 4.5)
            assertTrue("$preset on background", AccentColors.contrast(preset, AccentColors.BACKGROUND) >= 4.5)
        }
    }

    @Test
    fun defaultIsTheOriginalRed() = assertEquals(0xFFFF5252.toInt(), AccentColors.DEFAULT)

    @Test
    fun darkColorsAreLightenedUntilReadable() {
        val navy = 0xFF0A1A60.toInt()
        val fixed = AccentColors.readable(navy)
        assertTrue(AccentColors.contrast(fixed, darkest) >= 4.5)
        // Still blue: blue channel dominates.
        assertTrue((fixed and 0xFF) > (fixed shr 16 and 0xFF))
    }

    @Test
    fun readableColorsAreKept() = assertEquals(0xFFFF5252.toInt(), AccentColors.readable(0xFFFF5252.toInt()))

    @Test
    fun everyHueOfTheSliderIsReadable() {
        for (hue in 0 until 360 step 5) {
            assertTrue("hue $hue", AccentColors.contrast(AccentColors.fromHue(hue.toFloat()), darkest) >= 4.5)
        }
    }

    @Test
    fun transparentInputBecomesOpaque() {
        assertEquals(0xFF, AccentColors.readable(0x00FF5252) ushr 24)
    }

    @Test
    fun flashColorsAreDarkerThanTheAccent() {
        val accent = AccentColors.DEFAULT
        assertTrue(AccentColors.luminance(AccentColors.flash(accent)) < AccentColors.luminance(accent))
        assertTrue(AccentColors.luminance(AccentColors.still(accent)) < AccentColors.luminance(AccentColors.flash(accent)))
    }

    @Test
    fun hueOfPureColors() {
        assertEquals(0f, AccentColors.hue(0xFFFF0000.toInt()), 0.5f)
        assertEquals(120f, AccentColors.hue(0xFF00FF00.toInt()), 0.5f)
        assertEquals(240f, AccentColors.hue(0xFF0000FF.toInt()), 0.5f)
    }
}
