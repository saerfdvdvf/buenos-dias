package com.despiertaya.app.alarm.receivers

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.despiertaya.app.alarm.BatteryCheck
import com.despiertaya.app.alarm.DirectBootStore
import com.despiertaya.app.container

/**
 * Re-schedules every alarm after a reboot, an app update, a manual clock change, a time zone
 * change or when exact-alarm permission is granted. All of these are protected system broadcasts.
 */
class SystemEventsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED) return
        launchAsync {
            // One-shot alarms that already rang before the first unlock must not ring again tomorrow.
            DirectBootStore.takeRang(context).forEach { id ->
                val alarm = context.container.alarms.alarm(id)
                if (alarm != null && alarm.daysMask == 0) context.container.alarms.setEnabled(id, false)
            }
            context.container.scheduler.rescheduleAll()
            BatteryCheck.scheduleNext(context)
        }
    }

    private companion object {
        val HANDLED = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
    }
}
