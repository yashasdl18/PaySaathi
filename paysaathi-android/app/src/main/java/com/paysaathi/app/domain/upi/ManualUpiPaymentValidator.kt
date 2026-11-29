package com.paysaathi.app.domain.upi

import com.paysaathi.app.domain.payment.AmountValidationResult
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.payment.RealPaymentIntentBuilder

sealed interface ManualUpiIdValidationResult {
    data class Valid(val upiId: String) : ManualUpiIdValidationResult
    data class Invalid(val message: String) : ManualUpiIdValidationResult
}

sealed interface ManualOptionalTextValidationResult {
    data class Valid(val text: String?) : ManualOptionalTextValidationResult
    data class Invalid(val message: String) : ManualOptionalTextValidationResult
}

sealed interface ManualUpiDetailsResult {
    data class Valid(val details: UpiPaymentDetails) : ManualUpiDetailsResult
    data class Invalid(
        val upiIdError: String? = null,
        val recipientNameError: String? = null,
        val noteError: String? = null,
        val summaryMessage: String,
    ) : ManualUpiDetailsResult
}

sealed interface ManualPaymentInputResult {
    data class Valid(
        val details: UpiPaymentDetails,
        val amountPaise: Long,
        val amountDecimalString: String,
    ) : ManualPaymentInputResult

    data class Invalid(
        val upiIdError: String? = null,
        val recipientNameError: String? = null,
        val amountError: String? = null,
        val noteError: String? = null,
        val summaryMessage: String,
    ) : ManualPaymentInputResult
}

sealed interface PersonalUpiProfileResult {
    data class Valid(
        val upiId: String,
        val displayName: String,
    ) : PersonalUpiProfileResult

    data class Invalid(
        val upiIdError: String? = null,
        val displayNameError: String? = null,
        val summaryMessage: String,
    ) : PersonalUpiProfileResult
}

/**
 * Pure-Kotlin validator and sanitizer for manually entered UPI IDs, optional recipient names,
 * personal UPI profile details, and payment notes.
 *
 * Security & policy rules:
 * - Trims leading/trailing whitespace before validation.
 * - Rejects empty IDs, internal whitespace, arbitrary URI schemes, query delimiters, HTML/script chars,
 *   and control characters.
 * - Never treats a manually entered UPI ID or display name as bank-verified account ownership.
 */
object ManualUpiPaymentValidator {

    const val UNVERIFIED_RECIPIENT_DISCLAIMER =
        "Recipient details are provided by the user and have not been independently verified."

    const val MAX_NAME_LENGTH = 80
    const val MAX_NOTE_LENGTH = 80
    const val MAX_UPI_ID_LENGTH = 100

    private val CONTROL_CHAR_REGEX = Regex("[\\p{Cntrl}]")
    private val UNSAFE_UPI_ID_CHARS_REGEX = Regex("[\\s?&=\\\\/<>\"'`;:#%]")
    private val URI_SCHEME_PREFIX_REGEX = Regex(
        "(?i)(://|^\\s*(?:upi|http|https|intent|tel|mailto|javascript|data|file)\\s*:)"
    )
    private val UNSAFE_TEXT_CHARS_REGEX = Regex("[<>]")

    fun validateUpiId(rawUpiId: String?): ManualUpiIdValidationResult {
        val trimmed = rawUpiId?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            return ManualUpiIdValidationResult.Invalid("Please enter a UPI ID.")
        }

        if (CONTROL_CHAR_REGEX.containsMatchIn(trimmed)) {
            return ManualUpiIdValidationResult.Invalid("UPI ID contains unsupported control characters.")
        }

        if (URI_SCHEME_PREFIX_REGEX.containsMatchIn(trimmed)) {
            return ManualUpiIdValidationResult.Invalid(
                "Enter only a UPI ID (for example, name@bank), not a link or URI scheme."
            )
        }

        if (UNSAFE_UPI_ID_CHARS_REGEX.containsMatchIn(trimmed)) {
            return ManualUpiIdValidationResult.Invalid(
                "UPI ID cannot contain spaces or special link characters (?, &, =, /, <, >)."
            )
        }

