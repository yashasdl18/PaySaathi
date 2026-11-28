package com.paysaathi.app.ui.payment

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.paysaathi.app.data.repository.RealPaymentRepository
import com.paysaathi.app.data.upi.AndroidUpiIntentLauncher
import com.paysaathi.app.data.upi.InstalledUpiAppShortcut
import com.paysaathi.app.data.upi.UpiAppLaunchPreparation
import com.paysaathi.app.data.upi.UpiIntentLauncher
import com.paysaathi.app.domain.model.RealPaymentAttempt
import com.paysaathi.app.domain.model.UserReportedPaymentStatus
import com.paysaathi.app.domain.payment.RealPaymentIntentBuilder
import com.paysaathi.app.domain.payment.RealPaymentRequest
import com.paysaathi.app.domain.payment.RealPaymentRequestResult
import com.paysaathi.app.domain.payment.RealUpiReturnOutcome
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.safety.QrSafetyAnalyzer
import com.paysaathi.app.domain.safety.QrSafetyResult
import java.util.Collections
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
    val hasLaunchedActiveRequest: Boolean = false,
    val launchError: String? = null,
    val activeAttempt: RealPaymentAttempt? = null,
    val lastOutcome: RealUpiReturnOutcome? = null,
    val recoveredInterruptedCount: Int = 0,
    val interruptedAttempts: List<RealPaymentAttempt> = emptyList(),
)

