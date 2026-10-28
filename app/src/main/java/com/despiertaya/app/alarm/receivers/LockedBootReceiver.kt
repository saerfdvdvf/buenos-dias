package com.despiertaya.app.alarm.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.despiertaya.app.alarm.AlarmScheduler
import com.despiertaya.app.alarm.DirectBootStore
import com.despiertaya.app.data.AlarmRepository
import com.despiertaya.app.data.db.AppDatabase

/**
 * Runs after a reboot while the phone is still locked (direct boot). The database is not readable
 * yet, so alarms are re-armed from the device-protected copy. Protected system broadcast only.
 */
class LockedBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_LOCKED_BOOT_COMPLETED) return
        if (DirectBootStore.isUnlocked(context)) return
        // The repository is never queried here; it only satisfies the scheduler's constructor.
        val scheduler = AlarmScheduler(context, AlarmRepository(AppDatabase.create(context)))
        scheduler.scheduleFromBackup(DirectBootStore.load(context))
    }
}
