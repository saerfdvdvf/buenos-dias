package com.despiertaya.app.widget

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.despiertaya.app.MainActivity
import com.despiertaya.app.R

/** Quick Settings tile: shows the next alarm and opens the app. It cannot switch alarms off on purpose. */
class NextAlarmTile : TileService() {

    override fun onStartListening() {
        val tile = qsTile ?: return
        val next = NextAlarm.text(this)
        tile.label = getString(R.string.app_name)
        tile.state = if (next == null) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tile.subtitle = next ?: getString(R.string.widget_no_alarm)
        tile.contentDescription = next?.let { getString(R.string.widget_content_description, it) } ?: getString(R.string.widget_no_alarm)
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(NextAlarmWidget.openApp(this))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
