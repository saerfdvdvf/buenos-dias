package com.despiertaya.app.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import com.despiertaya.app.R

object Notifications {
    const val CHANNEL_RINGING = "ringing"
    const val CHANNEL_AWAKE = "awake_check"
    const val CHANNEL_BATTERY = "battery"

    const val ID_RINGING = 1
    const val ID_COME_BACK = 2
    const val ID_AWAKE = 3
    const val ID_BATTERY = 4

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val ringing = NotificationChannel(
            CHANNEL_RINGING, context.getString(R.string.channel_ringing), NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.channel_ringing_desc)
            // The sound is produced by the ringing service on the alarm stream.
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        val awake = NotificationChannel(
            CHANNEL_AWAKE, context.getString(R.string.channel_awake), NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.channel_awake_desc)
            setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
            )
            enableVibration(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        val battery = NotificationChannel(
            CHANNEL_BATTERY, context.getString(R.string.channel_battery), NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.channel_battery_desc) }
        nm.createNotificationChannels(listOf(ringing, awake, battery))
    }
}
