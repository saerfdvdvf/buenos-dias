package com.despiertaya.app.alarm.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.despiertaya.app.alarm.AlarmIntents
import com.despiertaya.app.alarm.BatteryCheck

/** Evening battery check. Not exported. */
class BatteryCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmIntents.ACTION_BATTERY_CHECK) return
        launchAsync { BatteryCheck.run(context) }
    }
}
