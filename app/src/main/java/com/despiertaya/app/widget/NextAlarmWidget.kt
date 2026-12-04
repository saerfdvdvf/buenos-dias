package com.despiertaya.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.despiertaya.app.MainActivity
import com.despiertaya.app.R
import com.despiertaya.app.ui.theme.AccentStore

/** Home-screen widget with the next alarm. Tapping it opens the app. */
class NextAlarmWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = update(context, manager, ids)

    companion object {
        fun update(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val next = NextAlarm.text(context)
            val views = RemoteViews(context.packageName, R.layout.widget_next_alarm).apply {
                setTextViewText(R.id.widget_time, next ?: context.getString(R.string.widget_no_alarm))
                setContentDescription(
                    R.id.widget_root,
                    next?.let { context.getString(R.string.widget_content_description, it) } ?: context.getString(R.string.widget_no_alarm),
                )
                setOnClickPendingIntent(R.id.widget_root, openApp(context))
                setInt(R.id.widget_icon, "setColorFilter", AccentStore.current(context))
            }
            manager.updateAppWidget(ids, views)
        }

        fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
