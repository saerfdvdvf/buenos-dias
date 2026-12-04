package com.despiertaya.app.ui.ringing

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.despiertaya.app.alarm.Escalation
import androidx.compose.ui.graphics.toArgb
import com.despiertaya.app.ui.theme.AccentColors
import com.despiertaya.app.ui.theme.LocalAccent
import kotlinx.coroutines.delay

/**
 * Alternates the accent shade and black at [hz] cycles per second. The frequency is clamped to
 * [Escalation.MAX_FLASH_HZ] here as a second safety net (WCAG 2.3.1: max 3 flashes/second).
 */
@Composable
fun FlashingBackground(enabled: Boolean, hz: Double, content: @Composable BoxScope.() -> Unit) {
    // A deep and a very dark shade of the user's accent colour (red by default).
    val accent = LocalAccent.current.toArgb()
    val flashColor = remember(accent) { Color(AccentColors.flash(accent)) }
    if (!enabled) {
        Box(Modifier.fillMaxSize().background(Color(AccentColors.still(accent))), content = content)
        return
    }
    val safeHz = hz.coerceIn(0.5, Escalation.MAX_FLASH_HZ)
    val halfPeriodMs = (500.0 / safeHz).toLong()
    var red by remember { mutableStateOf(false) }
    LaunchedEffect(halfPeriodMs) {
        while (true) {
            delay(halfPeriodMs)
            red = !red
        }
    }
    val color by animateColorAsState(
        targetValue = if (red) flashColor else Color.Black,
        animationSpec = tween(durationMillis = (halfPeriodMs / 2).toInt()),
        label = "flash",
    )
    Box(Modifier.fillMaxSize().background(color), content = content)
}
