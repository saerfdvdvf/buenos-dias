package com.despiertaya.app.stats

import java.time.LocalDate
import kotlin.math.roundToLong

/** Time from ringing to the solved challenge for one real alarm, or a day's average. */
data class WakeSample(val date: LocalDate, val secondsToWake: Long)

data class DayValue(val date: LocalDate, val averageSeconds: Long?)

data class StatsSummary(
    val averageSeconds: Long?,
    val bestDay: WakeSample?,
    val worstDay: WakeSample?,
    /** The last 7 days, oldest first; null when there was no alarm that day. */
    val week: List<DayValue>,
)

object StatsCalculator {
    private const val WEEK_DAYS = 7L

    fun summarize(samples: List<WakeSample>, today: LocalDate): StatsSummary {
        val daily = samples.groupBy { it.date }
            .map { (date, list) -> WakeSample(date, list.map { it.secondsToWake }.average().roundToLong()) }
            .sortedBy { it.date }
        val week = (WEEK_DAYS - 1 downTo 0).map { back ->
            val date = today.minusDays(back)
            DayValue(date, daily.firstOrNull { it.date == date }?.secondsToWake)
        }
        return StatsSummary(
            averageSeconds = samples.takeIf { it.isNotEmpty() }?.map { it.secondsToWake }?.average()?.roundToLong(),
            // minBy/maxBy keep the first element on ties, and daily is sorted by date.
            bestDay = daily.minByOrNull { it.secondsToWake },
            worstDay = daily.maxByOrNull { it.secondsToWake },
            week = week,
        )
    }
}
