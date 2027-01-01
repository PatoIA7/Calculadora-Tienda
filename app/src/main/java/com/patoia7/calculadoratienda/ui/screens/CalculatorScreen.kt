package com.patoia7.calculadoratienda.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patoia7.calculadoratienda.R
import com.patoia7.calculadoratienda.ui.components.CalculatorTopBar
import com.patoia7.calculadoratienda.ui.components.ConceptTagPill
import com.patoia7.calculadoratienda.ui.components.DisplaySection
import com.patoia7.calculadoratienda.ui.components.HistorySection
import com.patoia7.calculadoratienda.ui.components.KeypadGrid
import com.patoia7.calculadoratienda.ui.components.NameAccountDialog
import com.patoia7.calculadoratienda.ui.components.SettingsDialog
import com.patoia7.calculadoratienda.ui.viewmodel.CalculatorViewModel

@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.isHistoryScreenVisible) {
        HistoryScreen(
            history = state.filteredHistory,
            totalHistoryCount = state.history.size,
            searchQuery = state.historySearchQuery,
            onSearchQueryChanged = viewModel::onHistorySearchQueryChanged,
            onBack = viewModel::onCloseHistoryScreen,
            onClearHistory = viewModel::onClearHistory,
            onLoadCalculation = viewModel::onLoadCalculation,
            modifier = modifier
        )
        return
    }

    if (state.isSettingsDialogVisible) {
        SettingsDialog(
            currentThemeMode = state.themeMode,
            onThemeModeSelected = viewModel::onThemeModeSelected,
            onDismiss = viewModel::onDismissSettingsDialog
        )
    }

    if (state.isNameAccountDialogVisible) {
        NameAccountDialog(
            draft = state.accountNameDraft,
            onDraftChanged = viewModel::onAccountNameDraftChanged,
            onConfirm = viewModel::onConfirmAccountName,
            onDismiss = viewModel::onDismissNameAccountDialog
        )
    }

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
                isHistoryExpanded = state.isHistoryExpanded,
                onToggleHistoryExpanded = viewModel::onToggleHistoryPanel,
                onOpenHistory = viewModel::onOpenHistoryScreen,
                onOpenSettings = viewModel::onOpenSettingsDialog
            )

            AnimatedVisibility(
                visible = state.showNameAccountPill,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (!state.lastSavedCalculationTitle.isNullOrBlank()) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                enabled = state.lastSavedCalculationId != null,
                                onClick = viewModel::onOpenNameAccountDialog
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                tint = if (!state.lastSavedCalculationTitle.isNullOrBlank()) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = state.lastSavedCalculationTitle
                                    ?: stringResource(R.string.name_account_action),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = if (!state.lastSavedCalculationTitle.isNullOrBlank()) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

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
