package com.despiertaya.app.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class StatsCalculatorTest {

    private val today = LocalDate.of(2026, 10, 27)
    private fun day(d: Int) = LocalDate.of(2026, 10, d)
    private fun sample(d: Int, seconds: Long) = WakeSample(day(d), seconds)

    @Test
    fun noSamplesGiveEmptyStats() {
        val s = StatsCalculator.summarize(emptyList(), today)
        assertNull(s.averageSeconds)
        assertNull(s.bestDay)
        assertNull(s.worstDay)
        assertEquals(7, s.week.size)
        assertEquals(List(7) { null }, s.week.map { it.averageSeconds })
    }

    @Test
    fun averageUsesEverySample() {
        val s = StatsCalculator.summarize(listOf(sample(25, 60), sample(26, 120), sample(27, 90)), today)
        assertEquals(90L, s.averageSeconds)
    }

    @Test
    fun averageIsRoundedToTheNearestSecond() {
        assertEquals(2L, StatsCalculator.summarize(listOf(sample(26, 1), sample(27, 2)), today).averageSeconds)
    }

    @Test
    fun bestAndWorstDaysUseDailyAverages() {
        val samples = listOf(sample(20, 30), sample(20, 90), sample(21, 100), sample(22, 20))
        val s = StatsCalculator.summarize(samples, today)
        assertEquals(WakeSample(day(22), 20), s.bestDay)
        assertEquals(WakeSample(day(21), 100), s.worstDay)
    }

    @Test
    fun tiesPickTheEarliestDay() {
        val s = StatsCalculator.summarize(listOf(sample(24, 50), sample(25, 50)), today)
        assertEquals(day(24), s.bestDay?.date)
        assertEquals(day(24), s.worstDay?.date)
    }

    @Test
    fun weekCoversTheLastSevenDaysOldestFirst() {
        val samples = listOf(sample(20, 999), sample(21, 40), sample(27, 30), sample(27, 50))
        val week = StatsCalculator.summarize(samples, today).week
        assertEquals((21..27).map { day(it) }, week.map { it.date })
        assertEquals(40L, week.first().averageSeconds)
        assertEquals(40L, week.last().averageSeconds)
        assertNull(week[1].averageSeconds)
    }

    @Test
    fun weekCrossesMonthBoundaries() {
        val week = StatsCalculator.summarize(emptyList(), LocalDate.of(2026, 11, 2)).week
        assertEquals(LocalDate.of(2026, 10, 27), week.first().date)
    }
}
