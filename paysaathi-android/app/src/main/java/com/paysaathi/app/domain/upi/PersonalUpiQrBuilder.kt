package com.paysaathi.app.domain.upi

import com.paysaathi.app.domain.payment.AmountValidationResult
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.payment.RealPaymentIntentBuilder

sealed interface PersonalUpiQrBuildResult {
    data class Valid(
        val upiUriString: String,
        val payeeUpiId: String,
        val displayName: String?,
        val amountPaise: Long?,
        val amountDecimalString: String?,
        val formattedInr: String?,
        val note: String?,
        val isFixedAmount: Boolean,
    ) : PersonalUpiQrBuildResult

    data class Invalid(
        val upiIdError: String? = null,
        val displayNameError: String? = null,
        val amountError: String? = null,
        val noteError: String? = null,
        val summaryMessage: String,
    ) : PersonalUpiQrBuildResult
}

/**
 * Builds standard offline `upi://pay` QR payloads from the user's locally saved personal UPI ID
 * and display name, supporting open-amount (default) or optional requested INR amounts.
 *
 * Uses strict RFC-3986 percent-encoding (`%20` for spaces) via [RealPaymentIntentBuilder] and
 * omits blank optional fields so external UPI scanner apps parse the generated QR cleanly.
 */
object PersonalUpiQrBuilder {

    const val PROFILE_OWNERSHIP_DISCLAIMER =
        "PaySathi does not verify UPI IDs with banks or NPCI. You are responsible for entering and checking your own UPI ID before sharing this QR code."

    const val INCOMING_VERIFICATION_DISCLAIMER =
        "PaySathi does not independently verify incoming payments or bank settlement. Always check your external UPI app or bank statement to confirm you received money."

    fun buildReceivePaymentUri(
        personalUpiId: String?,
        personalDisplayName: String?,
        optionalAmountInput: String? = null,
        optionalNoteInput: String? = null,
    ): PersonalUpiQrBuildResult {
        val upiResult = ManualUpiPaymentValidator.validateUpiId(personalUpiId)
        val nameResult = ManualUpiPaymentValidator.validateOptionalName(
            rawName = personalDisplayName,
            fieldLabel = "Display name",
        )
        val noteResult = ManualUpiPaymentValidator.validateOptionalNote(optionalNoteInput)

        val trimmedAmount = optionalAmountInput?.trim().orEmpty()
        val amountResult: AmountValidationResult? = if (trimmedAmount.isEmpty()) {
            null
        } else {
            PaymentAmountValidator.parseAndValidate(trimmedAmount)
        }

        val upiErr = (upiResult as? ManualUpiIdValidationResult.Invalid)?.message
        val nameErr = (nameResult as? ManualOptionalTextValidationResult.Invalid)?.message
        val noteErr = (noteResult as? ManualOptionalTextValidationResult.Invalid)?.message
        val amountErr = (amountResult as? AmountValidationResult.Invalid)?.message?.let { msg ->
            if (msg.startsWith("Simulated payment amount cannot exceed")) {
                "Requested QR amount cannot exceed ₹1,00,000.00."
            } else {
                msg
            }
        }

        if (upiErr != null || nameErr != null || noteErr != null || amountErr != null) {
            return PersonalUpiQrBuildResult.Invalid(
                upiIdError = upiErr,
                displayNameError = nameErr,
                amountError = amountErr,
                noteError = noteErr,
                summaryMessage = upiErr ?: nameErr ?: amountErr ?: noteErr
                    ?: "Unable to generate receive QR code.",
            )
        }

        val validUpiId = (upiResult as ManualUpiIdValidationResult.Valid).upiId
        val validDisplayName = (nameResult as ManualOptionalTextValidationResult.Valid).text
        val validNote = (noteResult as ManualOptionalTextValidationResult.Valid).text
        val validAmount = amountResult as? AmountValidationResult.Valid

        val params = mutableListOf<Pair<String, String>>()
        params.add("pa" to validUpiId)
        if (!validDisplayName.isNullOrBlank()) {
            params.add("pn" to validDisplayName)
        }
        if (!validNote.isNullOrBlank()) {
            params.add("tn" to validNote)
        }
        if (validAmount != null) {
            params.add("am" to validAmount.decimalString)
        }
        params.add("cu" to "INR")

        val encodedQuery = params.joinToString("&") { (key, value) ->
            "${RealPaymentIntentBuilder.percentEncodeRfc3986(key)}=${RealPaymentIntentBuilder.percentEncodeRfc3986(value)}"
        }

        return PersonalUpiQrBuildResult.Valid(
            upiUriString = "upi://pay?$encodedQuery",
            payeeUpiId = validUpiId,
            displayName = validDisplayName,
            amountPaise = validAmount?.amountPaise,
            amountDecimalString = validAmount?.decimalString,
            formattedInr = validAmount?.formattedInr,
            note = validNote,
            isFixedAmount = validAmount != null,
        )
    }
}
