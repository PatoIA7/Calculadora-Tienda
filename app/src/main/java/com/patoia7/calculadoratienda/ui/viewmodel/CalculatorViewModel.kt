package com.patoia7.calculadoratienda.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.patoia7.calculadoratienda.data.local.CalculationWithTerms
import com.patoia7.calculadoratienda.data.local.ThemePreferences
import com.patoia7.calculadoratienda.data.repository.CalculationRepository
import com.patoia7.calculadoratienda.ui.calculator.EvaluationResult
import com.patoia7.calculadoratienda.ui.calculator.ExpressionEvaluator
import com.patoia7.calculadoratienda.ui.model.CalculatorMode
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

    fun onCursorMoved(termIndex: Int, charOffset: Int) {
        _uiState.update { state ->
            if (state.terms.isEmpty()) {
                return@update state.copy(
                    cursorTermIndex = 0,
                    cursorCharOffset = 0,
                    justEvaluated = false,
                    showNameAccountPill = false
                )
            }
            val safeTermIndex = termIndex.coerceIn(0, state.terms.lastIndex)
            val safeOffset = charOffset.coerceIn(0, state.terms[safeTermIndex].valueText.length)
            state.copy(
                cursorTermIndex = safeTermIndex,
                cursorCharOffset = safeOffset,
                justEvaluated = false,
                errorMessage = null,
                showNameAccountPill = false
            )
        }
    }

    fun onDigitPressed(digit: String) {
        _uiState.update { state ->
            val baseState = resetIfJustEvaluated(state)

            if (baseState.terms.isEmpty()) {
                val initial = if (digit == "00") "0" else digit
                return@update recalculate(
                    baseState.copy(
                        terms = listOf(ExpressionTerm(operator = null, valueText = initial)),
                        cursorTermIndex = 0,
                        cursorCharOffset = initial.length
                    )
                )
            }

            val idx = baseState.cursorTermIndex.coerceIn(0, baseState.terms.lastIndex)
            val term = baseState.terms[idx]
            val current = term.valueText
            val offset = baseState.cursorCharOffset.coerceIn(0, current.length)
            if (current.endsWith("%") && offset == current.length) {
                return@update baseState
            }

            val (updated, newOffset) = when {
                current == "0" && offset == 1 -> {
                    val replacement = if (digit == "00") "0" else digit
                    replacement to replacement.length
                }
                current.isEmpty() && digit == "00" -> {
                    "0" to 1
                }
                current == "0" && offset == 0 && digit == "00" -> {
                    return@update baseState
                }
                else -> {
                    val inserted = current.substring(0, offset) + digit + current.substring(offset)
                    inserted to (offset + digit.length)
                }
            }

            if (updated.length > 15) {
                return@update baseState
            }

            val updatedTerms = baseState.terms.toMutableList().apply {
                this[idx] = term.copy(valueText = updated)
            }
            recalculate(
                baseState.copy(
                    terms = updatedTerms,
                    cursorTermIndex = idx,
                    cursorCharOffset = newOffset
                )
            )
        }
    }

    fun onDecimalPressed() {
        _uiState.update { state ->
            val baseState = resetIfJustEvaluated(state)

            if (baseState.terms.isEmpty()) {
                return@update recalculate(
                    baseState.copy(
                        terms = listOf(ExpressionTerm(operator = null, valueText = "0.")),
                        cursorTermIndex = 0,
                        cursorCharOffset = 2
                    )
                )
            }

            val idx = baseState.cursorTermIndex.coerceIn(0, baseState.terms.lastIndex)
            val term = baseState.terms[idx]
            val current = term.valueText
            if (current.contains(".")) {
                return@update baseState
            }

            val offset = baseState.cursorCharOffset.coerceIn(0, current.length)
            if (current.endsWith("%") && offset == current.length) {
                return@update baseState
            }
            val (updated, newOffset) = when {
                current.isEmpty() -> "0." to 2
                offset == 0 -> "0.$current" to 2
                else -> {
                    val inserted = current.substring(0, offset) + "." + current.substring(offset)
                    inserted to (offset + 1)
                }
            }

            if (updated.length > 15) {
                return@update baseState
            }

            val updatedTerms = baseState.terms.toMutableList().apply {
                this[idx] = term.copy(valueText = updated)
            }
            recalculate(
                baseState.copy(
                    terms = updatedTerms,
                    cursorTermIndex = idx,
                    cursorCharOffset = newOffset
                )
            )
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

            if (working.terms.isEmpty()) {
                return@update working
            }

            val idx = working.cursorTermIndex.coerceIn(0, working.terms.lastIndex)
            val term = working.terms[idx]
            val current = term.valueText
            val offset = working.cursorCharOffset.coerceIn(0, current.length)
            val mutableTerms = working.terms.toMutableList()

            val next = when {
                // Case A: Cursor sits inside an empty term with a preceding operator (e.g., 14+ -> 14-)
                current.isEmpty() -> {
                    if (term.operator != null) {
                        mutableTerms[idx] = term.copy(operator = operator)
                        working.copy(
                            terms = mutableTerms,
                            cursorTermIndex = idx,
                            cursorCharOffset = 0
                        )
                    } else {
                        working
                    }
                }
                // Case B: Cursor is at the very start of a term after an operator (e.g., 14+|355 -> 14-|355)
                offset == 0 -> {
                    if (term.operator != null) {
                        mutableTerms[idx] = term.copy(operator = operator)
                        working.copy(
                            terms = mutableTerms,
                            cursorTermIndex = idx,
                            cursorCharOffset = 0
                        )
                    } else {
                        working
                    }
                }
                // Case C: Cursor is at the end of a term -> append/insert a new term right after
                offset == current.length -> {
                    val normalizedCurrent = normalizeNumberText(current)
                    mutableTerms[idx] = term.copy(valueText = normalizedCurrent)

                    val nextIdx = idx + 1
                    if (nextIdx < mutableTerms.size && mutableTerms[nextIdx].valueText.isEmpty()) {
                        mutableTerms[nextIdx] = mutableTerms[nextIdx].copy(operator = operator)
                    } else {
                        mutableTerms.add(
                            nextIdx,
                            ExpressionTerm(operator = operator, valueText = "")
                        )
                    }
                    working.copy(
                        terms = mutableTerms,
                        cursorTermIndex = nextIdx,
                        cursorCharOffset = 0
                    )
                }
                // Case D: Cursor is in the middle of a number (e.g., 3|55 -> 3+|55)
                else -> {
                    val leftPart = normalizeNumberText(current.substring(0, offset))
                    val rightPart = current.substring(offset)
                    mutableTerms[idx] = term.copy(valueText = leftPart)
                    val newTerm = ExpressionTerm(
                        operator = operator,
                        valueText = rightPart,
                        label = null
                    )
                    mutableTerms.add(idx + 1, newTerm)
                    working.copy(
                        terms = mutableTerms,
                        cursorTermIndex = idx + 1,
                        cursorCharOffset = 0
                    )
                }
            }

            recalculate(next)
        }
    }

    fun onPercentPressed() {
        _uiState.update { state ->
            val idx = state.cursorTermIndex
            val term = state.terms.getOrNull(idx) ?: return@update state
            val raw = term.valueText
            if (raw.isEmpty() || raw == "." || raw == "-") return@update state
            if (raw.endsWith("%")) return@update state

            val updatedValue = normalizeNumberText(raw) + "%"
            if (updatedValue.length > 16) return@update state

            val updatedTerms = state.terms.toMutableList().apply {
                this[idx] = term.copy(valueText = updatedValue)
            }
            recalculate(
                state.copy(
                    terms = updatedTerms,
                    cursorTermIndex = idx,
                    cursorCharOffset = updatedValue.length,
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
                return@update clearedState(state)
            }
            if (state.terms.isEmpty()) {
                return@update state
            }

            val idx = state.cursorTermIndex.coerceIn(0, state.terms.lastIndex)
            val term = state.terms[idx]
            val current = term.valueText
            val offset = state.cursorCharOffset.coerceIn(0, current.length)
            val mutableTerms = state.terms.toMutableList()

            val next = when {
                // Delete character immediately before cursor inside this term
                offset > 0 && current.isNotEmpty() -> {
                    val updated = current.substring(0, offset - 1) + current.substring(offset)
                    val newOffset = offset - 1
                    if (updated.isEmpty() && term.operator == null && term.label.isNullOrBlank() && mutableTerms.size == 1) {
                        return@update clearedState(state)
                    }
                    mutableTerms[idx] = term.copy(valueText = updated)
                    state.copy(
                        terms = mutableTerms,
                        cursorTermIndex = idx,
                        cursorCharOffset = newOffset
                    )
                }
                // Cursor is right after an operator: remove the operator and merge into previous term
                offset == 0 && idx > 0 -> {
                    val prev = mutableTerms[idx - 1]
                    val mergedValue = (prev.valueText + current).take(15)
                    val mergedLabel = prev.label?.takeIf { it.isNotBlank() } ?: term.label
                    val newOffset = prev.valueText.length
                    mutableTerms[idx - 1] = prev.copy(
                        valueText = mergedValue,
                        label = mergedLabel
                    )
                    mutableTerms.removeAt(idx)
                    state.copy(
                        terms = mutableTerms,
                        cursorTermIndex = idx - 1,
                        cursorCharOffset = newOffset.coerceAtMost(mergedValue.length)
                    )
                }
                // Cursor at start of first term with an empty number and label
                offset == 0 && idx == 0 && current.isEmpty() -> {
                    if (mutableTerms.size == 1) {
                        return@update clearedState(state)
                    }
                    mutableTerms.removeAt(0)
                    mutableTerms[0] = mutableTerms[0].copy(operator = null)
                    state.copy(
                        terms = mutableTerms,
                        cursorTermIndex = 0,
                        cursorCharOffset = 0
                    )
                }
                else -> state
            }

            recalculate(next.copy(errorMessage = null, showNameAccountPill = false))
        }
    }

    fun onClearPressed() {
        _uiState.update { state -> clearedState(state) }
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
                        terms = listOf(ExpressionTerm(operator = null, valueText = resultText)),
                        cursorTermIndex = 0,
                        cursorCharOffset = resultText.length,
                        isConceptDialogVisible = false,
                        editingConceptTermIndex = null,
                        conceptDraft = "",
                        liveResult = resultText,
                        percentCaption = result.percentCaption,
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
                _uiState.update {
                    it.copy(
                        errorMessage = result.message,
                        liveResult = result.message,
                        percentCaption = null
                    )
                }
            }
            EvaluationResult.Empty -> Unit
        }
    }

    fun onOpenConceptInput() {
        _uiState.update { state ->
            val targetIdx = if (state.terms.isNotEmpty()) {
                state.cursorTermIndex.coerceIn(0, state.terms.lastIndex)
            } else {
                null
            }
            state.copy(
                isConceptDialogVisible = true,
                editingConceptTermIndex = targetIdx,
                conceptDraft = targetIdx?.let { state.terms.getOrNull(it)?.label.orEmpty() }.orEmpty(),
                showNameAccountPill = false
            )
        }
    }

    fun onOpenConceptDialogForTerm(termIndex: Int) {
        _uiState.update { state ->
            if (termIndex !in state.terms.indices) return@update state
            state.copy(
                isConceptDialogVisible = true,
                editingConceptTermIndex = termIndex,
                conceptDraft = state.terms[termIndex].label.orEmpty(),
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
            val targetIdx = state.editingConceptTermIndex

            val next = if (targetIdx != null && targetIdx in state.terms.indices) {
                val mutableTerms = state.terms.toMutableList()
                val target = mutableTerms[targetIdx]
                if (cleaned == null && target.valueText.isEmpty() && target.operator == null && mutableTerms.size == 1) {
                    mutableTerms.clear()
                    state.copy(
                        terms = mutableTerms,
                        cursorTermIndex = 0,
                        cursorCharOffset = 0
                    )
                } else {
                    mutableTerms[targetIdx] = target.copy(label = cleaned)
                    state.copy(terms = mutableTerms)
                }
            } else if (state.terms.isEmpty() && cleaned != null) {
                state.copy(
                    terms = listOf(ExpressionTerm(operator = null, valueText = "", label = cleaned)),
                    cursorTermIndex = 0,
                    cursorCharOffset = 0
                )
            } else {
                state
            }

            recalculate(
                next.copy(
                    isConceptDialogVisible = false,
                    editingConceptTermIndex = null,
                    conceptDraft = ""
                )
            )
        }
    }

    fun onRemoveConceptFromDialog() {
        _uiState.update { state ->
            val targetIdx = state.editingConceptTermIndex
            val next = clearLabelAtIndex(state, targetIdx)
            recalculate(
                next.copy(
                    isConceptDialogVisible = false,
                    editingConceptTermIndex = null,
                    conceptDraft = ""
                )
            )
        }
    }

    fun onClearActiveConcept() {
        _uiState.update { state ->
            val targetIdx = if (state.terms.isNotEmpty()) {
                state.cursorTermIndex.coerceIn(0, state.terms.lastIndex)
            } else {
                null
            }
            val next = clearLabelAtIndex(state, targetIdx)
            recalculate(
                next.copy(
                    isConceptDialogVisible = false,
                    editingConceptTermIndex = null,
                    conceptDraft = ""
                )
            )
        }
    }

    fun onDismissConceptDialog() {
        _uiState.update { state ->
            state.copy(
                isConceptDialogVisible = false,
                editingConceptTermIndex = null,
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
            val terms = if (ordered.isNotEmpty()) {
                ordered.mapIndexed { index, term ->
                    ExpressionTerm(
                        operator = if (index == 0) null else Operator.fromSymbol(term.operatorSymbol),
                        valueText = term.valueText,
                        label = term.label?.trim()?.takeIf { it.isNotEmpty() }
                    )
                }
            } else {
                listOf(ExpressionTerm(operator = null, valueText = entry.calculation.resultText))
            }
            val lastIdx = terms.lastIndex
            val lastLen = terms[lastIdx].valueText.length

            recalculate(
                state.copy(
                    terms = terms,
                    cursorTermIndex = lastIdx,
                    cursorCharOffset = lastLen,
                    isConceptDialogVisible = false,
                    editingConceptTermIndex = null,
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
            )
        }
    }

    fun onReuseHistoryResult(entry: CalculationWithTerms) {
        val resultText = entry.calculation.resultText
        _uiState.update { state ->
            recalculate(
                state.copy(
                    terms = listOf(ExpressionTerm(operator = null, valueText = resultText)),
                    cursorTermIndex = 0,
                    cursorCharOffset = resultText.length,
                    isConceptDialogVisible = false,
                    editingConceptTermIndex = null,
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

    fun onModeSelected(mode: CalculatorMode) {
        _uiState.update { it.copy(activeMode = mode) }
    }

    fun onProfitCostChanged(value: String) {
        val sanitized = sanitizeDecimalInput(value)
        _uiState.update { state ->
            state.copy(
                profitMarginState = state.profitMarginState.copy(costInput = sanitized)
            )
        }
    }

    fun onProfitUnitsChanged(value: String) {
        val sanitized = value.filter { it.isDigit() }.take(6)
        _uiState.update { state ->
            state.copy(
                profitMarginState = state.profitMarginState.copy(unitsInput = sanitized)
            )
        }
    }

    fun onProfitPercentChanged(value: String) {
        val sanitized = sanitizeDecimalInput(value, maxLength = 7)
        _uiState.update { state ->
            state.copy(
                profitMarginState = state.profitMarginState.copy(percentInput = sanitized)
            )
        }
    }

    fun onProfitConceptChanged(value: String) {
        _uiState.update { state ->
            state.copy(
                profitMarginState = state.profitMarginState.copy(conceptInput = value.take(32))
            )
        }
    }

    fun onClearProfitMargin() {
        _uiState.update { state ->
            state.copy(
                profitMarginState = state.profitMarginState.copy(
                    costInput = "",
                    unitsInput = "1",
                    percentInput = "10",
                    conceptInput = ""
                )
            )
        }
    }

    fun onSendProfitAmountToBasic(amountText: String, label: String?) {
        val cleanedAmount = amountText.trim().takeIf { it.isNotEmpty() } ?: return
        val cleanedLabel = label?.trim()?.takeIf { it.isNotEmpty() }

        _uiState.update { state ->
            val updatedTerms = if (state.terms.isEmpty() || state.justEvaluated) {
                listOf(
                    ExpressionTerm(
                        operator = null,
                        valueText = cleanedAmount,
                        label = cleanedLabel
                    )
                )
            } else {
                val mutable = state.terms.toMutableList()
                val last = mutable.last()
                if (last.valueText.isEmpty()) {
                    mutable[mutable.lastIndex] = last.copy(
                        valueText = cleanedAmount,
                        label = cleanedLabel ?: last.label
                    )
                } else {
                    mutable.add(
                        ExpressionTerm(
                            operator = Operator.ADD,
                            valueText = cleanedAmount,
                            label = cleanedLabel
                        )
                    )
                }
                mutable
            }

            val lastIdx = updatedTerms.lastIndex
            recalculate(
                state.copy(
                    activeMode = CalculatorMode.BASIC,
                    terms = updatedTerms,
                    cursorTermIndex = lastIdx,
                    cursorCharOffset = updatedTerms[lastIdx].valueText.length,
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

    private fun sanitizeDecimalInput(raw: String, maxLength: Int = 12): String {
        val normalized = raw.replace(',', '.')
        val result = StringBuilder()
        var hasDot = false
        for (ch in normalized) {
            if (ch.isDigit()) {
                result.append(ch)
            } else if (ch == '.' && !hasDot) {
                result.append(ch)
                hasDot = true
            }
            if (result.length >= maxLength) break
        }
        return result.toString()
    }

    private fun resetIfJustEvaluated(state: CalculatorUiState): CalculatorUiState {
        return if (state.justEvaluated) {
            state.copy(
                terms = emptyList(),
                cursorTermIndex = 0,
                cursorCharOffset = 0,
                percentCaption = null,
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
    }

    private fun clearedState(state: CalculatorUiState): CalculatorUiState {
        return state.copy(
            terms = emptyList(),
            cursorTermIndex = 0,
            cursorCharOffset = 0,
            isConceptDialogVisible = false,
            editingConceptTermIndex = null,
            conceptDraft = "",
            liveResult = "0",
            percentCaption = null,
            errorMessage = null,
            justEvaluated = false,
            showNameAccountPill = false,
            lastSavedCalculationId = null,
            lastSavedCalculationTitle = null,
            isNameAccountDialogVisible = false,
            accountNameDraft = ""
        )
    }

    private fun clearLabelAtIndex(state: CalculatorUiState, targetIdx: Int?): CalculatorUiState {
        if (targetIdx == null || targetIdx !in state.terms.indices) return state
        val mutableTerms = state.terms.toMutableList()
        val target = mutableTerms[targetIdx]
        return if (target.valueText.isEmpty() && target.operator == null && mutableTerms.size == 1) {
            state.copy(
                terms = emptyList(),
                cursorTermIndex = 0,
                cursorCharOffset = 0
            )
        } else {
            mutableTerms[targetIdx] = target.copy(label = null)
            state.copy(terms = mutableTerms)
        }
    }

    private fun buildFinalTerms(state: CalculatorUiState): List<ExpressionTerm> {
        val result = mutableListOf<ExpressionTerm>()
        state.terms.forEach { term ->
            if (term.valueText.isNotEmpty() && term.valueText != "." && term.valueText != "-") {
                result.add(
                    ExpressionTerm(
                        operator = if (result.isEmpty()) null else (term.operator ?: Operator.ADD),
                        valueText = normalizeNumberText(term.valueText),
                        label = term.label?.trim()?.takeIf { it.isNotEmpty() }
                    )
                )
            }
        }
        return result
    }

    private fun buildExpressionString(terms: List<ExpressionTerm>): String {
        return buildString {
            terms.forEachIndexed { index, term ->
                if (index > 0) {
                    term.operator?.let { append(it.symbol) }
                }
                append(term.valueText)
            }
        }
    }

    private fun normalizeNumberText(value: String): String {
        return if (value.endsWith(".")) value.dropLast(1).ifEmpty { "0" } else value
    }

    private fun recalculate(state: CalculatorUiState): CalculatorUiState {
        val evaluable = state.activeTerms.mapIndexed { index, term ->
            term.copy(
                operator = if (index == 0) null else (term.operator ?: Operator.ADD)
            )
        }
        if (evaluable.isEmpty()) {
            return state.copy(liveResult = "0", percentCaption = null, errorMessage = null)
        }
        return when (val result = ExpressionEvaluator.evaluate(evaluable)) {
            is EvaluationResult.Success -> state.copy(
                liveResult = result.formatted,
                percentCaption = result.percentCaption,
                errorMessage = null
            )
            is EvaluationResult.Error -> state.copy(
                liveResult = result.message,
                percentCaption = null,
                errorMessage = result.message
            )
            EvaluationResult.Empty -> state.copy(
                liveResult = "0",
                percentCaption = null,
                errorMessage = null
            )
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
