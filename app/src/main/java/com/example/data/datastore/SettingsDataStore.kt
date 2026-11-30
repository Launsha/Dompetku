package com.example.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dompetku_settings")

enum class ThemeModeOption(val label: String) {
    SYSTEM("Ikuti sistem"),
    LIGHT("Terang"),
    DARK("Gelap"),
    AMOLED("Hitam (AMOLED)")
}

enum class FontSizeOption(val label: String, val scale: Float) {
    SMALL("Kecil", 0.88f),
    NORMAL("Normal", 1.0f),
    LARGE("Besar", 1.12f),
    EXTRA_LARGE("Sangat besar", 1.24f)
}

enum class CornerRoundnessOption(val label: String, val radiusDp: Int) {
    SQUARE("Kotak", 6),
    MEDIUM("Sedang", 16),
    ROUNDED("Bulat", 26)
}

enum class CardDensityOption(val label: String, val paddingDp: Int, val spacingDp: Int) {
    COMPACT("Rapat", 12, 8),
    COMFORTABLE("Nyaman", 16, 14)
}

enum class HomeCardSection(val key: String, val title: String) {
    HERO("HERO", "Saldo, Kekayaan & Arus Kas"),
    WALLETS("WALLETS", "Dompet Saya"),
    MODULES("MODULES", "Tabungan, Hutang & Tagihan"),
    BILLS("BILLS", "Tagihan Mendatang"),
    BUDGETS("BUDGETS", "Anggaran Bulan Ini"),
    RECENT("RECENT", "10 Transaksi Terakhir")
}

data class HomeSectionItem(
    val section: HomeCardSection,
    val visible: Boolean
)

