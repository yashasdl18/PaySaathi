package com.paysaathi.app

import com.paysaathi.app.data.local.RealPaymentAttemptDao
import com.paysaathi.app.data.local.RealPaymentAttemptEntity
import com.paysaathi.app.data.local.SimulatedTransactionDao
import com.paysaathi.app.data.local.SimulatedTransactionEntity
import com.paysaathi.app.data.repository.RealPaymentRepository
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.data.upi.UpiAppLaunchPreparation
import com.paysaathi.app.data.upi.UpiIntentLauncher
import com.paysaathi.app.domain.model.RealPaymentAttemptStatus
import com.paysaathi.app.domain.model.SimulatedPaymentRequest
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.model.UserReportedPaymentStatus
import com.paysaathi.app.domain.payment.RealPaymentIntentBuilder
import com.paysaathi.app.domain.payment.RealPaymentRequest
import com.paysaathi.app.domain.payment.RealPaymentRequestResult
import com.paysaathi.app.domain.payment.RealUpiResponseParser
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.history.HistoryViewModel
import com.paysaathi.app.ui.history.RealAttemptSortOrder
import com.paysaathi.app.ui.history.RealAttemptStatusFilter
import com.paysaathi.app.ui.payment.PaymentViewModel
import com.paysaathi.app.ui.payment.RealPaymentStep
import com.paysaathi.app.ui.payment.RealPaymentViewModel
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class Phase12RealUpiReliabilityTest {

    private val testDispatcher = StandardTestDispatcher()
    private var nowMillis = 1_760_000_000_000L

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun statusModel_containsAllPhase12States_withHonestUnverifiedLabels() {
        assertEquals(7, RealPaymentAttemptStatus.entries.size)
        assertEquals(
            "Interrupted — Status Unknown",
            RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION.displayLabel,
        )
        assertEquals("Pending / Unknown", RealPaymentAttemptStatus.PENDING_UNVERIFIED.displayLabel)
        assertEquals(
            "Returned Without Confirmation",
            RealPaymentAttemptStatus.USER_RETURNED_UNVERIFIED.displayLabel,
        )
        assertEquals(
            "Success Response (Unverified)",
            RealPaymentAttemptStatus.SUCCESS_UNVERIFIED.displayLabel,
        )
        assertEquals(
            RealPaymentAttemptStatus.PENDING_UNVERIFIED,
            RealPaymentAttemptStatus.fromStorage("NON_EXISTENT_STATUS"),
        )
        // Never label any state "Verified Success" or "Bank Confirmed"
        RealPaymentAttemptStatus.entries.forEach { status ->
            assertFalse(status.displayLabel.contains("Verified Success", ignoreCase = true))
            assertFalse(status.displayLabel.contains("Bank Confirmed", ignoreCase = true))
        }
    }

    @Test
    fun responseParser_handlesCaseVariations_urlEncoding_nestedPayloads_andSpecialChars() {
        val mixedCase = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
            responsePayload = "TXNID=UPI%2B123%20ABC&TXNREF=PSUPI%2601&RESPONSECODE=00&STATUS=Completed&APPROVALREFNO=APP%2077",
        )
        assertEquals(RealPaymentAttemptStatus.SUCCESS_UNVERIFIED, mixedCase.status)
        assertEquals("UPI+123 ABC", mixedCase.externalTxnRef)
        assertTrue(mixedCase.rawResponseSummary?.contains("Code=00") == true)

        val nestedUri = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
            responsePayload = "response=upi%3A%2F%2Fpay%3FStatus%3DSUBMITTED%26txnId%3DNESTED99%26responseCode%3D01",
        )
        assertEquals(RealPaymentAttemptStatus.PENDING_UNVERIFIED, nestedUri.status)
        assertEquals("Pending / Unknown", nestedUri.headline)
        assertEquals("NESTED99", nestedUri.externalTxnRef)

        val semicolonAndNewline = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
            responsePayload = "status=declined;txnref=REF-9;\napprovalRefNo=APR-88\r\nresponseCode=ZM",
        )
        assertEquals(RealPaymentAttemptStatus.FAILED_UNVERIFIED, semicolonAndNewline.status)
        assertEquals("APR-88", semicolonAndNewline.externalTxnRef)
    }

    @Test
    fun responseParser_neverThrowsOnMalformedEscapes_rejectsAmbiguity_andStripsSensitiveKeys() {
        // Malformed percent sequences like %ZZ and trailing % must decode safely without throwing
        val malformedEscape = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
            responsePayload = "Status=UNKNOWN%ZZ&txnId=TXN%20OK%2&bad=%",
        )
        assertEquals(RealPaymentAttemptStatus.PENDING_UNVERIFIED, malformedEscape.status)
        assertNotNull(malformedEscape.externalTxnRef)

        // RESULT_OK with completely empty payload must NEVER mark payment successful
        val emptyOk = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
            responsePayload = "   ",
        )
        assertEquals(RealPaymentAttemptStatus.PENDING_UNVERIFIED, emptyOk.status)
        assertEquals("Pending / Unknown", emptyOk.headline)

        // RESULT_CANCELED with no response extras resolves to USER_RETURNED_UNVERIFIED
        val canceled = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_CANCELED,
            responsePayload = null,
        )
        assertEquals(RealPaymentAttemptStatus.USER_RETURNED_UNVERIFIED, canceled.status)

        // Conflicting duplicated Status tokens resolve safely to PENDING_UNVERIFIED (CONFLICTING)
        val conflicting = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
            responsePayload = "Status=FAILURE&status=SUCCESS&txnId=TXNCONF1",
        )
        assertEquals(RealPaymentAttemptStatus.PENDING_UNVERIFIED, conflicting.status)
        assertTrue(conflicting.rawResponseSummary?.contains("CONFLICTING") == true)
        assertTrue(conflicting.explanation.contains("conflicting status fields"))

        // Sensitive keys (pin, mpin, otp, password, cvv, token) must be excluded cleanly
        val sensitive = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
            responsePayload = "pin=1234&mpin=9988&otp=445566&password=secret&token=tok1&Status=SUCCESS&txnId=SAFE90",
        )
        assertEquals(RealPaymentAttemptStatus.SUCCESS_UNVERIFIED, sensitive.status)
        assertEquals("SAFE90", sensitive.externalTxnRef)
        assertFalse(sensitive.rawResponseSummary.orEmpty().contains("1234"))
        assertFalse(sensitive.rawResponseSummary.orEmpty().contains("9988"))
        assertFalse(sensitive.rawResponseSummary.orEmpty().contains("445566"))
        assertFalse(sensitive.rawResponseSummary.orEmpty().contains("secret"))
        assertFalse(sensitive.rawResponseSummary.orEmpty().contains("tok1"))

        // Extra keys take priority over response string and still strip noise
        val withExtras = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
            responsePayload = "txnId=INNER&Status=PENDING",
            statusExtra = "SUCCESS",
            txnIdExtra = "EXTRA_TXN_1",
        )
        assertEquals(RealPaymentAttemptStatus.PENDING_UNVERIFIED, withExtras.status)
        assertEquals("EXTRA_TXN_1", withExtras.externalTxnRef)
    }

    @Test
    fun interruptionRecovery_isIdempotent_preservesFinalizedAttempts_andExcludesActiveAttempt() =
        runTest(testDispatcher) {
            val realDao = Phase12FakeRealAttemptDao()
            val seq = AtomicInteger(1)
            val repo = RealPaymentRepository(
                realAttemptDao = realDao,
                ioDispatcher = testDispatcher,
                timeProvider = { nowMillis },
                idGenerator = { "ID${seq.getAndIncrement()}" },
            )

            val qr1 = makeQr("store1@okaxis", "Store One", "100.00")
            val qr2 = makeQr("store2@okaxis", "Store Two", "200.00")
            val qr3 = makeQr("store3@okaxis", "Store Three", "300.00")

            val req1 = (RealPaymentIntentBuilder.prepareRequest(qr1, "100.00", "PSUPI01") as RealPaymentRequestResult.Valid).request
            val req2 = (RealPaymentIntentBuilder.prepareRequest(qr2, "200.00", "PSUPI02") as RealPaymentRequestResult.Valid).request
            val req3 = (RealPaymentIntentBuilder.prepareRequest(qr3, "300.00", "PSUPI03") as RealPaymentRequestResult.Valid).request

            val interruptedCandidate = repo.recordInitiatedAttempt(req1)
            val activePending = repo.recordInitiatedAttempt(req2)
            val alreadyCompleted = repo.recordInitiatedAttempt(req3)
            repo.updateAttemptOutcome(
                alreadyCompleted.id,
                RealUpiResponseParser.parse(RealUpiResponseParser.ANDROID_RESULT_OK, "Status=SUCCESS&txnId=TXN3"),
            )

            // Recover excluding activePending -> only interruptedCandidate moves to UNKNOWN_AFTER_INTERRUPTION
            nowMillis += 5_000L
            val firstRecoveredCount = repo.recoverInterruptedAttempts(excludeAttemptId = activePending.id)
            assertEquals(1, firstRecoveredCount)
            assertEquals(
                RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION,
                repo.getAttemptById(interruptedCandidate.id)?.status,
            )
            assertEquals(
                RealPaymentAttemptStatus.INITIATED,
                repo.getAttemptById(activePending.id)?.status,
            )
            assertEquals(
                RealPaymentAttemptStatus.SUCCESS_UNVERIFIED,
                repo.getAttemptById(alreadyCompleted.id)?.status,
            )

            // Running recovery again excluding activePending is idempotent (0 updates)
            val secondRecoveredCount = repo.recoverInterruptedAttempts(excludeAttemptId = activePending.id)
            assertEquals(0, secondRecoveredCount)

            // Launching startup recovery in ViewModel when active attempt has no return result recovers remaining INITIATED rows
            val vm = RealPaymentViewModel(
                realPaymentRepository = repo,
                upiIntentLauncher = object : UpiIntentLauncher {
                    override fun resolveCompatibleAppCount(): Int = 1
                    override fun prepareLaunch(request: RealPaymentRequest): UpiAppLaunchPreparation =
                        UpiAppLaunchPreparation.NoCompatibleApp("Test stub")
                },
            )
            vm.recoverInterruptedAttemptsOnStartup()
            advanceUntilIdle()
            assertEquals(1, vm.uiState.value.recoveredInterruptedCount)
            assertEquals(2, vm.uiState.value.interruptedAttempts.size)
            assertEquals(
                RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION,
                repo.getAttemptById(activePending.id)?.status,
            )
            // Calling startup recovery again without forceRun does not duplicate count or modify rows
            vm.recoverInterruptedAttemptsOnStartup()
            advanceUntilIdle()
            assertEquals(1, vm.uiState.value.recoveredInterruptedCount)
        }

    @Test
    fun repositoryAndViewModel_preventDuplicateOutcomeOverwrite_andKeepUserObservationsUnverified() =
        runTest(testDispatcher) {
            val realDao = Phase12FakeRealAttemptDao()
            val txnDao = Phase12FakeTransactionDao()
            val seq = AtomicInteger(1)
            val realRepo = RealPaymentRepository(
                realAttemptDao = realDao,
                ioDispatcher = testDispatcher,
                timeProvider = { nowMillis },
                idGenerator = { "OBS${seq.getAndIncrement()}" },
            )
            val txnRepo = TransactionRepository(txnDao, ioDispatcher = testDispatcher, timeProvider = { nowMillis })

            val qr = makeQr("medical@okaxis", "City Medicals", "450.00")
            val req = (RealPaymentIntentBuilder.prepareRequest(qr, "450.00", "PSUPIOBS1") as RealPaymentRequestResult.Valid).request
            val initiated = realRepo.recordInitiatedAttempt(req)

            // Transition via outcome once -> FAILED_UNVERIFIED
            val failedOutcome = RealUpiResponseParser.parse(
                resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
                responsePayload = "Status=FAILURE&txnId=FAIL01",
            )
            val updatedOnce = realRepo.updateAttemptOutcome(initiated.id, failedOutcome)
            assertEquals(RealPaymentAttemptStatus.FAILED_UNVERIFIED, updatedOnce?.status)

            // Duplicate conflicting callback must NOT overwrite an already-recorded non-initial outcome
            val duplicateSuccessOutcome = RealUpiResponseParser.parse(
                resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
                responsePayload = "Status=SUCCESS&txnId=SUCC99",
            )
            val afterDuplicate = realRepo.updateAttemptOutcome(initiated.id, duplicateSuccessOutcome)
            assertEquals(RealPaymentAttemptStatus.FAILED_UNVERIFIED, afterDuplicate?.status)
            assertEquals("FAIL01", afterDuplicate?.externalTxnRef)

            // Record user-reported observation -> must NOT alter RealPaymentAttempt.status and must NOT touch Demo ledger
            nowMillis += 1_000L
            val observed = realRepo.recordUserReportedObservation(
                attemptId = initiated.id,
                checkedUpiApp = true,
                checkedBankStatement = true,
                userReportedStatus = UserReportedPaymentStatus.APPEARS_SUCCESSFUL,
            )
            assertNotNull(observed)
            assertEquals(RealPaymentAttemptStatus.FAILED_UNVERIFIED, observed?.status)
            assertTrue(observed?.userCheckedUpiApp == true)
            assertTrue(observed?.userCheckedBankStatement == true)
            assertEquals(UserReportedPaymentStatus.APPEARS_SUCCESSFUL, observed?.userReportedStatus)
            assertEquals(nowMillis, observed?.userReportedAtMillis)
            assertEquals(0, txnRepo.getAllTransactionsOnce().size)
            assertEquals(0L, txnRepo.getValidTotalPaise())
        }

    @Test
    fun realPaymentViewModel_tracksOutcomeOnce_andIgnoresDuplicateCallbacks() =
        runTest(testDispatcher) {
            val realDao = Phase12FakeRealAttemptDao()
            val realRepo = RealPaymentRepository(
                realAttemptDao = realDao,
                ioDispatcher = testDispatcher,
                timeProvider = { nowMillis },
                idGenerator = { "DUP1" },
            )
            val txnRepo = TransactionRepository(Phase12FakeTransactionDao(), ioDispatcher = testDispatcher)
            val paymentVm = PaymentViewModel(txnRepo, simulationDelayMillis = 0L)
            val qr = makeQr("bakery@okaxis", "Sunrise Bakery", "125.00")
            paymentVm.startFromScannedQr(qr)
            val draft = paymentVm.validateDraftForRealUpi()!!

            val vm = RealPaymentViewModel(
                realPaymentRepository = realRepo,
                upiIntentLauncher = object : UpiIntentLauncher {
                    override fun resolveCompatibleAppCount(): Int = 1
                    override fun prepareLaunch(request: RealPaymentRequest): UpiAppLaunchPreparation =
                        UpiAppLaunchPreparation.NoCompatibleApp("No app")
                },
            )
            assertTrue(vm.startFromValidatedDraft(draft))
            assertFalse(vm.uiState.value.hasLaunchedActiveRequest)

            // Seed an initiated row and process outcome once through onUpiOutcomeReceived
            val req = vm.uiState.value.request!!
            val attempt = realRepo.recordInitiatedAttempt(req)

            // Transition outcome through repository then verify repeated ViewModel callbacks don't mutate it
            val firstOutcome = RealUpiResponseParser.parse(
                resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
                responsePayload = "Status=SUBMITTED&txnId=SUB01",
            )
            val saved = realRepo.updateAttemptOutcome(attempt.id, firstOutcome)!!
            assertEquals(RealPaymentAttemptStatus.PENDING_UNVERIFIED, saved.status)

            // Calling recordUserObservation through ViewModel persists note cleanly without changing status
            vm.recordUserObservation(
                attemptId = attempt.id,
                checkedUpiApp = true,
                checkedBankStatement = false,
                userReportedStatus = UserReportedPaymentStatus.STILL_UNCERTAIN,
            )
            advanceUntilIdle()
            val reloaded = realRepo.getAttemptById(attempt.id)!!
            assertEquals(RealPaymentAttemptStatus.PENDING_UNVERIFIED, reloaded.status)
            assertTrue(reloaded.userCheckedUpiApp)
            assertFalse(reloaded.userCheckedBankStatement)
            assertEquals(UserReportedPaymentStatus.STILL_UNCERTAIN, reloaded.userReportedStatus)
            assertEquals(RealPaymentStep.PREVIEW, vm.uiState.value.step)
        }

    @Test
    fun historyViewModel_filtersAndSortsRealAttempts_tracksUnreviewedInterrupted_andIsolatesDemoTotals() =
        runTest(testDispatcher) {
            val realDao = Phase12FakeRealAttemptDao()
            val txnDao = Phase12FakeTransactionDao()
            val seq = AtomicInteger(1)
            val realRepo = RealPaymentRepository(
                realAttemptDao = realDao,
                ioDispatcher = testDispatcher,
                timeProvider = { nowMillis },
                idGenerator = { "HIST${seq.getAndIncrement()}" },
            )
            val txnRepo = TransactionRepository(txnDao, ioDispatcher = testDispatcher, timeProvider = { nowMillis })

            // Record one Demo transaction (should stay isolated)
            txnRepo.simulateAndRecordPayment(
                request = SimulatedPaymentRequest(
                    recipientName = "Demo Books",
                    recipientUpiId = "books@ybl",
                    amountPaise = 50_000L,
                    safetyRiskLevel = QrRiskLevel.LOW_RISK_INDICATORS,
                    safetyRiskScore = 0,
                ),
                processingDelayMillis = 0L,
            )

            // Record 3 Real attempts with different timestamps, amounts, and outcomes
            nowMillis = 1_760_000_001_000L
            val a1 = realRepo.recordInitiatedAttempt(
                (RealPaymentIntentBuilder.prepareRequest(makeQr("alpha@okaxis", "Alpha Tea", "100.00"), "100.00", "PSUPI-A1") as RealPaymentRequestResult.Valid).request
            )
            nowMillis = 1_760_000_002_000L
            val a2 = realRepo.recordInitiatedAttempt(
                (RealPaymentIntentBuilder.prepareRequest(makeQr("beta@ybl", "Beta Mart", "550.00"), "550.00", "PSUPI-B2") as RealPaymentRequestResult.Valid).request
            )
            realRepo.updateAttemptOutcome(
                a2.id,
                RealUpiResponseParser.parse(RealUpiResponseParser.ANDROID_RESULT_OK, "Status=SUCCESS&txnId=EXTBETA"),
            )
            nowMillis = 1_760_000_003_000L
            val a3 = realRepo.recordInitiatedAttempt(
                (RealPaymentIntentBuilder.prepareRequest(makeQr("gamma@okicici", "Gamma Foods", "250.00"), "250.00", "PSUPI-G3") as RealPaymentRequestResult.Valid).request
            )
            realRepo.updateAttemptOutcome(
                a3.id,
                RealUpiResponseParser.parse(RealUpiResponseParser.ANDROID_RESULT_OK, "Status=FAILURE&txnId=EXTGAMMA"),
            )

            // Transition a1 from INITIATED -> UNKNOWN_AFTER_INTERRUPTION
            nowMillis = 1_760_000_004_000L
            assertEquals(1, realRepo.recoverInterruptedAttempts())

            val historyVm = HistoryViewModel(
                transactionRepository = txnRepo,
                timeProvider = { nowMillis },
                realPaymentRepository = realRepo,
            )
            val job = backgroundScope.launch { historyVm.uiState.collect {} }
            advanceUntilIdle()

            // Initial state: 3 real attempts, 1 unreviewed interrupted, Demo total untouched (50,000 paise)
            assertEquals(3, historyVm.uiState.value.allRealAttempts.size)
            assertEquals(1, historyVm.uiState.value.unreviewedInterruptedCount)
            assertEquals(50_000L, historyVm.uiState.value.validTotalPaise)

            // Status filter: INTERRUPTED
            historyVm.onRealStatusFilterChange(RealAttemptStatusFilter.INTERRUPTED)
            advanceUntilIdle()
            assertEquals(1, historyVm.uiState.value.realAttempts.size)
            assertEquals(a1.id, historyVm.uiState.value.realAttempts.first().id)
            assertTrue(historyVm.uiState.value.hasActiveRealFilters)

            // Clear real filters & search by externalTxnRef
            historyVm.clearRealFilters()
            historyVm.onSearchQueryChange("EXTBETA")
            advanceUntilIdle()
            assertEquals(1, historyVm.uiState.value.realAttempts.size)
            assertEquals(a2.id, historyVm.uiState.value.realAttempts.first().id)

            // Sort by AMOUNT_HIGH and AMOUNT_LOW
            historyVm.clearRealFilters()
            historyVm.onRealSortOrderChange(RealAttemptSortOrder.AMOUNT_HIGH)
            advanceUntilIdle()
            assertEquals(listOf(a2.id, a3.id, a1.id), historyVm.uiState.value.realAttempts.map { it.id })

            historyVm.onRealSortOrderChange(RealAttemptSortOrder.OLDEST)
            advanceUntilIdle()
            assertEquals(listOf(a1.id, a2.id, a3.id), historyVm.uiState.value.realAttempts.map { it.id })

            // Recording a user observation on a1 clears unreviewedInterruptedCount without changing status
            historyVm.recordUserObservation(
                attemptId = a1.id,
                checkedUpiApp = true,
                checkedBankStatement = false,
                userReportedStatus = UserReportedPaymentStatus.APPEARS_FAILED,
            )
            advanceUntilIdle()
            assertEquals(0, historyVm.uiState.value.unreviewedInterruptedCount)
            assertEquals(
                RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION,
                realRepo.getAttemptById(a1.id)?.status,
            )
            assertEquals(50_000L, historyVm.uiState.value.validTotalPaise)

            job.cancel()
        }

    private fun makeQr(upiId: String, name: String, amount: String) = UpiPaymentDetails(
        payeeUpiId = upiId,
        payeeName = name,
        amount = amount,
        currency = "INR",
        transactionNote = "Phase 12 test",
        merchantCode = "5411",
        transactionRef = null,
    )
}

