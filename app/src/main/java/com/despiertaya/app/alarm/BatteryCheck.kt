package com.despiertaya.app.alarm

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import androidx.core.app.NotificationCompat
import com.despiertaya.app.MainActivity
import com.despiertaya.app.R
import com.despiertaya.app.alarm.receivers.BatteryCheckReceiver
import com.despiertaya.app.container
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Low battery reminder. Battery friendly: an inexact alarm wakes the app twice per evening
 * (21:00 and 23:00); nothing polls in the background.
 */
object BatteryCheck {
    private const val WINDOW_MS = 15 * 60 * 1000L

    fun scheduleNext(context: Context) {
        val at = BatteryRules.nextCheck(LocalDateTime.now()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        alarmManager.setWindow(AlarmManager.RTC_WAKEUP, at, WINDOW_MS, pendingIntent(context))
    }

    suspend fun run(context: Context) {
        val c = context.container
        val battery = context.getSystemService(BatteryManager::class.java)
        val percent = battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val now = ZonedDateTime.now()
        val today = LocalDate.now().toEpochDay()
        val warn = BatteryRules.shouldWarn(
            percent = percent,
            charging = battery.isCharging,
            now = now.toLocalDateTime(),
            nextAlarm = c.scheduler.soonest(now)?.toLocalDateTime(),
            warnedToday = c.settings.current().lastBatteryWarningDay == today,
        )
        if (warn) {
            notify(context, percent)
            c.settings.setLastBatteryWarningDay(today)
        }
        scheduleNext(context)
    }

    private fun notify(context: Context, percent: Int) {
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, Notifications.CHANNEL_BATTERY)
            .setSmallIcon(R.drawable.ic_battery)
            .setContentTitle(context.getString(R.string.battery_title))
            .setContentText(context.getString(R.string.battery_text, percent))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            context.getSystemService(NotificationManager::class.java).notify(Notifications.ID_BATTERY, notification)
        } catch (_: SecurityException) {
            // Notifications not allowed: nothing else to do.
        }
    }

    private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        AlarmIntents.REQUEST_BATTERY_CHECK,
        Intent(context, BatteryCheckReceiver::class.java).setAction(AlarmIntents.ACTION_BATTERY_CHECK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
