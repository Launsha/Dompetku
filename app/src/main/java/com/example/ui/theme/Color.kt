package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

// Brand & Semantic Banking Palette
val EmeraldPrimary = Color(0xFF10B981)
val EmeraldPrimaryDark = Color(0xFF059669)
val EmeraldDeep = Color(0xFF064E3B)
val EmeraldContainerLight = Color(0xFFD1FAE5)
val EmeraldContainerDark = Color(0xFF0F2E22)

val IncomeGreen = Color(0xFF16A34A)
val IncomeGreenDark = Color(0xFF22C55E)
val IncomeGreenSoftLight = Color(0xFFDCFCE7)
val IncomeGreenSoftDark = Color(0xFF102A1B)

val ExpenseRed = Color(0xFFDC2626)
val ExpenseRedDark = Color(0xFFF87171)
val ExpenseRedSoftLight = Color(0xFFFEE2E2)
val ExpenseRedSoftDark = Color(0xFF2D1416)

val WarningAmber = Color(0xFFD97706)
val WarningAmberDark = Color(0xFFFBBF24)
val WarningAmberSoftLight = Color(0xFFFEF3C7)
val WarningAmberSoftDark = Color(0xFF2C210B)

// Surfaces & Backgrounds
val LightBackground = Color(0xFFF4F8F6)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE7EFEA)
val LightOnBackground = Color(0xFF0F1A15)
val LightOnSurface = Color(0xFF111C17)
val LightOnSurfaceVariant = Color(0xFF475B51)
val LightOutline = Color(0xFFCBD8D1)

val DarkBackground = Color(0xFF0F1412)
val DarkSurface = Color(0xFF171D1A)
val DarkSurfaceVariant = Color(0xFF202A25)
val DarkOnBackground = Color(0xFFECF3EF)
val DarkOnSurface = Color(0xFFEAF2EE)
val DarkOnSurfaceVariant = Color(0xFFACC0B5)
val DarkOutline = Color(0xFF33433B)

val AmoledBackground = Color(0xFF000000)
val AmoledSurface = Color(0xFF0C0E0D)
val AmoledSurfaceVariant = Color(0xFF171C19)
val AmoledOutline = Color(0xFF2E3832)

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

fun accentPresetFromSeed(key: String, label: String, seed: Color): AccentPreset {
    val primaryDark = lerp(seed, Color.Black, 0.22f)
    val deep = lerp(seed, Color.Black, 0.56f)
    val containerLight = lerp(seed, Color.White, 0.82f)
    val containerDark = lerp(seed, Color(0xFF0B1210), 0.72f)
    return AccentPreset(
        key = key,
        label = label,
        primary = seed,
        primaryDark = primaryDark,
        deep = deep,
        containerLight = containerLight,
        containerDark = containerDark
    )
}

// 10 Curated Accent Presets
val AccentPresets = listOf(
    AccentPreset("emerald", "Zamrud", EmeraldPrimary, EmeraldPrimaryDark, EmeraldDeep, EmeraldContainerLight, EmeraldContainerDark),
    accentPresetFromSeed("teal", "Teal", Color(0xFF0D9488)),
    accentPresetFromSeed("cyan", "Sian", Color(0xFF0891B2)),
    accentPresetFromSeed("blue", "Biru", Color(0xFF2563EB)),
    accentPresetFromSeed("indigo", "Indigo", Color(0xFF4F46E5)),
    accentPresetFromSeed("violet", "Ungu", Color(0xFF7C3AED)),
    accentPresetFromSeed("rose", "Mawar", Color(0xFFE11D48)),
    accentPresetFromSeed("orange", "Jingga", Color(0xFFEA580C)),
    accentPresetFromSeed("amber", "Emas", Color(0xFFD97706)),
    accentPresetFromSeed("slate", "Grafit", Color(0xFF475569))
)

fun parseHexColorOrDefault(hex: String, fallback: Color = EmeraldPrimary): Color {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return fallback
    return runCatching {
        val parsedLong = clean.toLong(16)
        val argb = if (clean.length == 6) (0xFF000000L or parsedLong) else parsedLong
        Color(argb.toInt())
    }.getOrDefault(fallback)
}

fun colorToHex(color: Color): String {
    val r = (color.red * 255f).toInt().coerceIn(0, 255)
    val g = (color.green * 255f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255f).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}

fun contrastOnColor(bg: Color): Color {
    return if (bg.luminance() > 0.46f) Color(0xFF0F172A) else Color.White
}

fun accentPresetForSettings(key: String, customHex: String): AccentPreset {
    if (key == "custom") {
        val seed = parseHexColorOrDefault(customHex, EmeraldPrimary)
        return accentPresetFromSeed("custom", "Kustom", seed)
    }
    return AccentPresets.firstOrNull { it.key == key } ?: AccentPresets.first()
}
