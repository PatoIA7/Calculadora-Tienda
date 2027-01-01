package com.patoia7.calculadoratienda

import com.patoia7.calculadoratienda.ui.calculator.EvaluationResult
import com.patoia7.calculadoratienda.ui.calculator.ExpressionEvaluator
import com.patoia7.calculadoratienda.ui.model.ExpressionTerm
import com.patoia7.calculadoratienda.ui.model.Operator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressionEvaluatorTest {

    @Test
    fun evaluatesAdditionChainMatchingReference() {
        val terms = listOf(
            ExpressionTerm(operator = null, valueText = "0.80"),
            ExpressionTerm(operator = Operator.ADD, valueText = "0.25"),
            ExpressionTerm(operator = Operator.ADD, valueText = "0.25"),
            ExpressionTerm(operator = Operator.ADD, valueText = "0.50"),
            ExpressionTerm(operator = Operator.ADD, valueText = "0.20")
        )
        val result = ExpressionEvaluator.evaluate(terms)
        assertTrue(result is EvaluationResult.Success)
        assertEquals("2", (result as EvaluationResult.Success).formatted)
    }

    @Test
    fun evaluatesOperatorPrecedenceAndLabels() {
        val terms = listOf(
            ExpressionTerm(operator = null, valueText = "1.25", label = "Pan"),
            ExpressionTerm(operator = Operator.ADD, valueText = "2", label = "Leche"),
            ExpressionTerm(operator = Operator.MULTIPLY, valueText = "0.50")
        )
        val result = ExpressionEvaluator.evaluate(terms)
        assertTrue(result is EvaluationResult.Success)
        assertEquals("2.25", (result as EvaluationResult.Success).formatted)
    }

    @Test
    fun evaluatesNegativeResult() {
        val terms = listOf(
            ExpressionTerm(operator = null, valueText = "0.35"),
            ExpressionTerm(operator = Operator.ADD, valueText = "0.35"),
            ExpressionTerm(operator = Operator.ADD, valueText = "0.75"),
            ExpressionTerm(operator = Operator.ADD, valueText = "0.60"),
            ExpressionTerm(operator = Operator.ADD, valueText = "0.15"),
            ExpressionTerm(operator = Operator.SUBTRACT, valueText = "10")
        )
        val result = ExpressionEvaluator.evaluate(terms)
        assertTrue(result is EvaluationResult.Success)
        assertEquals("-7.8", (result as EvaluationResult.Success).formatted)
    }

    @Test
    fun returnsErrorOnDivideByZero() {
        val terms = listOf(
            ExpressionTerm(operator = null, valueText = "5"),
            ExpressionTerm(operator = Operator.DIVIDE, valueText = "0")
        )
        val result = ExpressionEvaluator.evaluate(terms)
        assertTrue(result is EvaluationResult.Error)
    }

    @Test
    fun appliesPercentCorrectly() {
        assertEquals("0.15", ExpressionEvaluator.applyPercent("15"))
        assertEquals("0.005", ExpressionEvaluator.applyPercent("0.5"))
    }

    @Test
    fun evaluatesLabeledStoreItems() {
        val terms = listOf(
            ExpressionTerm(operator = null, valueText = "1.15", label = "Pan"),
            ExpressionTerm(operator = Operator.ADD, valueText = "0.75", label = "Churros"),
            ExpressionTerm(operator = Operator.ADD, valueText = "2.50", label = "Sodas")
        )
        val result = ExpressionEvaluator.evaluate(terms)
        assertTrue(result is EvaluationResult.Success)
        assertEquals("4.4", (result as EvaluationResult.Success).formatted)
    }
}
