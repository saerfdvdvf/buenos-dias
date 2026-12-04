package com.despiertaya.app.challenge.audio

import com.despiertaya.app.challenge.math.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DigitChallengeTest {

    @Test
    fun harderDifficultiesSpeakLongerSequences() {
        val lengths = Difficulty.entries.map { DigitChallenge.next(Random(1), it).length }
        assertEquals(listOf(4, 5, 6, 7), lengths)
        assertTrue(DigitChallenge.next(Random(2), Difficulty.HARD).all { it.isDigit() })
    }

    @Test
    fun spokenTextSeparatesEveryDigitForClearSpeech() {
        assertEquals("4, 0, 7", DigitChallenge.spoken("407"))
    }

    @Test
    fun answersIgnoreSpacesAndSeparators() {
        assertTrue(DigitChallenge.matches("4071", " 40 7-1 "))
        assertFalse(DigitChallenge.matches("4071", "4072"))
        assertFalse(DigitChallenge.matches("4071", ""))
    }

    @Test
    fun sessionNeedsSeveralRoundsAndReplacesTheSequenceAfterAMistake() {
        val s = AudioSession(Random(3), Difficulty.EASY, rounds = 2)
        val first = s.current
        assertFalse(s.submit("0000x"))
        assertEquals(1, s.wrongAttempts)
        assertNotEquals(first, s.current)
        assertTrue(s.submit(s.current))
        assertFalse(s.isComplete)
        assertTrue(s.submit(s.current))
        assertTrue(s.isComplete)
    }
}
