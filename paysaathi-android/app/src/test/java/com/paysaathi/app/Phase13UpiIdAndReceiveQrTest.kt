package com.paysaathi.app

import com.paysaathi.app.data.local.RealPaymentAttemptDao
import com.paysaathi.app.data.local.RealPaymentAttemptEntity
import com.paysaathi.app.data.local.SettingsStorage
import com.paysaathi.app.data.local.SimulatedTransactionDao
import com.paysaathi.app.data.local.SimulatedTransactionEntity
import com.paysaathi.app.data.repository.RealPaymentRepository
import com.paysaathi.app.data.upi.UpiAppLaunchPreparation
import com.paysaathi.app.data.upi.UpiIntentLauncher
import com.paysaathi.app.domain.model.AppSettings
import com.paysaathi.app.domain.model.RealPaymentAttemptStatus
import com.paysaathi.app.domain.model.TextScaleMode
import com.paysaathi.app.domain.model.ThemeMode
import com.paysaathi.app.domain.payment.RealPaymentIntentBuilder
import com.paysaathi.app.domain.payment.RealPaymentRequest
import com.paysaathi.app.domain.payment.RealUpiResponseParser
import com.paysaathi.app.domain.qr.QrCodeGenerationResult
import com.paysaathi.app.domain.qr.QrCodeGenerator
import com.paysaathi.app.domain.qr.QrCodeMatrix
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.safety.QrSafetyAnalyzer
import com.paysaathi.app.domain.upi.ManualPaymentInputResult
import com.paysaathi.app.domain.upi.ManualUpiIdValidationResult
import com.paysaathi.app.domain.upi.ManualUpiPaymentValidator
import com.paysaathi.app.domain.upi.PersonalUpiProfileResult
import com.paysaathi.app.domain.upi.PersonalUpiQrBuildResult
import com.paysaathi.app.domain.upi.PersonalUpiQrBuilder
import com.paysaathi.app.domain.upi.UpiParseResult
import com.paysaathi.app.domain.upi.UpiQrParser
import com.paysaathi.app.ui.payment.DraftSafetySignature
import com.paysaathi.app.ui.payment.PaymentDraft
import com.paysaathi.app.ui.payment.RealPaymentStep
import com.paysaathi.app.ui.payment.RealPaymentViewModel
import com.paysaathi.app.ui.settings.SettingsViewModel
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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
class Phase13UpiIdAndReceiveQrTest {

    private val testDispatcher = StandardTestDispatcher()
    private val baseTimeMillis = 1_760_000_000_000L

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun manualUpiIdValidator_trimsValidIds_andRejectsMalformedOrUriSchemes() {
        val validTrimmed = ManualUpiPaymentValidator.validateUpiId("  asha.patil_99@okaxis  ")
        assertTrue(validTrimmed is ManualUpiIdValidationResult.Valid)
        assertEquals("asha.patil_99@okaxis", (validTrimmed as ManualUpiIdValidationResult.Valid).upiId)

        val validNumeric = ManualUpiPaymentValidator.validateUpiId("9876543210@ybl")
        assertTrue(validNumeric is ManualUpiIdValidationResult.Valid)

        val invalidSamples = listOf(
            "",
            "   ",
            "asha @okaxis",
            "asha@ok axis",
            "asha.okaxis",
            "a@okaxis",
            "asha@a",
            "asha@ok@axis",
            "asha..patil@okaxis",
            "upi://pay?pa=asha@okaxis",
            "https://evil.example/asha@okaxis",
            "http://asha@okaxis",
            "intent://asha@okaxis",
            "asha@okaxis?am=100",
            "asha@okaxis&cu=INR",
            "asha<script>@okaxis",
            "asha\n@okaxis",
        )
        invalidSamples.forEach { sample ->
            val result = ManualUpiPaymentValidator.validateUpiId(sample)
            assertTrue(
                "Expected '$sample' to be rejected as Invalid",
                result is ManualUpiIdValidationResult.Invalid,
            )
        }
    }

