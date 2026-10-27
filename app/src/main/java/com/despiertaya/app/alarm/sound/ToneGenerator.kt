package com.despiertaya.app.alarm.sound

import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Synthesises the built-in alarm sounds sample by sample (mono, -1..1). Pure Kotlin so it can be
 * unit-tested; [ToneSynth] streams the samples to an AudioTrack.
 *
 * [fill] takes a tempo multiplier (rhythm speed) and a pitch multiplier, both driven by escalation.
 */
abstract class ToneGenerator(protected val sampleRate: Int) {
    /** Rhythm clock in seconds, advanced by the tempo multiplier. */
    protected var clock = 0.0
    protected var phase = 0.0

    fun fill(out: FloatArray, tempo: Float, pitch: Float) {
        val dt = 1.0 / sampleRate
        for (i in out.indices) {
            out[i] = (next(pitch) * AMPLITUDE).toFloat().coerceIn(-1f, 1f)
            clock += dt * tempo
        }
    }

    /** Next raw sample in -1..1 at the current [clock]. */
    protected abstract fun next(pitch: Float): Double

    protected fun advance(frequency: Double) {
        phase += 2 * PI * frequency / sampleRate
        if (phase > 2 * PI) phase -= 2 * PI
    }

    /** Rising/falling siren between 650 and 1500 Hz with a harsh third harmonic. */
    private class Siren(sampleRate: Int) : ToneGenerator(sampleRate) {
        override fun next(pitch: Float): Double {
            val pos = (clock % PERIOD) / PERIOD
            val triangle = if (pos < 0.5) pos * 2 else 2 - pos * 2
            advance((650 + 850 * triangle) * pitch)
            return 0.75 * sin(phase) + 0.25 * sin(3 * phase)
        }

        companion object { const val PERIOD = 1.6 }
    }

    /** Groups of four sharp 2.9 kHz beeps followed by a short pause. */
    private class Beep(sampleRate: Int) : ToneGenerator(sampleRate) {
        override fun next(pitch: Float): Double {
            val pos = clock % PERIOD
            val on = pos < BEEPS * SLOT && (pos % SLOT) < ON
            advance(2900.0 * pitch)
            return if (on) tanh(4 * sin(phase)) else 0.0
        }

        companion object {
            const val BEEPS = 4
            const val ON = 0.11
            const val SLOT = 0.18
            const val PERIOD = 0.9
        }
    }

    /** Frequency-modulated sawtooth mixed with noise, chopped at 9 Hz. */
    private class Screech(sampleRate: Int) : ToneGenerator(sampleRate) {
        private val random = Random(7)
        override fun next(pitch: Float): Double {
            val wobble = 300 * sin(2 * PI * 23 * clock)
            advance((1700 + wobble) * pitch)
            val saw = (phase / PI) - 1
            val noise = random.nextDouble(-1.0, 1.0)
            val chop = if (sin(2 * PI * 9 * clock) > -0.3) 1.0 else 0.2
            return (0.65 * saw + 0.35 * noise) * chop
        }
    }

    companion object {
        private const val AMPLITUDE = 0.95

        fun forSound(sound: AlarmSound, sampleRate: Int): ToneGenerator? = when (sound) {
            AlarmSound.SIREN -> Siren(sampleRate)
            AlarmSound.BEEP -> Beep(sampleRate)
            AlarmSound.SCREECH -> Screech(sampleRate)
            AlarmSound.CUSTOM -> null
        }
    }
}
