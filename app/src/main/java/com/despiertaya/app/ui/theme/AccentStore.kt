package com.despiertaya.app.ui.theme

import android.content.Context
import com.despiertaya.app.widget.NextAlarm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The accent colour, kept in device-protected storage so it is read synchronously (no flash of the
 * default colour at start) and is also available on the ringing screen before the first unlock.
 */
object AccentStore {
    private const val PREFS = "appearance"
    private const val KEY = "accent_color"
    private var state: MutableStateFlow<Int>? = null

    private fun prefs(context: Context) =
        context.applicationContext.createDeviceProtectedStorageContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun flow(context: Context): StateFlow<Int> = synchronized(this) {
        state ?: MutableStateFlow(AccentColors.readable(prefs(context).getInt(KEY, AccentColors.DEFAULT))).also { state = it }
    }.asStateFlow()

    fun current(context: Context): Int = flow(context).value

    /** Stores [color], lightened if needed so text in that colour stays readable. */
    fun set(context: Context, color: Int) {
        val readable = AccentColors.readable(color)
        prefs(context).edit().putInt(KEY, readable).apply()
        flow(context)
        state?.value = readable
        NextAlarm.refresh(context)
    }

    fun reset(context: Context) {
        prefs(context).edit().clear().apply()
        state?.value = AccentColors.DEFAULT
    }
}
