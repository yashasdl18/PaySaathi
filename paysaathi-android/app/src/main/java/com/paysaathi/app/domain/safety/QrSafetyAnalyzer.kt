package com.paysaathi.app.domain.safety

import com.paysaathi.app.domain.payment.AmountValidationResult
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.upi.UpiPaymentDetails

data class QrSafetyThresholds(
    val normalAmountMaxPaise: Long = 100_000L, // ₹1,000.00
    val cautionAmountMaxPaise: Long = 1_000_000L, // ₹10,000.00
    val highCautionAmountMaxPaise: Long = 5_000_000L, // ₹50,000.00
    val maxSimulatedAmountPaise: Long = PaymentAmountValidator.MAX_SIMULATED_AMOUNT_PAISE, // ₹1,00,000.00
    val maxStandardUpiIdLength: Int = 45,
    val maxStandardRecipientNameLength: Int = 40,
    val maxStandardNoteLength: Int = 60,
    val cautionScoreThreshold: Int = 20,
    val highRiskScoreThreshold: Int = 45,
)

/**
 * Pure-Kotlin, deterministic, completely offline QR safety risk analyzer.
 * Evaluates parsed UPI payment fields using transparent heuristic rules and additive scoring.
 * Never claims bank-grade verification or guaranteed scam protection.
 */
object QrSafetyAnalyzer {

    const val OFFLINE_DISCLAIMER =
        "PaySathi performs basic offline checks only. It cannot verify the identity or trustworthiness of the recipient and cannot detect every scam."

    private val VALID_UPI_ID_REGEX = Regex(
        "^[a-zA-Z0-9](?:[a-zA-Z0-9._-]{0,254}[a-zA-Z0-9])?@[a-zA-Z0-9](?:[a-zA-Z0-9.-]{0,62}[a-zA-Z0-9])?$"
    )
    private val STANDARD_REF_REGEX = Regex("^[A-Za-z0-9._:/-]{3,35}$")
    private val NUMERIC_MERCHANT_CODE_REGEX = Regex("^\\d{4}$")
    private val LONG_DIGIT_RUN_REGEX = Regex("\\d{8,}")
    private val REPEATED_SEPARATOR_REGEX = Regex("(\\.\\.|--|__|\\.-|-\\.)")
    private val EMBEDDED_UPI_HANDLE_REGEX = Regex("^[a-zA-Z0-9._-]+@[a-zA-Z0-9.-]+$")

    private val PLACEHOLDER_HANDLES = setOf(
        "test", "demo", "example", "sample", "fake", "dummy", "user", "admin",
    )

    private val UPI_IMPERSONATION_TERMS = listOf(
        "support", "helpdesk", "customercare", "customer.care", "refund",
        "kyc", "official", "bankhelp", "rbi", "upihelp", "prize", "lottery",
    )

    private val NAME_IMPERSONATION_TERMS = listOf(
        "bank support", "customer care", "customer support", "helpdesk",
        "help desk", "payment support", "refund agent", "refund team",
        "kyc", "government", "govt", "tax department", "income tax",
        "police", "cyber cell", "rbi", "official support",
    )

    private val OTP_KEYWORDS = listOf(
        "otp", "one time password", "verification code", "security code",
    )
    private val PIN_KEYWORDS = listOf(
        "upi pin", "atm pin", "mpin", "enter pin", "your pin", "pin number", "pin",
    )
    private val PASSWORD_KEYWORDS = listOf(
        "password", "passcode", "cvv", "netbanking", "login id",
    )
    private val REMOTE_ACCESS_KEYWORDS = listOf(
        "anydesk", "teamviewer", "quicksupport", "screen share", "screenshare",
        "remote access", "rustdesk",
    )
    private val ACCOUNT_BLOCK_KEYWORDS = listOf(
        "account block", "account blocked", "sim block", "kyc expire",
        "kyc expired", "suspend", "suspended", "freeze", "deactivat", "blocked",
    )
    private val PRIZE_LOTTERY_KEYWORDS = listOf(
        "prize", "lottery", "jackpot", "winner", "lucky draw", "won ", "cash prize",
    )
    private val REFUND_KEYWORDS = listOf(
        "refund", "reversal", "cashback claim", "return payment", "claim refund",
    )
    private val URGENCY_KEYWORDS = listOf(
        "urgent", "immediately", "right now", "act fast", "hurry",
        "last chance", "expire today", "pay now", "within 5 min", "within 10 min",
    )

