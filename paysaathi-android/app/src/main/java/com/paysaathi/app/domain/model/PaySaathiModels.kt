package com.paysaathi.app.domain.model

/**
 * Core PaySaathi Domain Models.
 * SECURITY INVARIANT: Never define fields for UPI PIN, ATM PIN, OTP, CVV, or bank passwords.
 */
enum class LanguageOption(val code: String, val nativeLabel: String, val bcp47: String) {
    ENGLISH("en", "English", "en-IN"),
    HINDI("hi", "हिन्दी", "hi-IN"),
    KANNADA("kn", "ಕನ್ನಡ", "kn-IN"),
}

enum class TextScaleMode {
    NORMAL,
    LARGE,
    EXTRA_LARGE,
}

enum class RiskVerdict {
    GREEN,
    AMBER,
    RED,
}

data class UserSecurityOverview(
    val userName: String,
    val biometricLockEnabled: Boolean,
    val maskedBankSummary: String,
    val linkedBankIsDemo: Boolean = true,
    val familyCircleMemberName: String?,
    val digitalSafetyScore: Int, // Educational progress metric, NOT a financial guarantee
    val completedTrainingModules: Int,
    val totalTrainingModules: Int = 11,
)

data class ScamAlertRadarItem(
    val id: String,
    val category: String,
    val headline: String,
    val summary: String,
    val severity: RiskVerdict,
)

data class RecentTransactionSummary(
    val id: String,
    val referenceId: String,
    val recipientName: String,
    val maskedUpiId: String,
    val amountInr: Int,
    val status: String,
    val verdict: RiskVerdict,
    val dateLabel: String,
    val isDemo: Boolean = true,
)

data class RecentSafetyCheckSummary(
    val id: String,
    val title: String,
    val channel: String,
    val verdict: RiskVerdict,
    val summary: String,
    val timestampLabel: String,
)

data class DashboardNotification(
    val id: String,
    val title: String,
    val message: String,
    val isUnread: Boolean,
)