    @Test
    fun manualPaymentInputValidator_validatesAmount_optionalFields_andRejectsUnsafeChars() {
        val valid = ManualUpiPaymentValidator.validateManualPaymentInput(
            rawUpiId = "  kiran.store@okicici  ",
            rawRecipientName = "  Kiran   General Store ",
            rawAmount = "250.5",
            rawNote = "  Milk and bread  ",
        )
        assertTrue(valid is ManualPaymentInputResult.Valid)
        val ok = valid as ManualPaymentInputResult.Valid
        assertEquals("kiran.store@okicici", ok.details.payeeUpiId)
        assertEquals("Kiran General Store", ok.details.payeeName)
        assertEquals("INR", ok.details.currency)
        assertEquals(25_050L, ok.amountPaise)
        assertEquals("250.50", ok.amountDecimalString)
        assertEquals("Milk and bread", ok.details.transactionNote)
        assertNull(ok.details.amount)

        listOf("", "0", "-50", "10.123", "100000.01", "ten").forEach { badAmt ->
            val bad = ManualUpiPaymentValidator.validateManualPaymentInput(
                rawUpiId = "kiran@okicici",
                rawRecipientName = "Kiran",
                rawAmount = badAmt,
                rawNote = "Test",
            )
            assertTrue("Expected invalid amount for '$badAmt'", bad is ManualPaymentInputResult.Invalid)
            assertNotNull((bad as ManualPaymentInputResult.Invalid).amountError)
        }

        val uriInName = ManualUpiPaymentValidator.validateManualPaymentInput(
            rawUpiId = "kiran@okicici",
            rawRecipientName = "https://phishing.site",
            rawAmount = "100",
            rawNote = "Dinner",
        )
        assertTrue(uriInName is ManualPaymentInputResult.Invalid)
        assertNotNull((uriInName as ManualPaymentInputResult.Invalid).recipientNameError)

        val htmlInNote = ManualUpiPaymentValidator.validateManualPaymentInput(
            rawUpiId = "kiran@okicici",
            rawRecipientName = "Kiran",
            rawAmount = "100",
            rawNote = "<script>alert(1)</script>",
        )
        assertTrue(htmlInNote is ManualPaymentInputResult.Invalid)
        assertNotNull((htmlInNote as ManualPaymentInputResult.Invalid).noteError)
    }

    @Test
    fun manualUpiPayment_reusesRealPaymentPipeline_andIsolatesDemoLedger() = runTest(testDispatcher) {
        val realDao = Phase13FakeRealAttemptDao()
        val demoDao = Phase13FakeSimulatedDao()
        val realRepo = RealPaymentRepository(
            realAttemptDao = realDao,
            ioDispatcher = testDispatcher,
            timeProvider = { baseTimeMillis },
            idGenerator = { "MAN001" },
        )
        val launcher = Phase13FakeUpiIntentLauncher()
        val realVm = RealPaymentViewModel(realRepo, launcher)

        val validated = ManualUpiPaymentValidator.validateManualPaymentInput(
            rawUpiId = "ramesh.tea@okhdfcbank",
            rawRecipientName = "Ramesh Tea",
            rawAmount = "85",
            rawNote = "Tea and snacks",
        ) as ManualPaymentInputResult.Valid

        val safety = QrSafetyAnalyzer.analyze(
            details = validated.details,
            enteredAmountPaise = validated.amountPaise,
        )
        val draft = PaymentDraft(
            qrDetails = validated.details,
            hasFixedQrAmount = false,
            amountInput = validated.amountDecimalString,
            validatedAmountPaise = validated.amountPaise,
            safetyResult = safety,
        )

        assertTrue(realVm.startFromValidatedDraft(draft))
        assertEquals(RealPaymentStep.PREVIEW, realVm.uiState.value.step)
        val request = realVm.uiState.value.request!!
        assertEquals("ramesh.tea@okhdfcbank", request.payeeUpiId)
        assertEquals("Ramesh Tea", request.payeeName)
        assertEquals(8_500L, request.amountPaise)
        assertTrue(realVm.uiState.value.upiUriString!!.contains("pa=ramesh.tea%40okhdfcbank"))
        assertTrue(realVm.uiState.value.upiUriString!!.contains("tn=Tea%20and%20snacks"))

        var launchCount = 0
        realVm.initiateRealPayment { launchCount += 1 }
        realVm.initiateRealPayment { launchCount += 1 } // duplicate lock
        advanceUntilIdle()

        assertEquals(1, launchCount)
        assertEquals(1, launcher.launchCallCount)
        assertEquals(RealPaymentStep.AWAITING_APP_RETURN, realVm.uiState.value.step)
        assertEquals(1, realDao.attempts.value.size)
        assertFalse(realDao.attempts.value.first().isDemo)

        realVm.onUpiOutcomeReceived(
            RealUpiResponseParser.parse(
                resultCode = RealUpiResponseParser.ANDROID_RESULT_OK,
                responsePayload = "Status=SUCCESS&txnId=TXN7890",
            )
        )
        advanceUntilIdle()

        assertEquals(RealPaymentStep.RESULT, realVm.uiState.value.step)
        assertEquals(RealPaymentAttemptStatus.SUCCESS_UNVERIFIED, realVm.uiState.value.activeAttempt?.status)
        assertEquals(0, demoDao.items.value.size)
        assertEquals(0L, demoDao.getValidTotalPaise())
    }