    fun analyze(
        details: UpiPaymentDetails,
        enteredAmountPaise: Long? = null,
        thresholds: QrSafetyThresholds = QrSafetyThresholds(),
    ): QrSafetyResult {
        val warnings = mutableListOf<QrSafetyWarning>()

        checkUpiId(details.payeeUpiId, thresholds, warnings)
        checkRecipientName(details.payeeName, details.payeeUpiId, thresholds, warnings)

        val effectiveAmountPaise = resolveEffectiveAmountPaise(details.amount, enteredAmountPaise)
        checkAmount(details.amount, effectiveAmountPaise, thresholds, warnings)

        checkTransactionNote(details.transactionNote, thresholds, warnings)
        checkRequestBehavior(details, thresholds, warnings)

        val deduplicatedWarnings = warnings.distinctBy { it.id }
        val rawScore = deduplicatedWarnings.sumOf { it.severity.points }
        val riskScore = rawScore.coerceIn(0, 100)
        val riskLevel = mapScoreToRiskLevel(riskScore, thresholds)
        val scoreExplanation = buildScoreExplanation(riskScore, deduplicatedWarnings, riskLevel, thresholds)

        return QrSafetyResult(
            riskLevel = riskLevel,
            riskScore = riskScore,
            warnings = deduplicatedWarnings,
            scoreExplanation = scoreExplanation,
            summaryMessage = riskLevel.summaryMessage,
            recommendedAction = riskLevel.recommendedAction,
            disclaimer = OFFLINE_DISCLAIMER,
        )
    }

    fun mapScoreToRiskLevel(
        score: Int,
        thresholds: QrSafetyThresholds = QrSafetyThresholds(),
    ): QrRiskLevel = when {
        score >= thresholds.highRiskScoreThreshold -> QrRiskLevel.HIGH_RISK
        score >= thresholds.cautionScoreThreshold -> QrRiskLevel.CAUTION
        else -> QrRiskLevel.LOW_RISK_INDICATORS
    }

    private fun checkUpiId(
        upiId: String,
        thresholds: QrSafetyThresholds,
        warnings: MutableList<QrSafetyWarning>,
    ) {
        val trimmed = upiId.trim()
        if (trimmed.isEmpty() || !VALID_UPI_ID_REGEX.matches(trimmed) || trimmed.contains("..")) {
            warnings += QrSafetyWarning(
                id = "upi_invalid_format",
                category = WarningCategory.UPI_ID,
                severity = WarningSeverity.SERIOUS,
                title = "Invalid or malformed UPI ID",
                explanation = "The recipient UPI ID does not match standard formatting rules. Do not proceed without verifying the correct ID.",
            )
            return
        }

        if (trimmed.length > thresholds.maxStandardUpiIdLength) {
            warnings += QrSafetyWarning(
                id = "upi_excessive_length",
                category = WarningCategory.UPI_ID,
                severity = WarningSeverity.MINOR,
                title = "Unusually long UPI ID",
                explanation = "This UPI ID is longer than typical handles (${trimmed.length} characters). Read the entire ID carefully before paying.",
            )
        }

        val localPart = trimmed.substringBefore('@').lowercase()
        val hasRepeatedSeparators = REPEATED_SEPARATOR_REGEX.containsMatchIn(localPart)
        val hasLongDigits = LONG_DIGIT_RUN_REGEX.containsMatchIn(localPart)
        val isTenDigitPhoneHandle = localPart.matches(Regex("^\\d{10}$"))

        if (hasRepeatedSeparators || (hasLongDigits && !isTenDigitPhoneHandle)) {
            warnings += QrSafetyWarning(
                id = "upi_unusual_characters",
                category = WarningCategory.UPI_ID,
                severity = WarningSeverity.MODERATE,
                title = "Unusual pattern in UPI identifier",
                explanation = "The UPI handle contains repeated separators or an unusually long digit sequence. Confirm this ID directly with the recipient.",
            )
        }

        if (PLACEHOLDER_HANDLES.any { localPart == it || localPart.startsWith("${it}.") || localPart.startsWith("${it}_") }) {
            warnings += QrSafetyWarning(
                id = "upi_placeholder_pattern",
                category = WarningCategory.UPI_ID,
                severity = WarningSeverity.MINOR,
                title = "Placeholder or test-like UPI ID",
                explanation = "This handle resembles a generic test or placeholder name rather than an established business or personal handle.",
            )
        }

        if (UPI_IMPERSONATION_TERMS.any { localPart.contains(it) }) {
            warnings += QrSafetyWarning(
                id = "upi_impersonation_pattern",
                category = WarningCategory.UPI_ID,
                severity = WarningSeverity.MODERATE,
                title = "Support or official-sounding UPI handle",
                explanation = "The handle contains words often seen in support or refund claims. Unfamiliar provider suffixes are not suspicious on their own, but verify official support handles independently.",
            )
        }
    }