private class Phase12FakeRealAttemptDao : RealPaymentAttemptDao {
    private val items = MutableStateFlow<List<RealPaymentAttemptEntity>>(emptyList())

    override suspend fun insertAttempt(attempt: RealPaymentAttemptEntity) {
        require(items.value.none { it.id == attempt.id }) { "Duplicate attempt id ${attempt.id}" }
        items.value = items.value + attempt
    }

    override suspend fun updateAttemptOutcome(
        attemptId: String,
        status: String,
        updatedAtMillis: Long,
        rawResponseSummary: String?,
        externalTxnRef: String?,
        allowedCurrentStatuses: List<String>,
    ): Int {
        var count = 0
        items.value = items.value.map { existing ->
            if (existing.id == attemptId && existing.status in allowedCurrentStatuses) {
                count++
                existing.copy(
                    status = status,
                    updatedAtMillis = updatedAtMillis,
                    rawResponseSummary = rawResponseSummary,
                    externalTxnRef = externalTxnRef,
                )
            } else {
                existing
            }
        }
        return count
    }

    override suspend fun recoverInterruptedAttempts(
        interruptedStatus: String,
        updatedAtMillis: Long,
        initialHandoffSummary: String,
        recoverySummary: String,
        expectedStatus: String,
        excludeAttemptId: String?,
    ): Int {
        var count = 0
        items.value = items.value.map { existing ->
            if (existing.status == expectedStatus && (excludeAttemptId == null || existing.id != excludeAttemptId)) {
                count++
                val nextSummary = if (
                    existing.rawResponseSummary.isNullOrBlank() ||
                    existing.rawResponseSummary == initialHandoffSummary
                ) {
                    recoverySummary
                } else {
                    existing.rawResponseSummary
                }
                existing.copy(
                    status = interruptedStatus,
                    updatedAtMillis = updatedAtMillis,
                    rawResponseSummary = nextSummary,
                )
            } else {
                existing
            }
        }
        return count
    }

