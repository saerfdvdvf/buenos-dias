package com.despiertaya.app.alarm.holiday

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SpanishHolidaysTest {

    @Test
    fun goodFridayMatchesKnownDatesAcrossYears() {
        val expected = mapOf(
            2008 to LocalDate.of(2008, 3, 21),
            2019 to LocalDate.of(2019, 4, 19),
            2024 to LocalDate.of(2024, 3, 29),
            2025 to LocalDate.of(2025, 4, 18),
            2026 to LocalDate.of(2026, 4, 3),
            2027 to LocalDate.of(2027, 3, 26),
            2028 to LocalDate.of(2028, 4, 14),
            2030 to LocalDate.of(2030, 4, 19),
            2038 to LocalDate.of(2038, 4, 23),
        )
        expected.forEach { (year, date) -> assertEquals("Good Friday $year", date, SpanishHolidays.goodFriday(year)) }
    }

    @Test
    fun easterSundayIsTwoDaysAfterGoodFriday() {
        assertEquals(LocalDate.of(2026, 4, 5), SpanishHolidays.easterSunday(2026))
    }

    @Test
    fun allFixedNationalHolidaysAreHolidays() {
        listOf(
            LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 6), LocalDate.of(2026, 5, 1),
            LocalDate.of(2026, 8, 15), LocalDate.of(2026, 10, 12), LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 12, 6), LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 25),
        ).forEach { assertTrue("$it should be a holiday", SpanishHolidays.isHoliday(it)) }
    }

    @Test
    fun goodFridayIsAHolidayButMaundyThursdayIsNot() {
        assertTrue(SpanishHolidays.isHoliday(LocalDate.of(2026, 4, 3)))
        // Maundy Thursday is regional in Spain, not national.
        assertFalse(SpanishHolidays.isHoliday(LocalDate.of(2026, 4, 2)))
    }

    @Test
    fun ordinaryDayIsNotAHoliday() {
        assertFalse(SpanishHolidays.isHoliday(LocalDate.of(2026, 10, 27)))
    }

    @Test
    fun holidaysOfYearContainsTenDates() {
        assertEquals(10, SpanishHolidays.holidaysOf(2026).size)
    }
}
