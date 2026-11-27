package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Brand & Semantic Banking Palette
val EmeraldPrimary = Color(0xFF10B981)
val EmeraldPrimaryDark = Color(0xFF059669)
val EmeraldDeep = Color(0xFF064E3B)
val EmeraldContainerLight = Color(0xFFD1FAE5)
val EmeraldContainerDark = Color(0xFF0F2E22)

val IncomeGreen = Color(0xFF22C55E)
val IncomeGreenSoftLight = Color(0xFFDCFCE7)
val IncomeGreenSoftDark = Color(0xFF102A1B)

val ExpenseRed = Color(0xFFEF4444)
val ExpenseRedSoftLight = Color(0xFFFEE2E2)
val ExpenseRedSoftDark = Color(0xFF2D1416)

val WarningAmber = Color(0xFFF59E0B)
val WarningAmberSoftLight = Color(0xFFFEF3C7)
val WarningAmberSoftDark = Color(0xFF2C210B)

// Surfaces & Backgrounds
val LightBackground = Color(0xFFF4F8F6)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE7EFEA)
val LightOnBackground = Color(0xFF0F1A15)
val LightOnSurface = Color(0xFF111C17)
val LightOnSurfaceVariant = Color(0xFF52665C)
val LightOutline = Color(0xFFCBD8D1)

val DarkBackground = Color(0xFF0F1412)
val DarkSurface = Color(0xFF171D1A)
val DarkSurfaceVariant = Color(0xFF202A25)
val DarkOnBackground = Color(0xFFECF3EF)
val DarkOnSurface = Color(0xFFEAF2EE)
val DarkOnSurfaceVariant = Color(0xFF9BB0A5)
val DarkOutline = Color(0xFF2D3B34)

// Category Chart Palette
val ChartEmerald = Color(0xFF10B981)
val ChartSky = Color(0xFF0EA5E9)
val ChartAmber = Color(0xFFF59E0B)
val ChartRose = Color(0xFFF43F5E)
val ChartViolet = Color(0xFF8B5CF6)
val ChartTeal = Color(0xFF14B8A6)
val ChartOrange = Color(0xFFF97316)
val ChartSlate = Color(0xFF64748B)

data class AccentPreset(
    val key: String,
    val label: String,
    val primary: Color,
    val primaryDark: Color,
    val deep: Color,
    val containerLight: Color,
    val containerDark: Color
)

val AccentPresets = listOf(
    AccentPreset(
        key = "emerald",
        label = "Zamrud",
        primary = EmeraldPrimary,
        primaryDark = EmeraldPrimaryDark,
        deep = EmeraldDeep,
        containerLight = EmeraldContainerLight,
        containerDark = EmeraldContainerDark
    ),
    AccentPreset(
        key = "teal",
        label = "Teal",
        primary = Color(0xFF0D9488),
        primaryDark = Color(0xFF0F766E),
        deep = Color(0xFF134E4A),
        containerLight = Color(0xFFCCFBF1),
        containerDark = Color(0xFF0D2E2C)
    ),
    AccentPreset(
        key = "blue",
        label = "Biru",
        primary = Color(0xFF2563EB),
        primaryDark = Color(0xFF1D4ED8),
        deep = Color(0xFF1E3A8A),
        containerLight = Color(0xFFDBEAFE),
        containerDark = Color(0xFF122347)
    ),
    AccentPreset(
        key = "indigo",
        label = "Indigo",
        primary = Color(0xFF4F46E5),
        primaryDark = Color(0xFF4338CA),
        deep = Color(0xFF312E81),
        containerLight = Color(0xFFE0E7FF),
        containerDark = Color(0xFF1B1A42)
    ),
    AccentPreset(
        key = "amber",
        label = "Emas",
        primary = Color(0xFFD97706),
        primaryDark = Color(0xFFB45309),
        deep = Color(0xFF78350F),
        containerLight = Color(0xFFFEF3C7),
        containerDark = Color(0xFF332109)
    ),
    AccentPreset(
        key = "rose",
        label = "Mawar",
        primary = Color(0xFFE11D48),
        primaryDark = Color(0xFFBE123C),
        deep = Color(0xFF881337),
        containerLight = Color(0xFFFFE4E6),
        containerDark = Color(0xFF3B121D)
    )
)

fun accentPresetForKey(key: String): AccentPreset {
    return AccentPresets.firstOrNull { it.key == key } ?: AccentPresets.first()
}
