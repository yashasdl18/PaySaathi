package com.paysaathi.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.paysaathi.app.data.local.SettingsStorage
import com.paysaathi.app.domain.model.AppSettings
import com.paysaathi.app.domain.model.TextScaleMode
import com.paysaathi.app.domain.model.ThemeMode
import com.paysaathi.app.domain.upi.ManualUpiPaymentValidator
import com.paysaathi.app.domain.upi.PersonalUpiProfileResult
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsStorage: SettingsStorage,
) : ViewModel() {

    val settingsState: StateFlow<AppSettings> = settingsStorage.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = AppSettings(),
        )

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            settingsStorage.setThemeMode(themeMode)
        }
    }

    fun setTextScaleMode(textScaleMode: TextScaleMode) {
        viewModelScope.launch {
            settingsStorage.setTextScaleMode(textScaleMode)
        }
    }

    fun setPaymentNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStorage.setPaymentNotificationsEnabled(enabled)
        }
    }

    fun setHighRiskAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStorage.setHighRiskAlertsEnabled(enabled)
        }
    }

    fun setSystemNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStorage.setSystemNotificationsEnabled(enabled)
        }
    }

    fun setShowSecurityPreCheckTips(enabled: Boolean) {
        viewModelScope.launch {
            settingsStorage.setShowSecurityPreCheckTips(enabled)
        }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStorage.setHapticFeedbackEnabled(enabled)
        }
    }

    fun savePersonalUpiDetails(
        rawUpiId: String,
        rawDisplayName: String,
        onResult: (PersonalUpiProfileResult) -> Unit = {},
    ) {
        val validation = ManualUpiPaymentValidator.validatePersonalUpiProfile(
            rawUpiId = rawUpiId,
            rawDisplayName = rawDisplayName,
        )
        if (validation is PersonalUpiProfileResult.Valid) {
            viewModelScope.launch {
                settingsStorage.savePersonalUpiDetails(
                    upiId = validation.upiId,
                    displayName = validation.displayName,
                )
                onResult(validation)
            }
        } else {
            onResult(validation)
        }
    }

    fun clearPersonalUpiDetails() {
        viewModelScope.launch {
            settingsStorage.clearPersonalUpiDetails()
        }
    }

    fun resetDefaults() {
        viewModelScope.launch {
            settingsStorage.resetToDefaults()
        }
    }

    companion object {
        fun provideFactory(settingsStorage: SettingsStorage): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(settingsStorage = settingsStorage) as T
                }
            }
        }
    }
}
