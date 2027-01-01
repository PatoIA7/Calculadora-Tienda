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

enum class CalculatorMode {
    BASIC,
    PROFIT_MARGIN
}

data class ProfitMarginState(
    val costInput: String = "",
    val unitsInput: String = "1",
    val percentInput: String = "10",
    val conceptInput: String = ""
)

data class CalculatorUiState(
    val activeMode: CalculatorMode = CalculatorMode.BASIC,
    val profitMarginState: ProfitMarginState = ProfitMarginState(),
    val terms: List<ExpressionTerm> = emptyList(),
    val cursorTermIndex: Int = 0,
    val cursorCharOffset: Int = 0,
    val isConceptDialogVisible: Boolean = false,
    val editingConceptTermIndex: Int? = null,
    val conceptDraft: String = "",
    val liveResult: String = "0",
    val percentCaption: String? = null,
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
     * The term where the editing cursor is currently positioned, if any.
     */
    val activeTerm: ExpressionTerm?
        get() = terms.getOrNull(cursorTermIndex)

    /**
     * The concept label belonging to the term currently containing the cursor.
     */
    val activeConceptLabel: String?
        get() = activeTerm?.label?.trim()?.takeIf { it.isNotEmpty() }

    /**
     * All parseable terms in the active expression for live evaluation.
     */
    val activeTerms: List<ExpressionTerm>
        get() = terms.filter { term ->
            term.valueText.isNotEmpty() &&
                term.valueText != "." &&
                term.valueText != "-"
        }

    val editingConceptHasExistingLabel: Boolean
        get() {
            val idx = editingConceptTermIndex ?: return false
            return !terms.getOrNull(idx)?.label.isNullOrBlank()
        }

    val editingConceptValueText: String?
        get() {
            val idx = editingConceptTermIndex ?: return null
            return terms.getOrNull(idx)?.valueText?.takeIf { it.isNotEmpty() }
        }

    val inlineExpression: String
        get() = buildString {
            terms.forEachIndexed { index, term ->
                if (index > 0) {
                    term.operator?.let { append(it.symbol) }
                }
                append(term.valueText)
            }
        }
}
