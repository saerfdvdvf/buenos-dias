package com.despiertaya.app.alarm.holiday

import java.time.LocalDate
import java.time.Month
import java.time.MonthDay

/** Spanish autonomous communities and autonomous cities. */
enum class Region { NONE, ANDALUCIA, ARAGON, ASTURIAS, BALEARES, CANARIAS, CANTABRIA, CASTILLA_LA_MANCHA, CASTILLA_Y_LEON, CATALUNA, VALENCIA, EXTREMADURA, GALICIA, MADRID, MURCIA, NAVARRA, PAIS_VASCO, LA_RIOJA, CEUTA, MELILLA }

/**
 * Regional holidays that repeat every year in each community. Communities may move or swap some of
 * them each year (published in the BOE and regional bulletins), so this list is an approximation:
 * edit it here, or add the missing days as local holidays in the app.
 */
object RegionalHolidays {

    private class Rule(val fixed: List<MonthDay>, val maundyThursday: Boolean, val easterMonday: Boolean)

    private fun md(month: Month, day: Int) = MonthDay.of(month, day)

    private val RULES: Map<Region, Rule> = mapOf(
        Region.ANDALUCIA to Rule(listOf(md(Month.FEBRUARY, 28)), maundyThursday = true, easterMonday = false),
        Region.ARAGON to Rule(listOf(md(Month.APRIL, 23)), true, false),
        Region.ASTURIAS to Rule(listOf(md(Month.SEPTEMBER, 8)), true, false),
        Region.BALEARES to Rule(listOf(md(Month.MARCH, 1), md(Month.DECEMBER, 26)), true, true),
        Region.CANARIAS to Rule(listOf(md(Month.MAY, 30)), true, false),
        Region.CANTABRIA to Rule(listOf(md(Month.JULY, 28), md(Month.SEPTEMBER, 15)), true, false),
        Region.CASTILLA_LA_MANCHA to Rule(listOf(md(Month.MAY, 31)), true, false),
        Region.CASTILLA_Y_LEON to Rule(listOf(md(Month.APRIL, 23)), true, false),
        Region.CATALUNA to Rule(listOf(md(Month.JUNE, 24), md(Month.SEPTEMBER, 11), md(Month.DECEMBER, 26)), false, true),
        Region.VALENCIA to Rule(listOf(md(Month.MARCH, 19), md(Month.JUNE, 24), md(Month.OCTOBER, 9)), false, true),
        Region.EXTREMADURA to Rule(listOf(md(Month.SEPTEMBER, 8)), true, false),
        Region.GALICIA to Rule(listOf(md(Month.MAY, 17), md(Month.JULY, 25)), true, false),
        Region.MADRID to Rule(listOf(md(Month.MAY, 2)), true, false),
        Region.MURCIA to Rule(listOf(md(Month.JUNE, 9)), true, false),
        Region.NAVARRA to Rule(listOf(md(Month.DECEMBER, 3)), true, true),
        Region.PAIS_VASCO to Rule(emptyList(), true, true),
        Region.LA_RIOJA to Rule(listOf(md(Month.JUNE, 9)), true, true),
        Region.CEUTA to Rule(listOf(md(Month.SEPTEMBER, 2)), true, false),
        Region.MELILLA to Rule(listOf(md(Month.SEPTEMBER, 17)), true, false),
    )

    fun holidays(region: Region, year: Int): Set<LocalDate> {
        val rule = RULES[region] ?: return emptySet()
        val easter = SpanishHolidays.easterSunday(year)
        return buildSet {
            rule.fixed.forEach { add(it.atYear(year)) }
            if (rule.maundyThursday) add(easter.minusDays(3))
            if (rule.easterMonday) add(easter.plusDays(1))
        }
    }
}