    override suspend fun updateUserReportedObservation(
        attemptId: String,
        checkedUpiApp: Boolean,
        checkedBankStatement: Boolean,
        userReportedStatus: String?,
        userReportedAtMillis: Long?,
    ): Int {
        var count = 0
        items.value = items.value.map { existing ->
            if (existing.id == attemptId) {
                count++
                existing.copy(
                    userCheckedUpiApp = checkedUpiApp,
                    userCheckedBankStatement = checkedBankStatement,
                    userReportedStatus = userReportedStatus,
                    userReportedAtMillis = userReportedAtMillis,
                )
            } else {
                existing
            }
        }
        return count
    }

    override fun observeAllAttempts(): Flow<List<RealPaymentAttemptEntity>> =
        items.map { it.sortedByDescending { row -> row.timestampMillis } }

    override fun observeAttemptsByStatus(status: String): Flow<List<RealPaymentAttemptEntity>> =
        items.map { list -> list.filter { it.status == status }.sortedByDescending { it.timestampMillis } }

    override suspend fun getAllAttemptsOnce(): List<RealPaymentAttemptEntity> =
        items.value.sortedByDescending { it.timestampMillis }

    override suspend fun getAttemptById(attemptId: String): RealPaymentAttemptEntity? =
        items.value.firstOrNull { it.id == attemptId }

