package com.despiertaya.app.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

class StatsExportTest {

    private val row = CsvRow(
        scheduled = LocalDateTime.of(2026, 10, 27, 7, 0),
        rang = LocalDateTime.of(2026, 10, 27, 7, 0, 2),
        solved = LocalDateTime.of(2026, 10, 27, 7, 1, 32),
        wrongAttempts = 2,
        maxEscalation = 1,
        outcome = Outcome.FIRST_TRY,
    )

    @Test
    fun csvHasAHeaderAndOneLinePerRecord() {
        val lines = StatsCsv.build(listOf(row, row.copy(solved = null, outcome = Outcome.PENDING))).lines()
        assertEquals("scheduled,rang,solved,seconds_to_wake,wrong_attempts,max_escalation,awake_check", lines[0])
        assertEquals("2026-10-27T07:00,2026-10-27T07:00:02,2026-10-27T07:01:32,90,2,1,passed", lines[1])
        assertEquals("2026-10-27T07:00,2026-10-27T07:00:02,,,2,1,pending", lines[2])
    }

    @Test
    fun monthGridStartsOnMondayAndCoversEveryDay() {
        // October 2026 starts on a Thursday and has 31 days.
        val grid = MonthCalendar.grid(YearMonth.of(2026, 10), emptyMap())
        assertEquals(7, grid.first().size)
        assertNull(grid.first()[2])
        assertEquals(LocalDate.of(2026, 10, 1), grid.first()[3]?.date)
        assertEquals(31, grid.flatten().count { it != null })
        assertEquals(LocalDate.of(2026, 10, 31), grid.flatten().last { it != null }?.date)
    }

    @Test
    fun monthGridCarriesEachDaysValue() {
        val grid = MonthCalendar.grid(YearMonth.of(2026, 10), mapOf(LocalDate.of(2026, 10, 5) to 42L))
        val cells = grid.flatten().filterNotNull()
        assertEquals(42L, cells.first { it.date.dayOfMonth == 5 }.seconds)
        assertNull(cells.first { it.date.dayOfMonth == 6 }.seconds)
    }
}
