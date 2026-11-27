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
data class DompetSemanticColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val onHero: Color
)

val LocalDompetColors = staticCompositionLocalOf {
    DompetSemanticColors(
        income = IncomeGreen,
        incomeContainer = IncomeGreenSoftLight,
        expense = ExpenseRed,
        expenseContainer = ExpenseRedSoftLight,
        warning = WarningAmber,
        warningContainer = WarningAmberSoftLight,
        heroStart = EmeraldDeep,
        heroEnd = EmeraldPrimaryDark,
        onHero = Color.White
    )
}

private val DompetShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DompetKuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentKey: String = "emerald",
    content: @Composable () -> Unit
) {
    val accent = accentPresetForKey(accentKey)

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accent.primary,
            onPrimary = Color.White,
            primaryContainer = accent.containerDark,
            onPrimaryContainer = accent.containerLight,
            secondary = accent.primary,
            onSecondary = Color.White,
            secondaryContainer = DarkSurfaceVariant,
            onSecondaryContainer = DarkOnSurface,
            tertiary = ChartSky,
            onTertiary = Color(0xFF052436),
            background = DarkBackground,
            onBackground = DarkOnBackground,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            outline = DarkOutline,
            error = ExpenseRed,
            onError = Color.White,
            errorContainer = ExpenseRedSoftDark,
            onErrorContainer = Color(0xFFFCA5A5)
        )
    } else {
        lightColorScheme(
            primary = accent.primary,
            onPrimary = Color.White,
            primaryContainer = accent.containerLight,
            onPrimaryContainer = accent.deep,
            secondary = accent.primaryDark,
            onSecondary = Color.White,
            secondaryContainer = LightSurfaceVariant,
            onSecondaryContainer = LightOnSurface,
            tertiary = ChartSky,
            onTertiary = Color.White,
            background = LightBackground,
            onBackground = LightOnBackground,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            outline = LightOutline,
            error = ExpenseRed,
            onError = Color.White,
            errorContainer = ExpenseRedSoftLight,
            onErrorContainer = ExpenseRed
        )
    }

    val semanticColors = if (darkTheme) {
        DompetSemanticColors(
            income = IncomeGreen,
            incomeContainer = IncomeGreenSoftDark,
            expense = ExpenseRed,
            expenseContainer = ExpenseRedSoftDark,
            warning = WarningAmber,
            warningContainer = WarningAmberSoftDark,
            heroStart = accent.containerDark,
            heroEnd = accent.deep,
            onHero = Color(0xFFECFDF5)
        )
    } else {
        DompetSemanticColors(
            income = IncomeGreen,
            incomeContainer = IncomeGreenSoftLight,
            expense = ExpenseRed,
            expenseContainer = ExpenseRedSoftLight,
            warning = WarningAmber,
            warningContainer = WarningAmberSoftLight,
            heroStart = accent.deep,
            heroEnd = accent.primaryDark,
            onHero = Color.White
        )
    }

    CompositionLocalProvider(LocalDompetColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DompetTypography,
            shapes = DompetShapes,
            content = content
        )
    }
}
