package com.patoia7.calculadoratienda.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patoia7.calculadoratienda.R
import com.patoia7.calculadoratienda.ui.model.Operator

private enum class KeyStyle {
    DIGIT,
    UTILITY,
    OPERATOR,
    EQUALS
}

@Composable
fun KeypadGrid(
    onDigit: (String) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (Operator) -> Unit,
    onPercent: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEquals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = 12.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        // Row 1: AC, %, Backspace, ÷
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            CalcCircleKey(
                label = "AC",
                style = KeyStyle.UTILITY,
                fontSize = 26.sp,
                onClick = onClear,
                modifier = Modifier.weight(1f)
            )
            CalcCircleKey(
                label = "%",
                style = KeyStyle.UTILITY,
                fontSize = 30.sp,
                onClick = onPercent,
                modifier = Modifier.weight(1f)
            )
            CalcCircleIconKey(
                icon = Icons.AutoMirrored.Outlined.Backspace,
                contentDescription = stringResource(R.string.cd_backspace),
                style = KeyStyle.UTILITY,
                onClick = onBackspace,
                modifier = Modifier.weight(1f)
            )
            CalcCircleKey(
                label = "÷",
                style = KeyStyle.OPERATOR,
                fontSize = 38.sp,
                onClick = { onOperator(Operator.DIVIDE) },
                modifier = Modifier.weight(1f)
            )
        }

        // Row 2: 7, 8, 9, ×
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            CalcCircleKey(label = "7", style = KeyStyle.DIGIT, onClick = { onDigit("7") }, modifier = Modifier.weight(1f))
            CalcCircleKey(label = "8", style = KeyStyle.DIGIT, onClick = { onDigit("8") }, modifier = Modifier.weight(1f))
            CalcCircleKey(label = "9", style = KeyStyle.DIGIT, onClick = { onDigit("9") }, modifier = Modifier.weight(1f))
            CalcCircleKey(
                label = "×",
                style = KeyStyle.OPERATOR,
                fontSize = 38.sp,
                onClick = { onOperator(Operator.MULTIPLY) },
                modifier = Modifier.weight(1f)
            )
        }

        // Row 3: 4, 5, 6, −
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            CalcCircleKey(label = "4", style = KeyStyle.DIGIT, onClick = { onDigit("4") }, modifier = Modifier.weight(1f))
            CalcCircleKey(label = "5", style = KeyStyle.DIGIT, onClick = { onDigit("5") }, modifier = Modifier.weight(1f))
            CalcCircleKey(label = "6", style = KeyStyle.DIGIT, onClick = { onDigit("6") }, modifier = Modifier.weight(1f))
            CalcCircleKey(
                label = "−",
                style = KeyStyle.OPERATOR,
                fontSize = 38.sp,
                onClick = { onOperator(Operator.SUBTRACT) },
                modifier = Modifier.weight(1f)
            )
        }

        // Row 4: 1, 2, 3, +
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            CalcCircleKey(label = "1", style = KeyStyle.DIGIT, onClick = { onDigit("1") }, modifier = Modifier.weight(1f))
            CalcCircleKey(label = "2", style = KeyStyle.DIGIT, onClick = { onDigit("2") }, modifier = Modifier.weight(1f))
            CalcCircleKey(label = "3", style = KeyStyle.DIGIT, onClick = { onDigit("3") }, modifier = Modifier.weight(1f))
            CalcCircleKey(
                label = "+",
                style = KeyStyle.OPERATOR,
                fontSize = 38.sp,
                onClick = { onOperator(Operator.ADD) },
                modifier = Modifier.weight(1f)
            )
        }

        // Row 5: 00, 0, ., =
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            CalcCircleKey(
                label = "00",
                style = KeyStyle.DIGIT,
                fontSize = 30.sp,
                onClick = { onDigit("00") },
                modifier = Modifier.weight(1f)
            )
            CalcCircleKey(label = "0", style = KeyStyle.DIGIT, onClick = { onDigit("0") }, modifier = Modifier.weight(1f))
            CalcCircleKey(label = ".", style = KeyStyle.DIGIT, onClick = onDecimal, modifier = Modifier.weight(1f))
            CalcCircleKey(
                label = "=",
                style = KeyStyle.EQUALS,
                fontSize = 40.sp,
                onClick = onEquals,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun keyContainerColor(style: KeyStyle): Color {
    return when (style) {
        KeyStyle.DIGIT -> MaterialTheme.colorScheme.surfaceContainerHighest
        KeyStyle.UTILITY, KeyStyle.OPERATOR -> MaterialTheme.colorScheme.surfaceContainerHigh
        KeyStyle.EQUALS -> MaterialTheme.colorScheme.primary
    }
}

@Composable
private fun keyContentColor(style: KeyStyle): Color {
    return when (style) {
        KeyStyle.DIGIT, KeyStyle.UTILITY, KeyStyle.OPERATOR -> MaterialTheme.colorScheme.onSurface
        KeyStyle.EQUALS -> MaterialTheme.colorScheme.onPrimary
    }
}

@Composable
private fun CalcCircleKey(
    label: String,
    style: KeyStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 32.sp
) {
    val haptics = LocalHapticFeedback.current

    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = CircleShape,
        color = keyContainerColor(style),
        contentColor = keyContentColor(style),
        modifier = modifier.aspectRatio(1f)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                fontSize = fontSize,
                fontWeight = if (style == KeyStyle.EQUALS) FontWeight.Medium else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CalcCircleIconKey(
    icon: ImageVector,
    contentDescription: String,
    style: KeyStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current

    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = CircleShape,
        color = keyContainerColor(style),
        contentColor = keyContentColor(style),
        modifier = modifier.aspectRatio(1f)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}
