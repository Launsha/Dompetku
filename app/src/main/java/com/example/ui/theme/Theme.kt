package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.datastore.AiSettings
import com.example.data.datastore.CardDensityOption
import com.example.data.datastore.CornerRoundnessOption
import com.example.data.datastore.FontSizeOption
import com.example.data.datastore.ThemeModeOption
import com.example.util.CurrencyFormatter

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

@Immutable
data class DompetAppearance(
    val cardRadius: Dp = 16.dp,
    val smallRadius: Dp = 12.dp,
    val largeRadius: Dp = 20.dp,
    val cardPadding: Dp = 16.dp,
    val sectionSpacing: Dp = 14.dp,
    val isDark: Boolean = false,
    val isAmoled: Boolean = false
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

val LocalDompetAppearance = staticCompositionLocalOf { DompetAppearance() }

fun buildDompetColorScheme(
    accent: AccentPreset,
    isDark: Boolean,
    isAmoled: Boolean
): ColorScheme {
    val tint = accent.primary
    return if (isDark) {
        val bg = if (isAmoled) AmoledBackground else lerp(DarkBackground, tint, 0.03f)
        val surface = if (isAmoled) AmoledSurface else lerp(DarkSurface, tint, 0.04f)
        val surfaceVariant = if (isAmoled) AmoledSurfaceVariant else lerp(DarkSurfaceVariant, tint, 0.06f)
        val outline = if (isAmoled) AmoledOutline else lerp(DarkOutline, tint, 0.08f)
        val adjustedPrimary = if (accent.primary.let { (0.299f * it.red + 0.587f * it.green + 0.114f * it.blue) } < 0.25f) {
            lerp(accent.primary, Color.White, 0.28f)
        } else {
            accent.primary
        }
        darkColorScheme(
            primary = adjustedPrimary,
            onPrimary = contrastOnColor(adjustedPrimary),
            primaryContainer = accent.containerDark,
            onPrimaryContainer = accent.containerLight,
            secondary = adjustedPrimary,
            onSecondary = contrastOnColor(adjustedPrimary),
            secondaryContainer = surfaceVariant,
            onSecondaryContainer = DarkOnSurface,
            tertiary = ChartSky,
            onTertiary = Color(0xFF052436),
            background = bg,
            onBackground = DarkOnBackground,
            surface = surface,
            onSurface = DarkOnSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            outline = outline,
            error = ExpenseRedDark,
            onError = Color(0xFF2B0707),
            errorContainer = ExpenseRedSoftDark,
            onErrorContainer = Color(0xFFFECACA)
        )
    } else {
        val bg = lerp(LightBackground, tint, 0.035f)
        val surfaceVariant = lerp(LightSurfaceVariant, tint, 0.05f)
        val outline = lerp(LightOutline, tint, 0.08f)
        val adjustedPrimary = if (accent.primary.let { (0.299f * it.red + 0.587f * it.green + 0.114f * it.blue) } > 0.72f) {
            lerp(accent.primary, Color.Black, 0.25f)
        } else {
            accent.primary
        }
        lightColorScheme(
            primary = adjustedPrimary,
            onPrimary = contrastOnColor(adjustedPrimary),
            primaryContainer = accent.containerLight,
            onPrimaryContainer = accent.deep,
            secondary = accent.primaryDark,
            onSecondary = contrastOnColor(accent.primaryDark),
            secondaryContainer = surfaceVariant,
            onSecondaryContainer = LightOnSurface,
            tertiary = ChartSky,
            onTertiary = Color.White,
            background = bg,
            onBackground = LightOnBackground,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            outline = outline,
            error = ExpenseRed,
            onError = Color.White,
            errorContainer = ExpenseRedSoftLight,
            onErrorContainer = ExpenseRed
        )
    }
}

@Composable
fun DompetKuTheme(
    settings: AiSettings = AiSettings(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val themeMode = remember(settings.themeMode) {
        runCatching { ThemeModeOption.valueOf(settings.themeMode) }.getOrDefault(ThemeModeOption.SYSTEM)
    }
    val isAmoled = themeMode == ThemeModeOption.AMOLED
    val isDark = when (themeMode) {
        ThemeModeOption.SYSTEM -> systemDark
        ThemeModeOption.LIGHT -> false
        ThemeModeOption.DARK, ThemeModeOption.AMOLED -> true
    }

    // Keep global currency format synchronized cleanly with Settings
    CurrencyFormatter.setActiveFormatKey(settings.currencyFormatKey)

    val accent = remember(settings.accentColorKey, settings.customAccentHex) {
        accentPresetForSettings(settings.accentColorKey, settings.customAccentHex)
    }

    val useDynamic = settings.dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = if (useDynamic) {
        val base = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (isAmoled) {
            base.copy(
                background = AmoledBackground,
                surface = AmoledSurface,
                surfaceVariant = AmoledSurfaceVariant
            )
        } else base
    } else {
        buildDompetColorScheme(accent = accent, isDark = isDark, isAmoled = isAmoled)
    }

    val fontSizeOption = remember(settings.fontSizeScale) {
        runCatching { FontSizeOption.valueOf(settings.fontSizeScale) }.getOrDefault(FontSizeOption.NORMAL)
    }
    val cornerOption = remember(settings.cornerRoundness) {
        runCatching { CornerRoundnessOption.valueOf(settings.cornerRoundness) }.getOrDefault(CornerRoundnessOption.MEDIUM)
    }
    val densityOption = remember(settings.cardDensity) {
        runCatching { CardDensityOption.valueOf(settings.cardDensity) }.getOrDefault(CardDensityOption.COMFORTABLE)
    }

    val cardRadius = cornerOption.radiusDp.dp
    val smallRadius = (cornerOption.radiusDp - 4).coerceAtLeast(4).dp
    val largeRadius = (cornerOption.radiusDp + 4).coerceAtMost(30).dp

    val shapes = remember(cardRadius, smallRadius, largeRadius) {
        Shapes(
            small = RoundedCornerShape(smallRadius),
            medium = RoundedCornerShape(cardRadius),
            large = RoundedCornerShape(largeRadius),
            extraLarge = RoundedCornerShape((largeRadius.value + 4).coerceAtMost(32f).dp)
        )
    }

    val typography = remember(fontSizeOption) {
        scaledDompetTypography(fontSizeOption.scale)
    }

    val appearance = remember(cardRadius, smallRadius, largeRadius, densityOption, isDark, isAmoled) {
        DompetAppearance(
            cardRadius = cardRadius,
            smallRadius = smallRadius,
            largeRadius = largeRadius,
            cardPadding = densityOption.paddingDp.dp,
            sectionSpacing = densityOption.spacingDp.dp,
            isDark = isDark,
            isAmoled = isAmoled
        )
    }

    val semanticColors = if (isDark) {
        val heroStart = if (isAmoled) lerp(colorScheme.primary, Color.Black, 0.72f) else accent.containerDark
        val heroEnd = if (isAmoled) lerp(colorScheme.primary, Color.Black, 0.55f) else accent.deep
        DompetSemanticColors(
            income = IncomeGreenDark,
            incomeContainer = IncomeGreenSoftDark,
            expense = ExpenseRedDark,
            expenseContainer = ExpenseRedSoftDark,
            warning = WarningAmberDark,
            warningContainer = WarningAmberSoftDark,
            heroStart = heroStart,
            heroEnd = heroEnd,
            onHero = Color(0xFFF8FAFC)
        )
    } else {
        val heroStart = if (useDynamic) lerp(colorScheme.primary, Color.Black, 0.42f) else accent.deep
        val heroEnd = if (useDynamic) colorScheme.primary else accent.primaryDark
        DompetSemanticColors(
            income = IncomeGreen,
            incomeContainer = IncomeGreenSoftLight,
            expense = ExpenseRed,
            expenseContainer = ExpenseRedSoftLight,
            warning = WarningAmber,
            warningContainer = WarningAmberSoftLight,
            heroStart = heroStart,
            heroEnd = heroEnd,
            onHero = Color.White
        )
    }

    CompositionLocalProvider(
        LocalDompetColors provides semanticColors,
        LocalDompetAppearance provides appearance
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