    private fun checkRecipientName(
        payeeName: String?,
        payeeUpiId: String,
        thresholds: QrSafetyThresholds,
        warnings: MutableList<QrSafetyWarning>,
    ) {
        val trimmedName = payeeName?.trim().orEmpty()
        if (trimmedName.isEmpty()) {
            warnings += QrSafetyWarning(
                id = "name_missing",
                category = WarningCategory.RECIPIENT_NAME,
                severity = WarningSeverity.MINOR,
                title = "Missing recipient name",
                explanation = "No recipient name was included in this QR code. Verify who owns the UPI ID before proceeding.",
            )
            return
        }

        if (trimmedName.length > thresholds.maxStandardRecipientNameLength) {
            warnings += QrSafetyWarning(
                id = "name_unusually_long",
                category = WarningCategory.RECIPIENT_NAME,
                severity = WarningSeverity.MINOR,
                title = "Unusually long recipient name",
                explanation = "The recipient name is unusually long (${trimmedName.length} characters), which can sometimes be used to obscure key details.",
            )
        }

        val normalizedName = trimmedName.lowercase()
        if (NAME_IMPERSONATION_TERMS.any { normalizedName.contains(it) }) {
            warnings += QrSafetyWarning(
                id = "name_impersonation_pattern",
                category = WarningCategory.RECIPIENT_NAME,
                severity = WarningSeverity.MODERATE,
                title = "Support, bank, or authority-style recipient name",
                explanation = "The recipient name uses terms such as support, refund, bank, or government. Legitimate organizations can use similar words, so verify independently through official channels.",
            )
        }

        if (EMBEDDED_UPI_HANDLE_REGEX.matches(trimmedName) &&
            !trimmedName.equals(payeeUpiId.trim(), ignoreCase = true)
        ) {
            warnings += QrSafetyWarning(
                id = "name_conflicts_with_upi_id",
                category = WarningCategory.REQUEST_BEHAVIOR,
                severity = WarningSeverity.MODERATE,
                title = "Conflicting recipient name and UPI ID",
                explanation = "The display name looks like a different UPI ID than the actual destination UPI ID. Verify carefully before paying.",
            )
        }
    }

    private fun resolveEffectiveAmountPaise(
        qrAmount: String?,
        enteredAmountPaise: Long?,
    ): Long? {
        if (enteredAmountPaise != null && enteredAmountPaise > 0L) {
            return enteredAmountPaise
        }
        val parsed = qrAmount?.let { PaymentAmountValidator.parseAndValidate(it) }
        return (parsed as? AmountValidationResult.Valid)?.amountPaise
    }

    private fun checkAmount(
        qrAmountRaw: String?,
        effectiveAmountPaise: Long?,
        thresholds: QrSafetyThresholds,
        warnings: MutableList<QrSafetyWarning>,
    ) {
        if (effectiveAmountPaise == null) {
            if (!qrAmountRaw.isNullOrBlank()) {
                warnings += QrSafetyWarning(
                    id = "amount_invalid_in_qr",
                    category = WarningCategory.AMOUNT,
                    severity = WarningSeverity.MODERATE,
                    title = "Unusual or invalid QR amount",
                    explanation = "The QR code included an amount that does not meet standard payment formatting.",
                )
            }
            return
        }

        when {
            effectiveAmountPaise >= thresholds.maxSimulatedAmountPaise -> {
                warnings += QrSafetyWarning(
                    id = "amount_strong_warning_max",
                    category = WarningCategory.AMOUNT,
                    severity = WarningSeverity.SERIOUS,
                    title = "Maximum demo payment amount (₹1,00,000.00)",
                    explanation = "Payments above ₹50,000 (up to the ₹1,00,000.00 demo limit) carry high financial impact. Large payments are not automatically scams, so verify the recipient independently.",
                )
            }

            effectiveAmountPaise > thresholds.highCautionAmountMaxPaise -> {
                warnings += QrSafetyWarning(
                    id = "amount_strong_warning",
                    category = WarningCategory.AMOUNT,
                    severity = WarningSeverity.SERIOUS,
                    title = "Large payment amount (above ₹50,000)",
                    explanation = "Large payments carry higher financial impact under PaySathi's demo safety thresholds. This does not automatically mean the payment is a scam—verify the recipient carefully.",
                )
            }

            effectiveAmountPaise > thresholds.cautionAmountMaxPaise -> {
                warnings += QrSafetyWarning(
                    id = "amount_higher_caution",
                    category = WarningCategory.AMOUNT,
                    severity = WarningSeverity.MODERATE,
                    title = "Higher payment amount (above ₹10,000)",
                    explanation = "Under PaySathi's demo safety thresholds, payments above ₹10,000 warrant extra verification of the recipient and purpose.",
                )
            }

            effectiveAmountPaise > thresholds.normalAmountMaxPaise -> {
                warnings += QrSafetyWarning(
                    id = "amount_moderate_caution",
                    category = WarningCategory.AMOUNT,
                    severity = WarningSeverity.MINOR,
                    title = "Moderate payment amount (₹1,001–₹10,000)",
                    explanation = "Double-check the recipient details and amount before proceeding.",
                )
            }
        }
    }

