package com.despiertaya.app.alarm.holiday

import java.time.LocalDate
import java.time.MonthDay

/** National + regional + the user's own local holidays (which repeat every year). */
class HolidayCalendar(private val region: Region, private val local: Set<MonthDay>) {

    fun isHoliday(date: LocalDate): Boolean =
        SpanishHolidays.isHoliday(date) ||
            MonthDay.from(date) in local ||
            date in RegionalHolidays.holidays(region, date.year)

    companion object {
        val NATIONAL_ONLY = HolidayCalendar(Region.NONE, emptySet())

        /** Local holidays are stored as "MM-dd"; invalid entries are ignored. */
        fun parseLocal(values: Set<String>): Set<MonthDay> = values.mapNotNull { value ->
            runCatching { MonthDay.parse("--$value") }.getOrNull()
        }.toSet()

        fun formatLocal(day: MonthDay): String = "%02d-%02d".format(day.monthValue, day.dayOfMonth)
    }
}
