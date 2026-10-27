package com.despiertaya.app.challenge.math

enum class Operator(val symbol: String) { PLUS("+"), MINUS("−"), TIMES("×") }

/** `operands[0] operators[0] operands[1] …`, with × taking precedence. [answer] is never negative. */
data class MathProblem(val operands: List<Int>, val operators: List<Operator>, val answer: Int) {
    fun text(): String = buildString {
        append(operands[0])
        operators.forEachIndexed { i, op -> append(' ').append(op.symbol).append(' ').append(operands[i + 1]) }
    }
}
