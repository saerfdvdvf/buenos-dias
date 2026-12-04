package com.despiertaya.app.alarm

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import kotlin.math.roundToInt

/**
 * Keeps the alarm stream at maximum while ringing on the speaker. With headphones connected it
 * never goes above [SAFE_FRACTION] of the maximum (hearing protection) and is not forced up.
 * The original volume is restored when the alarm stops.
 */
class VolumeEnforcer(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private var original: Int? = null

    /** The user's volume is kept on disk, so a process restart mid-alarm still restores it. */
    private val prefs = context.createDeviceProtectedStorageContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun begin(): Boolean {
        val saved = prefs.getInt(KEY_ORIGINAL, -1)
        original = if (saved >= 0) saved else audio.getStreamVolume(AudioManager.STREAM_ALARM)
        prefs.edit().putInt(KEY_ORIGINAL, original!!).commit()
        val headphones = headphonesConnected()
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        set(if (headphones) safeLevel(max) else max)
        return headphones
    }

    /** Called repeatedly while ringing. Returns whether headphones are connected. */
    fun enforce(): Boolean {
        val headphones = headphonesConnected()
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val current = audio.getStreamVolume(AudioManager.STREAM_ALARM)
        if (headphones) {
            if (current > safeLevel(max)) set(safeLevel(max))
        } else if (current < max) {
            set(max)
        }
        return headphones
    }

    /** Restores the user's volume, also when the alarm was started by a process that has since died. */
    fun restore() {
        (original ?: prefs.getInt(KEY_ORIGINAL, -1).takeIf { it >= 0 })?.let { set(it) }
        original = null
        prefs.edit().remove(KEY_ORIGINAL).apply()
    }

    /** A phone call is ringing or in progress (no phone permission needed). */
    fun inCall(): Boolean = audio.mode in CALL_MODES

    private fun safeLevel(max: Int) = (max * SAFE_FRACTION).roundToInt().coerceAtLeast(1)

    private fun set(volume: Int) {
        try {
            audio.setStreamVolume(AudioManager.STREAM_ALARM, volume, 0)
        } catch (_: SecurityException) {
            // Some devices refuse volume changes in certain Do Not Disturb modes; keep ringing anyway.
        }
    }

    fun headphonesConnected(): Boolean =
        audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in HEADPHONE_TYPES }

    private companion object {
        const val PREFS = "volume"
        const val KEY_ORIGINAL = "original_alarm_volume"
        val CALL_MODES = setOf(AudioManager.MODE_RINGTONE, AudioManager.MODE_IN_CALL, AudioManager.MODE_IN_COMMUNICATION)
        const val SAFE_FRACTION = 0.5
        val HEADPHONE_TYPES: Set<Int> = buildSet {
            add(AudioDeviceInfo.TYPE_WIRED_HEADSET)
            add(AudioDeviceInfo.TYPE_WIRED_HEADPHONES)
            add(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
            add(AudioDeviceInfo.TYPE_BLUETOOTH_SCO)
            add(AudioDeviceInfo.TYPE_USB_HEADSET)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) add(AudioDeviceInfo.TYPE_HEARING_AID)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(AudioDeviceInfo.TYPE_BLE_HEADSET)
        }
    }
}
