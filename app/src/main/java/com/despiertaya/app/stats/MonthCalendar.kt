package com.despiertaya.app.stats

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

data class DayCell(val date: LocalDate, val seconds: Long?)

/** Month grid for the heat-map calendar: weeks of 7 cells starting on Monday, null outside the month. */
object MonthCalendar {
    fun grid(month: YearMonth, values: Map<LocalDate, Long>): List<List<DayCell?>> {
        val first = month.atDay(1)
        val leading = first.dayOfWeek.value - DayOfWeek.MONDAY.value
        val cells: List<DayCell?> = List(leading) { null } +
            (1..month.lengthOfMonth()).map { day -> month.atDay(day).let { DayCell(it, values[it]) } }
        return cells.chunked(7).map { week -> week + List(7 - week.size) { null } }
    }
}
