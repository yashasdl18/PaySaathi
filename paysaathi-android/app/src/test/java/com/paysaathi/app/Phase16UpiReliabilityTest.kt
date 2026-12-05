package com.paysaathi.app

import android.content.Intent
import com.paysaathi.app.data.local.RealPaymentAttemptDao
import com.paysaathi.app.data.local.RealPaymentAttemptEntity
import com.paysaathi.app.data.local.SimulatedTransactionDao
import com.paysaathi.app.data.local.SimulatedTransactionEntity
import com.paysaathi.app.data.repository.RealPaymentRepository
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.data.upi.UpiAppLaunchPreparation
import com.paysaathi.app.data.upi.UpiIntentLauncher
import com.paysaathi.app.domain.model.RealPaymentAttemptStatus
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.payment.AmountValidationResult
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.payment.RealPaymentIntentBuilder
import com.paysaathi.app.domain.payment.RealPaymentRequest
import com.paysaathi.app.domain.payment.RealPaymentRequestResult
import com.paysaathi.app.domain.payment.RealUpiResponseParser
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.upi.ManualUpiIdValidationResult
import com.paysaathi.app.domain.upi.ManualUpiPaymentValidator
import com.paysaathi.app.domain.upi.UpiParseResult
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.domain.upi.UpiQrParser
import com.paysaathi.app.ui.payment.PaymentViewModel
import com.paysaathi.app.ui.payment.RealPaymentStep
import com.paysaathi.app.ui.payment.RealPaymentViewModel
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class Phase16UpiReliabilityTest {

    private val testDispatcher = StandardTestDispatcher()
    private val baseTimeMillis = 1_770_000_000_000L

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // 1. UPI URI generation & 2. Special character encoding
    @Test
    fun upiUriGeneration_andSpecialCharacterEncoding_producesUniqueValidNonDuplicateQueryParams() {
        val details = UpiPaymentDetails(
            payeeUpiId = "chai+corner@okicici",
            payeeName = "Raju & Sons = Café?",
            amount = "199.50",
            currency = "INR",
            transactionNote = "Masala Chai 100% & Bun?",
            merchantCode = "5812",
            transactionRef = "REF-16_A",
        )

        val res1 = RealPaymentIntentBuilder.prepareRequest(details, "199.50", "") as RealPaymentRequestResult.Valid
        val res2 = RealPaymentIntentBuilder.prepareRequest(details, "199.50", "") as RealPaymentRequestResult.Valid

        // Blank paySathiRef generates unique non-colliding fallback references
        assertTrue(res1.request.paySathiRef.startsWith("PSUPI"))
        assertTrue(res2.request.paySathiRef.startsWith("PSUPI"))
        assertNotEquals(res1.request.paySathiRef, res2.request.paySathiRef)

        val uri = URI(res1.upiUriString)
        assertEquals("upi", uri.scheme)
        assertEquals("pay", uri.authority)
        assertFalse(res1.upiUriString.contains(" "))
        assertTrue(res1.upiUriString.contains("%20"))
        assertTrue(res1.upiUriString.contains("%26"))
        assertTrue(res1.upiUriString.contains("%3D"))
        assertTrue(res1.upiUriString.contains("%3F"))
        assertTrue(res1.upiUriString.contains("%25"))

        val pairs = uri.rawQuery.split("&").map {
            val idx = it.indexOf('=')
            URLDecoder.decode(it.substring(0, idx), StandardCharsets.UTF_8.name()) to
                URLDecoder.decode(it.substring(idx + 1), StandardCharsets.UTF_8.name())
        }
        val keys = pairs.map { it.first }
        assertEquals(keys.size, keys.toSet().size)
        val map = pairs.toMap()
        assertEquals("chai+corner@okicici", map["pa"])
        assertEquals("Raju & Sons = Café?", map["pn"])
        assertEquals("199.50", map["am"])
        assertEquals("INR", map["cu"])
        assertEquals("Masala Chai 100% & Bun?", map["tn"])
        assertEquals("5812", map["mc"])
        assertEquals("REF-16_A", map["tr"])
    }

    // 3. UPI ID validation
    @Test
    fun upiIdValidation_enforcesStrictFormattingAndRejectsSchemesOrUnsafeChars() {
        val trimmedValid = ManualUpiPaymentValidator.validateUpiId("  asha.kirana@okaxis  ")
        assertTrue(trimmedValid is ManualUpiIdValidationResult.Valid)
        assertEquals("asha.kirana@okaxis", (trimmedValid as ManualUpiIdValidationResult.Valid).upiId)

        val invalidInputs = listOf(
            "",
            "   ",
            "not_a_upi_id",
            "a@b",
            "user name@okaxis",
            "user..name@okaxis",
            "user@@okaxis",
            "https://evil.example/pay@okaxis",
            "upi://pay?pa=user@okaxis",
            "user<script>@okaxis",
            "user@okaxis?am=100",
        )
        invalidInputs.forEach { bad ->
            assertTrue(
                "Expected Invalid UPI ID for '$bad'",
                ManualUpiPaymentValidator.validateUpiId(bad) is ManualUpiIdValidationResult.Invalid,
            )
        }
    }

    // 4. Amount validation
    @Test
    fun amountValidation_acceptsValidInrAmounts_andRejectsInvalidNumbers() {
        val valid1 = PaymentAmountValidator.parseAndValidate(" 450 ")
        assertTrue(valid1 is AmountValidationResult.Valid)
        assertEquals(45_000L, (valid1 as AmountValidationResult.Valid).amountPaise)
        assertEquals("450.00", valid1.decimalString)

        val validMax = PaymentAmountValidator.parseAndValidate("100000.00")
        assertTrue(validMax is AmountValidationResult.Valid)

        listOf("", "   ", "0", "0.00", "-25", "12.345", "100000.01", "1,000", "1e2", "abc").forEach { bad ->
            assertTrue(
                "Expected Invalid amount for '$bad'",
                PaymentAmountValidator.parseAndValidate(bad) is AmountValidationResult.Invalid,
            )
        }
    }

    // 5. Missing optional parameters
    @Test
    fun intentBuilder_omitsBlankOrNullOptionalParametersCleanly() {
        val details = UpiPaymentDetails(
            payeeUpiId = "minimal@ybl",
            payeeName = null,
            amount = null,
            currency = "INR",
            transactionNote = "   ",
            merchantCode = "",
            transactionRef = null,
        )
        val valid = RealPaymentIntentBuilder.prepareRequest(
            details = details,
            amountInput = "99",
            paySathiRef = "PSUPI16MIN",
        ) as RealPaymentRequestResult.Valid

        assertNull(valid.request.payeeName)
        assertNull(valid.request.transactionNote)
        assertNull(valid.request.merchantCode)
        assertEquals("PSUPI16MIN", valid.request.transactionRef)

        val keys = RealPaymentIntentBuilder.buildOrderedQueryParameters(valid.request).map { it.first }
        assertEquals(listOf("pa", "tr", "am", "cu"), keys)
    }

    // 6. Invalid QR payloads & 7. Valid QR payloads
    @Test
    fun qrParser_validatesStandardUpiQrs_andRejectsInvalidMalformedAndConflictingPayloads() {
        val valid = UpiQrParser.parse(
            "upi://pay?pa=merchant@sbi&pn=Fresh%20Foods&am=320.50&cu=inr&tn=Lunch&tr=INV16"
        )
        assertTrue(valid is UpiParseResult.Valid)
        val details = (valid as UpiParseResult.Valid).details
        assertEquals("merchant@sbi", details.payeeUpiId)
        assertEquals("Fresh Foods", details.payeeName)
        assertEquals("320.50", details.amount)
        assertEquals("INR", details.currency)
        assertEquals("Lunch", details.transactionNote)
        assertEquals("INV16", details.transactionRef)

        val conflictingPa = UpiQrParser.parse(
            "upi://pay?pa=good@okaxis&pa=attacker@ybl&am=100&cu=INR"
        )
        assertTrue(conflictingPa is UpiParseResult.Invalid)

        val conflictingAmount = UpiQrParser.parse(
            "upi://pay?pa=good@okaxis&am=10&am=9999&cu=INR"
        )
        assertTrue(conflictingAmount is UpiParseResult.Invalid)

        listOf(
            "",
            "upi://",
            "upi://pay",
            "upi://pay?pn=NoPayee&am=50",
            "upi://pay?pa=bad..id@sbi&am=50",
            "upi://pay?pa=shop@sbi&am=-5",
            "upi://pay?pa=shop@sbi&am=1.999",
        ).forEach { invalid ->
            assertTrue("Expected Invalid QR for '$invalid'", UpiQrParser.parse(invalid) is UpiParseResult.Invalid)
        }

        listOf(
            "https://example.com/pay",
            "upi://collect?pa=shop@sbi&am=50",
            "WIFI:S:Cafe;T:WPA;P:12345;;",
        ).forEach { unsupported ->
            assertTrue(
                "Expected Unsupported QR for '$unsupported'",
                UpiQrParser.parse(unsupported) is UpiParseResult.Unsupported,
            )
        }
    }

    // 8. Duplicate payment prevention & 13. No compatible application installed
    @Test
    fun viewModel_preventsDuplicateLaunches_handlesNoAppAndLaunchException_andIgnoresDuplicateOutcomes() =
        runTest(testDispatcher) {
            val realDao = Phase16FakeRealAttemptDao()
            val seq = AtomicInteger(1)
            val realRepo = RealPaymentRepository(
                realAttemptDao = realDao,
                ioDispatcher = testDispatcher,
                timeProvider = { baseTimeMillis },
                idGenerator = { "P16_${seq.getAndIncrement()}" },
            )
            val txnRepo = TransactionRepository(Phase16FakeTransactionDao(), ioDispatcher = testDispatcher)
            val paymentVm = PaymentViewModel(txnRepo, simulationDelayMillis = 0L)

            val qr = UpiPaymentDetails(
                payeeUpiId = "bakery@okaxis",
                payeeName = "City Bakery",
                amount = "120.00",
                currency = "INR",
                transactionNote = "Bread",
                merchantCode = "5499",
                transactionRef = "ORD-16",
            )
            paymentVm.startFromScannedQr(qr)
            val draft = paymentVm.validateDraftForRealUpi()!!

            // Case A: No compatible UPI app installed
            val noAppVm = RealPaymentViewModel(
                realPaymentRepository = realRepo,
                upiIntentLauncher = object : UpiIntentLauncher {
                    override fun resolveCompatibleAppCount(): Int = 0
                    override fun prepareLaunch(request: RealPaymentRequest): UpiAppLaunchPreparation =
                        UpiAppLaunchPreparation.NoCompatibleApp("No compatible UPI app installed.")
                },
            )
            assertTrue(noAppVm.startFromValidatedDraft(draft))
            assertEquals(0, noAppVm.uiState.value.compatibleAppCount)
            var noAppLaunched = false
            noAppVm.initiateRealPayment { noAppLaunched = true }
            advanceUntilIdle()
            assertFalse(noAppLaunched)
            assertEquals(RealPaymentStep.PREVIEW, noAppVm.uiState.value.step)
            assertEquals("No compatible UPI app installed.", noAppVm.uiState.value.launchError)
            assertEquals(0, realRepo.getAllAttemptsOnce().size)

            // Case B: Double-tap launch protection & duplicate outcome suppression
            val launchCount = AtomicInteger(0)
            val readyVm = RealPaymentViewModel(
                realPaymentRepository = realRepo,
                upiIntentLauncher = object : UpiIntentLauncher {
                    override fun resolveCompatibleAppCount(): Int = 2
                    override fun prepareLaunch(request: RealPaymentRequest): UpiAppLaunchPreparation =
                        UpiAppLaunchPreparation.Ready(
                            chooserIntent = Intent("com.paysaathi.test.UPI_CHOOSER"),
                            uriString = RealPaymentIntentBuilder.buildUriString(request),
                            compatibleAppCount = 2,
                        )
                },
            )
            assertTrue(readyVm.startFromValidatedDraft(draft))

            readyVm.initiateRealPayment { launchCount.incrementAndGet() }
            readyVm.initiateRealPayment { launchCount.incrementAndGet() }
            advanceUntilIdle()

            assertEquals(1, launchCount.get())
            assertEquals(RealPaymentStep.AWAITING_APP_RETURN, readyVm.uiState.value.step)
            assertTrue(readyVm.uiState.value.hasLaunchedActiveRequest)
            assertEquals(1, realRepo.getAllAttemptsOnce().size)

            val successOutcome = RealUpiResponseParser.parse(
                resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
                responsePayload = "Status=SUCCESS&txnId=TXN_FIRST",
            )
            val duplicateFailureOutcome = RealUpiResponseParser.parse(
                resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
                responsePayload = "Status=FAILURE&txnId=TXN_SECOND",
            )
            readyVm.onUpiOutcomeReceived(successOutcome)
            advanceUntilIdle()
            readyVm.onUpiOutcomeReceived(duplicateFailureOutcome)
            advanceUntilIdle()

            assertEquals(RealPaymentStep.RESULT, readyVm.uiState.value.step)
            assertEquals(RealPaymentAttemptStatus.SUCCESS_UNVERIFIED, readyVm.uiState.value.activeAttempt?.status)
            assertEquals("TXN_FIRST", readyVm.uiState.value.activeAttempt?.externalTxnRef)
            assertEquals(0, txnRepo.getAllTransactionsOnce().size)

            // Case C: Activity launch exception records LAUNCH_FAILED cleanly
            val failingActivityVm = RealPaymentViewModel(
                realPaymentRepository = realRepo,
                upiIntentLauncher = object : UpiIntentLauncher {
                    override fun resolveCompatibleAppCount(): Int = 1
                    override fun prepareLaunch(request: RealPaymentRequest): UpiAppLaunchPreparation =
                        UpiAppLaunchPreparation.Ready(
                            chooserIntent = Intent("com.paysaathi.test.UPI_CHOOSER"),
                            uriString = RealPaymentIntentBuilder.buildUriString(request),
                            compatibleAppCount = 1,
                        )
                },
            )
            assertTrue(failingActivityVm.startFromValidatedDraft(draft))
            failingActivityVm.initiateRealPayment {
                failingActivityVm.onLaunchActivityException("No compatible UPI payment app is available.")
            }
            advanceUntilIdle()

            val latest = realRepo.getAllAttemptsOnce().first()
            assertEquals(RealPaymentAttemptStatus.LAUNCH_FAILED, latest.status)
            assertTrue(failingActivityVm.uiState.value.hasLaunchedActiveRequest)
        }

    // 9. Empty external response, 10. Malformed response, 11. Cancelled payment, 12. Unverified success-like response
    @Test
    fun responseParser_handlesEmptyMalformedCancelledAndUnverifiedSuccessResponses() {
        // Empty OK response
        val emptyOk = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
            responsePayload = "",
        )
        assertEquals(RealPaymentAttemptStatus.PENDING_UNVERIFIED, emptyOk.status)
        assertEquals("Pending / Unknown", emptyOk.headline)

        // Malformed response
        val malformed = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
            responsePayload = "%%ZZ&invalid_token_without_equals&pin=1234&otp=9999",
        )
        assertEquals(RealPaymentAttemptStatus.PENDING_UNVERIFIED, malformed.status)
        assertFalse(malformed.rawResponseSummary.orEmpty().contains("1234"))
        assertFalse(malformed.rawResponseSummary.orEmpty().contains("9999"))

        // Cancelled payments (both RESULT_CANCELED without extras and explicit Status=CANCELLED)
        val systemCanceled = RealUpiResponseParser.parse(
            resultCode = RealUpiResponseParser.ANDROID_RESULT_CANCELED,
            responsePayload = null,
        )
        assertEquals(RealPaymentAttemptStatus.USER_RETURNED_UNVERIFIED, systemCanceled.status)

        listOf("CANCELLED", "CANCELED", "USER_CANCELLED", "ABORTED").forEach { token ->
            val explicitCanceled = RealUpiResponseParser.parse(
                resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
                responsePayload = "Status=$token&txnRef=PSUPI_CANCEL",
            )
            assertEquals(
                "Expected USER_RETURNED_UNVERIFIED for token=$token",
                RealPaymentAttemptStatus.USER_RETURNED_UNVERIFIED,
                explicitCanceled.status,
            )
            assertEquals("Returned Without Confirmation", explicitCanceled.headline)
        }

        // Unverified success-like responses
        listOf("SUCCESS", "COMPLETED", "TXN_SUCCESS").forEach { token ->
            val successLike = RealUpiResponseParser.parse(
                resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
                responsePayload = "Status=$token&txnId=EXT16&responseCode=00",
            )
            assertEquals(RealPaymentAttemptStatus.SUCCESS_UNVERIFIED, successLike.status)
            assertEquals("Success Response (Unverified)", successLike.headline)
            assertTrue(successLike.explanation.contains("cannot independently verify bank settlement"))
        }
    }
}

