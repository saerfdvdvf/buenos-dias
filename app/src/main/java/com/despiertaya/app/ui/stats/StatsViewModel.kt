package com.despiertaya.app.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.despiertaya.app.AppContainer
import com.despiertaya.app.data.db.WakeRecordEntity
import com.despiertaya.app.data.localDate
import com.despiertaya.app.data.toSessions
import com.despiertaya.app.data.outcome
import com.despiertaya.app.stats.CsvRow
import com.despiertaya.app.stats.StatsCalculator
import com.despiertaya.app.stats.StatsCsv
import com.despiertaya.app.stats.StatsSummary
import com.despiertaya.app.stats.StreakCalculator
import com.despiertaya.app.stats.WakeSample
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

data class StatsUi(
    val summary: StatsSummary? = null,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val recent: List<WakeRecordEntity> = emptyList(),
    /** Average seconds to wake per day, for the month calendar. */
    val daily: Map<LocalDate, Long> = emptyMap(),
    val csvRows: List<CsvRow> = emptyList(),
)

class StatsViewModel(private val c: AppContainer) : ViewModel() {

    val ui: StateFlow<StatsUi> = c.stats.observeRecords().map { records ->
        val samples = records.mapNotNull { r ->
            r.solvedAt?.let { WakeSample(r.localDate(), ((it - r.rangAt) / 1000).coerceAtLeast(0)) }
        }
        val sessions = records.toSessions()
        StatsUi(
            summary = StatsCalculator.summarize(samples, LocalDate.now()),
            currentStreak = StreakCalculator.current(sessions),
            bestStreak = StreakCalculator.best(sessions),
            recent = records.sortedByDescending { it.scheduledAt }.take(RECENT),
            daily = samples.groupBy { it.date }.mapValues { (_, list) -> list.map { it.secondsToWake }.average().toLong() },
            csvRows = records.sortedBy { it.scheduledAt }.map { r ->
                CsvRow(local(r.scheduledAt), local(r.rangAt), r.solvedAt?.let(::local), r.wrongAttempts, r.maxEscalation, r.outcome())
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUi())

    fun wipe() = viewModelScope.launch { c.stats.wipe() }

    /** Writes the history as CSV to a user-chosen file. */
    fun exportCsv(context: Context, uri: Uri, onResult: (Boolean) -> Unit) = viewModelScope.launch {
        val text = StatsCsv.build(ui.value.csvRows)
        val ok = runCatching {
            withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) } ?: error("no stream")
            }
        }.isSuccess
        onResult(ok)
    }

    private fun local(millis: Long): LocalDateTime =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime().withNano(0)

    private companion object {
        const val RECENT = 14
    }
}
