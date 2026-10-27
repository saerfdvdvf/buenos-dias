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
import com.despiertaya.app.ui.theme.FlashRed
import kotlinx.coroutines.delay

/** Steady deep red used when flashing is off or system animations are disabled. */
private val StaticRed = Color(0xFF3A0000)

/**
 * Alternates red and black at [hz] cycles per second. The frequency is clamped to
 * [Escalation.MAX_FLASH_HZ] here as a second safety net (WCAG 2.3.1: max 3 flashes/second).
 */
@Composable
fun FlashingBackground(enabled: Boolean, hz: Double, content: @Composable BoxScope.() -> Unit) {
    if (!enabled) {
        Box(Modifier.fillMaxSize().background(StaticRed), content = content)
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
        targetValue = if (red) FlashRed else Color.Black,
        animationSpec = tween(durationMillis = (halfPeriodMs / 2).toInt()),
        label = "flash",
    )
    Box(Modifier.fillMaxSize().background(color), content = content)
}
