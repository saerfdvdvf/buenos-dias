package com.despiertaya.app.alarm.sound

import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ToneGeneratorTest {

    private val builtIn = listOf(AlarmSound.SIREN, AlarmSound.BEEP, AlarmSound.SCREECH)

    private fun render(sound: AlarmSound, seconds: Double, tempo: Float = 1f, pitch: Float = 1f): FloatArray {
        val gen = ToneGenerator.forSound(sound, SAMPLE_RATE)!!
        val out = FloatArray((SAMPLE_RATE * seconds).toInt())
        gen.fill(out, tempo, pitch)
        return out
    }

    @Test
    fun everyBuiltInSoundStaysWithinFullScale() {
        builtIn.forEach { sound ->
            val samples = render(sound, 2.0, tempo = 2f, pitch = 1.4f)
            assertTrue("$sound clips", samples.all { it in -1f..1f })
        }
    }

    @Test
    fun everyBuiltInSoundIsLoud() {
        builtIn.forEach { sound ->
            val samples = render(sound, 2.0)
            val peak = samples.maxOf { abs(it) }
            assertTrue("$sound peak $peak", peak > 0.6f)
        }
    }

    @Test
    fun beepHasSilentGaps() {
        val samples = render(AlarmSound.BEEP, 1.0)
        val silentMs = samples.toList().chunked(SAMPLE_RATE / 1000).count { chunk -> chunk.all { it == 0f } }
        assertTrue("silent ms = $silentMs", silentMs > 100)
    }

    @Test
    fun higherTempoMakesTheBeepPatternFaster() {
        fun onsets(tempo: Float): Int {
            val s = render(AlarmSound.BEEP, 3.0, tempo = tempo)
            var count = 0
            for (i in 1 until s.size) if (s[i - 1] == 0f && s[i] != 0f) count++
            return count
        }
        assertTrue(onsets(2f) > onsets(1f))
    }

    @Test
    fun customSoundHasNoGenerator() {
        assertNull(ToneGenerator.forSound(AlarmSound.CUSTOM, SAMPLE_RATE))
    }

    private companion object {
        const val SAMPLE_RATE = 44_100
    }
}
