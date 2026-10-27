package com.despiertaya.app.challenge.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MathGeneratorTest {

    private fun problems(difficulty: Difficulty, count: Int = 500, seed: Int = 42): List<MathProblem> {
        val generator = MathGenerator(Random(seed))
        return List(count) { generator.next(difficulty) }
    }

    /** Independent evaluator: × binds tighter than + and −. */
    private fun evaluate(p: MathProblem): Int {
        val terms = p.operands.toMutableList()
        val ops = p.operators.toMutableList()
        var i = 0
        while (i < ops.size) {
            if (ops[i] == Operator.TIMES) {
                terms[i] = terms[i] * terms[i + 1]
                terms.removeAt(i + 1)
                ops.removeAt(i)
            } else {
                i++
            }
        }
        var result = terms[0]
        ops.forEachIndexed { index, op -> result = if (op == Operator.PLUS) result + terms[index + 1] else result - terms[index + 1] }
        return result
    }

    @Test
    fun answersAreCorrectForEveryDifficulty() {
        Difficulty.entries.forEach { d -> problems(d).forEach { assertEquals(it.text(), evaluate(it), it.answer) } }
    }

    @Test
    fun answersAreNeverNegative() {
        Difficulty.entries.forEach { d -> problems(d, 2_000).forEach { assertTrue(it.text(), it.answer >= 0) } }
    }

    @Test
    fun easyUsesTwoDigitNumbersAndSingleDigitMultipliers() {
        problems(Difficulty.EASY).forEach { p ->
            assertEquals(1, p.operators.size)
            if (p.operators[0] == Operator.TIMES) {
                assertTrue(p.text(), p.operands[0] in 10..99 && p.operands[1] in 2..9)
            } else {
                assertTrue(p.text(), p.operands.all { it in 10..99 })
            }
        }
    }

    @Test
    fun mediumUsesUpToThreeDigitNumbers() {
        problems(Difficulty.MEDIUM).forEach { p ->
            assertEquals(1, p.operators.size)
            assertTrue(p.text(), p.operands.all { it in 2..999 })
            assertTrue(p.text(), p.operands.any { it >= 10 })
        }
    }

    @Test
    fun hardUsesThreeDigitSumsAndTwoDigitProducts() {
        problems(Difficulty.HARD).forEach { p ->
            if (p.operators[0] == Operator.TIMES) {
                assertTrue(p.text(), p.operands.all { it in 11..99 })
            } else {
                assertTrue(p.text(), p.operands.all { it in 100..999 })
            }
        }
    }

    @Test
    fun brutalIncludesChainedOperations() {
        val list = problems(Difficulty.BRUTAL)
        assertTrue(list.any { it.operators.size == 2 })
        assertTrue(list.any { it.operators.size == 2 && it.operators.contains(Operator.TIMES) })
    }

    @Test
    fun allThreeOperationsAppear() {
        Difficulty.entries.forEach { d ->
            val ops = problems(d, 300).flatMap { it.operators }.toSet()
            assertEquals("$d", Operator.entries.toSet(), ops)
        }
    }

    @Test
    fun sameSeedGivesSameProblems() {
        assertEquals(problems(Difficulty.HARD, 50, seed = 7), problems(Difficulty.HARD, 50, seed = 7))
    }

    @Test
    fun harderDifficultiesGiveBiggerAnswersOnAverage() {
        val averages = Difficulty.entries.map { d -> problems(d, 1_000).map { it.answer }.average() }
        for (i in 1 until averages.size) assertTrue("$averages", averages[i] > averages[i - 1])
    }

    @Test
    fun textUsesProperSymbols() {
        val p = MathProblem(listOf(12, 3, 4), listOf(Operator.TIMES, Operator.MINUS), 32)
        assertEquals("12 × 3 − 4", p.text())
    }
}
