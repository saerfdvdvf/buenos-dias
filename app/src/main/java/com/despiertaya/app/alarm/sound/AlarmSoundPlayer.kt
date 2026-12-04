package com.despiertaya.app.alarm.sound

import android.content.Context
import android.media.AudioFocusRequest
import android.media.AudioManager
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
    private val audio = context.getSystemService(AudioManager::class.java)

    /** Pauses music and other audio while the alarm rings. */
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(ToneSynth.alarmAttributes())
        .build()

    fun start(sound: AlarmSound, customUri: String?, level: Int) {
        stop()
        audio.requestAudioFocus(focus)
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
            // A file that fails mid-playback falls back to the siren instead of going silent.
            setOnErrorListener { _, _, _ ->
                Log.w(TAG, "Custom sound failed while playing, using the built-in siren")
                fallBackToSiren()
                true
            }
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

    private var lastLevel = 0
    private var muted = false

    /** Pauses the sound (keeping the alarm active), e.g. while the audio challenge speaks. */
    fun setMuted(mute: Boolean) {
        if (mute == muted) return
        muted = mute
        synth?.gain = if (mute) 0f else 1f
        player?.setVolume(if (mute) 0f else 1f, if (mute) 0f else 1f)
    }

    private fun fallBackToSiren() {
        player?.release()
        player = null
        synth = ToneSynth(AlarmSound.SIREN).also { it.start() }
        setLevel(lastLevel)
    }

    fun setLevel(level: Int) {
        lastLevel = level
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
        audio.abandonAudioFocusRequest(focus)
    }

    private companion object {
        const val TAG = "AlarmSoundPlayer"
    }
}
