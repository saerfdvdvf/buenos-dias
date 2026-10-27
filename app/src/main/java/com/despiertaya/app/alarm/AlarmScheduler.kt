package com.despiertaya.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.despiertaya.app.MainActivity
import com.despiertaya.app.alarm.AlarmIntents.putRing
import com.despiertaya.app.alarm.receivers.AlarmFireReceiver
import com.despiertaya.app.alarm.receivers.AwakeCheckReceiver
import com.despiertaya.app.data.AlarmRepository
import com.despiertaya.app.data.db.AlarmEntity
import java.time.ZonedDateTime

/**
 * Schedules alarms with [AlarmManager.setAlarmClock], which is exact and works in Doze.
 * Everything is recomputed from the database, so calling [rescheduleAll] is always safe.
 */
class AlarmScheduler(private val context: Context, private val repo: AlarmRepository) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    suspend fun rescheduleAll() {
        val enabledProfiles = repo.allProfiles().filter { it.enabled }.map { it.id }.toSet()
        for (alarm in repo.allAlarms()) {
            if (alarm.enabled && alarm.profileId in enabledProfiles) schedule(alarm) else cancel(alarm.id)
        }
    }

    fun nextTrigger(alarm: AlarmEntity, now: ZonedDateTime = ZonedDateTime.now()): NextTrigger? =
        NextTriggerCalculator.next(alarm.hour, alarm.minute, RepeatDays.fromMask(alarm.daysMask), alarm.skipHolidays, now)

    /** The soonest ring time among all active alarms, if any. */
    suspend fun soonest(now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? {
        val enabledProfiles = repo.allProfiles().filter { it.enabled }.map { it.id }.toSet()
        return repo.allAlarms()
            .filter { it.enabled && it.profileId in enabledProfiles }
            .mapNotNull { nextTrigger(it, now)?.at }
            .minOrNull()
    }

    private fun schedule(alarm: AlarmEntity) {
        val next = nextTrigger(alarm) ?: return cancel(alarm.id)
        val at = next.at.toInstant().toEpochMilli()
        val ring = AlarmIntents.Ring(alarm.id, at, isTest = false, isReRing = false, recordId = -1)
        setClock(at, firePendingIntent(alarm.id.toInt(), ring))
    }

    fun cancel(alarmId: Long) {
        alarmManager.cancel(firePendingIntent(alarmId.toInt(), null))
    }

    /** Rings in [delayMs] through exactly the same pipeline as a real alarm, flagged as a test. */
    fun scheduleTest(alarmId: Long, delayMs: Long = TEST_DELAY_MS) {
        val at = System.currentTimeMillis() + delayMs
        val ring = AlarmIntents.Ring(alarmId, at, isTest = true, isReRing = false, recordId = -1)
        setClock(at, firePendingIntent(AlarmIntents.REQUEST_TEST, ring))
    }

    /** Shows the "still awake?" check at [at] and re-rings the alarm [AWAKE_WINDOW_MS] later unless confirmed. */
    fun scheduleAwakeCheck(ring: AlarmIntents.Ring, at: Long) {
        setClock(at, awakePendingIntent(AlarmIntents.ACTION_AWAKE_CHECK, AlarmIntents.REQUEST_AWAKE_CHECK, ring, at))
        setClock(at + AWAKE_WINDOW_MS, awakePendingIntent(AlarmIntents.ACTION_AWAKE_TIMEOUT, AlarmIntents.REQUEST_AWAKE_TIMEOUT, ring, at))
    }

    fun cancelAwakeCheck() {
        alarmManager.cancel(awakePendingIntent(AlarmIntents.ACTION_AWAKE_CHECK, AlarmIntents.REQUEST_AWAKE_CHECK, null, 0))
        alarmManager.cancel(awakePendingIntent(AlarmIntents.ACTION_AWAKE_TIMEOUT, AlarmIntents.REQUEST_AWAKE_TIMEOUT, null, 0))
    }

    private fun setClock(at: Long, operation: PendingIntent) {
        try {
            if (canScheduleExact()) {
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(at, showPendingIntent()), operation)
            } else {
                // Exact alarms revoked by the user (Android 12): best effort until it is granted again.
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
        }
    }

    private fun firePendingIntent(requestCode: Int, ring: AlarmIntents.Ring?): PendingIntent {
        val intent = Intent(context, AlarmFireReceiver::class.java).setAction(AlarmIntents.ACTION_FIRE)
        ring?.let { intent.putRing(it) }
        return PendingIntent.getBroadcast(context, requestCode, intent, FLAGS)
    }

    private fun awakePendingIntent(action: String, requestCode: Int, ring: AlarmIntents.Ring?, checkAt: Long): PendingIntent {
        val intent = Intent(context, AwakeCheckReceiver::class.java).setAction(action)
        ring?.let { intent.putRing(it).putExtra(AlarmIntents.EXTRA_CHECK_AT, checkAt) }
        return PendingIntent.getBroadcast(context, requestCode, intent, FLAGS)
    }

    private fun showPendingIntent(): PendingIntent = PendingIntent.getActivity(
        context, AlarmIntents.REQUEST_SHOW,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), FLAGS,
    )

    companion object {
        const val TEST_DELAY_MS = 10_000L
        const val AWAKE_WINDOW_MS = 60_000L
        const val TEST_AWAKE_DELAY_MS = 30_000L
        private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    }
}