class RealPaymentViewModel(
    private val realPaymentRepository: RealPaymentRepository,
    private val upiIntentLauncher: UpiIntentLauncher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RealPaymentUiState())
    val uiState: StateFlow<RealPaymentUiState> = _uiState.asStateFlow()

    private val launchLock = AtomicBoolean(false)
    private val launchedRequestRefs = Collections.synchronizedSet(mutableSetOf<String>())
    private val processedOutcomeAttemptIds = Collections.synchronizedSet(mutableSetOf<String>())
    private val recoveryStarted = AtomicBoolean(false)

    init {
        viewModelScope.launch {
            realPaymentRepository.observeInterruptedAttempts().collect { attempts ->
                _uiState.update { it.copy(interruptedAttempts = attempts) }
            }
        }
    }

    /**
     * Runs idempotent recovery once on startup (or explicitly in tests) to detect unfinished
     * `INITIATED` records left behind if PaySathi was killed/restarted while an external UPI app
     * was open, marking them `UNKNOWN_AFTER_INTERRUPTION`.
     */
    fun recoverInterruptedAttemptsOnStartup(forceRun: Boolean = false) {
        if (!forceRun && !recoveryStarted.compareAndSet(false, true)) return
        val activePendingId = _uiState.value.let { state ->
            if (state.step == RealPaymentStep.AWAITING_APP_RETURN) state.activeAttempt?.id else null
        }
        viewModelScope.launch {
            val recovered = realPaymentRepository.recoverInterruptedAttempts(
                excludeAttemptId = activePendingId,
            )
            if (recovered > 0) {
                _uiState.update { state ->
                    state.copy(recoveredInterruptedCount = state.recoveredInterruptedCount + recovered)
                }
            }
        }
    }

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
                _uiState.update { current ->
                    current.copy(
                        step = RealPaymentStep.PREVIEW,
                        request = null,
                        upiUriString = null,
                        isLaunching = false,
                        hasLaunchedActiveRequest = false,
                        launchError = prepared.message,
                        activeAttempt = null,
                        lastOutcome = null,
                    )
                }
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
                    _uiState.update { current ->
                        current.copy(
                            step = RealPaymentStep.PREVIEW,
                            request = null,
                            upiUriString = null,
                            isLaunching = false,
                            hasLaunchedActiveRequest = false,
                            launchError = "High-risk QR warnings must be acknowledged before continuing to a real UPI app.",
                            activeAttempt = null,
                            lastOutcome = null,
                        )
                    }
                    return false
                }

                val appCount = upiIntentLauncher.resolveCompatibleAppCount()
                _uiState.update { current ->
                    current.copy(
                        step = RealPaymentStep.PREVIEW,
                        request = prepared.request,
                        upiUriString = prepared.upiUriString,
                        safetyResult = latestSafety,
                        compatibleAppCount = appCount,
                        isLaunching = false,
                        hasLaunchedActiveRequest = false,
                        launchError = null,
                        activeAttempt = null,
                        lastOutcome = null,
                    )
                }
                true
            }
        }
    }

    fun initiateRealPayment(
        onLaunchIntent: (Intent) -> Unit,
    ) {
        val currentState = _uiState.value
        if (currentState.step != RealPaymentStep.PREVIEW || currentState.hasLaunchedActiveRequest) {
            return
        }
        val request = currentState.request ?: run {
            _uiState.update { it.copy(launchError = "Payment request is unavailable. Please scan again.") }
            return
        }
        if (request.paySathiRef in launchedRequestRefs) {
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
                if (!launchedRequestRefs.add(request.paySathiRef)) {
                    launchLock.set(false)
                    _uiState.update { it.copy(isLaunching = false) }
                    return
                }
                viewModelScope.launch {
                    try {
                        val recorded = realPaymentRepository.recordInitiatedAttempt(
                            request = request,
                            initialSummary = RealPaymentRepository.INITIAL_HANDOFF_SUMMARY,
                        )
                        _uiState.update {
                            it.copy(
                                step = RealPaymentStep.AWAITING_APP_RETURN,
                                upiUriString = preparation.uriString,
                                compatibleAppCount = preparation.compatibleAppCount,
                                isLaunching = false,
                                hasLaunchedActiveRequest = true,
                                launchError = null,
                                activeAttempt = recorded,
                            )
                        }
                        onLaunchIntent(preparation.chooserIntent)
                    } catch (_: Exception) {
                        launchedRequestRefs.remove(request.paySathiRef)
                        launchLock.set(false)
                        _uiState.update {
                            it.copy(
                                step = RealPaymentStep.PREVIEW,
                                isLaunching = false,
                                hasLaunchedActiveRequest = false,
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
                    hasLaunchedActiveRequest = true,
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
        val currentState = _uiState.value
        val activeAttempt = currentState.activeAttempt
        if (currentState.step == RealPaymentStep.RESULT || activeAttempt == null) {
            return
        }
        if (!processedOutcomeAttemptIds.add(activeAttempt.id)) {
            return
        }
        launchLock.set(false)
        viewModelScope.launch {
            val updated = realPaymentRepository.updateAttemptOutcome(activeAttempt.id, outcome)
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

    fun recordUserObservation(
        attemptId: String,
        checkedUpiApp: Boolean,
        checkedBankStatement: Boolean,
        userReportedStatus: UserReportedPaymentStatus?,
    ) {
        viewModelScope.launch {
            val updated = realPaymentRepository.recordUserReportedObservation(
                attemptId = attemptId,
                checkedUpiApp = checkedUpiApp,
                checkedBankStatement = checkedBankStatement,
                userReportedStatus = userReportedStatus,
            )
            if (updated != null) {
                _uiState.update { state ->
                    if (state.activeAttempt?.id == attemptId) {
                        state.copy(activeAttempt = updated)
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun findInstalledUpiAppShortcuts(): List<InstalledUpiAppShortcut> =
        upiIntentLauncher.findInstalledUpiAppShortcuts()

    fun buildOpenAppHomeIntent(packageName: String): Intent? =
        upiIntentLauncher.buildOpenAppHomeIntent(packageName)

    fun clearLaunchError() {
        _uiState.update { it.copy(launchError = null) }
    }

    fun reset() {
        launchLock.set(false)
        _uiState.update { current ->
            RealPaymentUiState(
                recoveredInterruptedCount = current.recoveredInterruptedCount,
                interruptedAttempts = current.interruptedAttempts,
            )
        }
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