    @Test
    fun manualUpiHighRiskPayment_cannotBypassHighRiskAcknowledgment() = runTest(testDispatcher) {
        val realDao = Phase13FakeRealAttemptDao()
        val realRepo = RealPaymentRepository(realDao, ioDispatcher = testDispatcher)
        val realVm = RealPaymentViewModel(realRepo, Phase13FakeUpiIntentLauncher())

        val suspicious = ManualUpiPaymentValidator.validateManualPaymentInput(
            rawUpiId = "helpdesk.refund@upi",
            rawRecipientName = "Bank Customer Support",
            rawAmount = "65000",
            rawNote = "Urgent OTP KYC refund fee",
        ) as ManualPaymentInputResult.Valid

        val safety = QrSafetyAnalyzer.analyze(
            details = suspicious.details,
            enteredAmountPaise = suspicious.amountPaise,
        )
        assertEquals(QrRiskLevel.HIGH_RISK, safety.riskLevel)

        // Unacknowledged HIGH_RISK draft must be blocked in RealPaymentViewModel
        val unackedDraft = PaymentDraft(
            qrDetails = suspicious.details,
            hasFixedQrAmount = false,
            amountInput = suspicious.amountDecimalString,
            validatedAmountPaise = suspicious.amountPaise,
            safetyResult = safety,
            highRiskAcknowledged = false,
        )
        assertFalse(realVm.startFromValidatedDraft(unackedDraft))

        // Properly bound signature unlocks review
        val ackedDraft = unackedDraft.copy(
            highRiskAcknowledged = true,
            acknowledgedSignature = DraftSafetySignature(
                payeeUpiId = suspicious.details.payeeUpiId,
                payeeName = suspicious.details.payeeName,
                transactionNote = suspicious.details.transactionNote,
                currency = "INR",
                amountPaise = suspicious.amountPaise,
                riskLevel = safety.riskLevel,
                riskScore = safety.riskScore,
            ),
        )
        assertTrue(realVm.startFromValidatedDraft(ackedDraft))
        assertEquals(RealPaymentStep.PREVIEW, realVm.uiState.value.step)
    }

