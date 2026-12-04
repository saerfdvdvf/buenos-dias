package com.despiertaya.app.widget

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.TileService
import android.appwidget.AppWidgetManager
import com.despiertaya.app.alarm.DirectBootStore
import com.despiertaya.app.ui.Formatters
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** The next alarm as shown on the home-screen widget and the Quick Settings tile. */
object NextAlarm {

    /** Read from the device-protected backup the scheduler writes, so it also works before the first unlock. */
    fun nextAt(context: Context, now: Long = System.currentTimeMillis()): Long? =
        DirectBootStore.load(context).map { it.at }.filter { it > now }.minOrNull()

    /** "07:00" today, "Tue 07:00" another day, or null when nothing is scheduled. */
    fun text(context: Context): String? {
        val at = nextAt(context) ?: return null
        val time = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())
        val clock = Formatters.time(context, time.hour, time.minute)
        return if (time.toLocalDate() == LocalDate.now()) clock else "${Formatters.shortDay(time.dayOfWeek)} $clock"
    }

    /** Called after every reschedule: refreshes the widget and asks the tile to update. */
    fun refresh(context: Context) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(context, NextAlarmWidget::class.java))
        if (ids.isNotEmpty()) NextAlarmWidget.update(context, manager, ids)
        try {
            TileService.requestListeningState(context, ComponentName(context, NextAlarmTile::class.java))
        } catch (_: RuntimeException) {
            // The tile is not added or the system refused: it refreshes when it becomes visible.
        }
    }
}
