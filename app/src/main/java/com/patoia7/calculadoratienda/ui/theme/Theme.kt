package com.patoia7.calculadoratienda.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

enum class AppThemeMode {
    LIGHT,
    DARK,
    PURE_BLACK
}

private val LightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF9C6B6E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF3DFE0),
    onPrimaryContainer = Color(0xFF3E1F21),
    secondary = Color(0xFF6B5B5C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE6E0E0),
    onSecondaryContainer = Color(0xFF1F1A1A),
    tertiary = Color(0xFF755A5B),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFAF8F8),
    onBackground = Color(0xFF1C1B1B),
    surface = Color(0xFFFAF8F8),
    onSurface = Color(0xFF1C1B1B),
    surfaceVariant = Color(0xFFECE6E6),
    onSurfaceVariant = Color(0xFF5E5858),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1EDED),
    surfaceContainer = Color(0xFFEBE6E6),
    surfaceContainerHigh = Color(0xFFE0DADA),
    surfaceContainerHighest = Color(0xFFD2CBCB),
    outline = Color(0xFF8C8282),
    outlineVariant = Color(0xFFD5CECE),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF)
)

private val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFC49B9E),
    onPrimary = Color(0xFF2B1517),
    primaryContainer = Color(0xFF473133),
    onPrimaryContainer = Color(0xFFF5DDE0),
    secondary = Color(0xFFBDB3B3),
    onSecondary = Color(0xFF282323),
    secondaryContainer = Color(0xFF3D393B),
    onSecondaryContainer = Color(0xFFF2ECEC),
    tertiary = Color(0xFFD3B8BA),
    onTertiary = Color(0xFF332224),
    background = Color(0xFF141215),
    onBackground = Color(0xFFF2EFEF),
    surface = Color(0xFF141215),
    onSurface = Color(0xFFF2EFEF),
    surfaceVariant = Color(0xFF2D292C),
    onSurfaceVariant = Color(0xFFB3ACAF),
    surfaceContainerLowest = Color(0xFF0F0D10),
    surfaceContainerLow = Color(0xFF1D1A1E),
    surfaceContainer = Color(0xFF252126),
    surfaceContainerHigh = Color(0xFF2F2B30),
    surfaceContainerHighest = Color(0xFF575357),
    outline = Color(0xFF7D7679),
    outlineVariant = Color(0xFF3B363A),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

private val PureBlackColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFBA9193),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF3D2D2E),
    onPrimaryContainer = Color(0xFFF2DCDF),
    secondary = Color(0xFFBDB3B3),
    onSecondary = Color(0xFF1E1A1A),
    secondaryContainer = Color(0xFF333333),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFFD3B8BA),
    onTertiary = Color(0xFF2B1C1E),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFFA8A8A8),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF141414),
    surfaceContainer = Color(0xFF1C1C1C),
    surfaceContainerHigh = Color(0xFF242424),
    surfaceContainerHighest = Color(0xFF575757),
    outline = Color(0xFF707070),
    outlineVariant = Color(0xFF2E2E2E),
    error = Color(0xFFF28B82),
    onError = Color(0xFF3B0804)
)

private val CalculadoraTypography = Typography(
    displayLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 56.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.5).sp
    ),
    displaySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 36.sp,
        lineHeight = 42.sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun CalculadoraTiendaTheme(
    themeMode: AppThemeMode = AppThemeMode.PURE_BLACK,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.LIGHT -> LightColorScheme
        AppThemeMode.DARK -> DarkColorScheme
        AppThemeMode.PURE_BLACK -> PureBlackColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CalculadoraTypography,
        content = content
    )
}
