package com.paysaathi.app.domain.safety

enum class WarningSeverity(
    val points: Int,
    val label: String,
) {
    MINOR(points = 10, label = "Minor (+10)"),
    MODERATE(points = 20, label = "Moderate (+20)"),
    SERIOUS(points = 35, label = "Serious (+35)"),
}

enum class WarningCategory {
    UPI_ID,
    RECIPIENT_NAME,
    AMOUNT,
    TRANSACTION_NOTE,
    REQUEST_BEHAVIOR,
}

data class QrSafetyWarning(
    val id: String,
    val category: WarningCategory,
    val severity: WarningSeverity,
    val title: String,
    val explanation: String,
)
