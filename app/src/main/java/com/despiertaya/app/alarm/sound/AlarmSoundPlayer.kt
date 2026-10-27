package com.despiertaya.app.alarm.sound

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import com.despiertaya.app.alarm.Escalation

/**
 * Plays the alarm sound on the alarm stream. Built-in sounds are synthesised; a custom file is
 * looped with [MediaPlayer]. If the custom file cannot be played (deleted, permission lost),
 * it falls back to the built-in siren so the alarm is never silent.
 */
class AlarmSoundPlayer(private val context: Context) {
    private var synth: ToneSynth? = null
    private var player: MediaPlayer? = null

    fun start(sound: AlarmSound, customUri: String?, level: Int) {
        stop()
        if (sound == AlarmSound.CUSTOM && customUri != null && startCustom(Uri.parse(customUri))) {
            setLevel(level)
            return
        }
        val builtIn = if (sound == AlarmSound.CUSTOM) AlarmSound.SIREN else sound
        synth = ToneSynth(builtIn).also { it.start() }
        setLevel(level)
    }

    private fun startCustom(uri: Uri): Boolean = try {
        player = MediaPlayer().apply {
            setAudioAttributes(ToneSynth.alarmAttributes())
            setDataSource(context, uri)
            isLooping = true
            prepare()
            start()
        }
        true
    } catch (e: Exception) {
        Log.w(TAG, "Custom sound unavailable, using the built-in siren", e)
        player?.release()
        player = null
        false
    }

    fun setLevel(level: Int) {
        val tempo = Escalation.toneTempo(level)
        val pitch = Escalation.tonePitch(level)
        synth?.let {
            it.tempo = tempo
            it.pitch = pitch
        }
        player?.let { mp ->
            runCatching { mp.playbackParams = mp.playbackParams.setSpeed(1f + (tempo - 1f) / 4f).setPitch(pitch) }
        }
    }

    fun stop() {
        synth?.stop()
        synth = null
        player?.let { runCatching { it.stop() }; it.release() }
        player = null
    }

    private companion object {
        const val TAG = "AlarmSoundPlayer"
    }
}
