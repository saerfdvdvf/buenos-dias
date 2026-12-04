package com.despiertaya.app.challenge.audio

import com.despiertaya.app.challenge.math.Difficulty
import kotlin.random.Random

/**
 * Audio challenge for blind and low-vision users: the phone speaks a sequence of digits and the
 * user types it on the keypad. Longer sequences for harder difficulties.
 */
object DigitChallenge {
    fun length(difficulty: Difficulty): Int = 4 + difficulty.ordinal

    fun next(random: Random, difficulty: Difficulty): String =
        (1..length(difficulty)).joinToString("") { random.nextInt(10).toString() }

    /** One digit at a time, separated by commas so text-to-speech pauses between them. */
    fun spoken(digits: String): String = digits.toList().joinToString(", ")

    fun matches(expected: String, typed: String): Boolean {
        val clean = typed.filter { it.isDigit() }
        return clean.isNotEmpty() && clean == expected
    }
}

/** Several sequences in a row; a mistake replaces the sequence and is counted. */
class AudioSession(private val random: Random, private val difficulty: Difficulty, rounds: Int) {
    val total: Int = rounds.coerceIn(1, MAX_ROUNDS)
    var solved = 0
        private set
    var wrongAttempts = 0
        private set
    var current: String = DigitChallenge.next(random, difficulty)
        private set

    val isComplete: Boolean get() = solved >= total

    fun submit(typed: String): Boolean {
        val correct = DigitChallenge.matches(current, typed)
        if (correct) solved++ else wrongAttempts++
        if (!isComplete) {
            var next = DigitChallenge.next(random, difficulty)
            while (next == current) next = DigitChallenge.next(random, difficulty)
            current = next
        }
        return correct
    }

    private companion object {
        const val MAX_ROUNDS = 5
    }
}
