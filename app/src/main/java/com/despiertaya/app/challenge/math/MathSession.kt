package com.despiertaya.app.challenge.math

/** Several problems in a row. A wrong answer replaces the problem and is counted. */
class MathSession(
    private val generator: MathGenerator,
    private val difficulty: Difficulty,
    total: Int,
) {
    val total: Int = total.coerceAtLeast(1)
    var solved: Int = 0
        private set
    var wrongAttempts: Int = 0
        private set
    var current: MathProblem = generator.next(difficulty)
        private set

    val isComplete: Boolean get() = solved >= total

    /** Returns true when [answer] is correct. Either way a new problem is generated. */
    fun submit(answer: Int): Boolean {
        val correct = answer == current.answer
        if (correct) solved++ else wrongAttempts++
        if (!isComplete) current = nextDifferentFrom(current)
        return correct
    }

    private fun nextDifferentFrom(previous: MathProblem): MathProblem {
        var candidate = generator.next(difficulty)
        while (candidate == previous) candidate = generator.next(difficulty)
        return candidate
    }
}
