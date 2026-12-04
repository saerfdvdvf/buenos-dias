package com.despiertaya.app.alarm.sound

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import android.util.Log

/** Streams a [ToneGenerator] to an [AudioTrack] on the alarm stream (ignores silent mode and DND). */
class ToneSynth(private val sound: AlarmSound) {
    @Volatile var tempo = 1f
    @Volatile var pitch = 1f

    /** 0 mutes the output without stopping the stream (used while the audio challenge speaks). */
    @Volatile var gain = 1f
    @Volatile private var running = false
    private var thread: Thread? = null

    fun start() {
        val generator = ToneGenerator.forSound(sound, SAMPLE_RATE) ?: return
        if (running) return
        running = true
        thread = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            try {
                play(generator)
            } catch (e: Exception) {
                // An exception on this bare thread would crash the app (and the alarm with it).
                Log.w("ToneSynth", "Audio output failed", e)
            }
        }, "DespiertaYa-tone").apply { start() }
    }

    private fun play(generator: ToneGenerator) {
        val minBuffer = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val track = AudioTrack.Builder()
            .setAudioAttributes(alarmAttributes())
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(maxOf(minBuffer, CHUNK * 4))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        val floats = FloatArray(CHUNK)
        val shorts = ShortArray(CHUNK)
        try {
            track.play()
            while (running) {
                generator.fill(floats, tempo, pitch)
                for (i in floats.indices) shorts[i] = (floats[i] * gain * Short.MAX_VALUE).toInt().toShort()
                track.write(shorts, 0, shorts.size)
            }
        } finally {
            runCatching { track.stop() }
            track.release()
        }
    }

    fun stop() {
        running = false
        thread?.join(STOP_TIMEOUT_MS)
        thread = null
    }

    companion object {
        const val SAMPLE_RATE = 44_100
        private const val CHUNK = 2_048
        private const val STOP_TIMEOUT_MS = 500L

        fun alarmAttributes(): AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }
}
