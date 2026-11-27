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

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dompetku_settings")

data class AiSettings(
    val aiEnabled: Boolean = false,
    val apiKey: String = "",
    val hasSeededInitialData: Boolean = false,
    val appLockEnabled: Boolean = false,
    val hideBalanceOnHome: Boolean = false,
    val blockScreenshots: Boolean = false,
    val accentColorKey: String = "emerald",
    val lastBackupMillis: Long = 0L,
    val dailyNudgeEnabled: Boolean = false,
    val dailyNudgeHour: Int = 20,
    val dailyNudgeMinute: Int = 0
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val AI_ENABLED = booleanPreferencesKey("ai_enabled")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val SEEDED_INITIAL_DATA = booleanPreferencesKey("seeded_initial_data")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val HIDE_BALANCE_ON_HOME = booleanPreferencesKey("hide_balance_on_home")
        val BLOCK_SCREENSHOTS = booleanPreferencesKey("block_screenshots")
        val ACCENT_COLOR_KEY = stringPreferencesKey("accent_color_key")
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
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            hideBalanceOnHome = prefs[Keys.HIDE_BALANCE_ON_HOME] ?: false,
            blockScreenshots = prefs[Keys.BLOCK_SCREENSHOTS] ?: false,
            accentColorKey = prefs[Keys.ACCENT_COLOR_KEY] ?: "emerald",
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

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun setHideBalanceOnHome(hide: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_BALANCE_ON_HOME] = hide }
    }

    suspend fun setBlockScreenshots(block: Boolean) {
        context.dataStore.edit { it[Keys.BLOCK_SCREENSHOTS] = block }
    }

    suspend fun setAccentColorKey(key: String) {
        context.dataStore.edit { it[Keys.ACCENT_COLOR_KEY] = key }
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
