package com.paysaathi.app.ui.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.domain.model.SimulatedPaymentRequest
import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.payment.AmountValidationResult
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.safety.QrSafetyAnalyzer
import com.paysaathi.app.domain.safety.QrSafetyResult
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.domain.upi.UpiQrParser
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PaymentStep {
    IDLE,
    PREVIEW,
    CONFIRMATION,
    PROCESSING,
    RESULT,
}

/**
 * Snapshot binding a user's high-risk acknowledgment strictly to the exact recipient, note,
 * amount, and safety evaluation that were visible when they checked the box.
 */
data class DraftSafetySignature(
    val payeeUpiId: String,
    val payeeName: String?,
    val transactionNote: String?,
    val currency: String,
    val amountPaise: Long?,
    val riskLevel: QrRiskLevel,
    val riskScore: Int,
)

data class PaymentDraft(
    val qrDetails: UpiPaymentDetails,
    val hasFixedQrAmount: Boolean,
    val amountInput: String,
    val amountError: String? = null,
    val draftError: String? = null,
    val validatedAmountPaise: Long? = null,
    val simulateFailure: Boolean = false,
    val safetyResult: QrSafetyResult = QrSafetyAnalyzer.analyze(qrDetails, validatedAmountPaise),
    val highRiskAcknowledged: Boolean = false,
    val acknowledgedSignature: DraftSafetySignature? = null,
    val acknowledgmentError: String? = null,
) {
    val formattedAmountOrEmpty: String
        get() = validatedAmountPaise?.let { PaymentAmountValidator.formatInr(it) }.orEmpty()

    fun expectedSafetySignature(
        evaluatedSafety: QrSafetyResult = safetyResult,
        evaluatedAmountPaise: Long? = validatedAmountPaise,
    ): DraftSafetySignature = DraftSafetySignature(
        payeeUpiId = qrDetails.payeeUpiId.trim(),
        payeeName = qrDetails.payeeName?.trim(),
        transactionNote = qrDetails.transactionNote?.trim(),
        currency = qrDetails.currency.trim().uppercase(),
        amountPaise = evaluatedAmountPaise,
        riskLevel = evaluatedSafety.riskLevel,
        riskScore = evaluatedSafety.riskScore,
    )

    fun isHighRiskAcknowledgmentValidFor(
        evaluatedSafety: QrSafetyResult,
        evaluatedAmountPaise: Long?,
    ): Boolean {
        if (evaluatedSafety.riskLevel != QrRiskLevel.HIGH_RISK) return true
        return highRiskAcknowledged &&
            acknowledgedSignature == expectedSafetySignature(evaluatedSafety, evaluatedAmountPaise)
    }
}

data class PaymentFlowUiState(
    val step: PaymentStep = PaymentStep.IDLE,
    val draft: PaymentDraft? = null,
    val lastResultTransaction: SimulatedTransaction? = null,
    val processingError: String? = null,
) {
    val isProcessing: Boolean
        get() = step == PaymentStep.PROCESSING
}

