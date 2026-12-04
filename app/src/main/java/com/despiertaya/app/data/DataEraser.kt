package com.despiertaya.app.data

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import com.despiertaya.app.alarm.AlarmIntents
import com.despiertaya.app.alarm.DirectBootStore
import com.despiertaya.app.container
import com.despiertaya.app.ui.theme.AccentStore
import com.despiertaya.app.widget.NextAlarm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** "Delete all my data": alarms, profiles, statistics, settings and photos, all from this phone. */
object DataEraser {
    suspend fun eraseEverything(context: Context) = withContext(Dispatchers.IO) {
        val c = context.container
        c.alarms.allAlarms().forEach { c.scheduler.cancel(it.id) }
        // Real pending awake checks find no alarm afterwards and do nothing; the test one is cancelled.
        c.scheduler.cancelTest()
        c.scheduler.cancelAwakeCheck(AlarmIntents.Ring(AlarmIntents.QUICK_TEST_ALARM_ID, 0, isTest = true, isReRing = false, recordId = -1))
        DirectBootStore.clear(context)
        c.stats.wipe()
        c.alarms.deleteEverything()
        c.photos.deleteAll()
        c.settings.clear()
        AccentStore.reset(context)
        // Give back read access to any audio file picked for a custom sound.
        context.contentResolver.persistedUriPermissions.forEach {
            runCatching { context.contentResolver.releasePersistableUriPermission(it.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        context.getSystemService(NotificationManager::class.java).cancelAll()
        // The widget and the tile must not keep showing an alarm that no longer exists.
        NextAlarm.refresh(context)
    }
}
