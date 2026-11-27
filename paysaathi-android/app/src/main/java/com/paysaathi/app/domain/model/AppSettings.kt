package com.paysaathi.app.domain.model

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark"),
}

/**
 * User preferences persisted in Jetpack DataStore (separate from auth session).
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val textScaleMode: TextScaleMode = TextScaleMode.NORMAL,
    val paymentNotificationsEnabled: Boolean = true,
    val highRiskAlertsEnabled: Boolean = true,
    val systemNotificationsEnabled: Boolean = false,
    val showSecurityPreCheckTips: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
)
