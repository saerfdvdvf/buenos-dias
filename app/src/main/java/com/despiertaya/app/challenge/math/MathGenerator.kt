package com.despiertaya.app.challenge.math

import kotlin.random.Random

/** Generates arithmetic problems whose size depends on the [Difficulty]. Pure and seedable. */
class MathGenerator(private val random: Random = Random.Default) {

    fun next(difficulty: Difficulty): MathProblem = when (difficulty) {
        Difficulty.EASY -> when (pickOperator()) {
            Operator.PLUS -> add(r(10..99), r(10..99))
            Operator.MINUS -> subtract(r(10..99), r(10..99))
            Operator.TIMES -> multiply(r(10..99), r(2..9))
        }
        Difficulty.MEDIUM -> when (pickOperator()) {
            Operator.PLUS -> add(r(100..999), r(10..99))
            Operator.MINUS -> subtract(r(100..999), r(10..99))
            Operator.TIMES -> if (random.nextBoolean()) multiply(r(10..99), r(3..9)) else multiply(r(11..19), r(11..29))
        }
        Difficulty.HARD -> when (pickOperator()) {
            Operator.PLUS -> add(r(100..999), r(100..999))
            Operator.MINUS -> subtract(r(100..999), r(100..999))
            Operator.TIMES -> multiply(r(11..99), r(11..99))
        }
        Difficulty.BRUTAL -> when (random.nextInt(3)) {
            0 -> multiply(r(100..999), r(11..99))
            1 -> {
                val a = r(11..99)
                val b = r(11..99)
                val c = r(100..999)
                MathProblem(listOf(a, b, c), listOf(Operator.TIMES, Operator.PLUS), a * b + c)
            }
            else -> {
                val a = r(100..999)
                val b = r(100..999)
                val c = r(100..minOf(999, a + b))
                MathProblem(listOf(a, b, c), listOf(Operator.PLUS, Operator.MINUS), a + b - c)
            }
        }
    }

    private fun pickOperator() = Operator.entries[random.nextInt(Operator.entries.size)]
    private fun r(range: IntRange) = random.nextInt(range.first, range.last + 1)

    private fun add(a: Int, b: Int) = MathProblem(listOf(a, b), listOf(Operator.PLUS), a + b)
    private fun multiply(a: Int, b: Int) = MathProblem(listOf(a, b), listOf(Operator.TIMES), a * b)

    /** Larger operand first so the result is never negative (the keypad has no minus key). */
    private fun subtract(a: Int, b: Int): MathProblem {
        val (big, small) = if (a >= b) a to b else b to a
        return MathProblem(listOf(big, small), listOf(Operator.MINUS), big - small)
    }
}