    @Test
    fun personalUpiProfile_savesUpdatesDeletes_viaSettingsViewModel() = runTest(testDispatcher) {
        val storage = Phase13InMemorySettingsStorage()
        val settingsVm = SettingsViewModel(storage)

        var saveResult: PersonalUpiProfileResult? = null
        settingsVm.savePersonalUpiDetails("  meera.upi@okaxis ", "  Meera Sharma  ") {
            saveResult = it
        }
        advanceUntilIdle()

        assertTrue(saveResult is PersonalUpiProfileResult.Valid)
        val saved = storage.getSettings()
        assertTrue(saved.hasPersonalUpiDetails)
        assertEquals("meera.upi@okaxis", saved.personalUpiId)
        assertEquals("Meera Sharma", saved.personalDisplayName)

        // Invalid input must not overwrite saved personal UPI ID
        var badResult: PersonalUpiProfileResult? = null
        settingsVm.savePersonalUpiDetails("http://bad-link", "Evil") {
            badResult = it
        }
        advanceUntilIdle()
        assertTrue(badResult is PersonalUpiProfileResult.Invalid)
        assertEquals("meera.upi@okaxis", storage.getSettings().personalUpiId)

        // Update personal details
        settingsVm.savePersonalUpiDetails("meera@ybl", "Meera S.")
        advanceUntilIdle()
        assertEquals("meera@ybl", storage.getSettings().personalUpiId)
        assertEquals("Meera S.", storage.getSettings().personalDisplayName)

        // Remove personal details
        settingsVm.clearPersonalUpiDetails()
        advanceUntilIdle()
        assertFalse(storage.getSettings().hasPersonalUpiDetails)
        assertEquals("", storage.getSettings().personalUpiId)
        assertEquals("", storage.getSettings().personalDisplayName)

        // Reset defaults keeps AppSettings() contract intact
        settingsVm.resetDefaults()
        advanceUntilIdle()
        assertEquals(AppSettings(), storage.getSettings())
    }

    @Test
    fun personalUpiQrBuilder_generatesAmountFreeAndOptionalAmountUris_andRoundTripsParser() {
        val openAmountQr = PersonalUpiQrBuilder.buildReceivePaymentUri(
            personalUpiId = "meera.sharma@okaxis",
            personalDisplayName = "Meera Sharma",
            optionalAmountInput = "",
            optionalNoteInput = "",
        )
        assertTrue(openAmountQr is PersonalUpiQrBuildResult.Valid)
        val openValid = openAmountQr as PersonalUpiQrBuildResult.Valid
        assertFalse(openValid.isFixedAmount)
        assertNull(openValid.amountDecimalString)
        assertFalse(openValid.upiUriString.contains("am="))
        assertFalse(openValid.upiUriString.contains("tn="))
        assertTrue(openValid.upiUriString.contains("pn=Meera%20Sharma"))
        assertTrue(openValid.upiUriString.contains("cu=INR"))

        val parsedOpen = UpiQrParser.parse(openValid.upiUriString)
        assertTrue(parsedOpen is UpiParseResult.Valid)
        val openDetails = (parsedOpen as UpiParseResult.Valid).details
        assertEquals("meera.sharma@okaxis", openDetails.payeeUpiId)
        assertEquals("Meera Sharma", openDetails.payeeName)
        assertNull(openDetails.amount)
        assertEquals("INR", openDetails.currency)

        // With optional requested amount + note
        val fixedAmountQr = PersonalUpiQrBuilder.buildReceivePaymentUri(
            personalUpiId = "meera.sharma@okaxis",
            personalDisplayName = "Meera & Family",
            optionalAmountInput = "499.5",
            optionalNoteInput = "Lunch Split",
        ) as PersonalUpiQrBuildResult.Valid
        assertTrue(fixedAmountQr.isFixedAmount)
        assertEquals("499.50", fixedAmountQr.amountDecimalString)
        assertEquals(49_950L, fixedAmountQr.amountPaise)
        assertFalse(fixedAmountQr.upiUriString.contains("+"))

        val uri = URI(fixedAmountQr.upiUriString)
        val params = uri.rawQuery.split("&").associate { pair ->
            val parts = pair.split("=", limit = 2)
            URLDecoder.decode(parts[0], StandardCharsets.UTF_8.name()) to
                URLDecoder.decode(parts[1], StandardCharsets.UTF_8.name())
        }
        assertEquals("499.50", params["am"])
        assertEquals("Lunch Split", params["tn"])
        assertEquals("INR", params["cu"])

        val parsedFixed = UpiQrParser.parse(fixedAmountQr.upiUriString)
        assertTrue(parsedFixed is UpiParseResult.Valid)
        assertEquals("499.50", (parsedFixed as UpiParseResult.Valid).details.amount)

        // Invalid optional amounts rejected cleanly
        listOf("0", "-10", "1.234", "100000.01", "abc").forEach { bad ->
            val invalid = PersonalUpiQrBuilder.buildReceivePaymentUri(
                personalUpiId = "meera@okaxis",
                personalDisplayName = "Meera",
                optionalAmountInput = bad,
            )
            assertTrue("Expected Invalid QR for amount '$bad'", invalid is PersonalUpiQrBuildResult.Invalid)
        }
    }

