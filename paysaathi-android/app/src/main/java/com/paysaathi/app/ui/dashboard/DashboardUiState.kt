package com.paysaathi.app.ui.dashboard

import com.paysaathi.app.domain.model.DashboardNotification
import com.paysaathi.app.domain.model.LanguageOption
import com.paysaathi.app.domain.model.RecentSafetyCheckSummary
import com.paysaathi.app.domain.model.RecentTransactionSummary
import com.paysaathi.app.domain.model.ScamAlertRadarItem
import com.paysaathi.app.domain.model.TextScaleMode
import com.paysaathi.app.domain.model.UserSecurityOverview

data class DashboardUiState(
    val language: LanguageOption = LanguageOption.ENGLISH,
    val textScaleMode: TextScaleMode = TextScaleMode.NORMAL,
    val darkModeEnabled: Boolean = false,
    val guidedEmergencyMode: Boolean = false,
    val saathiListening: Boolean = false,
    val securityOverview: UserSecurityOverview,
    val notifications: List<DashboardNotification>,
    val scamRadarAlerts: List<ScamAlertRadarItem>,
    val recentTransactions: List<RecentTransactionSummary>,
    val recentSafetyChecks: List<RecentSafetyCheckSummary>,
)
