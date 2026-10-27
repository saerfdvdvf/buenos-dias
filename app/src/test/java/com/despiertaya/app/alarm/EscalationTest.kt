package com.despiertaya.app.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EscalationTest {

    @Test
    fun levelStartsAtZeroAndRisesEveryFullMinute() {
        assertEquals(0, Escalation.level(0, enabled = true))
        assertEquals(0, Escalation.level(59_999, enabled = true))
        assertEquals(1, Escalation.level(60_000, enabled = true))
        assertEquals(2, Escalation.level(125_000, enabled = true))
    }

    @Test
    fun levelIsCappedAtMax() {
        assertEquals(Escalation.MAX_LEVEL, Escalation.level(60L * 60_000, enabled = true))
    }

    @Test
    fun levelIsZeroWhenEscalationDisabled() {
        assertEquals(0, Escalation.level(10L * 60_000, enabled = false))
    }

    @Test
    fun negativeElapsedTimeIsLevelZero() {
        assertEquals(0, Escalation.level(-5_000, enabled = true))
    }

    @Test
    fun defaultFlashIsOncePerSecond() {
        assertEquals(1.0, Escalation.flashHz(0), 0.0001)
    }

    @Test
    fun flashSpeedsUpWithLevel() {
        assertTrue(Escalation.flashHz(3) > Escalation.flashHz(0))
    }

    @Test
    fun flashNeverExceedsSafeLimit() {
        // WCAG 2.3.1: never more than 3 flashes per second. Our hard cap is 2.0.
        for (level in -5..100) {
            val hz = Escalation.flashHz(level)
            assertTrue("level $level -> $hz Hz", hz <= Escalation.MAX_FLASH_HZ)
            assertTrue("level $level -> $hz Hz", hz < 3.0)
        }
        assertEquals(2.0, Escalation.MAX_FLASH_HZ, 0.0)
    }

    @Test
    fun toneGetsFasterAndHigherWithLevel() {
        assertEquals(1f, Escalation.toneTempo(0), 0.0001f)
        assertEquals(1f, Escalation.tonePitch(0), 0.0001f)
        for (level in 1..Escalation.MAX_LEVEL) {
            assertTrue(Escalation.toneTempo(level) > Escalation.toneTempo(level - 1))
            assertTrue(Escalation.tonePitch(level) > Escalation.tonePitch(level - 1))
        }
    }

    @Test
    fun vibrationGetsDenserWithLevel() {
        for (level in 1..Escalation.MAX_LEVEL) {
            val before = Escalation.vibrationPattern(level - 1)
            val now = Escalation.vibrationPattern(level)
            // Pattern = [delay, on, off]; the pause between pulses shrinks.
            assertTrue("level $level", now[2] < before[2])
            assertTrue("level $level", now[1] + now[2] < before[1] + before[2])
        }
    }

    @Test
    fun vibrationPatternStartsImmediately() {
        assertEquals(0L, Escalation.vibrationPattern(0)[0])
    }
}