        if (trimmed.length > MAX_UPI_ID_LENGTH) {
            return ManualUpiIdValidationResult.Invalid(
                "UPI ID must be $MAX_UPI_ID_LENGTH characters or fewer."
            )
        }

        if (trimmed.count { it == '@' } != 1) {
            return ManualUpiIdValidationResult.Invalid(
                "Enter a valid UPI ID in the format handle@bank (for example, rahul@okaxis)."
            )
        }

        val handlePart = trimmed.substringBefore('@')
        val domainPart = trimmed.substringAfter('@')
        if (handlePart.length < 2 || domainPart.length < 2) {
            return ManualUpiIdValidationResult.Invalid(
                "Enter a valid UPI ID in the format handle@bank."
            )
        }

        if (!UpiQrParser.isValidUpiId(trimmed)) {
            return ManualUpiIdValidationResult.Invalid(
                "Malformed UPI ID. Use only letters, numbers, '.', '_', or '-' before '@', and a valid bank handle after '@'."
            )
        }

        return ManualUpiIdValidationResult.Valid(trimmed)
    }

    fun validateOptionalName(
        rawName: String?,
        fieldLabel: String = "Recipient name",
    ): ManualOptionalTextValidationResult {
        val raw = rawName ?: return ManualOptionalTextValidationResult.Valid(null)
        if (CONTROL_CHAR_REGEX.containsMatchIn(raw)) {
            return ManualOptionalTextValidationResult.Invalid(
                "$fieldLabel contains unsupported control characters."
            )
        }
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return ManualOptionalTextValidationResult.Valid(null)
        }
        if (URI_SCHEME_PREFIX_REGEX.containsMatchIn(trimmed) ||
            UNSAFE_TEXT_CHARS_REGEX.containsMatchIn(trimmed)
        ) {
            return ManualOptionalTextValidationResult.Invalid(
                "$fieldLabel cannot contain links, URI schemes, or '<' / '>' characters."
            )
        }
        val normalized = RealPaymentIntentBuilder.sanitizeText(trimmed, MAX_NAME_LENGTH)
        if (trimmed.length > MAX_NAME_LENGTH) {
            return ManualOptionalTextValidationResult.Invalid(
                "$fieldLabel must be $MAX_NAME_LENGTH characters or fewer."
            )
        }
        return ManualOptionalTextValidationResult.Valid(normalized)
    }

    fun validateOptionalNote(rawNote: String?): ManualOptionalTextValidationResult {
        val raw = rawNote ?: return ManualOptionalTextValidationResult.Valid(null)
        if (CONTROL_CHAR_REGEX.containsMatchIn(raw)) {
            return ManualOptionalTextValidationResult.Invalid(
                "Payment note contains unsupported control characters."
            )
        }
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return ManualOptionalTextValidationResult.Valid(null)
        }
        if (URI_SCHEME_PREFIX_REGEX.containsMatchIn(trimmed) ||
            UNSAFE_TEXT_CHARS_REGEX.containsMatchIn(trimmed)
        ) {
            return ManualOptionalTextValidationResult.Invalid(
                "Payment note cannot contain links, URI schemes, or '<' / '>' characters."
            )
        }
        if (trimmed.length > MAX_NOTE_LENGTH) {
            return ManualOptionalTextValidationResult.Invalid(
                "Payment note must be $MAX_NOTE_LENGTH characters or fewer."
            )
        }
        val normalized = RealPaymentIntentBuilder.sanitizeText(trimmed, MAX_NOTE_LENGTH)
        return ManualOptionalTextValidationResult.Valid(normalized)
    }

    fun validateAndBuildManualDetails(
        rawUpiId: String?,
        rawRecipientName: String?,
        rawNote: String?,
    ): ManualUpiDetailsResult {
        val upiResult = validateUpiId(rawUpiId)
        val nameResult = validateOptionalName(rawRecipientName, fieldLabel = "Recipient name")
        val noteResult = validateOptionalNote(rawNote)

        val upiErr = (upiResult as? ManualUpiIdValidationResult.Invalid)?.message
        val nameErr = (nameResult as? ManualOptionalTextValidationResult.Invalid)?.message
        val noteErr = (noteResult as? ManualOptionalTextValidationResult.Invalid)?.message

        if (upiErr != null || nameErr != null || noteErr != null) {
            val firstError = upiErr ?: nameErr ?: noteErr ?: "Please check the entered payment details."
            return ManualUpiDetailsResult.Invalid(
                upiIdError = upiErr,
                recipientNameError = nameErr,
                noteError = noteErr,
                summaryMessage = firstError,
            )
        }

        val validUpiId = (upiResult as ManualUpiIdValidationResult.Valid).upiId
        val validName = (nameResult as ManualOptionalTextValidationResult.Valid).text
        val validNote = (noteResult as ManualOptionalTextValidationResult.Valid).text

        return ManualUpiDetailsResult.Valid(
            UpiPaymentDetails(
                payeeUpiId = validUpiId,
                payeeName = validName,
                amount = null,
                currency = "INR",
                transactionNote = validNote,
                merchantCode = null,
                transactionRef = null,
            )
        )
    }

    fun validateManualPaymentInput(
        rawUpiId: String?,
        rawRecipientName: String?,
        rawAmount: String?,
        rawNote: String?,
    ): ManualPaymentInputResult {
        val detailsResult = validateAndBuildManualDetails(
            rawUpiId = rawUpiId,
            rawRecipientName = rawRecipientName,
            rawNote = rawNote,
        )
        val amountResult = PaymentAmountValidator.parseAndValidate(rawAmount)
        val amountErr = (amountResult as? AmountValidationResult.Invalid)?.message?.let { msg ->
            if (msg.startsWith("Simulated payment amount cannot exceed")) {
                "UPI payment amount cannot exceed ₹1,00,000.00."
            } else {
                msg
            }
        }

        if (detailsResult is ManualUpiDetailsResult.Invalid || amountErr != null) {
            val invalidDetails = detailsResult as? ManualUpiDetailsResult.Invalid
            val summary = invalidDetails?.upiIdError
                ?: invalidDetails?.recipientNameError
                ?: amountErr
                ?: invalidDetails?.noteError
                ?: "Please check your payment details."
            return ManualPaymentInputResult.Invalid(
                upiIdError = invalidDetails?.upiIdError,
                recipientNameError = invalidDetails?.recipientNameError,
                amountError = amountErr,
                noteError = invalidDetails?.noteError,
                summaryMessage = summary,
            )
        }

        val validDetails = (detailsResult as ManualUpiDetailsResult.Valid).details
        val validAmount = amountResult as AmountValidationResult.Valid

        return ManualPaymentInputResult.Valid(
            details = validDetails,
            amountPaise = validAmount.amountPaise,
            amountDecimalString = validAmount.decimalString,
        )
    }

    fun validatePersonalUpiProfile(
        rawUpiId: String?,
        rawDisplayName: String?,
    ): PersonalUpiProfileResult {
        val upiResult = validateUpiId(rawUpiId)
        val nameResult = validateOptionalName(rawDisplayName, fieldLabel = "Display name")

        val upiErr = (upiResult as? ManualUpiIdValidationResult.Invalid)?.message
        val nameErr = (nameResult as? ManualOptionalTextValidationResult.Invalid)?.message

        if (upiErr != null || nameErr != null) {
            return PersonalUpiProfileResult.Invalid(
                upiIdError = upiErr,
                displayNameError = nameErr,
                summaryMessage = upiErr ?: nameErr ?: "Please check your UPI details.",
            )
        }

        val validUpiId = (upiResult as ManualUpiIdValidationResult.Valid).upiId
        val validName = (nameResult as ManualOptionalTextValidationResult.Valid).text.orEmpty()

        return PersonalUpiProfileResult.Valid(
            upiId = validUpiId,
            displayName = validName,
        )
    }
}
