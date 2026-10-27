package com.despiertaya.app.alarm

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Continuous, strong vibration loop on the alarm usage; denser as escalation rises. */
class VibrationController(context: Context) {
    private val vibrator: Vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }

    fun start(level: Int) {
        if (!vibrator.hasVibrator()) return
        val timings = Escalation.vibrationPattern(level)
        val amplitudes = intArrayOf(0, MAX_AMPLITUDE, 0)
        val effect = if (vibrator.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(timings, amplitudes, REPEAT_FROM)
        } else {
            VibrationEffect.createWaveform(timings, REPEAT_FROM)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(
                effect,
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(),
            )
        }
    }

    fun stop() = vibrator.cancel()

    private companion object {
        const val MAX_AMPLITUDE = 255
        const val REPEAT_FROM = 1
    }
}
