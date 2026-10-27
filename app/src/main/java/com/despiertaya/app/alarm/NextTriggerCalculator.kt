package com.despiertaya.app.alarm

import com.despiertaya.app.alarm.holiday.SpanishHolidays
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * @property at when the alarm will ring, in the zone of the "now" used to compute it.
 * @property skippedHoliday the first occurrence that was skipped because it fell on a holiday.
 */
data class NextTrigger(val at: ZonedDateTime, val skippedHoliday: LocalDate?)

/** Pure calculation of an alarm's next ring time. No Android dependencies. */
object NextTriggerCalculator {

    /** Two years is enough to always find a match, whatever the repeat days and holidays. */
    private const val SEARCH_DAYS = 366L * 2

    /**
     * @param days repeat days; empty means a one-shot alarm (next occurrence of [hour]:[minute]).
     * @param now the current time in the device's current zone. Recomputing with a new zone after a
     *   time zone change keeps the alarm at the same wall-clock time.
     */
    fun next(
        hour: Int,
        minute: Int,
        days: Set<DayOfWeek>,
        skipHolidays: Boolean,
        now: ZonedDateTime,
        isHoliday: (LocalDate) -> Boolean = SpanishHolidays::isHoliday,
    ): NextTrigger? {
        val time = LocalTime.of(hour, minute)
        val today = now.toLocalDate()
        var skipped: LocalDate? = null
        for (offset in 0..SEARCH_DAYS) {
            val date = today.plusDays(offset)
            if (days.isNotEmpty() && date.dayOfWeek !in days) continue
            // ZonedDateTime.of moves times inside a DST gap forward and picks the earlier offset in an overlap.
            val candidate = ZonedDateTime.of(date, time, now.zone)
            if (!candidate.isAfter(now)) continue
            if (skipHolidays && isHoliday(date)) {
                if (skipped == null) skipped = date
                continue
            }
            return NextTrigger(candidate, skipped)
        }
        return null
    }
}
