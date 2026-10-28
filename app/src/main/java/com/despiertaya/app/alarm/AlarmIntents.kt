package com.despiertaya.app.alarm

import android.content.Intent

/** Intent contract shared by the scheduler, receivers and the ringing service. */
object AlarmIntents {
    const val ACTION_FIRE = "com.despiertaya.app.action.FIRE"
    const val ACTION_AWAKE_CHECK = "com.despiertaya.app.action.AWAKE_CHECK"
    const val ACTION_AWAKE_TIMEOUT = "com.despiertaya.app.action.AWAKE_TIMEOUT"
    const val ACTION_BATTERY_CHECK = "com.despiertaya.app.action.BATTERY_CHECK"

    const val EXTRA_ALARM_ID = "alarm_id"
    const val EXTRA_SCHEDULED_AT = "scheduled_at"
    const val EXTRA_IS_TEST = "is_test"
    const val EXTRA_IS_RERING = "is_rering"
    const val EXTRA_RECORD_ID = "record_id"
    const val EXTRA_CHECK_AT = "check_at"
    const val EXTRA_CONFIRM = "confirm"

    /** Alarm id used by the quick test alarm when no saved alarm is given. */
    const val QUICK_TEST_ALARM_ID = 0L

    const val REQUEST_TEST = 1_000_000
    /** Bases: an awake-check slot (0 until 100 000) is added to each. */
    const val REQUEST_AWAKE_CHECK = 2_000_000
    const val REQUEST_AWAKE_TIMEOUT = 2_100_000
    const val REQUEST_BATTERY_CHECK = 3_000_001
    const val REQUEST_SHOW = 4_000_001

    data class Ring(
        val alarmId: Long,
        val scheduledAt: Long,
        val isTest: Boolean,
        val isReRing: Boolean,
        val recordId: Long,
    )

    fun Intent.putRing(ring: Ring): Intent = apply {
        putExtra(EXTRA_ALARM_ID, ring.alarmId)
        putExtra(EXTRA_SCHEDULED_AT, ring.scheduledAt)
        putExtra(EXTRA_IS_TEST, ring.isTest)
        putExtra(EXTRA_IS_RERING, ring.isReRing)
        putExtra(EXTRA_RECORD_ID, ring.recordId)
    }

    fun Intent.readRing(): Ring = Ring(
        alarmId = getLongExtra(EXTRA_ALARM_ID, QUICK_TEST_ALARM_ID),
        scheduledAt = getLongExtra(EXTRA_SCHEDULED_AT, System.currentTimeMillis()),
        isTest = getBooleanExtra(EXTRA_IS_TEST, false),
        isReRing = getBooleanExtra(EXTRA_IS_RERING, false),
        recordId = getLongExtra(EXTRA_RECORD_ID, -1L),
    )
}
