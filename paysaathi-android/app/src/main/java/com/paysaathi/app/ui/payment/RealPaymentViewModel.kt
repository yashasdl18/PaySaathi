package com.paysaathi.app.ui.payment

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.paysaathi.app.data.repository.RealPaymentRepository
import com.paysaathi.app.data.upi.AndroidUpiIntentLauncher
import com.paysaathi.app.data.upi.UpiAppLaunchPreparation
import com.paysaathi.app.data.upi.UpiIntentLauncher
import com.paysaathi.app.domain.model.RealPaymentAttempt
import com.paysaathi.app.domain.payment.RealPaymentIntentBuilder
import com.paysaathi.app.domain.payment.RealPaymentRequest
import com.paysaathi.app.domain.payment.RealPaymentRequestResult
import com.paysaathi.app.domain.payment.RealUpiResponseParser
import com.paysaathi.app.domain.payment.RealUpiReturnOutcome
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.safety.QrSafetyAnalyzer
import com.paysaathi.app.domain.safety.QrSafetyResult
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RealPaymentStep {
    IDLE,
    PREVIEW,
    AWAITING_APP_RETURN,
    RESULT,
}

data class RealPaymentUiState(
    val step: RealPaymentStep = RealPaymentStep.IDLE,
    val request: RealPaymentRequest? = null,
    val upiUriString: String? = null,
    val safetyResult: QrSafetyResult? = null,
    val compatibleAppCount: Int? = null,
    val isLaunching: Boolean = false,
    val launchError: String? = null,
    val activeAttempt: RealPaymentAttempt? = null,
    val lastOutcome: RealUpiReturnOutcome? = null,
)

