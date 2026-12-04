package com.despiertaya.app.alarm

import com.despiertaya.app.challenge.ChallengePlan
import com.despiertaya.app.data.db.AlarmEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The alarm that is ringing right now. */
data class RingingSession(
    val ring: AlarmIntents.Ring,
    val alarm: AlarmEntity,
    /** Wake record id for real alarms, -1 for tests. */
    val recordId: Long,
    /** The alarm is one level harder because the previous awake check failed. */
    val punished: Boolean,
    val startedAt: Long,
    /** Steps and difficulty after applying the punishment and the photo fallback. */
    val plan: ChallengePlan,
    /** Ringing before the first unlock after a reboot: no database, no records, no awake check. */
    val directBoot: Boolean = false,
)

/** Process-wide ringing state shared by [RingingService] and the ringing screen. */
object RingingController {
    private val _session = MutableStateFlow<RingingSession?>(null)
    val session: StateFlow<RingingSession?> = _session.asStateFlow()

    private val _level = MutableStateFlow(0)
    val level: StateFlow<Int> = _level.asStateFlow()

    private val _headphones = MutableStateFlow(false)
    val headphones: StateFlow<Boolean> = _headphones.asStateFlow()

    private val _speaking = MutableStateFlow(false)

    /** The audio challenge is speaking: the alarm sound pauses so the digits can be heard. */
    val speaking: StateFlow<Boolean> = _speaking.asStateFlow()

    fun setSpeaking(speaking: Boolean) {
        _speaking.value = speaking
    }

    /** Whether the ringing screen is currently in the foreground. */
    @Volatile var screenVisible: Boolean = false

    internal fun begin(session: RingingSession) {
        _level.value = 0
        _session.value = session
    }

    internal fun setLevel(level: Int) {
        _level.value = level
    }

    internal fun setHeadphones(connected: Boolean) {
        _headphones.value = connected
    }

    internal fun end() {
        _speaking.value = false
        _session.value = null
        _level.value = 0
    }
}