data class AiSettings(
    val aiEnabled: Boolean = false,
    val apiKey: String = "",
    val hasSeededInitialData: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val appLockEnabled: Boolean = false,
    val hideBalanceOnHome: Boolean = false,
    val blockScreenshots: Boolean = false,
    val themeMode: String = ThemeModeOption.SYSTEM.name,
    val accentColorKey: String = "emerald",
    val customAccentHex: String = "#10B981",
    val dynamicColorEnabled: Boolean = false,
    val fontSizeScale: String = FontSizeOption.NORMAL.name,
    val cornerRoundness: String = CornerRoundnessOption.MEDIUM.name,
    val cardDensity: String = CardDensityOption.COMFORTABLE.name,
    val currencyFormatKey: String = "RP_DOT",
    val firstDayOfWeek: Int = Calendar.MONDAY,
    val monthStartDay: Int = 1,
    val homeLayoutConfig: String = DEFAULT_HOME_LAYOUT,
    val lastBackupMillis: Long = 0L,
    val dailyNudgeEnabled: Boolean = false,
    val dailyNudgeHour: Int = 20,
    val dailyNudgeMinute: Int = 0
) {
    fun parsedHomeLayout(): List<HomeSectionItem> {
        val defaults = HomeCardSection.entries.map { HomeSectionItem(it, true) }
        if (homeLayoutConfig.isBlank()) return defaults
        val map = HomeCardSection.entries.associateBy { it.key }
        val parsed = homeLayoutConfig.split(",").mapNotNull { token ->
            val parts = token.split(":")
            val sec = map[parts.getOrNull(0)] ?: return@mapNotNull null
            val vis = parts.getOrNull(1) != "0"
            HomeSectionItem(sec, vis)
        }.toMutableList()
        val seen = parsed.map { it.section }.toSet()
        HomeCardSection.entries.filter { it !in seen }.forEach { parsed.add(HomeSectionItem(it, true)) }
        return parsed
    }

    companion object {
        val DEFAULT_HOME_LAYOUT = HomeCardSection.entries.joinToString(",") { "${it.key}:1" }

        fun serializeHomeLayout(items: List<HomeSectionItem>): String {
            return items.joinToString(",") { "${it.section.key}:${if (it.visible) "1" else "0"}" }
        }
    }
}

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val AI_ENABLED = booleanPreferencesKey("ai_enabled")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val SEEDED_INITIAL_DATA = booleanPreferencesKey("seeded_initial_data")
        val COMPLETED_ONBOARDING = booleanPreferencesKey("completed_onboarding")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val HIDE_BALANCE_ON_HOME = booleanPreferencesKey("hide_balance_on_home")
        val BLOCK_SCREENSHOTS = booleanPreferencesKey("block_screenshots")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR_KEY = stringPreferencesKey("accent_color_key")
        val CUSTOM_ACCENT_HEX = stringPreferencesKey("custom_accent_hex")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val FONT_SIZE_SCALE = stringPreferencesKey("font_size_scale")
        val CORNER_ROUNDNESS = stringPreferencesKey("corner_roundness")
        val CARD_DENSITY = stringPreferencesKey("card_density")
        val CURRENCY_FORMAT_KEY = stringPreferencesKey("currency_format_key")
        val FIRST_DAY_OF_WEEK = intPreferencesKey("first_day_of_week")
        val MONTH_START_DAY = intPreferencesKey("month_start_day")
        val HOME_LAYOUT_CONFIG = stringPreferencesKey("home_layout_config")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_millis")
        val DAILY_NUDGE_ENABLED = booleanPreferencesKey("daily_nudge_enabled")
        val DAILY_NUDGE_HOUR = intPreferencesKey("daily_nudge_hour")
        val DAILY_NUDGE_MINUTE = intPreferencesKey("daily_nudge_minute")
    }

    val settingsFlow: Flow<AiSettings> = context.dataStore.data.map { prefs ->
        AiSettings(
            aiEnabled = prefs[Keys.AI_ENABLED] ?: false,
            apiKey = prefs[Keys.GEMINI_API_KEY] ?: "",
            hasSeededInitialData = prefs[Keys.SEEDED_INITIAL_DATA] ?: false,
            hasCompletedOnboarding = prefs[Keys.COMPLETED_ONBOARDING] ?: false,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            hideBalanceOnHome = prefs[Keys.HIDE_BALANCE_ON_HOME] ?: false,
            blockScreenshots = prefs[Keys.BLOCK_SCREENSHOTS] ?: false,
            themeMode = prefs[Keys.THEME_MODE] ?: ThemeModeOption.SYSTEM.name,
            accentColorKey = prefs[Keys.ACCENT_COLOR_KEY] ?: "emerald",
            customAccentHex = prefs[Keys.CUSTOM_ACCENT_HEX] ?: "#10B981",
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false,
            fontSizeScale = prefs[Keys.FONT_SIZE_SCALE] ?: FontSizeOption.NORMAL.name,
            cornerRoundness = prefs[Keys.CORNER_ROUNDNESS] ?: CornerRoundnessOption.MEDIUM.name,
            cardDensity = prefs[Keys.CARD_DENSITY] ?: CardDensityOption.COMFORTABLE.name,
            currencyFormatKey = prefs[Keys.CURRENCY_FORMAT_KEY] ?: "RP_DOT",
            firstDayOfWeek = prefs[Keys.FIRST_DAY_OF_WEEK] ?: Calendar.MONDAY,
            monthStartDay = prefs[Keys.MONTH_START_DAY] ?: 1,
            homeLayoutConfig = prefs[Keys.HOME_LAYOUT_CONFIG] ?: AiSettings.DEFAULT_HOME_LAYOUT,
            lastBackupMillis = prefs[Keys.LAST_BACKUP_MILLIS] ?: 0L,
            dailyNudgeEnabled = prefs[Keys.DAILY_NUDGE_ENABLED] ?: false,
            dailyNudgeHour = prefs[Keys.DAILY_NUDGE_HOUR] ?: 20,
            dailyNudgeMinute = prefs[Keys.DAILY_NUDGE_MINUTE] ?: 0
        )
    }

    suspend fun setAiEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AI_ENABLED] = enabled }
    }

    suspend fun setGeminiApiKey(apiKey: String) {
        context.dataStore.edit { it[Keys.GEMINI_API_KEY] = apiKey.trim() }
    }

    suspend fun clearGeminiApiKey() {
        context.dataStore.edit { it.remove(Keys.GEMINI_API_KEY) }
    }

    suspend fun markSeeded() {
        context.dataStore.edit { it[Keys.SEEDED_INITIAL_DATA] = true }
    }

    suspend fun setCompletedOnboarding(completed: Boolean) {
        context.dataStore.edit { it[Keys.COMPLETED_ONBOARDING] = completed }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun setHideBalanceOnHome(hide: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_BALANCE_ON_HOME] = hide }
    }

    suspend fun setBlockScreenshots(block: Boolean) {
        context.dataStore.edit { it[Keys.BLOCK_SCREENSHOTS] = block }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setAccentColorKey(key: String) {
        context.dataStore.edit { it[Keys.ACCENT_COLOR_KEY] = key }
    }

    suspend fun setCustomAccentHex(hex: String) {
        context.dataStore.edit {
            it[Keys.CUSTOM_ACCENT_HEX] = hex
            it[Keys.ACCENT_COLOR_KEY] = "custom"
        }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR_ENABLED] = enabled }
    }

    suspend fun setFontSizeScale(scaleKey: String) {
        context.dataStore.edit { it[Keys.FONT_SIZE_SCALE] = scaleKey }
    }

    suspend fun setCornerRoundness(roundnessKey: String) {
        context.dataStore.edit { it[Keys.CORNER_ROUNDNESS] = roundnessKey }
    }

    suspend fun setCardDensity(densityKey: String) {
        context.dataStore.edit { it[Keys.CARD_DENSITY] = densityKey }
    }

    suspend fun setCurrencyFormatKey(formatKey: String) {
        context.dataStore.edit { it[Keys.CURRENCY_FORMAT_KEY] = formatKey }
    }

    suspend fun setFirstDayOfWeek(dayOfWeek: Int) {
        context.dataStore.edit { it[Keys.FIRST_DAY_OF_WEEK] = dayOfWeek }
    }

    suspend fun setMonthStartDay(day: Int) {
        context.dataStore.edit { it[Keys.MONTH_START_DAY] = day.coerceIn(1, 28) }
    }

    suspend fun setHomeLayoutConfig(config: String) {
        context.dataStore.edit { it[Keys.HOME_LAYOUT_CONFIG] = config }
    }

    suspend fun setLastBackupMillis(millis: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_MILLIS] = millis }
    }

    suspend fun setDailyNudge(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.DAILY_NUDGE_ENABLED] = enabled
            it[Keys.DAILY_NUDGE_HOUR] = hour.coerceIn(0, 23)
            it[Keys.DAILY_NUDGE_MINUTE] = minute.coerceIn(0, 59)
        }
    }
}
