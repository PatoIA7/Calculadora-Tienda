package com.patoia7.calculadoratienda.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.patoia7.calculadoratienda.data.local.CalculationWithTerms
import com.patoia7.calculadoratienda.data.local.ThemePreferences
import com.patoia7.calculadoratienda.data.repository.CalculationRepository
import com.patoia7.calculadoratienda.ui.calculator.EvaluationResult
import com.patoia7.calculadoratienda.ui.calculator.ExpressionEvaluator
import com.patoia7.calculadoratienda.ui.model.CalculatorUiState
import com.patoia7.calculadoratienda.ui.model.ExpressionTerm
import com.patoia7.calculadoratienda.ui.model.Operator
import com.patoia7.calculadoratienda.ui.theme.AppThemeMode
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
                    errorMessage = null,
                    showNameAccountPill = false,
                    lastSavedCalculationId = null,
                    lastSavedCalculationTitle = null,
                    isNameAccountDialogVisible = false,
                    accountNameDraft = ""
                )
            } else {
                state.copy(
                    errorMessage = null,
                    showNameAccountPill = false
                )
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
                    errorMessage = null,
                    showNameAccountPill = false,
                    lastSavedCalculationId = null,
                    lastSavedCalculationTitle = null,
                    isNameAccountDialogVisible = false,
                    accountNameDraft = ""
                )
            } else {
                state.copy(
                    errorMessage = null,
                    showNameAccountPill = false
                )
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
                state.copy(
                    justEvaluated = false,
                    errorMessage = null,
                    showNameAccountPill = false,
                    lastSavedCalculationId = null,
                    lastSavedCalculationTitle = null,
                    isNameAccountDialogVisible = false,
                    accountNameDraft = ""
                )
            } else {
                state.copy(
                    errorMessage = null,
                    showNameAccountPill = false
                )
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
            recalculate(
                state.copy(
                    currentInput = converted,
                    justEvaluated = false,
                    errorMessage = null,
                    showNameAccountPill = false
                )
            )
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
                    justEvaluated = false,
                    showNameAccountPill = false,
                    lastSavedCalculationId = null,
                    lastSavedCalculationTitle = null,
                    isNameAccountDialogVisible = false,
                    accountNameDraft = ""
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
            recalculate(next.copy(errorMessage = null, showNameAccountPill = false))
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
                justEvaluated = false,
                showNameAccountPill = false,
                lastSavedCalculationId = null,
                lastSavedCalculationTitle = null,
                isNameAccountDialogVisible = false,
                accountNameDraft = ""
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
                        justEvaluated = true,
                        showNameAccountPill = true,
                        lastSavedCalculationId = null,
                        lastSavedCalculationTitle = null,
                        isNameAccountDialogVisible = false,
                        accountNameDraft = ""
                    )
                }

                viewModelScope.launch {
                    val savedId = repository.saveCalculation(
                        terms = finalTerms,
                        expressionText = expressionText,
                        resultText = resultText
                    )
                    _uiState.update { state ->
                        if (state.justEvaluated && state.showNameAccountPill && state.lastSavedCalculationId == null) {
                            state.copy(lastSavedCalculationId = savedId)
                        } else {
                            state
                        }
                    }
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
                conceptDraft = state.activeConceptLabel.orEmpty(),
                showNameAccountPill = false
            )
        }
    }

    fun onConceptDraftChanged(draft: String) {
        _uiState.update { it.copy(conceptDraft = draft.take(32)) }
    }

    fun onConfirmConcept() {
        _uiState.update { state ->
            val cleaned = state.conceptDraft.trim().takeIf { it.isNotEmpty() }
            recalculate(
                state.copy(
                    activeConceptLabel = cleaned,
                    isConceptInputVisible = false,
                    conceptDraft = cleaned.orEmpty()
                )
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
            recalculate(
                state.copy(
                    activeConceptLabel = null,
                    isConceptInputVisible = false,
                    conceptDraft = ""
                )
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

    fun onOpenHistoryScreen() {
        _uiState.update { it.copy(isHistoryScreenVisible = true) }
    }

    fun onCloseHistoryScreen() {
        _uiState.update {
            it.copy(
                isHistoryScreenVisible = false,
                historySearchQuery = ""
            )
        }
    }

    fun onHistorySearchQueryChanged(query: String) {
        _uiState.update { it.copy(historySearchQuery = query) }
    }

    fun onOpenSettingsDialog() {
        _uiState.update { it.copy(isSettingsDialogVisible = true) }
    }

    fun onDismissSettingsDialog() {
        _uiState.update { it.copy(isSettingsDialogVisible = false) }
    }

    fun onOpenNameAccountDialog() {
        _uiState.update { state ->
            state.copy(
                isNameAccountDialogVisible = true,
                accountNameDraft = state.lastSavedCalculationTitle.orEmpty()
            )
        }
    }

    fun onAccountNameDraftChanged(draft: String) {
        _uiState.update { it.copy(accountNameDraft = draft.take(60)) }
    }

    fun onConfirmAccountName() {
        val currentState = _uiState.value
        val calcId = currentState.lastSavedCalculationId ?: return
        val cleaned = currentState.accountNameDraft.trim().takeIf { it.isNotEmpty() }

        viewModelScope.launch {
            repository.updateCalculationTitle(calcId, cleaned)
        }

        _uiState.update { state ->
            state.copy(
                lastSavedCalculationTitle = cleaned,
                isNameAccountDialogVisible = false,
                accountNameDraft = cleaned.orEmpty()
            )
        }
    }

    fun onDismissNameAccountDialog() {
        _uiState.update { state ->
            state.copy(
                isNameAccountDialogVisible = false,
                accountNameDraft = state.lastSavedCalculationTitle.orEmpty()
            )
        }
    }

    fun onLoadCalculation(entry: CalculationWithTerms) {
        val ordered = entry.orderedTerms
        _uiState.update { state ->
            val nextState = if (ordered.isNotEmpty()) {
                val terms = ordered.mapIndexed { index, term ->
                    ExpressionTerm(
                        operator = if (index == 0) null else Operator.fromSymbol(term.operatorSymbol),
                        valueText = term.valueText,
                        label = term.label?.trim()?.takeIf { it.isNotEmpty() }
                    )
                }
                val last = terms.last()
                val preceding = terms.dropLast(1)
                state.copy(
                    committedTerms = preceding,
                    pendingOperator = last.operator,
                    currentInput = last.valueText,
                    activeConceptLabel = last.label,
                    isConceptInputVisible = false,
                    conceptDraft = last.label.orEmpty(),
                    justEvaluated = false,
                    errorMessage = null,
                    isHistoryScreenVisible = false,
                    historySearchQuery = "",
                    showNameAccountPill = false,
                    lastSavedCalculationId = null,
                    lastSavedCalculationTitle = null,
                    isNameAccountDialogVisible = false,
                    accountNameDraft = ""
                )
            } else {
                state.copy(
                    committedTerms = emptyList(),
                    pendingOperator = null,
                    currentInput = entry.calculation.resultText,
                    activeConceptLabel = null,
                    isConceptInputVisible = false,
                    conceptDraft = "",
                    justEvaluated = false,
                    errorMessage = null,
                    isHistoryScreenVisible = false,
                    historySearchQuery = "",
                    showNameAccountPill = false,
                    lastSavedCalculationId = null,
                    lastSavedCalculationTitle = null,
                    isNameAccountDialogVisible = false,
                    accountNameDraft = ""
                )
            }
            recalculate(nextState)
        }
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
                    errorMessage = null,
                    showNameAccountPill = false,
                    lastSavedCalculationId = null,
                    lastSavedCalculationTitle = null,
                    isNameAccountDialogVisible = false,
                    accountNameDraft = ""
                )
            )
        }
    }

    fun onDeleteHistoryEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteCalculation(id)
        }
        _uiState.update { state ->
            state.copy(
                expandedHistoryId = if (state.expandedHistoryId == id) null else state.expandedHistoryId,
                showNameAccountPill = if (state.lastSavedCalculationId == id) false else state.showNameAccountPill,
                lastSavedCalculationId = if (state.lastSavedCalculationId == id) null else state.lastSavedCalculationId,
                lastSavedCalculationTitle = if (state.lastSavedCalculationId == id) null else state.lastSavedCalculationTitle
            )
        }
    }

    fun onClearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
        _uiState.update {
            it.copy(
                expandedHistoryId = null,
                historySearchQuery = "",
                showNameAccountPill = false,
                lastSavedCalculationId = null,
                lastSavedCalculationTitle = null,
                isNameAccountDialogVisible = false,
                accountNameDraft = ""
            )
        }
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
            EvaluationResult.Empty -> {
                if (state.committedTerms.isNotEmpty()) {
                    when (val fallback = ExpressionEvaluator.evaluate(state.committedTerms)) {
                        is EvaluationResult.Success -> state.copy(liveResult = fallback.formatted, errorMessage = null)
                        is EvaluationResult.Error -> state.copy(liveResult = fallback.message, errorMessage = fallback.message)
                        EvaluationResult.Empty -> state.copy(liveResult = "0", errorMessage = null)
                    }
                } else {
                    state.copy(liveResult = "0", errorMessage = null)
                }
            }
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
