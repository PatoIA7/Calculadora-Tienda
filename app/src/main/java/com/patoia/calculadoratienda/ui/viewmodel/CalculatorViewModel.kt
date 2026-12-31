package com.patoia.calculadoratienda.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.patoia.calculadoratienda.data.local.CalculationWithTerms
import com.patoia.calculadoratienda.data.local.ThemePreferences
import com.patoia.calculadoratienda.data.repository.CalculationRepository
import com.patoia.calculadoratienda.ui.calculator.EvaluationResult
import com.patoia.calculadoratienda.ui.calculator.ExpressionEvaluator
import com.patoia.calculadoratienda.ui.model.CalculatorUiState
import com.patoia.calculadoratienda.ui.model.ExpressionTerm
import com.patoia.calculadoratienda.ui.model.Operator
import com.patoia.calculadoratienda.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CalculatorViewModel(
    private val repository: CalculationRepository,
    private val themePreferences: ThemePreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CalculatorUiState(themeMode = themePreferences.loadThemeMode())
    )
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.history.collect { items ->
                _uiState.update { it.copy(history = items) }
            }
        }
    }

    fun onDigitPressed(digit: String) {
        _uiState.update { state ->
            val baseState = if (state.justEvaluated) {
                state.copy(
                    committedTerms = emptyList(),
                    pendingOperator = null,
                    currentInput = "",
                    justEvaluated = false,
                    errorMessage = null
                )
            } else {
                state.copy(errorMessage = null)
            }

            val current = baseState.currentInput
            val updated = when {
                digit == "00" && current.isEmpty() -> "0"
                digit == "00" && current == "0" -> "0"
                current == "0" && digit != "." -> digit
                else -> current + digit
            }
            if (updated.length > 15) {
                return@update baseState
            }
            recalculate(baseState.copy(currentInput = updated))
        }
    }

    fun onDecimalPressed() {
        _uiState.update { state ->
            val baseState = if (state.justEvaluated) {
                state.copy(
                    committedTerms = emptyList(),
                    pendingOperator = null,
                    currentInput = "",
                    justEvaluated = false,
                    errorMessage = null
                )
            } else {
                state.copy(errorMessage = null)
            }

            val current = baseState.currentInput
            if (current.contains(".")) {
                return@update baseState
            }
            val updated = if (current.isEmpty()) "0." else "$current."
            recalculate(baseState.copy(currentInput = updated))
        }
    }

    fun onOperatorPressed(operator: Operator) {
        _uiState.update { state ->
            val working = if (state.justEvaluated) {
                state.copy(justEvaluated = false, errorMessage = null)
            } else {
                state.copy(errorMessage = null)
            }

            val next = if (working.currentInput.isNotEmpty() && working.currentInput != ".") {
                val term = ExpressionTerm(
                    operator = if (working.committedTerms.isEmpty()) null else working.pendingOperator,
                    valueText = normalizeNumberText(working.currentInput),
                    label = working.activeConceptLabel?.trim()?.takeIf { it.isNotEmpty() }
                )
                working.copy(
                    committedTerms = working.committedTerms + term,
                    pendingOperator = operator,
                    currentInput = "",
                    activeConceptLabel = null,
                    isConceptInputVisible = false,
                    conceptDraft = ""
                )
            } else if (working.committedTerms.isNotEmpty()) {
                working.copy(pendingOperator = operator)
            } else {
                working
            }

            recalculate(next)
        }
    }

    fun onPercentPressed() {
        _uiState.update { state ->
            if (state.currentInput.isEmpty()) return@update state
            val converted = ExpressionEvaluator.applyPercent(state.currentInput)
            recalculate(state.copy(currentInput = converted, justEvaluated = false, errorMessage = null))
        }
    }

    fun onBackspacePressed() {
        _uiState.update { state ->
            if (state.justEvaluated) {
                return@update state.copy(
                    committedTerms = emptyList(),
                    pendingOperator = null,
                    currentInput = "",
                    activeConceptLabel = null,
                    isConceptInputVisible = false,
                    conceptDraft = "",
                    liveResult = "0",
                    errorMessage = null,
                    justEvaluated = false
                )
            }

            val next = when {
                state.currentInput.isNotEmpty() -> {
                    state.copy(currentInput = state.currentInput.dropLast(1))
                }
                state.pendingOperator != null && state.committedTerms.isNotEmpty() -> {
                    val last = state.committedTerms.last()
                    val remaining = state.committedTerms.dropLast(1)
                    state.copy(
                        committedTerms = remaining,
                        pendingOperator = last.operator,
                        currentInput = last.valueText,
                        activeConceptLabel = last.label
                    )
                }
                state.committedTerms.isNotEmpty() -> {
                    val last = state.committedTerms.last()
                    val remaining = state.committedTerms.dropLast(1)
                    state.copy(
                        committedTerms = remaining,
                        pendingOperator = last.operator,
                        currentInput = last.valueText,
                        activeConceptLabel = last.label
                    )
                }
                else -> state
            }
            recalculate(next.copy(errorMessage = null))
        }
    }

    fun onClearPressed() {
        _uiState.update { state ->
            state.copy(
                committedTerms = emptyList(),
                pendingOperator = null,
                currentInput = "",
                activeConceptLabel = null,
                isConceptInputVisible = false,
                conceptDraft = "",
                liveResult = "0",
                errorMessage = null,
                justEvaluated = false
            )
        }
    }

    fun onEqualsPressed() {
        val currentState = _uiState.value
        val finalTerms = buildFinalTerms(currentState)
        if (finalTerms.isEmpty()) return

        when (val result = ExpressionEvaluator.evaluate(finalTerms)) {
            is EvaluationResult.Success -> {
                val expressionText = buildExpressionString(finalTerms)
                val resultText = result.formatted

                viewModelScope.launch {
                    repository.saveCalculation(
                        terms = finalTerms,
                        expressionText = expressionText,
                        resultText = resultText
                    )
                }

                _uiState.update { state ->
                    state.copy(
                        committedTerms = emptyList(),
                        pendingOperator = null,
                        currentInput = resultText,
                        activeConceptLabel = null,
                        isConceptInputVisible = false,
                        conceptDraft = "",
                        liveResult = resultText,
                        errorMessage = null,
                        justEvaluated = true
                    )
                }
            }
            is EvaluationResult.Error -> {
                _uiState.update { it.copy(errorMessage = result.message, liveResult = result.message) }
            }
            EvaluationResult.Empty -> Unit
        }
    }

    fun onOpenConceptInput() {
        _uiState.update { state ->
            state.copy(
                isConceptInputVisible = true,
                conceptDraft = state.activeConceptLabel.orEmpty()
            )
        }
    }

    fun onConceptDraftChanged(draft: String) {
        _uiState.update { it.copy(conceptDraft = draft.take(32)) }
    }

    fun onConfirmConcept() {
        _uiState.update { state ->
            val cleaned = state.conceptDraft.trim().takeIf { it.isNotEmpty() }
            state.copy(
                activeConceptLabel = cleaned,
                isConceptInputVisible = false,
                conceptDraft = cleaned.orEmpty()
            )
        }
    }

    fun onDismissConceptInput() {
        _uiState.update { state ->
            state.copy(
                isConceptInputVisible = false,
                conceptDraft = state.activeConceptLabel.orEmpty()
            )
        }
    }

    fun onClearActiveConcept() {
        _uiState.update { state ->
            state.copy(
                activeConceptLabel = null,
                isConceptInputVisible = false,
                conceptDraft = ""
            )
        }
    }

    fun onToggleHistoryItem(id: Long) {
        _uiState.update { state ->
            state.copy(
                expandedHistoryId = if (state.expandedHistoryId == id) null else id
            )
        }
    }

    fun onToggleHistoryPanel() {
        _uiState.update { it.copy(isHistoryExpanded = !it.isHistoryExpanded) }
    }

    fun onReuseHistoryResult(entry: CalculationWithTerms) {
        _uiState.update { state ->
            recalculate(
                state.copy(
                    committedTerms = emptyList(),
                    pendingOperator = null,
                    currentInput = entry.calculation.resultText,
                    activeConceptLabel = null,
                    isConceptInputVisible = false,
                    conceptDraft = "",
                    justEvaluated = false,
                    errorMessage = null
                )
            )
        }
    }

    fun onDeleteHistoryEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteCalculation(id)
        }
        _uiState.update { state ->
            if (state.expandedHistoryId == id) {
                state.copy(expandedHistoryId = null)
            } else {
                state
            }
        }
    }

    fun onClearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
        _uiState.update { it.copy(expandedHistoryId = null) }
    }

    fun onThemeModeSelected(mode: AppThemeMode) {
        themePreferences.saveThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    private fun buildFinalTerms(state: CalculatorUiState): List<ExpressionTerm> {
        val terms = state.committedTerms.toMutableList()
        if (state.currentInput.isNotEmpty() && state.currentInput != ".") {
            terms.add(
                ExpressionTerm(
                    operator = if (terms.isEmpty()) null else state.pendingOperator,
                    valueText = normalizeNumberText(state.currentInput),
                    label = state.activeConceptLabel?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }
        return terms
    }

    private fun buildExpressionString(terms: List<ExpressionTerm>): String {
        return buildString {
            terms.forEach { term ->
                term.operator?.let { append(it.symbol) }
                append(term.valueText)
            }
        }
    }

    private fun normalizeNumberText(value: String): String {
        return if (value.endsWith(".")) value.dropLast(1).ifEmpty { "0" } else value
    }

    private fun recalculate(state: CalculatorUiState): CalculatorUiState {
        val terms = state.activeTerms
        if (terms.isEmpty()) {
            return state.copy(liveResult = "0", errorMessage = null)
        }
        return when (val result = ExpressionEvaluator.evaluate(terms)) {
            is EvaluationResult.Success -> state.copy(liveResult = result.formatted, errorMessage = null)
            is EvaluationResult.Error -> state.copy(liveResult = result.message, errorMessage = result.message)
            EvaluationResult.Empty -> state.copy(liveResult = "0", errorMessage = null)
        }
    }

    class Factory(
        private val repository: CalculationRepository,
        private val themePreferences: ThemePreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CalculatorViewModel::class.java)) {
                return CalculatorViewModel(repository, themePreferences) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
