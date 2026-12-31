package com.patoia.calculadoratienda.ui.model

import com.patoia.calculadoratienda.data.local.CalculationWithTerms
import com.patoia.calculadoratienda.ui.theme.AppThemeMode

enum class Operator(val symbol: String) {
    ADD("+"),
    SUBTRACT("-"),
    MULTIPLY("×"),
    DIVIDE("÷");

    companion object {
        fun fromSymbol(symbol: String?): Operator? {
            return entries.firstOrNull { it.symbol == symbol }
        }
    }
}

data class ExpressionTerm(
    val operator: Operator?,
    val valueText: String,
    val label: String? = null
) {
    val hasLabel: Boolean
        get() = !label.isNullOrBlank()
}

data class CalculatorUiState(
    val committedTerms: List<ExpressionTerm> = emptyList(),
    val pendingOperator: Operator? = null,
    val currentInput: String = "",
    val activeConceptLabel: String? = null,
    val isConceptInputVisible: Boolean = false,
    val conceptDraft: String = "",
    val liveResult: String = "0",
    val errorMessage: String? = null,
    val justEvaluated: Boolean = false,
    val history: List<CalculationWithTerms> = emptyList(),
    val expandedHistoryId: Long? = null,
    val isHistoryExpanded: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.PURE_BLACK
) {
    /**
     * All terms currently visible in the active expression display,
     * including the in-progress number entry if present.
     */
    val activeTerms: List<ExpressionTerm>
        get() = if (currentInput.isNotEmpty()) {
            committedTerms + ExpressionTerm(
                operator = if (committedTerms.isEmpty()) null else pendingOperator,
                valueText = currentInput,
                label = activeConceptLabel
            )
        } else {
            committedTerms
        }

    /**
     * Adaptive display trigger: switches to receipt mode as soon as any term
     * (or the active pre-entry tag) has a non-blank label.
     */
    val showReceiptLayout: Boolean
        get() = committedTerms.any { it.hasLabel } || !activeConceptLabel.isNullOrBlank()

    val inlineExpression: String
        get() = buildString {
            committedTerms.forEach { term ->
                term.operator?.let { append(it.symbol) }
                append(term.valueText)
            }
            if (committedTerms.isNotEmpty() && pendingOperator != null) {
                append(pendingOperator.symbol)
            }
            append(currentInput)
        }
}