private class Phase16FakeRealAttemptDao : RealPaymentAttemptDao {
    private val items = MutableStateFlow<List<RealPaymentAttemptEntity>>(emptyList())

    override suspend fun insertAttempt(attempt: RealPaymentAttemptEntity) {
        require(items.value.none { it.id == attempt.id }) { "Duplicate attempt id ${attempt.id}" }
        items.value = listOf(attempt) + items.value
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
    ): Int = 0

    override suspend fun updateUserReportedObservation(
        attemptId: String,
        checkedUpiApp: Boolean,
        checkedBankStatement: Boolean,
        userReportedStatus: String?,
        userReportedAtMillis: Long?,
    ): Int = 0

    override fun observeAllAttempts(): Flow<List<RealPaymentAttemptEntity>> = items

    override fun observeAttemptsByStatus(status: String): Flow<List<RealPaymentAttemptEntity>> =
        items.map { list -> list.filter { it.status == status } }

    override suspend fun getAllAttemptsOnce(): List<RealPaymentAttemptEntity> = items.value

    override suspend fun getAttemptById(attemptId: String): RealPaymentAttemptEntity? =
        items.value.firstOrNull { it.id == attemptId }

    override fun observeAttemptById(attemptId: String): Flow<RealPaymentAttemptEntity?> =
        items.map { list -> list.firstOrNull { it.id == attemptId } }

