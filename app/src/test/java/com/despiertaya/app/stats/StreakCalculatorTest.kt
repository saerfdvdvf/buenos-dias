package com.despiertaya.app.stats

import com.despiertaya.app.stats.Outcome.FAILED
import com.despiertaya.app.stats.Outcome.FIRST_TRY
import com.despiertaya.app.stats.Outcome.PENDING
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {

    private fun day(d: Int) = LocalDate.of(2026, 10, d)
    private fun s(d: Int, outcome: Outcome) = Session(day(d), outcome)

    @Test
    fun noSessionsMeansNoStreak() {
        assertEquals(0, StreakCalculator.current(emptyList()))
        assertEquals(0, StreakCalculator.best(emptyList()))
    }

    @Test
    fun consecutiveFirstTryDaysAddUp() {
        assertEquals(3, StreakCalculator.current(listOf(s(1, FIRST_TRY), s(2, FIRST_TRY), s(3, FIRST_TRY))))
    }

    @Test
    fun daysWithoutAlarmsDoNotBreakTheStreak() {
        // Monday, Wednesday and Friday alarms only.
        assertEquals(3, StreakCalculator.current(listOf(s(19, FIRST_TRY), s(21, FIRST_TRY), s(23, FIRST_TRY))))
    }

    @Test
    fun failureOnTheLatestDayResetsToZero() {
        assertEquals(0, StreakCalculator.current(listOf(s(1, FIRST_TRY), s(2, FIRST_TRY), s(3, FAILED))))
    }

    @Test
    fun streakCountsOnlyDaysAfterTheLastFailure() {
        val sessions = listOf(s(1, FIRST_TRY), s(2, FIRST_TRY), s(3, FAILED), s(4, FIRST_TRY), s(5, FIRST_TRY))
        assertEquals(2, StreakCalculator.current(sessions))
    }

    @Test
    fun failedSessionSameDayBreaksStreak() {
        val sessions = listOf(s(1, FIRST_TRY), s(2, FIRST_TRY), s(2, FAILED))
        assertEquals(0, StreakCalculator.current(sessions))
    }

    @Test
    fun pendingSessionsAreIgnored() {
        val sessions = listOf(s(1, FIRST_TRY), s(2, FIRST_TRY), s(3, PENDING))
        assertEquals(2, StreakCalculator.current(sessions))
    }

    @Test
    fun orderOfInputDoesNotMatter() {
        val sessions = listOf(s(5, FIRST_TRY), s(3, FAILED), s(4, FIRST_TRY))
        assertEquals(2, StreakCalculator.current(sessions))
    }

    @Test
    fun bestStreakIsTheLongestRun() {
        val sessions = listOf(s(1, FIRST_TRY), s(2, FIRST_TRY), s(3, FIRST_TRY), s(4, FAILED), s(5, FIRST_TRY))
        assertEquals(3, StreakCalculator.best(sessions))
        assertEquals(1, StreakCalculator.current(sessions))
    }
}
