package com.despiertaya.app

import android.content.Context
import com.despiertaya.app.alarm.AlarmScheduler
import com.despiertaya.app.challenge.photo.PhotoStore
import com.despiertaya.app.data.AlarmRepository
import com.despiertaya.app.data.SettingsRepository
import com.despiertaya.app.data.StatsRepository
import com.despiertaya.app.data.db.AppDatabase

/** Manual dependency injection: one instance of each collaborator for the whole process. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: AppDatabase by lazy { AppDatabase.create(appContext) }
    val alarms: AlarmRepository by lazy { AlarmRepository(database) }
    val stats: StatsRepository by lazy { StatsRepository(database) }
    val settings: SettingsRepository by lazy { SettingsRepository(appContext) }
    val scheduler: AlarmScheduler by lazy { AlarmScheduler(appContext, alarms, settings) }
    val photos: PhotoStore by lazy { PhotoStore(appContext) }
}

val Context.container: AppContainer
    get() = (applicationContext as DespiertaYaApp).container
