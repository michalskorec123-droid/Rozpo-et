package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class FinanceExtendedColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val accent: Color,
    val accentContainer: Color,
    val subtleBorder: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val onHero: Color,
    val onHeroMuted: Color,
)

private val LightFinanceColors = FinanceExtendedColors(
    income = IncomeGreen,
    incomeContainer = IncomeContainer,
    expense = ExpenseCoral,
    expenseContainer = ExpenseContainer,
    accent = AccentAmber,
    accentContainer = AccentAmberContainer,
    subtleBorder = SubtleBorder,
    heroStart = Color(0xFF0B4930),
    heroEnd = Color(0xFF157347),
    onHero = Color(0xFFF6FBF8),
    onHeroMuted = Color(0xFFC1E5D3),
)

private val DarkFinanceColors = FinanceExtendedColors(
    income = DarkIncomeGreen,
    incomeContainer = DarkIncomeContainer,
    expense = DarkExpenseCoral,
    expenseContainer = DarkExpenseContainer,
    accent = Color(0xFFFBBF24),
    accentContainer = Color(0xFF3F2E0A),
    subtleBorder = DarkBorder,
    heroStart = Color(0xFF0E3826),
    heroEnd = Color(0xFF165239),
    onHero = Color(0xFFECFDF5),
    onHeroMuted = Color(0xFFA7D9C0),
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinanceColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = PureWhite,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = IncomeGreen,
    onSecondary = PureWhite,
    secondaryContainer = IncomeContainer,
    onSecondaryContainer = Color(0xFF042F2E),
    tertiary = AccentAmber,
    onTertiary = PureWhite,
    tertiaryContainer = AccentAmberContainer,
    onTertiaryContainer = Color(0xFF451A03),
    error = ExpenseCoral,
    onError = PureWhite,
    errorContainer = ExpenseContainer,
    onErrorContainer = Color(0xFF5C190B),
    background = WarmAlabaster,
    onBackground = SlateInk,
    surface = PureWhite,
    onSurface = SlateInk,
    surfaceVariant = SoftSageSurface,
    onSurfaceVariant = MutedSlate,
    outline = SubtleBorder,
    outlineVariant = Color(0xFFE8ECE9),
)

private val DarkColorScheme = darkColorScheme(
    primary = MintPrimaryDark,
    onPrimary = OnMintDark,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkOnEmeraldContainer,
    secondary = DarkIncomeGreen,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = DarkIncomeContainer,
    onSecondaryContainer = Color(0xFF99F6E4),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF3F2E0A),
    tertiaryContainer = Color(0xFF452F05),
    onTertiaryContainer = Color(0xFFFDE68A),
    error = DarkExpenseCoral,
    onError = Color(0xFF421209),
    errorContainer = DarkExpenseContainer,
    onErrorContainer = Color(0xFFFFCFC4),
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = Color(0xFF21312A),
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val financeColors = if (darkTheme) DarkFinanceColors else LightFinanceColors

    CompositionLocalProvider(LocalFinanceColors provides financeColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content,
        )
    }
}
