package com.patoia7.calculadoratienda.ui.calculator

import com.patoia7.calculadoratienda.ui.model.ExpressionTerm
import com.patoia7.calculadoratienda.ui.model.Operator
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

sealed interface EvaluationResult {
    data class Success(val formatted: String, val value: BigDecimal) : EvaluationResult
    data object Empty : EvaluationResult
    data class Error(val message: String) : EvaluationResult
}

object ExpressionEvaluator {
    private val mathContext = MathContext(16, RoundingMode.HALF_UP)
    private val hundred = BigDecimal(100)

    fun evaluate(terms: List<ExpressionTerm>): EvaluationResult {
        if (terms.isEmpty()) return EvaluationResult.Empty

        val values = ArrayList<BigDecimal>(terms.size)
        val operators = ArrayList<Operator>(terms.size)

        for ((index, term) in terms.withIndex()) {
            val parsed = parseValue(term.valueText) ?: return EvaluationResult.Empty
            values.add(parsed)
            if (index > 0) {
                operators.add(term.operator ?: Operator.ADD)
            }
        }

        // First pass: evaluate multiplication and division left-to-right.
        val reducedValues = mutableListOf(values[0])
        val reducedOperators = mutableListOf<Operator>()

        for (i in operators.indices) {
            val op = operators[i]
            val next = values[i + 1]
            when (op) {
                Operator.MULTIPLY -> {
                    val prev = reducedValues.removeAt(reducedValues.lastIndex)
                    reducedValues.add(prev.multiply(next, mathContext))
                }
                Operator.DIVIDE -> {
                    if (next.compareTo(BigDecimal.ZERO) == 0) {
                        return EvaluationResult.Error("Error")
                    }
                    val prev = reducedValues.removeAt(reducedValues.lastIndex)
                    reducedValues.add(prev.divide(next, mathContext))
                }
                Operator.ADD, Operator.SUBTRACT -> {
                    reducedValues.add(next)
                    reducedOperators.add(op)
                }
            }
        }

        // Second pass: evaluate addition and subtraction left-to-right.
        var total = reducedValues[0]
        for (i in reducedOperators.indices) {
            val next = reducedValues[i + 1]
            total = when (reducedOperators[i]) {
                Operator.ADD -> total.add(next, mathContext)
                Operator.SUBTRACT -> total.subtract(next, mathContext)
                else -> total
            }
        }

        return EvaluationResult.Success(format(total), total)
    }

    fun applyPercent(input: String): String {
        val raw = input.ifEmpty { return "" }
        val number = raw.toBigDecimalOrNull() ?: return raw
        val divided = number.divide(hundred, mathContext)
        return format(divided)
    }

    fun format(value: BigDecimal): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
        val rounded = value.setScale(10, RoundingMode.HALF_UP).stripTrailingZeros()
        return rounded.toPlainString()
    }

    private fun parseValue(text: String): BigDecimal? {
        if (text.isBlank() || text == "." || text == "-") return null
        val normalized = if (text.endsWith(".")) text.dropLast(1) else text
        return normalized.toBigDecimalOrNull()
    }
}
