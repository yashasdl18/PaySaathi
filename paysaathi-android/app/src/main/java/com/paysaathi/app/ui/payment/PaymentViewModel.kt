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

data class PaymentDraft(
    val qrDetails: UpiPaymentDetails,
    val hasFixedQrAmount: Boolean,
    val amountInput: String,
    val amountError: String? = null,
    val validatedAmountPaise: Long? = null,
    val simulateFailure: Boolean = false,
    val safetyResult: QrSafetyResult = QrSafetyAnalyzer.analyze(qrDetails, validatedAmountPaise),
    val highRiskAcknowledged: Boolean = false,
    val acknowledgmentError: String? = null,
) {
    val formattedAmountOrEmpty: String
        get() = validatedAmountPaise?.let { PaymentAmountValidator.formatInr(it) }.orEmpty()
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
            validatedAmountPaise = initialAmountPaise,
            simulateFailure = false,
            safetyResult = initialSafety,
            highRiskAcknowledged = false,
            acknowledgmentError = null,
        )

        _uiState.value = PaymentFlowUiState(
            step = PaymentStep.PREVIEW,
            draft = draft,
            lastResultTransaction = null,
            processingError = null,
        )
    }

    fun onAmountInputChanged(rawAmount: String) {
        _uiState.update { state ->
            val currentDraft = state.draft ?: return@update state
            if (currentDraft.hasFixedQrAmount) return@update state

            val parsedAmount = (PaymentAmountValidator.parseAndValidate(rawAmount) as? AmountValidationResult.Valid)
                ?.amountPaise
            val updatedSafety = QrSafetyAnalyzer.analyze(
                details = currentDraft.qrDetails,
                enteredAmountPaise = parsedAmount,
            )

            state.copy(
                draft = currentDraft.copy(
                    amountInput = rawAmount,
                    amountError = null,
                    safetyResult = updatedSafety,
                    highRiskAcknowledged = if (updatedSafety.riskLevel == QrRiskLevel.HIGH_RISK) {
                        currentDraft.highRiskAcknowledged
                    } else {
                        false
                    },
                    acknowledgmentError = null,
                ),
            )
        }
    }

    fun setHighRiskAcknowledged(acknowledged: Boolean) {
        _uiState.update { state ->
            val currentDraft = state.draft ?: return@update state
            state.copy(
                draft = currentDraft.copy(
                    highRiskAcknowledged = acknowledged,
                    acknowledgmentError = null,
                ),
            )
        }
    }

    fun proceedToConfirmation(): Boolean {
        val currentDraft = _uiState.value.draft ?: return false

        return when (val result = PaymentAmountValidator.parseAndValidate(currentDraft.amountInput)) {
            is AmountValidationResult.Valid -> {
                val evaluatedSafety = QrSafetyAnalyzer.analyze(
                    details = currentDraft.qrDetails,
                    enteredAmountPaise = result.amountPaise,
                )

                if (evaluatedSafety.riskLevel == QrRiskLevel.HIGH_RISK && !currentDraft.highRiskAcknowledged) {
                    _uiState.update { state ->
                        val draft = state.draft ?: return@update state
                        state.copy(
                            draft = draft.copy(
                                amountInput = result.decimalString,
                                amountError = null,
                                validatedAmountPaise = result.amountPaise,
                                safetyResult = evaluatedSafety,
                                acknowledgmentError =
                                    "Please confirm that you understand the high-risk warnings before continuing.",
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
                _uiState.update { state ->
                    val draft = state.draft ?: return@update state
                    state.copy(
                        draft = draft.copy(
                            amountError = result.message,
                            validatedAmountPaise = null,
                        ),
                    )
                }
                false
            }
        }
    }

    fun setSimulateFailure(enabled: Boolean) {
        _uiState.update { state ->
            if (state.step != PaymentStep.CONFIRMATION) return@update state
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
            )
        }
    }

    fun confirmPayment(
        onStartProcessing: () -> Unit = {},
        onCompleted: (SimulatedTransaction) -> Unit = {},
    ) {
        if (!processingLock.compareAndSet(false, true)) return

        val currentState = _uiState.value
        if (currentState.step == PaymentStep.PROCESSING) {
            processingLock.set(false)
            return
        }

        val currentDraft = currentState.draft
        val amountPaise = currentDraft?.validatedAmountPaise
        if (currentDraft == null || amountPaise == null || amountPaise <= 0L) {
            processingLock.set(false)
            return
        }

        _uiState.update {
            it.copy(
                step = PaymentStep.PROCESSING,
                processingError = null,
            )
        }
        onStartProcessing()

        viewModelScope.launch {
            try {
                val request = SimulatedPaymentRequest(
                    recipientName = currentDraft.qrDetails.payeeName,
                    recipientUpiId = currentDraft.qrDetails.payeeUpiId,
                    amountPaise = amountPaise,
                    currency = currentDraft.qrDetails.currency,
                    transactionNote = currentDraft.qrDetails.transactionNote,
                    merchantCode = currentDraft.qrDetails.merchantCode,
                    qrTransactionRef = currentDraft.qrDetails.transactionRef,
                    simulateFailure = currentDraft.simulateFailure,
                    safetyRiskLevel = currentDraft.safetyResult.riskLevel,
                    safetyRiskScore = currentDraft.safetyResult.riskScore,
                    safetyWarningSummary = currentDraft.safetyResult.warningSummary,
                )

                val transaction = transactionRepository.simulateAndRecordPayment(
                    request = request,
                    processingDelayMillis = simulationDelayMillis,
                )

                _uiState.update {
                    it.copy(
                        step = PaymentStep.RESULT,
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
    ) {
        val currentState = _uiState.value
        val lastResult = currentState.lastResultTransaction
        if (lastResult?.status != SimulatedTransactionStatus.SIMULATED_FAILED) return

        _uiState.update { state ->
            val draft = state.draft ?: return@update state
            state.copy(
                step = PaymentStep.CONFIRMATION,
                draft = draft.copy(simulateFailure = false),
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