    @Test
    fun offlineQrCodeGenerator_producesValidIsoMatrices_andHandlesErrorBounds() {
        val openUri = (
            PersonalUpiQrBuilder.buildReceivePaymentUri(
                personalUpiId = "meera@okaxis",
                personalDisplayName = "Meera Sharma",
            ) as PersonalUpiQrBuildResult.Valid
            ).upiUriString

        val gen1 = QrCodeGenerator.generate(openUri)
        val gen2 = QrCodeGenerator.generate(openUri)
        assertTrue(gen1 is QrCodeGenerationResult.Success)
        val success1 = gen1 as QrCodeGenerationResult.Success
        val success2 = gen2 as QrCodeGenerationResult.Success
        assertEquals(success1.matrix, success2.matrix)
        assertTrue(success1.matrix.size >= 21)
        assertEquals(success1.matrix.size * success1.matrix.size, success1.matrix.modules.size)
        assertFinderPatternsPresent(success1.matrix)
        assertTrue(success1.matrix[8, success1.matrix.size - 8]) // ISO dark module

        // Longer URI spanning Version >= 7 (tests alignment patterns & version info blocks)
        val longUri = (
            PersonalUpiQrBuilder.buildReceivePaymentUri(
                personalUpiId = "meera.sharma.payments@okicicibank",
                personalDisplayName = "Meera Sharma Educational Tuition Center",
                optionalAmountInput = "12500.75",
                optionalNoteInput = "Monthly classes fee and study materials",
            ) as PersonalUpiQrBuildResult.Valid
            ).upiUriString
        val longGen = QrCodeGenerator.generate(longUri)
        assertTrue(longGen is QrCodeGenerationResult.Success)
        val longSuccess = longGen as QrCodeGenerationResult.Success
        assertTrue(longSuccess.version >= 7)
        assertFinderPatternsPresent(longSuccess.matrix)

        // Error bounds
        assertTrue(QrCodeGenerator.generate("") is QrCodeGenerationResult.Error)
        assertTrue(
            QrCodeGenerator.generate("A".repeat(QrCodeGenerator.MAX_SUPPORTED_UTF8_BYTES + 1))
                is QrCodeGenerationResult.Error
        )
    }

    private fun assertFinderPatternsPresent(matrix: QrCodeMatrix) {
        val origins = listOf(
            0 to 0,
            (matrix.size - 7) to 0,
            0 to (matrix.size - 7),
        )
        for ((ox, oy) in origins) {
            for (dy in 0..6) {
                for (dx in 0..6) {
                    val dist = maxOf(kotlin.math.abs(dx - 3), kotlin.math.abs(dy - 3))
                    val expectedDark = dist != 2
                    assertEquals(
                        "Finder mismatch at ($ox+$dx, $oy+$dy)",
                        expectedDark,
                        matrix[ox + dx, oy + dy],
                    )
                }
            }
        }
    }

