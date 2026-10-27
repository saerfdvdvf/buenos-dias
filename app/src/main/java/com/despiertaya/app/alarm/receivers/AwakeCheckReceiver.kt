package com.despiertaya.app.alarm.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.despiertaya.app.alarm.AlarmIntents
import com.despiertaya.app.alarm.AlarmIntents.readRing
import com.despiertaya.app.alarm.AwakeCheck

/** Shows the awake check and handles its 60-second timeout. Not exported. */
class AwakeCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ring = intent.readRing()
        when (intent.action) {
            AlarmIntents.ACTION_AWAKE_CHECK ->
                AwakeCheck.show(context, ring, intent.getLongExtra(AlarmIntents.EXTRA_CHECK_AT, System.currentTimeMillis()))
            AlarmIntents.ACTION_AWAKE_TIMEOUT -> launchAsync { AwakeCheck.timeout(context, ring) }
        }
    }
}