    private fun checkTransactionNote(
        transactionNote: String?,
        thresholds: QrSafetyThresholds,
        warnings: MutableList<QrSafetyWarning>,
    ) {
        val trimmedNote = transactionNote?.trim().orEmpty()
        if (trimmedNote.isEmpty()) return

        if (trimmedNote.length > thresholds.maxStandardNoteLength) {
            warnings += QrSafetyWarning(
                id = "note_unusually_long",
                category = WarningCategory.REQUEST_BEHAVIOR,
                severity = WarningSeverity.MINOR,
                title = "Unusually long transaction note",
                explanation = "The note is unusually long (${trimmedNote.length} characters). Read the full request carefully for misleading instructions.",
            )
        }

        val normalized = trimmedNote.lowercase()

        if (containsAnyWord(normalized, OTP_KEYWORDS)) {
            warnings += QrSafetyWarning(
                id = "note_otp_request",
                category = WarningCategory.TRANSACTION_NOTE,
                severity = WarningSeverity.SERIOUS,
                title = "Note mentions OTP or verification code",
                explanation = "Phrases mentioning OTPs or verification codes may indicate a scam attempt, though wording alone is not proof of fraud. Never share OTPs to receive or verify payments.",
            )
        }

        if (containsAnyPinPhrase(normalized)) {
            warnings += QrSafetyWarning(
                id = "note_pin_request",
                category = WarningCategory.TRANSACTION_NOTE,
                severity = WarningSeverity.SERIOUS,
                title = "Note mentions UPI or ATM PIN",
                explanation = "You never need to enter a UPI PIN to receive money. While note wording alone is not proof of fraud, treat PIN references as a serious warning sign.",
            )
        }

        if (containsAnyWord(normalized, PASSWORD_KEYWORDS)) {
            warnings += QrSafetyWarning(
                id = "note_password_request",
                category = WarningCategory.TRANSACTION_NOTE,
                severity = WarningSeverity.SERIOUS,
                title = "Note mentions password or card security details",
                explanation = "Requests referencing passwords, passcodes, or CVV may be suspicious, though wording alone is not proof of fraud. Never share credentials.",
            )
        }

        if (containsAnyWord(normalized, REMOTE_ACCESS_KEYWORDS)) {
            warnings += QrSafetyWarning(
                id = "note_remote_access",
                category = WarningCategory.TRANSACTION_NOTE,
                severity = WarningSeverity.SERIOUS,
                title = "Note references screen-sharing or remote access",
                explanation = "Remote-access app names (like AnyDesk or TeamViewer) are commonly linked to payment scams, though wording alone is not proof of fraud.",
            )
        }

        if (containsAnyWord(normalized, ACCOUNT_BLOCK_KEYWORDS)) {
            warnings += QrSafetyWarning(
                id = "note_account_blocking_threat",
                category = WarningCategory.TRANSACTION_NOTE,
                severity = WarningSeverity.SERIOUS,
                title = "Note contains account-blocking or KYC threat wording",
                explanation = "Threats about blocked accounts, SIM cards, or expired KYC are common scam pressure tactics, though wording alone is not proof of fraud. Verify directly with your bank.",
            )
        }

        if (containsAnyWord(normalized, PRIZE_LOTTERY_KEYWORDS)) {
            warnings += QrSafetyWarning(
                id = "note_prize_lottery",
                category = WarningCategory.TRANSACTION_NOTE,
                severity = WarningSeverity.MODERATE,
                title = "Note mentions prize, lottery, or reward claim",
                explanation = "Prize or lottery payment notes are frequently used in advance-fee scams, though wording alone is not proof of fraud.",
            )
        }

        if (containsAnyWord(normalized, REFUND_KEYWORDS)) {
            warnings += QrSafetyWarning(
                id = "note_refund_processing",
                category = WarningCategory.TRANSACTION_NOTE,
                severity = WarningSeverity.MODERATE,
                title = "Note mentions refund or reversal processing",
                explanation = "Scanning a QR code or paying money is not how legitimate refunds are received. While wording alone is not proof of fraud, verify carefully.",
            )
        }

        if (containsAnyWord(normalized, URGENCY_KEYWORDS)) {
            warnings += QrSafetyWarning(
                id = "note_urgent_pressure",
                category = WarningCategory.TRANSACTION_NOTE,
                severity = WarningSeverity.MODERATE,
                title = "Note uses urgent or immediate-action wording",
                explanation = "Urgent payment language can pressure you into skipping verification. It is not proof of fraud on its own, so take time to verify independently.",
            )
        }
    }