class RealPaymentViewModel(
    private val realPaymentRepository: RealPaymentRepository,
    private val upiIntentLauncher: UpiIntentLauncher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RealPaymentUiState())
    val uiState: StateFlow<RealPaymentUiState> = _uiState.asStateFlow()

    private val launchLock = AtomicBoolean(false)

    fun startFromValidatedDraft(draft: PaymentDraft): Boolean {
        launchLock.set(false)
        val paySathiRef = realPaymentRepository.generateNewPaySathiRef()
        val prepared = RealPaymentIntentBuilder.prepareRequest(
            details = draft.qrDetails,
            amountInput = if (draft.hasFixedQrAmount) draft.qrDetails.amount else draft.amountInput,
            paySathiRef = paySathiRef,
            safetyRiskLevel = draft.safetyResult.riskLevel,
            safetyRiskScore = draft.safetyResult.riskScore,
            safetyWarningSummary = draft.safetyResult.warningSummary,
        )

        return when (prepared) {
            is RealPaymentRequestResult.Invalid -> {
                _uiState.value = RealPaymentUiState(
                    step = RealPaymentStep.PREVIEW,
                    launchError = prepared.message,
                )
                false
            }

            is RealPaymentRequestResult.Valid -> {
                val latestSafety = QrSafetyAnalyzer.analyze(
                    details = draft.qrDetails,
                    enteredAmountPaise = prepared.request.amountPaise,
                )
                if (
                    latestSafety.riskLevel == QrRiskLevel.HIGH_RISK &&
                    !draft.isHighRiskAcknowledgmentValidFor(latestSafety, prepared.request.amountPaise)
                ) {
                    _uiState.value = RealPaymentUiState(
                        step = RealPaymentStep.PREVIEW,
                        launchError = "High-risk QR warnings must be acknowledged before continuing to a real UPI app.",
                    )
                    return false
                }

                val appCount = upiIntentLauncher.resolveCompatibleAppCount()
                _uiState.value = RealPaymentUiState(
                    step = RealPaymentStep.PREVIEW,
                    request = prepared.request,
                    upiUriString = prepared.upiUriString,
                    safetyResult = latestSafety,
                    compatibleAppCount = appCount,
                    isLaunching = false,
                    launchError = null,
                    activeAttempt = null,
                    lastOutcome = null,
                )
                true
            }
        }
    }

    fun initiateRealPayment(
        onLaunchIntent: (Intent) -> Unit,
    ) {
        val currentState = _uiState.value
        val request = currentState.request ?: run {
            _uiState.update { it.copy(launchError = "Payment request is unavailable. Please scan again.") }
            return
        }

        if (!launchLock.compareAndSet(false, true)) {
            return
        }

        _uiState.update { it.copy(isLaunching = true, launchError = null) }

        val preparation = try {
            upiIntentLauncher.prepareLaunch(request)
        } catch (_: Exception) {
            launchLock.set(false)
            _uiState.update {
                it.copy(
                    isLaunching = false,
                    launchError = "Unable to check installed UPI apps on this device.",
                )
            }
            return
        }

        when (preparation) {
            is UpiAppLaunchPreparation.NoCompatibleApp -> {
                launchLock.set(false)
                _uiState.update {
                    it.copy(
                        step = RealPaymentStep.PREVIEW,
                        compatibleAppCount = 0,
                        isLaunching = false,
                        launchError = preparation.message,
                    )
                }
            }

            is UpiAppLaunchPreparation.Ready -> {
                viewModelScope.launch {
                    try {
                        val recorded = realPaymentRepository.recordInitiatedAttempt(
                            request = request,
                            initialSummary = "Handed off to external UPI app via Android Intent",
                        )
                        _uiState.update {
                            it.copy(
                                step = RealPaymentStep.AWAITING_APP_RETURN,
                                upiUriString = preparation.uriString,
                                compatibleAppCount = preparation.compatibleAppCount,
                                isLaunching = false,
                                launchError = null,
                                activeAttempt = recorded,
                            )
                        }
                        onLaunchIntent(preparation.chooserIntent)
                    } catch (_: Exception) {
                        launchLock.set(false)
                        _uiState.update {
                            it.copy(
                                step = RealPaymentStep.PREVIEW,
                                isLaunching = false,
                                launchError = "Could not record real UPI initiation attempt locally. No external app was opened.",
                            )
                        }
                    }
                }
            }
        }
    }

    fun onLaunchActivityException(message: String) {
        launchLock.set(false)
        val attemptId = _uiState.value.activeAttempt?.id
        viewModelScope.launch {
            val updated = if (attemptId != null) {
                realPaymentRepository.markLaunchFailed(attemptId, message)
            } else {
                null
            }
            _uiState.update {
                it.copy(
                    step = RealPaymentStep.PREVIEW,
                    isLaunching = false,
                    launchError = message,
                    activeAttempt = updated ?: it.activeAttempt,
                )
            }
        }
    }

    fun onActivityResultReturned(resultCode: Int, data: Intent?) {
        val outcome = AndroidUpiIntentLauncher.parseActivityResult(resultCode, data)
        onUpiOutcomeReceived(outcome)
    }

    fun onUpiOutcomeReceived(outcome: RealUpiReturnOutcome) {
        launchLock.set(false)
        val attemptId = _uiState.value.activeAttempt?.id
        viewModelScope.launch {
            val updated = if (attemptId != null) {
                realPaymentRepository.updateAttemptOutcome(attemptId, outcome)
            } else {
                null
            }
            _uiState.update {
                it.copy(
                    step = RealPaymentStep.RESULT,
                    isLaunching = false,
                    launchError = null,
                    activeAttempt = updated ?: it.activeAttempt,
                    lastOutcome = outcome,
                )
            }
        }
    }

    fun clearLaunchError() {
        _uiState.update { it.copy(launchError = null) }
    }

    fun reset() {
        launchLock.set(false)
        _uiState.value = RealPaymentUiState()
    }

    companion object {
        fun provideFactory(
            realPaymentRepository: RealPaymentRepository,
            upiIntentLauncher: UpiIntentLauncher,
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return RealPaymentViewModel(
                        realPaymentRepository = realPaymentRepository,
                        upiIntentLauncher = upiIntentLauncher,
                    ) as T
                }
            }
        }
    }
}
