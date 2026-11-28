package com.paysaathi.app

import com.paysaathi.app.data.local.RealPaymentAttemptDao
import com.paysaathi.app.data.local.RealPaymentAttemptEntity
import com.paysaathi.app.data.local.SimulatedTransactionDao
import com.paysaathi.app.data.local.SimulatedTransactionEntity
import com.paysaathi.app.data.repository.RealPaymentRepository
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.data.upi.UpiAppLaunchPreparation
import com.paysaathi.app.data.upi.UpiIntentLauncher
import com.paysaathi.app.domain.model.RealPaymentAttempt
import com.paysaathi.app.domain.model.RealPaymentAttemptStatus
import com.paysaathi.app.domain.model.SimulatedPaymentRequest
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.payment.RealPaymentIntentBuilder
import com.paysaathi.app.domain.payment.RealPaymentRequest
import com.paysaathi.app.domain.payment.RealPaymentRequestResult
import com.paysaathi.app.domain.payment.RealPaymentValidationField
import com.paysaathi.app.domain.payment.RealUpiResponseParser
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.history.HistoryViewModel
import com.paysaathi.app.ui.payment.PaymentStep
import com.paysaathi.app.ui.payment.PaymentViewModel
import com.paysaathi.app.ui.payment.RealPaymentStep
import com.paysaathi.app.ui.payment.RealPaymentViewModel
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class Phase11RealUpiIntentTest {

    private val testDispatcher = StandardTestDispatcher()
    private val baseTimeMillis = 1_750_000_000_000L

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun intentBuilder_constructsSafeRfc3986UpiUri_withSpecialCharsProperlyEncoded() {
        val details = UpiPaymentDetails(
            payeeUpiId = "tea+shop@okaxis",
            payeeName = "A & B Tea = Stall? \n\t Fresh",
            amount = "150.50",
            currency = "INR",
            transactionNote = "Snacks & Chai=100% ?ref",
            merchantCode = "5411",
            transactionRef = "INV-2026_01",
        )

        val result = RealPaymentIntentBuilder.prepareRequest(
            details = details,
            amountInput = "150.50",
            paySathiRef = "PSUPI0001",
            safetyRiskLevel = QrRiskLevel.LOW_RISK_INDICATORS,
            safetyRiskScore = 0,
            safetyWarningSummary = null,
        )

        assertTrue(result is RealPaymentRequestResult.Valid)
        val valid = result as RealPaymentRequestResult.Valid
        val uri = URI(valid.upiUriString)
        assertEquals("upi", uri.scheme)
        assertEquals("pay", uri.authority)

        // Ensure strict RFC-3986 %20 encoding rather than '+' and proper escaping of &, =, ?, %
        assertFalse(valid.upiUriString.contains("Snacks & Chai"))
        assertTrue(valid.upiUriString.contains("%26"))
        assertTrue(valid.upiUriString.contains("%3D"))
        assertTrue(valid.upiUriString.contains("%3F"))
        assertTrue(valid.upiUriString.contains("%20"))
        assertTrue(valid.upiUriString.contains("pa=tea%2Bshop%40okaxis"))
        assertFalse(valid.upiUriString.contains("pin="))
        assertFalse(valid.upiUriString.contains("otp="))
        assertFalse(valid.upiUriString.contains("password="))

        // Decode individual query params and confirm exact sanitized round-trip
        val decodedParams = uri.rawQuery.split("&").associate { pair ->
            val parts = pair.split("=", limit = 2)
            URLDecoder.decode(parts[0], StandardCharsets.UTF_8.name()) to
                URLDecoder.decode(parts[1], StandardCharsets.UTF_8.name())
        }
        assertEquals("tea+shop@okaxis", decodedParams["pa"])
        assertEquals("A & B Tea = Stall? Fresh", decodedParams["pn"])
        assertEquals("150.50", decodedParams["am"])
        assertEquals("INR", decodedParams["cu"])
        assertEquals("Snacks & Chai=100% ?ref", decodedParams["tn"])
        assertEquals("5411", decodedParams["mc"])
        assertEquals("INV-2026_01", decodedParams["tr"])
    }

    @Test
    fun intentBuilder_rejectsInvalidUpiIds_currencies_andAmounts_andOmitsBlankOptionalFields() {
        val invalidUpi = RealPaymentIntentBuilder.prepareRequest(
            details = UpiPaymentDetails(
                payeeUpiId = "bad..id@bank",
                payeeName = "Shop",
                amount = "50.00",
                currency = "INR",
                transactionNote = null,
                merchantCode = null,
                transactionRef = null,
            ),
            amountInput = "50.00",
            paySathiRef = "PSUPI01",
        )
        assertTrue(invalidUpi is RealPaymentRequestResult.Invalid)
        assertEquals(RealPaymentValidationField.UPI_ID, (invalidUpi as RealPaymentRequestResult.Invalid).field)

        val nonInr = RealPaymentIntentBuilder.prepareRequest(
            details = UpiPaymentDetails(
                payeeUpiId = "shop@okaxis",
                payeeName = "Shop",
                amount = "50.00",
                currency = "USD",
                transactionNote = null,
                merchantCode = null,
                transactionRef = null,
            ),
            amountInput = "50.00",
            paySathiRef = "PSUPI02",
        )
        assertTrue(nonInr is RealPaymentRequestResult.Invalid)
        assertEquals(RealPaymentValidationField.CURRENCY, (nonInr as RealPaymentRequestResult.Invalid).field)

        listOf("", "0", "-10", "12.345", "100000.01", "abc").forEach { badAmount ->
            val badResult = RealPaymentIntentBuilder.prepareRequest(
                details = UpiPaymentDetails(
                    payeeUpiId = "shop@okaxis",
                    payeeName = "Shop",
                    amount = badAmount,
                    currency = "INR",
                    transactionNote = null,
                    merchantCode = null,
                    transactionRef = null,
                ),
                amountInput = badAmount,
                paySathiRef = "PSUPI03",
            )
            assertTrue("Expected Invalid for amount '$badAmount'", badResult is RealPaymentRequestResult.Invalid)
            assertEquals(RealPaymentValidationField.AMOUNT, (badResult as RealPaymentRequestResult.Invalid).field)
        }

        // Blank optional fields must be omitted cleanly and fallback tr uses paySathiRef
        val minimalValid = RealPaymentIntentBuilder.prepareRequest(
            details = UpiPaymentDetails(
                payeeUpiId = "shop@okaxis",
                payeeName = "   \t\n  ",
                amount = null,
                currency = "inr",
                transactionNote = "   ",
                merchantCode = "INVALID_MC",
                transactionRef = "unsafe/ref*?",
            ),
            amountInput = "250",
            paySathiRef = "PSUPI777",
        ) as RealPaymentRequestResult.Valid

        assertNull(minimalValid.request.payeeName)
        assertNull(minimalValid.request.transactionNote)
        assertNull(minimalValid.request.merchantCode)
        assertEquals("PSUPI777", minimalValid.request.transactionRef)
        assertEquals("250.00", minimalValid.request.amountDecimalString)
        assertFalse(minimalValid.upiUriString.contains("pn="))
        assertFalse(minimalValid.upiUriString.contains("tn="))
        assertFalse(minimalValid.upiUriString.contains("mc="))
        assertTrue(minimalValid.upiUriString.contains("tr=PSUPI777"))
    }

    @Test
    fun responseParser_parsesAllOutcomesConservatively_andNeverFalselyMarksSuccess() {
        val successOutcome = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
            responsePayload = "txnId=UPI12345&responseCode=00&Status=SUCCESS&txnRef=PSUPI1",
        )
        assertEquals(RealPaymentAttemptStatus.SUCCESS_UNVERIFIED, successOutcome.status)
        assertEquals("Success Response (Unverified)", successOutcome.headline)
        assertEquals("UPI12345", successOutcome.externalTxnRef)
        assertTrue(successOutcome.explanation.contains("cannot independently verify bank settlement"))

        val failedOutcome = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
            responsePayload = "Status=FAILURE&responseCode=ZA&txnRef=PSUPI2",
        )
        assertEquals(RealPaymentAttemptStatus.FAILED_UNVERIFIED, failedOutcome.status)

        val submittedOutcome = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
            responsePayload = "Status=SUBMITTED&txnId=UPI999",
        )
        assertEquals(RealPaymentAttemptStatus.PENDING_UNVERIFIED, submittedOutcome.status)
        assertTrue(submittedOutcome.explanation.contains("Do not automatically retry"))

        val canceledEmpty = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_CANCELED,
            responsePayload = null,
        )
        assertEquals(RealPaymentAttemptStatus.USER_RETURNED_UNVERIFIED, canceledEmpty.status)
        assertEquals("Returned Without Confirmation", canceledEmpty.headline)

        val malformedPayload = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
            responsePayload = "garbage_without_status_key&&==",
        )
        assertEquals(RealPaymentAttemptStatus.PENDING_UNVERIFIED, malformedPayload.status)
        assertEquals("Pending / Unknown", malformedPayload.headline)
    }

    @Test
    fun paymentViewModel_validateDraftForRealUpi_blocksHighRiskUntilAcknowledged_andResetsOnAmountEdit() =
        runTest(testDispatcher) {
            val txnDao = Phase11FakeTransactionDao()
            val txnRepo = TransactionRepository(txnDao, ioDispatcher = testDispatcher, timeProvider = { baseTimeMillis })
            val paymentVm = PaymentViewModel(txnRepo, simulationDelayMillis = 0L)

            val suspiciousQr = UpiPaymentDetails(
                payeeUpiId = "helpdesk.refund@upi",
                payeeName = "Bank Customer Support",
                amount = null,
                currency = "INR",
                transactionNote = "Urgent OTP KYC refund fee",
                merchantCode = null,
                transactionRef = null,
            )
            paymentVm.startFromScannedQr(suspiciousQr)
            paymentVm.onAmountInputChanged("1500.00")

            assertNull(paymentVm.validateDraftForRealUpi())
            assertNotNull(paymentVm.uiState.value.draft?.acknowledgmentError)
            assertEquals(PaymentStep.PREVIEW, paymentVm.uiState.value.step)

            paymentVm.setHighRiskAcknowledged(true)
            assertNotNull(paymentVm.validateDraftForRealUpi())
            // Must remain in preview without entering simulated demo confirmation
            assertEquals(PaymentStep.PREVIEW, paymentVm.uiState.value.step)

            // Editing amount invalidates prior acknowledgment
            paymentVm.onAmountInputChanged("2500.00")
            assertFalse(paymentVm.uiState.value.draft?.highRiskAcknowledged == true)
            assertNull(paymentVm.validateDraftForRealUpi())

            paymentVm.setHighRiskAcknowledged(true)
            val revalidatedDraft = paymentVm.validateDraftForRealUpi()
            assertNotNull(revalidatedDraft)
            assertEquals(250_000L, revalidatedDraft?.validatedAmountPaise)

            // Non-INR QR must be rejected cleanly
            paymentVm.startFromScannedQr(
                UpiPaymentDetails(
                    payeeUpiId = "merchant@okaxis",
                    payeeName = "Merchant",
                    amount = "100.00",
                    currency = "USD",
                    transactionNote = null,
                    merchantCode = null,
                    transactionRef = null,
                )
            )
            assertNull(paymentVm.validateDraftForRealUpi())
            assertTrue(paymentVm.uiState.value.draft?.draftError?.contains("INR") == true)
        }

    @Test
    fun realPaymentRepositoryAndViewModel_handleNoCompatibleApp_singleOutcomeUpdate_andSeparateLedger() =
        runTest(testDispatcher) {
            val realDao = Phase11FakeRealAttemptDao()
            val realRepo = RealPaymentRepository(
                realAttemptDao = realDao,
                ioDispatcher = testDispatcher,
                timeProvider = { baseTimeMillis },
                idGenerator = { "REALTEST1" },
            )
            val txnDao = Phase11FakeTransactionDao()
            val txnRepo = TransactionRepository(txnDao, ioDispatcher = testDispatcher, timeProvider = { baseTimeMillis })
            val paymentVm = PaymentViewModel(txnRepo, simulationDelayMillis = 0L)

            // 1. Missing UPI app launcher returns graceful error without writing fake attempts
            val missingAppLauncher = object : UpiIntentLauncher {
                override fun resolveCompatibleAppCount(): Int = 0
                override fun prepareLaunch(request: RealPaymentRequest): UpiAppLaunchPreparation =
                    UpiAppLaunchPreparation.NoCompatibleApp("No compatible UPI payment app is installed on this device.")
            }
            val realVm = RealPaymentViewModel(realRepo, missingAppLauncher)
            val lowRiskQr = UpiPaymentDetails(
                payeeUpiId = "shanti@okaxis",
                payeeName = "Shanti Store",
                amount = "250.00",
                currency = "INR",
                transactionNote = "Groceries",
                merchantCode = "5411",
                transactionRef = "INV-11",
            )
            paymentVm.startFromScannedQr(lowRiskQr)
            val draft = paymentVm.validateDraftForRealUpi()!!
            assertTrue(realVm.startFromValidatedDraft(draft))
            assertEquals(RealPaymentStep.PREVIEW, realVm.uiState.value.step)
            assertEquals(0, realVm.uiState.value.compatibleAppCount)

            var launchedCalled = false
            realVm.initiateRealPayment { launchedCalled = true }
            advanceUntilIdle()

            assertFalse(launchedCalled)
            assertFalse(realVm.uiState.value.isLaunching)
            assertEquals(RealPaymentStep.PREVIEW, realVm.uiState.value.step)
            assertTrue(realVm.uiState.value.launchError?.contains("No compatible UPI payment app") == true)
            assertEquals(0, realRepo.getAllAttemptsOnce().size)

            // 2. Repository records initiation and updates that single row on return (no duplicates)
            val validReq = (RealPaymentIntentBuilder.prepareRequest(lowRiskQr, "250.00", "PSUPI11") as RealPaymentRequestResult.Valid).request
            val initiated = realRepo.recordInitiatedAttempt(validReq, initialSummary = "Handed off")
            assertEquals(RealPaymentAttemptStatus.INITIATED, initiated.status)
            assertFalse(initiated.isDemo)
            assertEquals("UPI_INTENT", initiated.paymentMethod)

            val outcome = RealUpiResponseParser.parse(
                resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
                responsePayload = "Status=SUCCESS&txnId=EXT987",
            )
            val updated = realRepo.updateAttemptOutcome(initiated.id, outcome)
            assertNotNull(updated)
            assertEquals(RealPaymentAttemptStatus.SUCCESS_UNVERIFIED, updated?.status)
            assertEquals("EXT987", updated?.externalTxnRef)
            assertEquals(1, realRepo.getAllAttemptsOnce().size)

            // 3. Simulated demo ledger & totals remain completely unaffected by real UPI attempts
            val demoTxn = txnRepo.simulateAndRecordPayment(
                request = SimulatedPaymentRequest(
                    recipientName = "Demo Cafe",
                    recipientUpiId = "cafe@ybl",
                    amountPaise = 10_000L,
                    safetyRiskLevel = QrRiskLevel.LOW_RISK_INDICATORS,
                    safetyRiskScore = 0,
                ),
                processingDelayMillis = 0L,
            )
            assertEquals(SimulatedTransactionStatus.SIMULATED_SUCCESS, demoTxn.status)

            val historyVm = HistoryViewModel(
                transactionRepository = txnRepo,
                timeProvider = { baseTimeMillis },
                realPaymentRepository = realRepo,
            )
            val collectJob = backgroundScope.launch { historyVm.uiState.collect {} }
            advanceUntilIdle()

            val historyState = historyVm.uiState.value
            assertEquals(1, historyState.totalTransactionCount)
            assertEquals(10_000L, historyState.validTotalPaise)
            assertEquals(1, historyState.allRealAttempts.size)
            assertEquals(initiated.id, historyState.allRealAttempts.first().id)

            // Clearing demo transactions must not delete real UPI initiation logs
            txnRepo.clearAllTransactions()
            advanceUntilIdle()
            assertEquals(0, historyVm.uiState.value.totalTransactionCount)
            assertEquals(1, historyVm.uiState.value.allRealAttempts.size)

            // Clearing real attempts leaves demo ledger intact
            realRepo.clearAllAttempts()
            advanceUntilIdle()
            assertEquals(0, historyVm.uiState.value.allRealAttempts.size)
            collectJob.cancel()
        }
}

private class Phase11FakeRealAttemptDao : RealPaymentAttemptDao {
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

private class Phase11FakeTransactionDao : SimulatedTransactionDao {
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
