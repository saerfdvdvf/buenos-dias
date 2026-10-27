package com.despiertaya.app.alarm.sound

import android.content.Context
import android.os.Handler
import android.os.Looper

/** Plays a few seconds of a sound so it can be chosen in the editor. */
class SoundPreview(context: Context) {
    private val player = AlarmSoundPlayer(context.applicationContext)
    private val handler = Handler(Looper.getMainLooper())
    private val stopper = Runnable { player.stop() }

    fun play(sound: AlarmSound, customUri: String?) {
        handler.removeCallbacks(stopper)
        player.start(sound, customUri, level = 0)
        handler.postDelayed(stopper, PREVIEW_MS)
    }

    fun stop() {
        handler.removeCallbacks(stopper)
        player.stop()
    }

    private companion object {
        const val PREVIEW_MS = 3_000L
    }
}
