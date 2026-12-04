package com.example.data.preferences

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

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dhanvault_prefs")

enum class ThemeMode { LIGHT, DARK, AMOLED }

enum class AppFontOption(val displayName: String) {
    INTER("Inter"),
    ROBOTO("Roboto"),
    OPEN_SANS("Open Sans"),
    DM_SANS("DM Sans"),
    LATO("Lato")
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val fontOption: AppFontOption = AppFontOption.INTER,
    val accentColorArgb: Int = 0xFF0F9D76.toInt(), // Emerald Jade
    val isPrivacyMasked: Boolean = false,
    val activeProfile: String = "All", // All, Personal, Family, Official
    val activeFamilyMember: String = "All", // All, Self, Spouse, Parents, Children
    val isFiscalYearAprMar: Boolean = true,
    val enableAutoSuggestions: Boolean = true,
    val enableLiveApiSync: Boolean = true,
    val enableSalaryModule: Boolean = true,
    val enableEighthCpc: Boolean = true,
    val enableInsuranceVault: Boolean = true,
    val enableCalculators: Boolean = true,
    val suggestionClearedAtMillis: Long = 0L,
    val isAppLockEnabled: Boolean = false,
    val pinHash: String = "",
    val decoyPinHash: String = "",
    val lastBackupMillis: Long = 0L,
    val lastBackupSizeBytes: Long = 0L,
    val lastBackupLocation: String = ""
)

class AppPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_OPTION = stringPreferencesKey("font_option")
        val ACCENT_COLOR = intPreferencesKey("accent_color")
        val PRIVACY_MASKED = booleanPreferencesKey("privacy_masked")
        val ACTIVE_PROFILE = stringPreferencesKey("active_profile")
        val ACTIVE_FAMILY = stringPreferencesKey("active_family")
        val FISCAL_YEAR = booleanPreferencesKey("fiscal_year_apr_mar")
        val ENABLE_AUTO_SUGGESTIONS = booleanPreferencesKey("enable_auto_suggestions")
        val ENABLE_LIVE_API = booleanPreferencesKey("enable_live_api")
        val ENABLE_SALARY = booleanPreferencesKey("enable_salary")
        val ENABLE_EIGHTH_CPC = booleanPreferencesKey("enable_eighth_cpc")
        val ENABLE_INSURANCE = booleanPreferencesKey("enable_insurance")
        val ENABLE_CALCULATORS = booleanPreferencesKey("enable_calculators")
        val SUGGESTION_CLEARED_AT = longPreferencesKey("suggestion_cleared_at")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val DECOY_PIN_HASH = stringPreferencesKey("decoy_pin_hash")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_millis")
        val LAST_BACKUP_SIZE = longPreferencesKey("last_backup_size")
        val LAST_BACKUP_LOCATION = stringPreferencesKey("last_backup_location")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { p ->
        UserPreferences(
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "DARK") }.getOrDefault(ThemeMode.DARK),
            fontOption = runCatching { AppFontOption.valueOf(p[Keys.FONT_OPTION] ?: "INTER") }.getOrDefault(AppFontOption.INTER),
            accentColorArgb = p[Keys.ACCENT_COLOR] ?: 0xFF0F9D76.toInt(),
            isPrivacyMasked = p[Keys.PRIVACY_MASKED] ?: false,
            activeProfile = p[Keys.ACTIVE_PROFILE] ?: "All",
            activeFamilyMember = p[Keys.ACTIVE_FAMILY] ?: "All",
            isFiscalYearAprMar = p[Keys.FISCAL_YEAR] ?: true,
            enableAutoSuggestions = p[Keys.ENABLE_AUTO_SUGGESTIONS] ?: true,
            enableLiveApiSync = p[Keys.ENABLE_LIVE_API] ?: true,
            enableSalaryModule = p[Keys.ENABLE_SALARY] ?: true,
            enableEighthCpc = p[Keys.ENABLE_EIGHTH_CPC] ?: true,
            enableInsuranceVault = p[Keys.ENABLE_INSURANCE] ?: true,
            enableCalculators = p[Keys.ENABLE_CALCULATORS] ?: true,
            suggestionClearedAtMillis = p[Keys.SUGGESTION_CLEARED_AT] ?: 0L,
            isAppLockEnabled = p[Keys.APP_LOCK_ENABLED] ?: false,
            pinHash = p[Keys.PIN_HASH] ?: "",
            decoyPinHash = p[Keys.DECOY_PIN_HASH] ?: "",
            lastBackupMillis = p[Keys.LAST_BACKUP_MILLIS] ?: 0L,
            lastBackupSizeBytes = p[Keys.LAST_BACKUP_SIZE] ?: 0L,
            lastBackupLocation = p[Keys.LAST_BACKUP_LOCATION] ?: ""
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setFontOption(font: AppFontOption) {
        context.dataStore.edit { it[Keys.FONT_OPTION] = font.name }
    }

    suspend fun setAccentColor(argb: Int) {
        context.dataStore.edit { it[Keys.ACCENT_COLOR] = argb }
    }

    suspend fun togglePrivacyMasked(masked: Boolean) {
        context.dataStore.edit { it[Keys.PRIVACY_MASKED] = masked }
    }

    suspend fun setActiveProfile(profile: String) {
        context.dataStore.edit { it[Keys.ACTIVE_PROFILE] = profile }
    }

    suspend fun setActiveFamilyMember(member: String) {
        context.dataStore.edit { it[Keys.ACTIVE_FAMILY] = member }
    }

    suspend fun setFiscalYearMode(isAprMar: Boolean) {
        context.dataStore.edit { it[Keys.FISCAL_YEAR] = isAprMar }
    }

    suspend fun setModuleToggle(moduleKey: String, enabled: Boolean) {
        context.dataStore.edit {
            when (moduleKey) {
                "auto_suggestions" -> it[Keys.ENABLE_AUTO_SUGGESTIONS] = enabled
                "live_api" -> it[Keys.ENABLE_LIVE_API] = enabled
                "salary" -> it[Keys.ENABLE_SALARY] = enabled
                "eighth_cpc" -> it[Keys.ENABLE_EIGHTH_CPC] = enabled
                "insurance" -> it[Keys.ENABLE_INSURANCE] = enabled
                "calculators" -> it[Keys.ENABLE_CALCULATORS] = enabled
            }
        }
    }

    suspend fun clearSuggestionHistory() {
        context.dataStore.edit { it[Keys.SUGGESTION_CLEARED_AT] = System.currentTimeMillis() }
    }

    suspend fun saveAppLock(enabled: Boolean, pinHash: String, decoyPinHash: String) {
        context.dataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = enabled
            it[Keys.PIN_HASH] = pinHash
            it[Keys.DECOY_PIN_HASH] = decoyPinHash
        }
    }

    suspend fun recordBackupMetadata(sizeBytes: Long, locationLabel: String) {
        context.dataStore.edit {
            it[Keys.LAST_BACKUP_MILLIS] = System.currentTimeMillis()
            it[Keys.LAST_BACKUP_SIZE] = sizeBytes
            it[Keys.LAST_BACKUP_LOCATION] = locationLabel
        }
    }
}