    private fun checkRequestBehavior(
        details: UpiPaymentDetails,
        thresholds: QrSafetyThresholds,
        warnings: MutableList<QrSafetyWarning>,
    ) {
        if (details.amount.isNullOrBlank()) {
            warnings += QrSafetyWarning(
                id = "behavior_missing_amount",
                category = WarningCategory.REQUEST_BEHAVIOR,
                severity = WarningSeverity.MINOR,
                title = "Amount not specified in QR",
                explanation = "This QR code leaves the payment amount open. Confirm the exact amount directly with the recipient before paying.",
            )
        }

        val ref = details.transactionRef?.trim()
        if (!ref.isNullOrEmpty() && !STANDARD_REF_REGEX.matches(ref)) {
            warnings += QrSafetyWarning(
                id = "behavior_unusual_reference",
                category = WarningCategory.REQUEST_BEHAVIOR,
                severity = WarningSeverity.MINOR,
                title = "Unusual QR transaction reference",
                explanation = "The QR reference ID has an unusual length or characters. Double-check the payment context before continuing.",
            )
        }

        val merchantCode = details.merchantCode?.trim()
        if (!merchantCode.isNullOrEmpty() && !NUMERIC_MERCHANT_CODE_REGEX.matches(merchantCode)) {
            warnings += QrSafetyWarning(
                id = "behavior_unexpected_merchant_code",
                category = WarningCategory.REQUEST_BEHAVIOR,
                severity = WarningSeverity.MINOR,
                title = "Unexpected merchant category code",
                explanation = "The merchant category code is not a standard 4-digit code. Review the recipient information carefully.",
            )
        }

        if (!details.currency.equals("INR", ignoreCase = true)) {
            warnings += QrSafetyWarning(
                id = "behavior_non_inr_currency",
                category = WarningCategory.REQUEST_BEHAVIOR,
                severity = WarningSeverity.MINOR,
                title = "Non-INR currency specified (${details.currency})",
                explanation = "The QR specifies a currency other than INR, which is uncommon for domestic UPI QR codes.",
            )
        }
    }

    private fun containsAnyWord(text: String, keywords: List<String>): Boolean =
        keywords.any { text.contains(it) }

    private fun containsAnyPinPhrase(text: String): Boolean {
        val multiWord = PIN_KEYWORDS.dropLast(1)
        if (multiWord.any { text.contains(it) }) return true
        return Regex("\\bpin\\b").containsMatchIn(text)
    }

    private fun buildScoreExplanation(
        score: Int,
        warnings: List<QrSafetyWarning>,
        riskLevel: QrRiskLevel,
        thresholds: QrSafetyThresholds,
    ): String {
        if (warnings.isEmpty()) {
            return "Score: $score/100 (0 warnings; < ${thresholds.cautionScoreThreshold} maps to ${riskLevel.displayLabel})."
        }
        val breakdown = warnings.joinToString(" + ") { "+${it.severity.points}" }
        return "Score: $score/100 ($breakdown). Thresholds: 0–${thresholds.cautionScoreThreshold - 1} Low Risk Indicators, ${thresholds.cautionScoreThreshold}–${thresholds.highRiskScoreThreshold - 1} Caution, ${thresholds.highRiskScoreThreshold}–100 High Risk."
    }
}
