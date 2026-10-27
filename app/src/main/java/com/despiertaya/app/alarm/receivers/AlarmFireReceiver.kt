package com.despiertaya.app.alarm.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.despiertaya.app.alarm.AlarmIntents
import com.despiertaya.app.alarm.AlarmIntents.readRing
import com.despiertaya.app.alarm.RingingService

/** Receives the exact alarm and hands over to the foreground ringing service. Not exported. */
class AlarmFireReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmIntents.ACTION_FIRE) return
        RingingService.start(context, intent.readRing())
    }
}
