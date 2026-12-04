package com.despiertaya.app.ui.alarms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.despiertaya.app.AppContainer
import com.despiertaya.app.alarm.AlarmIntents
import com.despiertaya.app.alarm.NextTrigger
import com.despiertaya.app.data.db.AlarmEntity
import com.despiertaya.app.data.toSessions
import com.despiertaya.app.stats.StreakCalculator
import com.despiertaya.app.data.db.ProfileEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

data class AlarmCardUi(
    val alarm: AlarmEntity,
    val profileName: String,
    val active: Boolean,
    val next: NextTrigger?,
    val harderBadge: Boolean,
)

data class AlarmListUi(
    val loading: Boolean = true,
    val cards: List<AlarmCardUi> = emptyList(),
    val profiles: List<ProfileEntity> = emptyList(),
    val filter: Long? = null,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val nowMillis: Long = System.currentTimeMillis(),
)

class AlarmListViewModel(private val c: AppContainer) : ViewModel() {

    private val filter = MutableStateFlow<Long?>(null)

    /** Re-evaluates "rings in…" texts every 30 seconds. */
    private val clock = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(30_000)
        }
    }

    private val streak = c.stats.observeRecords().map { records ->
        val sessions = records.toSessions()
        StreakCalculator.current(sessions) to StreakCalculator.best(sessions)
    }

    val ui: StateFlow<AlarmListUi> = combine(
        combine(c.alarms.observeAlarms(), c.alarms.observeProfiles(), ::Pair),
        c.settings.settings, filter, clock, streak,
    ) { (alarms, profiles), settings, selected, now, (current, best) ->
        val byId = profiles.associateBy { it.id }
        val zoned = ZonedDateTime.now()
        val calendar = settings.holidayCalendar()
        val all = alarms.map { alarm ->
            val profile = byId[alarm.profileId]
            val active = alarm.enabled && profile?.enabled == true
            AlarmCardUi(alarm, profile?.name.orEmpty(), active, if (active) c.scheduler.nextTrigger(alarm, zoned, calendar) else null, false)
        }
        // The punishment applies to whichever real alarm rings next.
        val nextId = all.filter { it.next != null }.minByOrNull { it.next!!.at }?.alarm?.id
        val cards = all
            .map { it.copy(harderBadge = settings.punishmentPending && it.alarm.id == nextId) }
            .filter { selected == null || it.alarm.profileId == selected }
        AlarmListUi(false, cards, profiles, selected.takeIf { id -> profiles.any { it.id == id } }, current, best, now)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AlarmListUi())

    fun setFilter(profileId: Long?) {
        filter.value = profileId
    }

    fun setEnabled(alarm: AlarmEntity, enabled: Boolean) = viewModelScope.launch {
        c.alarms.setEnabled(alarm.id, enabled)
        c.scheduler.rescheduleAll()
    }

    /** Deleting is always free: no challenge needed. */
    fun delete(alarm: AlarmEntity) = viewModelScope.launch {
        c.scheduler.cancel(alarm.id)
        c.alarms.delete(alarm.id)
        c.photos.delete(alarm.referencePhoto)
        c.scheduler.rescheduleAll()
    }

    fun setProfileEnabled(profile: ProfileEntity, enabled: Boolean) = viewModelScope.launch {
        c.alarms.updateProfile(profile.copy(enabled = enabled))
        c.scheduler.rescheduleAll()
    }

    fun quickTest() {
        c.scheduler.scheduleTest(AlarmIntents.QUICK_TEST_ALARM_ID)
    }
}
