package com.despiertaya.app.ui.theme

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * The user-chosen accent colour (clock digits, buttons, highlights), as ARGB ints. Pure Kotlin so it
 * is unit tested: any colour is lightened until it keeps WCAG 1.4.3 contrast (4.5:1) on every surface.
 */
object AccentColors {
    const val BACKGROUND = 0xFF0E0E10.toInt()

    /** The lightest surface accent text sits on. */
    const val CARD = 0xFF232327.toInt()

    const val DEFAULT = 0xFFFF5252.toInt()
    private const val MIN_CONTRAST = 4.5

    /** Red, orange, amber, lime, green, teal, sky, blue, violet, pink, white. */
    val PRESETS: List<Int> = listOf(
        DEFAULT, 0xFFFF8A3D, 0xFFFFC53D, 0xFFC6E85A, 0xFF4CD07D, 0xFF2ED3C6,
        0xFF4FC3F7, 0xFF7FA6FF, 0xFFB48CFF, 0xFFFF6FB5, 0xFFF2F2F3,
    ).map { it.toInt() }

    /** A vivid colour of [hue] (0–360), as light as needed to stay readable. */
    fun fromHue(hue: Float): Int = readable(hsl(hue, 0.9f, 0.55f))

    /** [color] made opaque and lightened (towards white, keeping its hue) until it is readable. */
    fun readable(color: Int): Int {
        var c = color or (0xFF shl 24)
        var step = 0
        while (contrast(c, CARD) < MIN_CONTRAST && step < 100) {
            c = mix(c, 0xFFFFFFFF.toInt(), 0.05f)
            step++
        }
        return c
    }

    /** Colour of the flashing ringing background: a deep shade of the accent. */
    fun flash(accent: Int): Int = mix(accent, 0xFF000000.toInt(), 0.35f)

    /** Static background when flashing is off: a very dark shade of the accent. */
    fun still(accent: Int): Int = mix(accent, 0xFF000000.toInt(), 0.78f)

    /** Selected chip background: the accent faintly tinted over the card. */
    fun container(accent: Int): Int = mix(CARD, accent, 0.18f)

    fun contrast(a: Int, b: Int): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    fun luminance(color: Int): Double {
        fun channel(shift: Int): Double {
            val v = (color shr shift and 0xFF) / 255.0
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    fun hue(color: Int): Float {
        val r = (color shr 16 and 0xFF) / 255f
        val g = (color shr 8 and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        val mx = max(r, max(g, b))
        val d = mx - min(r, min(g, b))
        if (d == 0f) return 0f
        val h = when (mx) {
            r -> ((g - b) / d) % 6f
            g -> (b - r) / d + 2f
            else -> (r - g) / d + 4f
        } * 60f
        return if (h < 0) h + 360f else h
    }

    private fun hsl(hue: Float, s: Float, l: Float): Int {
        val c = (1 - abs(2 * l - 1)) * s
        val hp = ((hue % 360f) + 360f) % 360f / 60f
        val x = c * (1 - abs(hp % 2 - 1))
        val (r, g, b) = when (hp.toInt()) {
            0 -> Triple(c, x, 0f)
            1 -> Triple(x, c, 0f)
            2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c)
            4 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val m = l - c / 2
        return argb((r + m) * 255, (g + m) * 255, (b + m) * 255)
    }

    private fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(shift: Int) = (a shr shift and 0xFF) * (1 - t) + (b shr shift and 0xFF) * t
        return argb(ch(16), ch(8), ch(0))
    }

    private fun argb(r: Float, g: Float, b: Float): Int =
        (0xFF shl 24) or (r.toInt().coerceIn(0, 255) shl 16) or (g.toInt().coerceIn(0, 255) shl 8) or b.toInt().coerceIn(0, 255)
}
