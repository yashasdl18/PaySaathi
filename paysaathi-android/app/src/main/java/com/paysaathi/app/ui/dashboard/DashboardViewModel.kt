package com.paysaathi.app.ui.dashboard

import androidx.lifecycle.ViewModel
import com.paysaathi.app.domain.model.DashboardNotification
import com.paysaathi.app.domain.model.LanguageOption
import com.paysaathi.app.domain.model.RecentSafetyCheckSummary
import com.paysaathi.app.domain.model.RecentTransactionSummary
import com.paysaathi.app.domain.model.RiskVerdict
import com.paysaathi.app.domain.model.ScamAlertRadarItem
import com.paysaathi.app.domain.model.TextScaleMode
import com.paysaathi.app.domain.model.UserSecurityOverview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class DashboardViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(
        DashboardUiState(
            securityOverview = UserSecurityOverview(
                userName = "Ramesh Sharma",
                biometricLockEnabled = true,
                maskedBankSummary = "SBI Pension · •••• 4821",
                linkedBankIsDemo = true,
                familyCircleMemberName = "Priya Sharma (Daughter)",
                digitalSafetyScore = 78,
                completedTrainingModules = 6,
                totalTrainingModules = 11,
            ),
            notifications = listOf(
                DashboardNotification(
                    id = "notif-1",
                    title = "Weekly Scam Safety Tip",
                    message = "Never scan a QR code or enter your UPI PIN to receive money or cashback.",
                    isUnread = true,
                ),
                DashboardNotification(
                    id = "notif-2",
                    title = "Family Safety Circle Active",
                    message = "Alerts for RED scam warnings can be shared with Priya Sharma.",
                    isUnread = false,
                ),
            ),
            scamRadarAlerts = listOf(
                ScamAlertRadarItem(
                    id = "radar-1",
                    category = "Authority Impersonation",
                    headline = "Fake 'Digital Arrest' & Courier Calls",
                    summary = "Callers claiming to be police or customs asking for urgent transfers are always scammers.",
                    severity = RiskVerdict.RED,
                ),
                ScamAlertRadarItem(
                    id = "radar-2",
                    category = "Utility Bill Threat",
                    headline = "Tonight Electricity Cut SMS Scam",
                    summary = "SMS threatening midnight power cut with a phone number to call is fraudulent.",
                    severity = RiskVerdict.AMBER,
                ),
            ),
            recentTransactions = listOf(
                RecentTransactionSummary(
                    id = "tx-1",
                    referenceId = "PS-DEMO-781420",
                    recipientName = "Mahesh Dairy",
                    maskedUpiId = "mah***@okaxis",
                    amountInr = 1450,
                    status = "Successful (Demo)",
                    verdict = RiskVerdict.GREEN,
                    dateLabel = "Today, 8:35 AM",
                    isDemo = true,
                ),
                RecentTransactionSummary(
                    id = "tx-2",
                    referenceId = "PS-DEMO-659103",
                    recipientName = "City Medicos Pharmacy",
                    maskedUpiId = "cit***@ybl",
                    amountInr = 820,
                    status = "Pending Verification (Demo)",
                    verdict = RiskVerdict.AMBER,
                    dateLabel = "Yesterday",
                    isDemo = true,
                ),
            ),
            recentSafetyChecks = listOf(
                RecentSafetyCheckSummary(
                    id = "chk-1",
                    title = "Blocked Fake Bank KYC Call",
                    channel = "Pay Guard",
                    verdict = RiskVerdict.RED,
                    summary = "Caller claimed SBI KYC expiry and asked for OTP.",
                    timestampLabel = "2 days ago",
                ),
                RecentSafetyCheckSummary(
                    id = "chk-2",
                    title = "Checked SMS Electricity Alert",
                    channel = "Message Explainer",
                    verdict = RiskVerdict.RED,
                    summary = "Detected urgency threat and unverified personal mobile number.",
                    timestampLabel = "4 days ago",
                ),
            ),
        )
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    fun selectLanguage(language: LanguageOption) {
        _uiState.update { it.copy(language = language) }
    }

    fun cycleTextScale() {
        _uiState.update { current ->
            val next = when (current.textScaleMode) {
                TextScaleMode.NORMAL -> TextScaleMode.LARGE
                TextScaleMode.LARGE -> TextScaleMode.EXTRA_LARGE
                TextScaleMode.EXTRA_LARGE -> TextScaleMode.NORMAL
            }
            current.copy(textScaleMode = next)
        }
    }

    fun toggleDarkMode() {
        _uiState.update { it.copy(darkModeEnabled = !it.darkModeEnabled) }
    }

    fun setGuidedEmergencyMode(enabled: Boolean) {
        _uiState.update { it.copy(guidedEmergencyMode = enabled) }
    }

    fun toggleSaathiListeningDemo() {
        _uiState.update { it.copy(saathiListening = !it.saathiListening) }
    }

    fun markNotificationsRead() {
        _uiState.update { state ->
            state.copy(
                notifications = state.notifications.map { it.copy(isUnread = false) }
            )
        }
    }
}
