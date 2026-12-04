package com.despiertaya.app.ui

import android.content.Context
import android.text.format.DateFormat
import com.despiertaya.app.R
import com.despiertaya.app.alarm.RepeatDays
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

object Formatters {

    fun time(context: Context, hour: Int, minute: Int): String {
        val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"
        return LocalTime.of(hour, minute).format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
    }

    fun days(context: Context, mask: Int): String = when (mask) {
        0 -> context.getString(R.string.days_once)
        RepeatDays.WEEKDAYS -> context.getString(R.string.days_weekdays)
        RepeatDays.WEEKEND -> context.getString(R.string.days_weekend)
        RepeatDays.EVERY_DAY -> context.getString(R.string.days_every)
        else -> RepeatDays.fromMask(mask).sorted().joinToString(", ") { shortDay(it) }
    }

    fun shortDay(day: DayOfWeek): String = day.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    fun fullDay(day: DayOfWeek): String = day.getDisplayName(TextStyle.FULL, Locale.getDefault())

    fun date(date: LocalDate): String =
        date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()))

    /** "2 d 14 h", "7 h 30 min", "12 min" or "less than a minute". */
    fun duration(context: Context, millis: Long): String {
        val totalMinutes = millis / 60_000
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            totalMinutes < 1 -> context.getString(R.string.dur_less_than_minute)
            hours == 0L -> context.getString(R.string.dur_min, minutes)
            hours >= 24 -> context.getString(R.string.dur_d_h, hours / 24, hours % 24)
            else -> context.getString(R.string.dur_h_min, hours, minutes)
        }
    }

    /** "1 min 25 s" or "42 s", used for time-to-wake. */
    fun seconds(context: Context, seconds: Long): String {
        val m = seconds / 60
        val s = seconds % 60
        return if (m == 0L) context.getString(R.string.dur_s, s) else context.getString(R.string.dur_min_s, m, s)
    }
}
