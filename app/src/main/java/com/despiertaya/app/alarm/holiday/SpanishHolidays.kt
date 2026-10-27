package com.despiertaya.app.alarm.holiday

import java.time.LocalDate
import java.time.Month
import java.time.MonthDay

/**
 * Spanish national holidays, computed fully offline.
 *
 * To update the list, edit [FIXED] (fixed-date holidays) or [movable] (holidays that depend on
 * Easter). Regional and local holidays are intentionally not included.
 */
object SpanishHolidays {

    /** Fixed-date national holidays. */
    val FIXED: List<MonthDay> = listOf(
        MonthDay.of(Month.JANUARY, 1),   // Año Nuevo
        MonthDay.of(Month.JANUARY, 6),   // Epifanía del Señor
        MonthDay.of(Month.MAY, 1),       // Fiesta del Trabajo
        MonthDay.of(Month.AUGUST, 15),   // Asunción de la Virgen
        MonthDay.of(Month.OCTOBER, 12),  // Fiesta Nacional de España
        MonthDay.of(Month.NOVEMBER, 1),  // Todos los Santos
        MonthDay.of(Month.DECEMBER, 6),  // Día de la Constitución
        MonthDay.of(Month.DECEMBER, 8),  // Inmaculada Concepción
        MonthDay.of(Month.DECEMBER, 25), // Navidad
    )

    /** Movable national holidays for [year]: currently only Good Friday (Viernes Santo). */
    private fun movable(year: Int): List<LocalDate> = listOf(goodFriday(year))

    /** Easter Sunday (Gregorian calendar), using the anonymous Gregorian (Meeus/Jones/Butcher) algorithm. */
    fun easterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }

    fun goodFriday(year: Int): LocalDate = easterSunday(year).minusDays(2)

    fun holidaysOf(year: Int): Set<LocalDate> =
        (FIXED.map { it.atYear(year) } + movable(year)).toSet()

    fun isHoliday(date: LocalDate): Boolean =
        MonthDay.from(date) in FIXED || date in movable(date.year)
}
