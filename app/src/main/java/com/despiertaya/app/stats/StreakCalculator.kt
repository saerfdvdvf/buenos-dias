package com.despiertaya.app.stats

import java.time.LocalDate

enum class Outcome {
    /** Challenge solved and awake check confirmed without the alarm ringing again. */
    FIRST_TRY,

    /** The awake check failed and the alarm rang again. */
    FAILED,

    /** Still ringing or waiting for the awake check. Ignored. */
    PENDING,
}

/** One real alarm session, dated by its scheduled local date. */
data class Session(val date: LocalDate, val outcome: Outcome)

/**
 * Streak = consecutive alarm days stopped on the first try. Days without any alarm neither add to
 * nor break the streak; a day with any failed session breaks it.
 */
object StreakCalculator {

    fun current(sessions: List<Session>): Int =
        dayResults(sessions).reversed().takeWhile { it }.size

    fun best(sessions: List<Session>): Int {
        var best = 0
        var run = 0
        for (success in dayResults(sessions)) {
            run = if (success) run + 1 else 0
            best = maxOf(best, run)
        }
        return best
    }

    /** One entry per day with finished sessions, oldest first: true if every session was first-try. */
    private fun dayResults(sessions: List<Session>): List<Boolean> =
        sessions.filter { it.outcome != Outcome.PENDING }
            .groupBy { it.date }
            .toSortedMap()
            .values
            .map { day -> day.all { it.outcome == Outcome.FIRST_TRY } }
}
