package com.despiertaya.app.data

import android.app.NotificationManager
import android.content.Context
import com.despiertaya.app.container

/** "Delete all my data": alarms, profiles, statistics, settings and photos, all from this phone. */
object DataEraser {
    suspend fun eraseEverything(context: Context) {
        val c = context.container
        c.alarms.allAlarms().forEach { c.scheduler.cancel(it.id) }
        c.scheduler.cancelAwakeCheck()
        c.stats.wipe()
        c.alarms.deleteEverything()
        c.photos.deleteAll()
        c.settings.clear()
        // Give back read access to any audio file picked for a custom sound.
        context.contentResolver.persistedUriPermissions.forEach {
            runCatching { context.contentResolver.releasePersistableUriPermission(it.uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        context.getSystemService(NotificationManager::class.java).cancelAll()
    }
}
