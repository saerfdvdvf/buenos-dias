package com.despiertaya.app.alarm

import java.time.DayOfWeek

/** Repeat days stored as a 7-bit mask: bit 0 = Monday … bit 6 = Sunday. 0 = one-shot alarm. */
object RepeatDays {
    const val WEEKDAYS = 0b0011111
    const val WEEKEND = 0b1100000
    const val EVERY_DAY = 0b1111111

    fun bit(day: DayOfWeek): Int = 1 shl (day.value - 1)

    fun fromMask(mask: Int): Set<DayOfWeek> = DayOfWeek.entries.filterTo(mutableSetOf()) { mask and bit(it) != 0 }

    fun toMask(days: Set<DayOfWeek>): Int = days.fold(0) { acc, day -> acc or bit(day) }
}
