package com.paysaathi.app.domain.safety

data class QrSafetyResult(
    val riskLevel: QrRiskLevel,
    val riskScore: Int,
    val warnings: List<QrSafetyWarning>,
    val scoreExplanation: String,
    val summaryMessage: String,
    val recommendedAction: String,
    val disclaimer: String,
) {
    val warningSummary: String
        get() = if (warnings.isEmpty()) {
            "No suspicious indicators flagged by basic offline checks."
        } else {
            warnings.joinToString("; ") { it.title }
        }
}
