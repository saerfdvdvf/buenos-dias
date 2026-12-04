package com.despiertaya.app.stats

import java.time.Duration
import java.time.LocalDateTime

/** One real alarm session for the CSV export. */
data class CsvRow(
    val scheduled: LocalDateTime,
    val rang: LocalDateTime,
    val solved: LocalDateTime?,
    val wrongAttempts: Int,
    val maxEscalation: Int,
    val outcome: Outcome,
)

/** CSV export of the wake-up history (only numbers and ISO dates, so no escaping is needed). */
object StatsCsv {
    private const val HEADER = "scheduled,rang,solved,seconds_to_wake,wrong_attempts,max_escalation,awake_check"

    fun build(rows: List<CsvRow>): String = buildString {
        append(HEADER)
        rows.forEach { r ->
            val seconds = r.solved?.let { Duration.between(r.rang, it).seconds.coerceAtLeast(0) }
            val awake = when (r.outcome) {
                Outcome.FIRST_TRY -> "passed"
                Outcome.FAILED -> "failed"
                Outcome.PENDING -> "pending"
            }
            append('\n')
            append(listOf(r.scheduled, r.rang, r.solved ?: "", seconds ?: "", r.wrongAttempts, r.maxEscalation, awake).joinToString(","))
        }
    }
}
