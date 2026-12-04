package com.despiertaya.app.alarm.holiday

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.MonthDay

class HolidayCalendarTest {

    private fun d(m: Int, day: Int, y: Int = 2026) = LocalDate.of(y, m, day)

    @Test
    fun noRegionMeansOnlyNationalHolidays() {
        val cal = HolidayCalendar(Region.NONE, emptySet())
        assertTrue(cal.isHoliday(d(12, 25)))
        assertFalse(cal.isHoliday(d(4, 2))) // Maundy Thursday 2026
        assertEquals(emptySet<LocalDate>(), RegionalHolidays.holidays(Region.NONE, 2026))
    }

    @Test
    fun madridHasMaundyThursdayAndSecondOfMay() {
        val cal = HolidayCalendar(Region.MADRID, emptySet())
        assertTrue(cal.isHoliday(d(4, 2)))
        assertTrue(cal.isHoliday(d(5, 2)))
        assertFalse(cal.isHoliday(d(4, 6))) // Easter Monday is not a Madrid holiday
    }

    @Test
    fun cataloniaHasEasterMondayAndDiadaButNotMaundyThursday() {
        val cal = HolidayCalendar(Region.CATALUNA, emptySet())
        assertTrue(cal.isHoliday(d(4, 6)))
        assertTrue(cal.isHoliday(d(9, 11)))
        assertTrue(cal.isHoliday(d(12, 26)))
        assertFalse(cal.isHoliday(d(4, 2)))
    }

    @Test
    fun easterBasedRegionalDaysMoveEveryYear() {
        // Easter 2027 is March 28th: Maundy Thursday 25th, Easter Monday 29th.
        assertTrue(HolidayCalendar(Region.ANDALUCIA, emptySet()).isHoliday(d(3, 25, 2027)))
        assertTrue(HolidayCalendar(Region.VALENCIA, emptySet()).isHoliday(d(3, 29, 2027)))
    }

    @Test
    fun everyRegionHasItsOwnHolidays() {
        Region.entries.filter { it != Region.NONE }.forEach {
            assertTrue("$it", RegionalHolidays.holidays(it, 2026).isNotEmpty())
        }
    }

    @Test
    fun localHolidaysRepeatEveryYear() {
        val cal = HolidayCalendar(Region.NONE, setOf(MonthDay.of(9, 14)))
        assertTrue(cal.isHoliday(d(9, 14, 2026)))
        assertTrue(cal.isHoliday(d(9, 14, 2031)))
        assertFalse(cal.isHoliday(d(9, 15, 2026)))
    }

    @Test
    fun localDaysAreParsedAndFormattedAsMonthDashDay() {
        assertEquals(setOf(MonthDay.of(9, 14), MonthDay.of(1, 5)), HolidayCalendar.parseLocal(setOf("09-14", "01-05", "garbage", "13-40")))
        assertEquals("09-14", HolidayCalendar.formatLocal(MonthDay.of(9, 14)))
    }
}
