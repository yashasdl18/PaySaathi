package com.paysaathi.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.paysaathi.app.domain.model.AppSettings
import com.paysaathi.app.domain.model.TextScaleMode
import com.paysaathi.app.domain.model.ThemeMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "paysathi_settings_prefs",
)

interface SettingsStorage {
    val settingsFlow: Flow<AppSettings>
    suspend fun getSettings(): AppSettings
    suspend fun setThemeMode(themeMode: ThemeMode)
    suspend fun setTextScaleMode(textScaleMode: TextScaleMode)
    suspend fun setPaymentNotificationsEnabled(enabled: Boolean)
    suspend fun setHighRiskAlertsEnabled(enabled: Boolean)
    suspend fun setSystemNotificationsEnabled(enabled: Boolean)
    suspend fun setShowSecurityPreCheckTips(enabled: Boolean)
    suspend fun setHapticFeedbackEnabled(enabled: Boolean)
    suspend fun savePersonalUpiDetails(upiId: String, displayName: String)
    suspend fun clearPersonalUpiDetails()
    suspend fun resetToDefaults()
}

/**
 * Persists user-facing PaySathi app settings in a dedicated DataStore file
 * so logging out of a session does not discard appearance or alert preferences.
 */
class SettingsDataStore(
    context: Context,
) : SettingsStorage {

    private val dataStore = context.applicationContext.settingsDataStore

    override val settingsFlow: Flow<AppSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> prefs.toAppSettings() }

    override suspend fun getSettings(): AppSettings = settingsFlow.first()

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = themeMode.name
        }
    }

    override suspend fun setTextScaleMode(textScaleMode: TextScaleMode) {
        dataStore.edit { prefs ->
            prefs[KEY_TEXT_SCALE_MODE] = textScaleMode.name
        }
    }

    override suspend fun setPaymentNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_PAYMENT_NOTIFICATIONS] = enabled
        }
    }

    override suspend fun setHighRiskAlertsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_HIGH_RISK_ALERTS] = enabled
        }
    }

    override suspend fun setSystemNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SYSTEM_NOTIFICATIONS] = enabled
        }
    }

    override suspend fun setShowSecurityPreCheckTips(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SECURITY_PRECHECK_TIPS] = enabled
        }
    }

    override suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_HAPTIC_FEEDBACK] = enabled
        }
    }

    override suspend fun savePersonalUpiDetails(upiId: String, displayName: String) {
        val cleanedUpiId = upiId.trim()
        val cleanedDisplayName = displayName.trim()
        dataStore.edit { prefs ->
            prefs[KEY_PERSONAL_UPI_ID] = cleanedUpiId
            if (cleanedDisplayName.isEmpty()) {
                prefs.remove(KEY_PERSONAL_DISPLAY_NAME)
            } else {
                prefs[KEY_PERSONAL_DISPLAY_NAME] = cleanedDisplayName
            }
        }
    }

    override suspend fun clearPersonalUpiDetails() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_PERSONAL_UPI_ID)
            prefs.remove(KEY_PERSONAL_DISPLAY_NAME)
        }
    }

    override suspend fun resetToDefaults() {
        dataStore.edit { prefs ->
            prefs.clear()
        }
    }

    private fun Preferences.toAppSettings(): AppSettings {
        val theme = this[KEY_THEME_MODE]?.let { raw ->
            runCatching { ThemeMode.valueOf(raw) }.getOrNull()
        } ?: ThemeMode.SYSTEM

        val scale = this[KEY_TEXT_SCALE_MODE]?.let { raw ->
            runCatching { TextScaleMode.valueOf(raw) }.getOrNull()
        } ?: TextScaleMode.NORMAL

        return AppSettings(
            themeMode = theme,
            textScaleMode = scale,
            paymentNotificationsEnabled = this[KEY_PAYMENT_NOTIFICATIONS] ?: true,
            highRiskAlertsEnabled = this[KEY_HIGH_RISK_ALERTS] ?: true,
            systemNotificationsEnabled = this[KEY_SYSTEM_NOTIFICATIONS] ?: false,
            showSecurityPreCheckTips = this[KEY_SECURITY_PRECHECK_TIPS] ?: true,
            hapticFeedbackEnabled = this[KEY_HAPTIC_FEEDBACK] ?: true,
            personalUpiId = this[KEY_PERSONAL_UPI_ID]?.trim().orEmpty(),
            personalDisplayName = this[KEY_PERSONAL_DISPLAY_NAME]?.trim().orEmpty(),
        )
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_TEXT_SCALE_MODE = stringPreferencesKey("text_scale_mode")
        val KEY_PAYMENT_NOTIFICATIONS = booleanPreferencesKey("payment_notifications_enabled")
        val KEY_HIGH_RISK_ALERTS = booleanPreferencesKey("high_risk_alerts_enabled")
        val KEY_SYSTEM_NOTIFICATIONS = booleanPreferencesKey("system_notifications_enabled")
        val KEY_SECURITY_PRECHECK_TIPS = booleanPreferencesKey("show_security_precheck_tips")
        val KEY_HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback_enabled")
        val KEY_PERSONAL_UPI_ID = stringPreferencesKey("personal_upi_id")
        val KEY_PERSONAL_DISPLAY_NAME = stringPreferencesKey("personal_display_name")
    }
}
