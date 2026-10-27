package com.despiertaya.app

import android.app.Application
import com.despiertaya.app.alarm.Notifications

class DespiertaYaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Notifications.createChannels(this)
    }
}
