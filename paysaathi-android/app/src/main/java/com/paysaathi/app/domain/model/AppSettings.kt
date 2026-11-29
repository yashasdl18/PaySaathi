package com.paysaathi.app.domain.model

import com.paysaathi.app.domain.upi.ManualUpiIdValidationResult
import com.paysaathi.app.domain.upi.ManualUpiPaymentValidator

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark"),
}

/**
 * User preferences and local personal UPI profile persisted in Jetpack DataStore
 * (separate from auth session).
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val textScaleMode: TextScaleMode = TextScaleMode.NORMAL,
    val paymentNotificationsEnabled: Boolean = true,
    val highRiskAlertsEnabled: Boolean = true,
    val systemNotificationsEnabled: Boolean = false,
    val showSecurityPreCheckTips: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val personalUpiId: String = "",
    val personalDisplayName: String = "",
) {
    val hasPersonalUpiDetails: Boolean
        get() = ManualUpiPaymentValidator.validateUpiId(personalUpiId) is ManualUpiIdValidationResult.Valid

    fun resolvedPersonalDisplayName(fallbackUserName: String = ""): String =
        personalDisplayName.trim().ifEmpty { fallbackUserName.trim() }
}
