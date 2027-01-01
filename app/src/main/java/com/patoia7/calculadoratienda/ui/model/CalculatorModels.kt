package com.patoia7.calculadoratienda.ui.model

import com.patoia7.calculadoratienda.data.local.CalculationWithTerms
import com.patoia7.calculadoratienda.ui.theme.AppThemeMode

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
    val isHistoryScreenVisible: Boolean = false,
    val historySearchQuery: String = "",
    val isSettingsDialogVisible: Boolean = false,
    val lastSavedCalculationId: Long? = null,
    val lastSavedCalculationTitle: String? = null,
    val showNameAccountPill: Boolean = false,
    val isNameAccountDialogVisible: Boolean = false,
    val accountNameDraft: String = "",
    val themeMode: AppThemeMode = AppThemeMode.PURE_BLACK
) {
    /**
     * Calculations filtered in real time by title, concept labels, expression text, or amounts/totals.
     */
    val filteredHistory: List<CalculationWithTerms>
        get() {
            val query = historySearchQuery.trim()
            if (query.isEmpty()) return history
            val normalizedQuery = query.lowercase()
            return history.filter { entry ->
                val calc = entry.calculation
                (calc.title?.lowercase()?.contains(normalizedQuery) == true) ||
                    calc.expressionText.lowercase().contains(normalizedQuery) ||
                    calc.resultText.lowercase().contains(normalizedQuery) ||
                    entry.terms.any { term ->
                        (term.label?.lowercase()?.contains(normalizedQuery) == true) ||
                            term.valueText.lowercase().contains(normalizedQuery)
                    }
            }
        }
    /**
     * All terms currently visible in the active expression display,
     * including the in-progress number entry if present and parseable.
     */
    val activeTerms: List<ExpressionTerm>
        get() {
            val hasParseableInput = currentInput.isNotEmpty() &&
                currentInput != "." &&
                currentInput != "-"
            return if (hasParseableInput) {
                committedTerms + ExpressionTerm(
                    operator = if (committedTerms.isEmpty()) null else pendingOperator,
                    valueText = currentInput,
                    label = activeConceptLabel
                )
            } else {
                committedTerms
            }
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