class PaymentViewModel(
    private val transactionRepository: TransactionRepository,
    private val simulationDelayMillis: Long = TransactionRepository.DEFAULT_SIMULATION_DELAY_MS,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PaymentFlowUiState())
    val uiState: StateFlow<PaymentFlowUiState> = _uiState.asStateFlow()

    private val processingLock = AtomicBoolean(false)

    fun startFromScannedQr(details: UpiPaymentDetails) {
        processingLock.set(false)

        val qrValidation = details.amount?.let { PaymentAmountValidator.parseAndValidate(it) }
        val validQrAmount = qrValidation as? AmountValidationResult.Valid
        val initialAmountPaise = validQrAmount?.amountPaise
        val initialSafety = QrSafetyAnalyzer.analyze(
            details = details,
            enteredAmountPaise = initialAmountPaise,
        )

        val draft = PaymentDraft(
            qrDetails = details,
            hasFixedQrAmount = validQrAmount != null,
            amountInput = validQrAmount?.decimalString.orEmpty(),
            amountError = null,
            draftError = null,
            validatedAmountPaise = initialAmountPaise,
            simulateFailure = false,
            safetyResult = initialSafety,
            highRiskAcknowledged = false,
            acknowledgedSignature = null,
            acknowledgmentError = null,
        )

        _uiState.value = PaymentFlowUiState(
            step = PaymentStep.PREVIEW,
            draft = draft,
            lastResultTransaction = null,
            processingError = null,
        )
    }

    /**
     * Replaces recipient/QR details on an active draft while strictly clearing any prior
     * high-risk acknowledgment and recalculating the offline safety analysis.
     */
    fun updateQrDetails(details: UpiPaymentDetails) {
        if (_uiState.value.isProcessing) return
        startFromScannedQr(details)
    }

    fun onAmountInputChanged(rawAmount: String) {
        _uiState.update { state ->
            val currentDraft = state.draft ?: return@update state
            if (currentDraft.hasFixedQrAmount || state.isProcessing) return@update state

            val parsedAmount =
                (PaymentAmountValidator.parseAndValidate(rawAmount) as? AmountValidationResult.Valid)
                    ?.amountPaise
            val updatedSafety = QrSafetyAnalyzer.analyze(
                details = currentDraft.qrDetails,
                enteredAmountPaise = parsedAmount,
            )

            // CRITICAL SECURITY FIX (Phase 7): Always reset high-risk acknowledgment whenever amount edits,
            // even if the risk level remains HIGH_RISK.
            state.copy(
                step = PaymentStep.PREVIEW,
                draft = currentDraft.copy(
                    amountInput = rawAmount,
                    amountError = null,
                    draftError = null,
                    validatedAmountPaise = parsedAmount,
                    safetyResult = updatedSafety,
                    highRiskAcknowledged = false,
                    acknowledgedSignature = null,
                    acknowledgmentError = null,
                ),
            )
        }
    }

    fun setHighRiskAcknowledged(acknowledged: Boolean) {
        _uiState.update { state ->
            val currentDraft = state.draft ?: return@update state
            if (state.isProcessing) return@update state

            val parsedAmount = if (currentDraft.hasFixedQrAmount) {
                (PaymentAmountValidator.parseAndValidate(currentDraft.qrDetails.amount) as? AmountValidationResult.Valid)
                    ?.amountPaise
            } else {
                (PaymentAmountValidator.parseAndValidate(currentDraft.amountInput) as? AmountValidationResult.Valid)
                    ?.amountPaise
            }
            val latestSafety = QrSafetyAnalyzer.analyze(
                details = currentDraft.qrDetails,
                enteredAmountPaise = parsedAmount,
            )

            val shouldBindAck = acknowledged && latestSafety.riskLevel == QrRiskLevel.HIGH_RISK
            val signature = if (shouldBindAck) {
                currentDraft.expectedSafetySignature(
                    evaluatedSafety = latestSafety,
                    evaluatedAmountPaise = parsedAmount,
                )
            } else {
                null
            }

            state.copy(
                draft = currentDraft.copy(
                    validatedAmountPaise = parsedAmount,
                    safetyResult = latestSafety,
                    highRiskAcknowledged = shouldBindAck,
                    acknowledgedSignature = signature,
                    acknowledgmentError = null,
                ),
            )
        }
    }

    fun proceedToConfirmation(): Boolean {
        val currentState = _uiState.value
        if (currentState.isProcessing) return false
        val currentDraft = currentState.draft ?: return false

        // 1. Revalidate recipient UPI information
        if (!UpiQrParser.isValidUpiId(currentDraft.qrDetails.payeeUpiId)) {
            val evaluatedSafety = QrSafetyAnalyzer.analyze(
                details = currentDraft.qrDetails,
                enteredAmountPaise = null,
            )
            _uiState.update { state ->
                val draft = state.draft ?: return@update state
                state.copy(
                    step = PaymentStep.PREVIEW,
                    draft = draft.copy(
                        draftError = "Recipient UPI ID is invalid. Scan a valid UPI QR code before continuing.",
                        validatedAmountPaise = null,
                        safetyResult = evaluatedSafety,
                        highRiskAcknowledged = false,
                        acknowledgedSignature = null,
                    ),
                )
            }
            return false
        }

        // 2. Revalidate payment amount using BigDecimal paise conversion
        val rawAmountToValidate = if (currentDraft.hasFixedQrAmount) {
            currentDraft.qrDetails.amount
        } else {
            currentDraft.amountInput
        }

        return when (val result = PaymentAmountValidator.parseAndValidate(rawAmountToValidate)) {
            is AmountValidationResult.Valid -> {
                // 3. Recalculate safety analysis using latest recipient, note, and validated amount
                val evaluatedSafety = QrSafetyAnalyzer.analyze(
                    details = currentDraft.qrDetails,
                    enteredAmountPaise = result.amountPaise,
                )

                // 4. Verify high-risk acknowledgment belongs strictly to this exact draft snapshot
                if (
                    evaluatedSafety.riskLevel == QrRiskLevel.HIGH_RISK &&
                    !currentDraft.isHighRiskAcknowledgmentValidFor(evaluatedSafety, result.amountPaise)
                ) {
                    _uiState.update { state ->
                        val draft = state.draft ?: return@update state
                        state.copy(
                            step = PaymentStep.PREVIEW,
                            draft = draft.copy(
                                amountInput = result.decimalString,
                                amountError = null,
                                draftError = null,
                                validatedAmountPaise = result.amountPaise,
                                safetyResult = evaluatedSafety,
                                highRiskAcknowledged = false,
                                acknowledgedSignature = null,
                                acknowledgmentError =
                                    "Please confirm that you understand the high-risk warnings for this amount before continuing.",
                            ),
                        )
                    }
                    return false
                }

                _uiState.update { state ->
                    val draft = state.draft ?: return@update state
                    state.copy(
                        step = PaymentStep.CONFIRMATION,
                        draft = draft.copy(
                            amountInput = result.decimalString,
                            amountError = null,
                            draftError = null,
                            validatedAmountPaise = result.amountPaise,
                            safetyResult = evaluatedSafety,
                            acknowledgmentError = null,
                        ),
                        processingError = null,
                    )
                }
                true
            }

            is AmountValidationResult.Invalid -> {
                val evaluatedSafety = QrSafetyAnalyzer.analyze(
                    details = currentDraft.qrDetails,
                    enteredAmountPaise = null,
                )
                _uiState.update { state ->
                    val draft = state.draft ?: return@update state
                    state.copy(
                        step = PaymentStep.PREVIEW,
                        draft = draft.copy(
                            amountError = result.message,
                            validatedAmountPaise = null,
                            safetyResult = evaluatedSafety,
                            highRiskAcknowledged = false,
                            acknowledgedSignature = null,
                        ),
                    )
                }
                false
            }
        }
    }

    /**
     * Validates recipient UPI ID, INR currency, payment amount, and high-risk acknowledgment
     * without entering the simulated demo confirmation step.
     */
    fun validateDraftForRealUpi(): PaymentDraft? {
        val currentState = _uiState.value
        if (currentState.isProcessing) return null
        val currentDraft = currentState.draft ?: return null

        if (!UpiQrParser.isValidUpiId(currentDraft.qrDetails.payeeUpiId)) {
            val evaluatedSafety = QrSafetyAnalyzer.analyze(
                details = currentDraft.qrDetails,
                enteredAmountPaise = null,
            )
            _uiState.update { state ->
                val draft = state.draft ?: return@update state
                state.copy(
                    step = PaymentStep.PREVIEW,
                    draft = draft.copy(
                        draftError = "Recipient UPI ID is invalid. Scan a valid UPI QR code before continuing.",
                        validatedAmountPaise = null,
                        safetyResult = evaluatedSafety,
                        highRiskAcknowledged = false,
                        acknowledgedSignature = null,
                    ),
                )
            }
            return null
        }

        val normalizedCurrency = currentDraft.qrDetails.currency.trim().uppercase()
        if (normalizedCurrency != "INR") {
            _uiState.update { state ->
                val draft = state.draft ?: return@update state
                state.copy(
                    step = PaymentStep.PREVIEW,
                    draft = draft.copy(
                        draftError = "Real UPI payments only support INR currency (found $normalizedCurrency).",
                    ),
                )
            }
            return null
        }

        val rawAmountToValidate = if (currentDraft.hasFixedQrAmount) {
            currentDraft.qrDetails.amount
        } else {
            currentDraft.amountInput
        }

        return when (val result = PaymentAmountValidator.parseAndValidate(rawAmountToValidate)) {
            is AmountValidationResult.Valid -> {
                val evaluatedSafety = QrSafetyAnalyzer.analyze(
                    details = currentDraft.qrDetails,
                    enteredAmountPaise = result.amountPaise,
                )

                if (
                    evaluatedSafety.riskLevel == QrRiskLevel.HIGH_RISK &&
                    !currentDraft.isHighRiskAcknowledgmentValidFor(evaluatedSafety, result.amountPaise)
                ) {
                    _uiState.update { state ->
                        val draft = state.draft ?: return@update state
                        state.copy(
                            step = PaymentStep.PREVIEW,
                            draft = draft.copy(
                                amountInput = result.decimalString,
                                amountError = null,
                                draftError = null,
                                validatedAmountPaise = result.amountPaise,
                                safetyResult = evaluatedSafety,
                                highRiskAcknowledged = false,
                                acknowledgedSignature = null,
                                acknowledgmentError =
                                    "Please confirm that you understand the high-risk warnings for this amount before continuing.",
                            ),
                        )
                    }
                    return null
                }

                val validatedDraft = currentDraft.copy(
                    amountInput = result.decimalString,
                    amountError = null,
                    draftError = null,
                    validatedAmountPaise = result.amountPaise,
                    safetyResult = evaluatedSafety,
                    acknowledgmentError = null,
                )
                _uiState.update { state ->
                    state.copy(
                        step = PaymentStep.PREVIEW,
                        draft = validatedDraft,
                    )
                }
                validatedDraft
            }

            is AmountValidationResult.Invalid -> {
                val evaluatedSafety = QrSafetyAnalyzer.analyze(
                    details = currentDraft.qrDetails,
                    enteredAmountPaise = null,
                )
                _uiState.update { state ->
                    val draft = state.draft ?: return@update state
                    state.copy(
                        step = PaymentStep.PREVIEW,
                        draft = draft.copy(
                            amountError = result.message,
                            validatedAmountPaise = null,
                            safetyResult = evaluatedSafety,
                            highRiskAcknowledged = false,
                            acknowledgedSignature = null,
                        ),
                    )
                }
                null
            }
        }
    }

    fun setSimulateFailure(enabled: Boolean) {
        _uiState.update { state ->
            if (state.step != PaymentStep.CONFIRMATION || state.isProcessing) return@update state
            val draft = state.draft ?: return@update state
            state.copy(draft = draft.copy(simulateFailure = enabled))
        }
    }

    fun cancelConfirmation() {
        if (_uiState.value.isProcessing) return
        _uiState.update { state ->
            val draft = state.draft ?: return@update state
            state.copy(
                step = PaymentStep.PREVIEW,
                draft = draft.copy(simulateFailure = false),
                processingError = null,
            )
        }
    }

    fun confirmPayment(
        onStartProcessing: () -> Unit = {},
        onCompleted: (SimulatedTransaction) -> Unit = {},
    ) {
        if (!processingLock.compareAndSet(false, true)) return

        val currentState = _uiState.value
        if (currentState.step != PaymentStep.CONFIRMATION) {
            processingLock.set(false)
            return
        }

        val currentDraft = currentState.draft
        if (currentDraft == null || !UpiQrParser.isValidUpiId(currentDraft.qrDetails.payeeUpiId)) {
            _uiState.update { state ->
                val draft = state.draft
                state.copy(
                    step = PaymentStep.PREVIEW,
                    draft = draft?.copy(
                        draftError = "Invalid recipient details. Please scan the QR code again.",
                        highRiskAcknowledged = false,
                        acknowledgedSignature = null,
                    ),
                )
            }
            processingLock.set(false)
            return
        }

        val amountCheck = PaymentAmountValidator.parseAndValidate(
            if (currentDraft.hasFixedQrAmount) currentDraft.qrDetails.amount else currentDraft.amountInput
        )
        if (amountCheck !is AmountValidationResult.Valid) {
            val invalidMsg = (amountCheck as? AmountValidationResult.Invalid)?.message
                ?: "Please enter a valid payment amount."
            _uiState.update { state ->
                val draft = state.draft ?: return@update state
                state.copy(
                    step = PaymentStep.PREVIEW,
                    draft = draft.copy(
                        amountError = invalidMsg,
                        validatedAmountPaise = null,
                        highRiskAcknowledged = false,
                        acknowledgedSignature = null,
                    ),
                )
            }
            processingLock.set(false)
            return
        }

        // Recompute safety result and re-verify acknowledgment right before recording simulation
        val latestSafety = QrSafetyAnalyzer.analyze(
            details = currentDraft.qrDetails,
            enteredAmountPaise = amountCheck.amountPaise,
        )
        if (
            latestSafety.riskLevel == QrRiskLevel.HIGH_RISK &&
            !currentDraft.isHighRiskAcknowledgmentValidFor(latestSafety, amountCheck.amountPaise)
        ) {
            _uiState.update { state ->
                val draft = state.draft ?: return@update state
                state.copy(
                    step = PaymentStep.PREVIEW,
                    draft = draft.copy(
                        validatedAmountPaise = amountCheck.amountPaise,
                        safetyResult = latestSafety,
                        highRiskAcknowledged = false,
                        acknowledgedSignature = null,
                        acknowledgmentError =
                            "Please review and acknowledge the updated high-risk warnings before continuing.",
                    ),
                )
            }
            processingLock.set(false)
            return
        }

        _uiState.update { state ->
            val draft = state.draft ?: return@update state
            state.copy(
                step = PaymentStep.PROCESSING,
                draft = draft.copy(
                    validatedAmountPaise = amountCheck.amountPaise,
                    safetyResult = latestSafety,
                ),
                processingError = null,
            )
        }
        onStartProcessing()

        viewModelScope.launch {
            try {
                val request = SimulatedPaymentRequest(
                    recipientName = currentDraft.qrDetails.payeeName,
                    recipientUpiId = currentDraft.qrDetails.payeeUpiId,
                    amountPaise = amountCheck.amountPaise,
                    currency = currentDraft.qrDetails.currency,
                    transactionNote = currentDraft.qrDetails.transactionNote,
                    merchantCode = currentDraft.qrDetails.merchantCode,
                    qrTransactionRef = currentDraft.qrDetails.transactionRef,
                    simulateFailure = currentDraft.simulateFailure,
                    safetyRiskLevel = latestSafety.riskLevel,
                    safetyRiskScore = latestSafety.riskScore,
                    safetyWarningSummary = latestSafety.warningSummary,
                )

                val transaction = transactionRepository.simulateAndRecordPayment(
                    request = request,
                    processingDelayMillis = simulationDelayMillis,
                )

                _uiState.update { state ->
                    state.copy(
                        step = PaymentStep.RESULT,
                        draft = state.draft?.copy(
                            highRiskAcknowledged = false,
                            acknowledgedSignature = null,
                        ),
                        lastResultTransaction = transaction,
                        processingError = null,
                    )
                }
                onCompleted(transaction)
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        step = PaymentStep.CONFIRMATION,
                        processingError = "Unable to complete demo payment simulation. No money was transferred.",
                    )
                }
            } finally {
                processingLock.set(false)
            }
        }
    }

    fun retryAfterFailure(
        onStartProcessing: () -> Unit = {},
        onCompleted: (SimulatedTransaction) -> Unit = {},
        onRequireReverification: () -> Unit = {},
    ) {
        if (processingLock.get()) return
        val currentState = _uiState.value
        if (currentState.step != PaymentStep.RESULT) return
        val lastResult = currentState.lastResultTransaction
        if (lastResult?.status != SimulatedTransactionStatus.SIMULATED_FAILED) return

        val currentDraft = currentState.draft ?: return
        val amountCheck = PaymentAmountValidator.parseAndValidate(
            if (currentDraft.hasFixedQrAmount) currentDraft.qrDetails.amount else currentDraft.amountInput
        )
        if (amountCheck !is AmountValidationResult.Valid || !UpiQrParser.isValidUpiId(currentDraft.qrDetails.payeeUpiId)) {
            _uiState.update { state ->
                val draft = state.draft ?: return@update state
                state.copy(
                    step = PaymentStep.PREVIEW,
                    draft = draft.copy(
                        simulateFailure = false,
                        highRiskAcknowledged = false,
                        acknowledgedSignature = null,
                        draftError = "Please re-verify recipient and amount before retrying.",
                    ),
                    processingError = null,
                )
            }
            onRequireReverification()
            return
        }

        val latestSafety = QrSafetyAnalyzer.analyze(
            details = currentDraft.qrDetails,
            enteredAmountPaise = amountCheck.amountPaise,
        )
        if (
            latestSafety.riskLevel == QrRiskLevel.HIGH_RISK &&
            !currentDraft.isHighRiskAcknowledgmentValidFor(latestSafety, amountCheck.amountPaise)
        ) {
            _uiState.update { state ->
                val draft = state.draft ?: return@update state
                state.copy(
                    step = PaymentStep.PREVIEW,
                    draft = draft.copy(
                        simulateFailure = false,
                        validatedAmountPaise = amountCheck.amountPaise,
                        safetyResult = latestSafety,
                        highRiskAcknowledged = false,
                        acknowledgedSignature = null,
                        acknowledgmentError = "Please acknowledge the high-risk warning again before retrying.",
                    ),
                    processingError = null,
                )
            }
            onRequireReverification()
            return
        }

        _uiState.update { state ->
            val draft = state.draft ?: return@update state
            state.copy(
                step = PaymentStep.CONFIRMATION,
                draft = draft.copy(
                    simulateFailure = false,
                    validatedAmountPaise = amountCheck.amountPaise,
                    safetyResult = latestSafety,
                ),
                processingError = null,
            )
        }

        confirmPayment(
            onStartProcessing = onStartProcessing,
            onCompleted = onCompleted,
        )
    }

    fun resetFlow() {
        processingLock.set(false)
        _uiState.value = PaymentFlowUiState()
    }

    companion object {
        fun provideFactory(transactionRepository: TransactionRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PaymentViewModel(transactionRepository = transactionRepository) as T
                }
            }
        }
    }
}
