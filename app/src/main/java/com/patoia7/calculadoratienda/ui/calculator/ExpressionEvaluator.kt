package com.patoia7.calculadoratienda.ui.calculator

import com.patoia7.calculadoratienda.ui.model.ExpressionTerm
import com.patoia7.calculadoratienda.ui.model.Operator
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

sealed interface EvaluationResult {
    data class Success(
        val formatted: String,
        val value: BigDecimal,
        val percentCaption: String? = null
    ) : EvaluationResult
    data object Empty : EvaluationResult
    data class Error(val message: String) : EvaluationResult
}

object ExpressionEvaluator {
    private val mathContext = MathContext(16, RoundingMode.HALF_UP)
    private val hundred = BigDecimal(100)

    private data class ParsedTerm(
        val value: BigDecimal,
        val isPercent: Boolean
    )

    fun evaluate(terms: List<ExpressionTerm>): EvaluationResult {
        if (terms.isEmpty()) return EvaluationResult.Empty

        val parsedTerms = ArrayList<ParsedTerm>(terms.size)
        val operators = ArrayList<Operator>(terms.size)

        for ((index, term) in terms.withIndex()) {
            val parsed = parseTerm(term.valueText) ?: return EvaluationResult.Empty
            parsedTerms.add(parsed)
            if (index > 0) {
                operators.add(term.operator ?: Operator.ADD)
            }
        }

        // Convert a standalone leading percentage term (e.g. "15%" -> 0.15).
        val firstTerm = if (parsedTerms[0].isPercent) {
            ParsedTerm(
                value = parsedTerms[0].value.divide(hundred, mathContext),
                isPercent = false
            )
        } else {
            parsedTerms[0]
        }

        // First pass: evaluate multiplication and division left-to-right.
        val reducedTerms = mutableListOf(firstTerm)
        val reducedOperators = mutableListOf<Operator>()

        for (i in operators.indices) {
            val op = operators[i]
            val next = parsedTerms[i + 1]
            when (op) {
                Operator.MULTIPLY -> {
                    val prev = reducedTerms.removeAt(reducedTerms.lastIndex)
                    val factor = if (next.isPercent) {
                        next.value.divide(hundred, mathContext)
                    } else {
                        next.value
                    }
                    reducedTerms.add(
                        ParsedTerm(
                            value = prev.value.multiply(factor, mathContext),
                            isPercent = false
                        )
                    )
                }
                Operator.DIVIDE -> {
                    val divisor = if (next.isPercent) {
                        next.value.divide(hundred, mathContext)
                    } else {
                        next.value
                    }
                    if (divisor.compareTo(BigDecimal.ZERO) == 0) {
                        return EvaluationResult.Error("Error")
                    }
                    val prev = reducedTerms.removeAt(reducedTerms.lastIndex)
                    reducedTerms.add(
                        ParsedTerm(
                            value = prev.value.divide(divisor, mathContext),
                            isPercent = false
                        )
                    )
                }
                Operator.ADD, Operator.SUBTRACT -> {
                    reducedTerms.add(next)
                    reducedOperators.add(op)
                }
            }
        }

        // Second pass: evaluate addition and subtraction left-to-right.
        // For "+ B%" and "- B%", apply B% relative to the running subtotal.
        var total = reducedTerms[0].value
        var percentCaption: String? = null

        for (i in reducedOperators.indices) {
            val op = reducedOperators[i]
            val next = reducedTerms[i + 1]
            if (next.isPercent) {
                val delta = total.multiply(next.value, mathContext).divide(hundred, mathContext)
                val pctLabel = format(next.value)
                val deltaLabel = format(delta)
                when (op) {
                    Operator.ADD -> {
                        total = total.add(delta, mathContext)
                        percentCaption = "+$pctLabel% = $deltaLabel"
                    }
                    Operator.SUBTRACT -> {
                        total = total.subtract(delta, mathContext)
                        percentCaption = "-$pctLabel% = $deltaLabel"
                    }
                    else -> Unit
                }
            } else {
                total = when (op) {
                    Operator.ADD -> total.add(next.value, mathContext)
                    Operator.SUBTRACT -> total.subtract(next.value, mathContext)
                    else -> total
                }
            }
        }

        return EvaluationResult.Success(
            formatted = format(total),
            value = total,
            percentCaption = percentCaption
        )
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

    private fun parseTerm(text: String): ParsedTerm? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val isPercent = trimmed.endsWith("%")
        val numericPart = if (isPercent) trimmed.dropLast(1) else trimmed
        val parsed = parseValue(numericPart) ?: return null
        return ParsedTerm(value = parsed, isPercent = isPercent)
    }

    private fun parseValue(text: String): BigDecimal? {
        if (text.isBlank() || text == "." || text == "-") return null
        val normalized = if (text.endsWith(".")) text.dropLast(1) else text
        return normalized.toBigDecimalOrNull()
    }
}
