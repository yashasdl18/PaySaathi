package com.paysaathi.app.domain.safety

enum class QrRiskLevel(
    val displayLabel: String,
    val summaryMessage: String,
    val recommendedAction: String,
) {
    LOW_RISK_INDICATORS(
        displayLabel = "LOW RISK INDICATORS",
        summaryMessage = "Few risk indicators detected by PaySathi's basic checks. This does not guarantee that the recipient is safe.",
        recommendedAction = "Still verify the recipient's name and UPI ID independently before making any payment.",
    ),
    CAUTION(
        displayLabel = "CAUTION",
        summaryMessage = "Review this payment carefully before proceeding.",
        recommendedAction = "Pause and independently verify the recipient, amount, and purpose before paying.",
    ),
    HIGH_RISK(
        displayLabel = "HIGH RISK",
        summaryMessage = "High-risk indicators detected. We strongly recommend that you stop and independently verify the recipient.",
        recommendedAction = "Stop and verify the recipient through an official or trusted contact before taking any action.",
    ),
    ;

    companion object {
        fun fromStorage(raw: String?): QrRiskLevel? =
            entries.firstOrNull { it.name == raw }
    }
}
