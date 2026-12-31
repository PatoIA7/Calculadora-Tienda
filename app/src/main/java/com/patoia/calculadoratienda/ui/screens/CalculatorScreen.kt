package com.patoia.calculadoratienda.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patoia.calculadoratienda.ui.components.CalculatorTopBar
import com.patoia.calculadoratienda.ui.components.ConceptTagPill
import com.patoia.calculadoratienda.ui.components.DisplaySection
import com.patoia.calculadoratienda.ui.components.HistorySection
import com.patoia.calculadoratienda.ui.components.KeypadGrid
import com.patoia.calculadoratienda.ui.viewmodel.CalculatorViewModel

@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            CalculatorTopBar(
                currentThemeMode = state.themeMode,
                isHistoryExpanded = state.isHistoryExpanded,
                hasHistory = state.history.isNotEmpty(),
                onToggleHistoryExpanded = viewModel::onToggleHistoryPanel,
                onThemeModeSelected = viewModel::onThemeModeSelected,
                onClearHistory = viewModel::onClearHistory
            )

            HistorySection(
                history = state.history,
                expandedHistoryId = state.expandedHistoryId,
                onToggleEntry = viewModel::onToggleHistoryItem,
                onReuseResult = viewModel::onReuseHistoryResult,
                onDeleteEntry = viewModel::onDeleteHistoryEntry,
                modifier = Modifier.weight(if (state.isHistoryExpanded) 1.8f else 1f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            DisplaySection(state = state)

            Spacer(modifier = Modifier.height(10.dp))

            ConceptTagPill(
                activeConceptLabel = state.activeConceptLabel,
                isConceptInputVisible = state.isConceptInputVisible,
                conceptDraft = state.conceptDraft,
                onOpenConceptInput = viewModel::onOpenConceptInput,
                onDraftChanged = viewModel::onConceptDraftChanged,
                onConfirmConcept = viewModel::onConfirmConcept,
                onDismissConceptInput = viewModel::onDismissConceptInput,
                onClearActiveConcept = viewModel::onClearActiveConcept
            )

            Spacer(modifier = Modifier.height(12.dp))

            KeypadGrid(
                onDigit = viewModel::onDigitPressed,
                onDecimal = viewModel::onDecimalPressed,
                onOperator = viewModel::onOperatorPressed,
                onPercent = viewModel::onPercentPressed,
                onBackspace = viewModel::onBackspacePressed,
                onClear = viewModel::onClearPressed,
                onEquals = viewModel::onEqualsPressed
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
