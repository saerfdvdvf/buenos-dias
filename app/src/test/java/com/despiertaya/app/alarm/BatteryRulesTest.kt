package com.despiertaya.app.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class BatteryRulesTest {

    private val evening = LocalDateTime.of(2026, 10, 27, 21, 0)
    private val alarmTomorrow = LocalDateTime.of(2026, 10, 28, 7, 0)

    private fun warn(
        percent: Int = 15,
        charging: Boolean = false,
        now: LocalDateTime = evening,
        nextAlarm: LocalDateTime? = alarmTomorrow,
        warnedToday: Boolean = false,
    ) = BatteryRules.shouldWarn(percent, charging, now, nextAlarm, warnedToday)

    @Test
    fun warnsInTheEveningWithLowBatteryAndAnAlarmSoon() {
        assertTrue(warn())
    }

    @Test
    fun noWarningAtTwentyPercentOrMore() {
        assertFalse(warn(percent = 20))
        assertTrue(warn(percent = 19))
    }

    @Test
    fun noWarningWhileCharging() {
        assertFalse(warn(charging = true))
    }

    @Test
    fun noWarningWithoutAnAlarmInTheNextTwelveHours() {
        assertFalse(warn(nextAlarm = null))
        assertFalse(warn(nextAlarm = evening.plusHours(13)))
        assertTrue(warn(nextAlarm = evening.plusHours(12)))
    }

    @Test
    fun noWarningOutsideTheEvening() {
        assertFalse(warn(now = LocalDateTime.of(2026, 10, 27, 15, 0)))
        assertTrue(warn(now = LocalDateTime.of(2026, 10, 27, 20, 0)))
        assertTrue(warn(now = LocalDateTime.of(2026, 10, 27, 23, 59)))
    }

    @Test
    fun onlyOneWarningPerDay() {
        assertFalse(warn(warnedToday = true))
    }

    @Test
    fun nextCheckIsAtNineOrElevenPm() {
        assertEquals(LocalDateTime.of(2026, 10, 27, 21, 0), BatteryRules.nextCheck(LocalDateTime.of(2026, 10, 27, 8, 0)))
        assertEquals(LocalDateTime.of(2026, 10, 27, 23, 0), BatteryRules.nextCheck(LocalDateTime.of(2026, 10, 27, 21, 0)))
        assertEquals(LocalDateTime.of(2026, 10, 28, 21, 0), BatteryRules.nextCheck(LocalDateTime.of(2026, 10, 27, 23, 30)))
    }
}
