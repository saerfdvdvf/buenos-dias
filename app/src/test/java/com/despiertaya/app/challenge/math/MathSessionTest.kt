package com.despiertaya.app.challenge.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MathSessionTest {

    private fun session(total: Int = 3) = MathSession(MathGenerator(Random(1)), Difficulty.MEDIUM, total)

    @Test
    fun completesAfterTheRequiredNumberOfCorrectAnswers() {
        val s = session(3)
        repeat(3) {
            assertFalse(s.isComplete)
            assertTrue(s.submit(s.current.answer))
        }
        assertTrue(s.isComplete)
        assertEquals(3, s.solved)
        assertEquals(0, s.wrongAttempts)
    }

    @Test
    fun wrongAnswerGeneratesANewProblemAndDoesNotAdvance() {
        val s = session(2)
        val before = s.current
        assertFalse(s.submit(before.answer + 1))
        assertEquals(0, s.solved)
        assertEquals(1, s.wrongAttempts)
        assertNotEquals(before, s.current)
    }

    @Test
    fun totalIsAtLeastOne() {
        val s = MathSession(MathGenerator(Random(1)), Difficulty.EASY, 0)
        assertEquals(1, s.total)
    }
}
