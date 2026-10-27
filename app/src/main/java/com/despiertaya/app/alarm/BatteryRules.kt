package com.despiertaya.app.alarm

import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

/** When to remind the user to plug in the phone. Pure logic. */
object BatteryRules {
    const val LOW_PERCENT = 20
    private val WINDOW: Duration = Duration.ofHours(12)
    private const val EVENING_FROM_HOUR = 20

    /** Two cheap checks per evening instead of constant polling. */
    private val CHECK_TIMES = listOf(LocalTime.of(21, 0), LocalTime.of(23, 0))

    fun shouldWarn(
        percent: Int,
        charging: Boolean,
        now: LocalDateTime,
        nextAlarm: LocalDateTime?,
        warnedToday: Boolean,
    ): Boolean {
        if (warnedToday || charging || percent >= LOW_PERCENT) return false
        if (now.hour < EVENING_FROM_HOUR) return false
        if (nextAlarm == null || nextAlarm.isBefore(now)) return false
        return Duration.between(now, nextAlarm) <= WINDOW
    }

    fun nextCheck(now: LocalDateTime): LocalDateTime {
        val today = now.toLocalDate()
        return CHECK_TIMES.map { today.atTime(it) }.firstOrNull { it.isAfter(now) }
            ?: today.plusDays(1).atTime(CHECK_TIMES.first())
    }
}