    override suspend fun deleteAllAttempts(): Int {
        val size = items.value.size
        items.value = emptyList()
        return size
    }
}

private class Phase16FakeTransactionDao : SimulatedTransactionDao {
    private val records = MutableStateFlow<List<SimulatedTransactionEntity>>(emptyList())

    override suspend fun insertTransaction(transaction: SimulatedTransactionEntity) {
        records.value = records.value + transaction
    }

    override suspend fun insertTransactions(transactions: List<SimulatedTransactionEntity>) {
        records.value = records.value + transactions
    }

    override suspend fun deleteAllTransactions(): Int = 0
    override fun observeAllTransactions(): Flow<List<SimulatedTransactionEntity>> = records
    override suspend fun getAllTransactionsOnce(): List<SimulatedTransactionEntity> = records.value
    override fun observeTransactionsByStatus(status: String): Flow<List<SimulatedTransactionEntity>> = records
    override fun searchTransactions(query: String): Flow<List<SimulatedTransactionEntity>> = records
    override fun observeTransactionById(transactionId: String): Flow<SimulatedTransactionEntity?> =
        records.map { it.firstOrNull { row -> row.id == transactionId } }
    override suspend fun getTransactionById(transactionId: String): SimulatedTransactionEntity? = null
    override fun observeValidTotalPaise(): Flow<Long> =
        records.map { list ->
            list.filter { it.status == SimulatedTransactionStatus.SIMULATED_SUCCESS.name }
                .sumOf { it.amountPaise }
        }
    override suspend fun getValidTotalPaise(): Long = 0L
}
