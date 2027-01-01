package com.patoia7.calculadoratienda.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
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
    onCursorMoved: (termIndex: Int, charOffset: Int) -> Unit,
    onEditConceptForTerm: (termIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val isCursorAtEnd = state.terms.isNotEmpty() &&
        state.cursorTermIndex == state.terms.lastIndex &&
        state.cursorCharOffset >= (state.terms.lastOrNull()?.valueText?.length ?: 0)

    LaunchedEffect(state.terms.size, state.inlineExpression.length) {
        if (isCursorAtEnd || state.justEvaluated) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val cursorAlpha = key(state.cursorTermIndex, state.cursorCharOffset, state.inlineExpression) {
        val infiniteTransition = rememberInfiniteTransition(label = "cursor_blink")
        val alpha by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 550, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cursor_alpha"
        )
        alpha
    }

    val expressionFontSize = when {
        state.inlineExpression.length <= 12 -> 38.sp
        state.inlineExpression.length <= 18 -> 32.sp
        else -> 28.sp
    }

    val showCursor = !state.justEvaluated && !state.isConceptDialogVisible

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.End
    ) {
        // Unified horizontal expression row with optional concept labels stacked directly above each number
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 74.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            if (state.terms.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    if (showCursor) {
                        BlinkingCursorBar(
                            alpha = cursorAlpha,
                            heightDp = 34
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .horizontalScroll(scrollState)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    state.terms.forEachIndexed { index, term ->
                        val isCursorInThisTerm = state.cursorTermIndex == index

                        if (index > 0 && term.operator != null) {
                            Text(
                                text = term.operator.symbol,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = expressionFontSize,
                                    fontWeight = FontWeight.Normal,
                                    lineHeight = (expressionFontSize.value + 6).sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onCursorMoved(index, 0) }
                                    )
                                    .padding(horizontal = 2.dp)
                            )
                        }

                        TermWithTopLabel(
                            term = term,
                            termIndex = index,
                            isCursorInThisTerm = isCursorInThisTerm,
                            showCursor = showCursor && isCursorInThisTerm,
                            cursorCharOffset = state.cursorCharOffset,
                            cursorAlpha = cursorAlpha,
                            expressionFontSize = expressionFontSize.value,
                            onCursorTap = onCursorMoved,
                            onLabelTap = onEditConceptForTerm
                        )
                    }
                }
            }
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

        if (state.errorMessage == null && !state.percentCaption.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = state.percentCaption,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun TermWithTopLabel(
    term: ExpressionTerm,
    termIndex: Int,
    isCursorInThisTerm: Boolean,
    showCursor: Boolean,
    cursorCharOffset: Int,
    cursorAlpha: Float,
    expressionFontSize: Float,
    onCursorTap: (termIndex: Int, charOffset: Int) -> Unit,
    onLabelTap: (termIndex: Int) -> Unit
) {
    val labelText = term.label?.trim()?.takeIf { it.isNotEmpty() }
    val numberStyle = MaterialTheme.typography.displaySmall.copy(
        fontSize = expressionFontSize.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = (expressionFontSize + 6f).sp
    )
    val cursorColor = MaterialTheme.colorScheme.primary

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 1.dp)
    ) {
        // Top label slot aligned directly above the numeric term
        Box(
            modifier = Modifier
                .heightIn(min = 22.dp)
                .widthIn(min = 28.dp, max = 104.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onLabelTap(termIndex) }
                )
                .padding(horizontal = 4.dp, vertical = 2.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            when {
                labelText != null -> {
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (isCursorInThisTerm) FontWeight.SemiBold else FontWeight.Medium,
                            lineHeight = 14.sp
                        ),
                        color = if (isCursorInThisTerm) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
                isCursorInThisTerm -> {
                    Text(
                        text = stringResource(R.string.tap_label_hint),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                            lineHeight = 14.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
                else -> {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }

        // Number slot with tap-to-place cursor and non-shifting vertical cursor bar
        if (term.valueText.isEmpty()) {
            Box(
                modifier = Modifier
                    .widthIn(min = 14.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onCursorTap(termIndex, 0) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = " ",
                    style = numberStyle,
                    maxLines = 1,
                    softWrap = false
                )
                if (showCursor) {
                    BlinkingCursorBar(
                        alpha = cursorAlpha,
                        heightDp = 30
                    )
                }
            }
        } else {
            var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
            val safeOffset = cursorCharOffset.coerceIn(0, term.valueText.length)

            Text(
                text = term.valueText,
                style = numberStyle,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false,
                onTextLayout = { textLayoutResult = it },
                modifier = Modifier
                    .pointerInput(termIndex, term.valueText) {
                        detectTapGestures { tapOffset ->
                            val layout = textLayoutResult ?: return@detectTapGestures
                            val charIndex = layout.getOffsetForPosition(tapOffset)
                                .coerceIn(0, term.valueText.length)
                            onCursorTap(termIndex, charIndex)
                        }
                    }
                    .drawWithContent {
                        drawContent()
                        if (showCursor) {
                            val layout = textLayoutResult
                            if (layout != null) {
                                val cursorRect = layout.getCursorRect(safeOffset)
                                val barWidth = 2.5.dp.toPx()
                                val barHeight = cursorRect.height * 0.86f
                                val topY = cursorRect.top + (cursorRect.height - barHeight) / 2f
                                val x = (cursorRect.left - barWidth / 2f)
                                    .coerceIn(0f, (size.width - barWidth).coerceAtLeast(0f))
                                drawRoundRect(
                                    color = cursorColor.copy(alpha = cursorAlpha),
                                    topLeft = Offset(x, topY),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                                )
                            }
                        }
                    }
            )
        }
    }
}

@Composable
private fun BlinkingCursorBar(
    alpha: Float,
    heightDp: Int
) {
    Box(
        modifier = Modifier
            .width(2.5.dp)
            .height(heightDp.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha))
    )
}
