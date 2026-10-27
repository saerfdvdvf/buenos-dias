package com.despiertaya.app.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class NextTriggerCalculatorTest {

    private val madrid = ZoneId.of("Europe/Madrid")
    private val newYork = ZoneId.of("America/New_York")
    private val weekdays = setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)

    private fun at(text: String, zone: ZoneId = madrid) = ZonedDateTime.of(LocalDateTime.parse(text), zone)

    private fun next(
        hour: Int, minute: Int, days: Set<DayOfWeek>, now: ZonedDateTime, skipHolidays: Boolean = false,
    ) = NextTriggerCalculator.next(hour, minute, days, skipHolidays, now)!!

    @Test
    fun oneShotLaterTodayRingsToday() {
        assertEquals(at("2026-10-27T08:30"), next(8, 30, emptySet(), at("2026-10-27T07:00")).at)
    }

    @Test
    fun oneShotAlreadyPassedRingsTomorrow() {
        assertEquals(at("2026-10-28T08:30"), next(8, 30, emptySet(), at("2026-10-27T09:00")).at)
    }

    @Test
    fun sameMinuteAsNowGoesToTomorrow() {
        assertEquals(at("2026-10-28T08:30"), next(8, 30, emptySet(), at("2026-10-27T08:30")).at)
        assertEquals(at("2026-10-27T08:30"), next(8, 30, emptySet(), at("2026-10-27T08:29:59")).at)
    }

    @Test
    fun weekdayRepeatSkipsTheWeekend() {
        // Friday 2026-10-30 after the alarm time -> Monday 2026-11-02.
        assertEquals(at("2026-11-02T07:00"), next(7, 0, weekdays, at("2026-10-30T09:00")).at)
    }

    @Test
    fun holidayIsSkippedAndReported() {
        // Tuesday 2026-12-08 (Inmaculada) is skipped -> Wednesday 9th.
        val result = next(7, 0, weekdays, at("2026-12-07T22:00"), skipHolidays = true)
        assertEquals(at("2026-12-09T07:00"), result.at)
        assertEquals(LocalDate.of(2026, 12, 8), result.skippedHoliday)
    }

    @Test
    fun holidayIsNotSkippedWhenOptionDisabled() {
        val result = next(7, 0, weekdays, at("2026-12-07T22:00"), skipHolidays = false)
        assertEquals(at("2026-12-08T07:00"), result.at)
        assertNull(result.skippedHoliday)
    }

    @Test
    fun goodFridayIsSkipped() {
        // Good Friday 2026 is April 3rd; Easter Monday is not a national holiday.
        val result = next(7, 0, weekdays, at("2026-04-02T20:00"), skipHolidays = true)
        assertEquals(at("2026-04-06T07:00"), result.at)
        assertEquals(LocalDate.of(2026, 4, 3), result.skippedHoliday)
    }

    @Test
    fun goodFridayIsSkippedInOtherYears() {
        // Good Friday 2027 is March 26th.
        val result = next(7, 0, weekdays, at("2027-03-25T20:00"), skipHolidays = true)
        assertEquals(at("2027-03-29T07:00"), result.at)
        assertEquals(LocalDate.of(2027, 3, 26), result.skippedHoliday)
    }

    @Test
    fun oneShotOnHolidayMovesToNextNonHoliday() {
        val result = next(7, 0, emptySet(), at("2026-12-24T22:00"), skipHolidays = true)
        assertEquals(at("2026-12-26T07:00"), result.at)
        assertEquals(LocalDate.of(2026, 12, 25), result.skippedHoliday)
    }

    @Test
    fun dstGapTimeIsShiftedForward() {
        // Europe/Madrid jumps from 02:00 to 03:00 on 2026-03-29; 02:30 does not exist that day.
        val result = next(2, 30, emptySet(), at("2026-03-28T23:00"))
        assertEquals(LocalDateTime.parse("2026-03-29T03:30"), result.at.toLocalDateTime())
    }

    @Test
    fun dstFallBackKeepsWallClockTime() {
        // 2026-10-25: clocks go back from 03:00 to 02:00 in Madrid. A 07:00 alarm stays at 07:00 local.
        val result = next(7, 0, emptySet(), at("2026-10-24T22:00"))
        assertEquals(LocalDateTime.parse("2026-10-25T07:00"), result.at.toLocalDateTime())
    }

    @Test
    fun zoneChangeKeepsLocalWallClockTime() {
        val inMadrid = next(8, 30, emptySet(), at("2026-10-27T07:00", madrid)).at
        val inNewYork = next(8, 30, emptySet(), at("2026-10-27T07:00", newYork)).at
        assertEquals(LocalDateTime.parse("2026-10-27T08:30"), inNewYork.toLocalDateTime())
        assertEquals(newYork, inNewYork.zone)
        assertNotEquals(inMadrid.toInstant(), inNewYork.toInstant())
    }

    @Test
    fun zoneChangeAfterSchedulingIsRecomputedInTheNewZone() {
        // The same instant seen from New York: 02:00 there, so 08:30 is still ahead today.
        val nowInstant = at("2026-10-27T07:00", madrid).withZoneSameInstant(newYork)
        assertEquals(at("2026-10-27T08:30", newYork), next(8, 30, emptySet(), nowInstant).at)
    }
}
