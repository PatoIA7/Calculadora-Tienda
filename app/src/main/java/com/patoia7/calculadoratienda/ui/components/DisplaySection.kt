package com.patoia7.calculadoratienda.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patoia7.calculadoratienda.R
import com.patoia7.calculadoratienda.ui.model.CalculatorUiState
import com.patoia7.calculadoratienda.ui.model.ExpressionTerm

@Composable
fun DisplaySection(
    state: CalculatorUiState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.End
    ) {
        if (state.showReceiptLayout) {
            ReceiptActiveDisplay(state = state)
        } else {
            InlineActiveDisplay(state = state)
        }

        Spacer(modifier = Modifier.height(6.dp))

        val resultFontSize = when {
            state.liveResult.length <= 9 -> 54.sp
            state.liveResult.length <= 13 -> 42.sp
            else -> 32.sp
        }

        Text(
            text = state.errorMessage ?: state.liveResult,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = resultFontSize,
                fontWeight = FontWeight.Normal,
                lineHeight = (resultFontSize.value + 6).sp
            ),
            color = if (state.errorMessage != null) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onBackground
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun InlineActiveDisplay(state: CalculatorUiState) {
    val scrollState = rememberScrollState()
    val expression = state.inlineExpression

    LaunchedEffect(expression) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Row(
            modifier = Modifier.horizontalScroll(scrollState),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = expression,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = if (expression.length > 16) 28.sp else 32.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun ReceiptActiveDisplay(state: CalculatorUiState) {
    val verticalScroll = rememberScrollState()
    val terms = state.committedTerms
    val hasPendingDraftRow = state.currentInput.isNotEmpty() ||
        !state.activeConceptLabel.isNullOrBlank() ||
        state.pendingOperator != null

    LaunchedEffect(terms.size, state.currentInput, state.activeConceptLabel) {
        verticalScroll.animateScrollTo(verticalScroll.maxValue)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 176.dp)
                .verticalScroll(verticalScroll)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            terms.forEach { term ->
                ReceiptRow(term = term, isActiveDraft = false)
            }

            if (hasPendingDraftRow) {
                val pendingTerm = ExpressionTerm(
                    operator = if (terms.isEmpty()) null else state.pendingOperator,
                    valueText = state.currentInput.ifEmpty { "…" },
                    label = state.activeConceptLabel
                )
                ReceiptRow(term = pendingTerm, isActiveDraft = true)
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}

@Composable
private fun ReceiptRow(
    term: ExpressionTerm,
    isActiveDraft: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val labelText = term.label?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.no_concept_label)

        Text(
            text = labelText,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (term.hasLabel) FontWeight.Medium else FontWeight.Normal
            ),
            color = when {
                isActiveDraft && term.hasLabel -> MaterialTheme.colorScheme.primary
                term.hasLabel -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )

        val formattedValue = if (term.operator != null) {
            "${term.operator.symbol}${term.valueText}"
        } else {
            term.valueText
        }

        Text(
            text = formattedValue,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (isActiveDraft) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (isActiveDraft) {
                MaterialTheme.colorScheme.onBackground
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.End
        )
    }
}
