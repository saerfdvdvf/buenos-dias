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
import com.despiertaya.app.alarm.holiday.HolidayCalendar
import com.despiertaya.app.widget.NextAlarm
import com.despiertaya.app.data.AlarmRepository
import com.despiertaya.app.data.SettingsRepository
import com.despiertaya.app.data.db.AlarmEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZonedDateTime

/**
 * Schedules alarms with [AlarmManager.setAlarmClock], which is exact and works in Doze.
 * Everything is recomputed from the database, so calling [rescheduleAll] is always safe.
 */
class AlarmScheduler(
    private val context: Context,
    private val repo: AlarmRepository,
    private val settings: SettingsRepository? = null,
) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    /** Serialises concurrent reschedules so interleaved database reads cannot cancel an active alarm. */
    private val rescheduleLock = Mutex()

    /** Holidays to skip: national, plus the user's region and local days when settings are readable. */
    suspend fun holidayCalendar(): HolidayCalendar = settings?.current()?.holidayCalendar() ?: HolidayCalendar.NATIONAL_ONLY

    suspend fun rescheduleAll() = rescheduleLock.withLock {
        val calendar = holidayCalendar()
        val enabledProfiles = repo.allProfiles().filter { it.enabled }.map { it.id }.toSet()
        val backup = mutableListOf<BootBackupEntry>()
        for (alarm in repo.allAlarms()) {
            val next = if (alarm.enabled && alarm.profileId in enabledProfiles) schedule(alarm, calendar) else null
            if (next == null) {
                cancel(alarm.id)
            } else {
                backup += BootBackupEntry(
                    alarm.id, next, alarm.label, alarm.difficulty, alarm.mathOperations, alarm.sound, alarm.escalationEnabled,
                )
            }
        }
        DirectBootStore.save(context, backup)
        NextAlarm.refresh(context)
    }

    /** Before the first unlock: re-arm the alarms from the device-protected copy (no database access). */
    fun scheduleFromBackup(entries: List<BootBackupEntry>, now: Long = System.currentTimeMillis()) {
        entries.filter { it.at > now }.forEach { e ->
            val ring = AlarmIntents.Ring(e.alarmId, e.at, isTest = false, isReRing = false, recordId = -1)
            setClock(e.at, firePendingIntent(e.alarmId.toInt(), ring))
        }
    }

    fun nextTrigger(
        alarm: AlarmEntity,
        now: ZonedDateTime = ZonedDateTime.now(),
        calendar: HolidayCalendar = HolidayCalendar.NATIONAL_ONLY,
    ): NextTrigger? = NextTriggerCalculator.next(
        alarm.hour, alarm.minute, RepeatDays.fromMask(alarm.daysMask), alarm.skipHolidays, now, calendar::isHoliday,
    )

    /** The soonest ring time among all active alarms, if any. */
    suspend fun soonest(now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? {
        val calendar = holidayCalendar()
        val enabledProfiles = repo.allProfiles().filter { it.enabled }.map { it.id }.toSet()
        return repo.allAlarms()
            .filter { it.enabled && it.profileId in enabledProfiles }
            .mapNotNull { nextTrigger(it, now, calendar)?.at }
            .minOrNull()
    }

    /** Returns the scheduled time, or null if the alarm has no next occurrence. */
    private fun schedule(alarm: AlarmEntity, calendar: HolidayCalendar): Long? {
        val next = nextTrigger(alarm, calendar = calendar) ?: return null
        val at = next.at.toInstant().toEpochMilli()
        val ring = AlarmIntents.Ring(alarm.id, at, isTest = false, isReRing = false, recordId = -1)
        setClock(at, firePendingIntent(alarm.id.toInt(), ring))
        return at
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
        val slot = awakeSlot(ring)
        setClock(at, awakePendingIntent(AlarmIntents.ACTION_AWAKE_CHECK, AlarmIntents.REQUEST_AWAKE_CHECK + slot, ring, at))
        setClock(at + AWAKE_WINDOW_MS, awakePendingIntent(AlarmIntents.ACTION_AWAKE_TIMEOUT, AlarmIntents.REQUEST_AWAKE_TIMEOUT + slot, ring, at))
    }

    fun cancelAwakeCheck(ring: AlarmIntents.Ring) {
        val slot = awakeSlot(ring)
        alarmManager.cancel(awakePendingIntent(AlarmIntents.ACTION_AWAKE_CHECK, AlarmIntents.REQUEST_AWAKE_CHECK + slot, null, 0))
        alarmManager.cancel(awakePendingIntent(AlarmIntents.ACTION_AWAKE_TIMEOUT, AlarmIntents.REQUEST_AWAKE_TIMEOUT + slot, null, 0))
    }

    fun cancelTest() {
        alarmManager.cancel(firePendingIntent(AlarmIntents.REQUEST_TEST, null))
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
        /** One awake-check slot per wake record (tests share the last slot). */
        fun awakeSlot(ring: AlarmIntents.Ring): Int =
            if (ring.isTest || ring.recordId < 0) AWAKE_SLOTS - 1 else (ring.recordId % (AWAKE_SLOTS - 1)).toInt()

        private const val AWAKE_SLOTS = 100_000
        const val TEST_DELAY_MS = 10_000L
        const val AWAKE_WINDOW_MS = 60_000L
        const val TEST_AWAKE_DELAY_MS = 30_000L
        private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    }
}