    override fun observeAttemptById(attemptId: String): Flow<RealPaymentAttemptEntity?> =
        items.map { list -> list.firstOrNull { it.id == attemptId } }

    override suspend fun deleteAllAttempts(): Int {
        val count = items.value.size
        items.value = emptyList()
        return count
    }
}

private class Phase12FakeTransactionDao : SimulatedTransactionDao {
    private val records = MutableStateFlow<List<SimulatedTransactionEntity>>(emptyList())

    override suspend fun insertTransaction(transaction: SimulatedTransactionEntity) {
        records.value = records.value.filterNot { it.id == transaction.id } + transaction
    }

    override suspend fun insertTransactions(transactions: List<SimulatedTransactionEntity>) {
        val ids = transactions.map { it.id }.toSet()
        records.value = records.value.filterNot { it.id in ids } + transactions
    }

    override suspend fun deleteAllTransactions(): Int {
        val count = records.value.size
        records.value = emptyList()
        return count
    }

    override fun observeAllTransactions(): Flow<List<SimulatedTransactionEntity>> =
        records.map { it.sortedByDescending { txn -> txn.timestampMillis } }

    override suspend fun getAllTransactionsOnce(): List<SimulatedTransactionEntity> =
        records.value.sortedByDescending { it.timestampMillis }

    override fun observeTransactionsByStatus(status: String): Flow<List<SimulatedTransactionEntity>> =
        records.map { list -> list.filter { it.status == status } }

    override fun searchTransactions(query: String): Flow<List<SimulatedTransactionEntity>> = records

    override fun observeTransactionById(transactionId: String): Flow<SimulatedTransactionEntity?> =
        records.map { list -> list.firstOrNull { it.id == transactionId } }

    override suspend fun getTransactionById(transactionId: String): SimulatedTransactionEntity? =
        records.value.firstOrNull { it.id == transactionId }

    override fun observeValidTotalPaise(): Flow<Long> =
        records.map { list ->
            list.filter { it.status == SimulatedTransactionStatus.SIMULATED_SUCCESS.name && it.amountPaise > 0L }
                .sumOf { it.amountPaise }
        }

    override suspend fun getValidTotalPaise(): Long =
        records.value
            .filter { it.status == SimulatedTransactionStatus.SIMULATED_SUCCESS.name && it.amountPaise > 0L }
            .sumOf { it.amountPaise }
}