    private class Phase13InMemorySettingsStorage : SettingsStorage {
        private val state = MutableStateFlow(AppSettings())
        override val settingsFlow: Flow<AppSettings> = state.asStateFlow()
        override suspend fun getSettings(): AppSettings = state.first()
        override suspend fun setThemeMode(themeMode: ThemeMode) {
            state.value = state.value.copy(themeMode = themeMode)
        }
        override suspend fun setTextScaleMode(textScaleMode: TextScaleMode) {
            state.value = state.value.copy(textScaleMode = textScaleMode)
        }
        override suspend fun setPaymentNotificationsEnabled(enabled: Boolean) {
            state.value = state.value.copy(paymentNotificationsEnabled = enabled)
        }
        override suspend fun setHighRiskAlertsEnabled(enabled: Boolean) {
            state.value = state.value.copy(highRiskAlertsEnabled = enabled)
        }
        override suspend fun setSystemNotificationsEnabled(enabled: Boolean) {
            state.value = state.value.copy(systemNotificationsEnabled = enabled)
        }
        override suspend fun setShowSecurityPreCheckTips(enabled: Boolean) {
            state.value = state.value.copy(showSecurityPreCheckTips = enabled)
        }
        override suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
            state.value = state.value.copy(hapticFeedbackEnabled = enabled)
        }
        override suspend fun savePersonalUpiDetails(upiId: String, displayName: String) {
            state.value = state.value.copy(
                personalUpiId = upiId.trim(),
                personalDisplayName = displayName.trim(),
            )
        }
        override suspend fun clearPersonalUpiDetails() {
            state.value = state.value.copy(
                personalUpiId = "",
                personalDisplayName = "",
            )
        }
        override suspend fun resetToDefaults() {
            state.value = AppSettings()
        }
    }

    private class Phase13FakeUpiIntentLauncher : UpiIntentLauncher {
        var launchCallCount: Int = 0

        override fun resolveCompatibleAppCount(): Int = 2

        override fun prepareLaunch(request: RealPaymentRequest): UpiAppLaunchPreparation {
            launchCallCount += 1
            return UpiAppLaunchPreparation.Ready(
                chooserIntent = android.content.Intent(),
                uriString = RealPaymentIntentBuilder.buildUriString(request),
                compatibleAppCount = 2,
            )
        }
    }

    private class Phase13FakeRealAttemptDao : RealPaymentAttemptDao {
        val attempts = MutableStateFlow<List<RealPaymentAttemptEntity>>(emptyList())

        override suspend fun insertAttempt(attempt: RealPaymentAttemptEntity) {
            attempts.value = listOf(attempt) + attempts.value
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
            attempts.value = attempts.value.map { existing ->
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

        override suspend fun getAttemptById(attemptId: String): RealPaymentAttemptEntity? =
            attempts.value.firstOrNull { it.id == attemptId }

        override fun observeAttemptById(attemptId: String): Flow<RealPaymentAttemptEntity?> =
            attempts.map { list -> list.firstOrNull { it.id == attemptId } }

        override fun observeAllAttempts(): Flow<List<RealPaymentAttemptEntity>> = attempts

        override suspend fun getAllAttemptsOnce(): List<RealPaymentAttemptEntity> = attempts.value

        override fun observeAttemptsByStatus(status: String): Flow<List<RealPaymentAttemptEntity>> =
            attempts.map { list -> list.filter { it.status == status } }

        override suspend fun deleteAllAttempts(): Int {
            val count = attempts.value.size
            attempts.value = emptyList()
            return count
        }
    }

    private class Phase13FakeSimulatedDao : SimulatedTransactionDao {
        val items = MutableStateFlow<List<SimulatedTransactionEntity>>(emptyList())

        override suspend fun insertTransaction(transaction: SimulatedTransactionEntity) {
            items.value = listOf(transaction) + items.value
        }

        override suspend fun insertTransactions(transactions: List<SimulatedTransactionEntity>) {
            items.value = transactions + items.value
        }

        override suspend fun deleteAllTransactions(): Int {
            val count = items.value.size
            items.value = emptyList()
            return count
        }

        override fun observeAllTransactions(): Flow<List<SimulatedTransactionEntity>> = items

        override suspend fun getAllTransactionsOnce(): List<SimulatedTransactionEntity> = items.value

        override fun observeTransactionById(transactionId: String): Flow<SimulatedTransactionEntity?> =
            items.map { list -> list.firstOrNull { it.id == transactionId } }

        override suspend fun getTransactionById(transactionId: String): SimulatedTransactionEntity? =
            items.value.firstOrNull { it.id == transactionId }

        override fun observeTransactionsByStatus(status: String): Flow<List<SimulatedTransactionEntity>> =
            items.map { list -> list.filter { it.status == status } }

        override fun searchTransactions(query: String): Flow<List<SimulatedTransactionEntity>> = items

        override fun observeValidTotalPaise(): Flow<Long> = items.map { 0L }

        override suspend fun getValidTotalPaise(): Long = 0L
    }
}
