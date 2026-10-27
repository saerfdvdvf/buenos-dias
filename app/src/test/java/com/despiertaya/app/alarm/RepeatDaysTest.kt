package com.despiertaya.app.alarm

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek

class RepeatDaysTest {

    @Test
    fun emptyMaskIsOneShot() {
        assertEquals(emptySet<DayOfWeek>(), RepeatDays.fromMask(0))
    }

    @Test
    fun maskRoundTripsEverySubsetOfDays() {
        for (mask in 0 until 128) {
            assertEquals(mask, RepeatDays.toMask(RepeatDays.fromMask(mask)))
        }
    }

    @Test
    fun mondayIsBitZeroAndSundayIsBitSix() {
        assertEquals(1, RepeatDays.toMask(setOf(DayOfWeek.MONDAY)))
        assertEquals(64, RepeatDays.toMask(setOf(DayOfWeek.SUNDAY)))
    }

    @Test
    fun weekdaysAndWeekendPresets() {
        assertEquals(0b0011111, RepeatDays.WEEKDAYS)
        assertEquals(0b1100000, RepeatDays.WEEKEND)
        assertEquals(0b1111111, RepeatDays.EVERY_DAY)
    }
}
