package com.despiertaya.app.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.despiertaya.app.AppContainer
import com.despiertaya.app.data.db.WakeRecordEntity
import com.despiertaya.app.data.localDate
import com.despiertaya.app.data.toSessions
import com.despiertaya.app.stats.StatsCalculator
import com.despiertaya.app.stats.StatsSummary
import com.despiertaya.app.stats.StreakCalculator
import com.despiertaya.app.stats.WakeSample
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class StatsUi(
    val summary: StatsSummary? = null,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val recent: List<WakeRecordEntity> = emptyList(),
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
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUi())

    fun wipe() = viewModelScope.launch { c.stats.wipe() }

    private companion object {
        const val RECENT = 14
    }
}
