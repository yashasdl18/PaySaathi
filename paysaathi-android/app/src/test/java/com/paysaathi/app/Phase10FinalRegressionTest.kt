package com.paysaathi.app

import com.paysaathi.app.data.local.NotificationDao
import com.paysaathi.app.data.local.NotificationEntity
import com.paysaathi.app.data.local.SessionStorage
import com.paysaathi.app.data.local.SettingsStorage
import com.paysaathi.app.data.local.SimulatedTransactionDao
import com.paysaathi.app.data.local.SimulatedTransactionEntity
import com.paysaathi.app.data.local.UserDao
import com.paysaathi.app.data.local.UserEntity
import com.paysaathi.app.data.repository.AuthRepository
import com.paysaathi.app.data.repository.DemoSampleGenerationMode
import com.paysaathi.app.data.repository.NotificationRepository
import com.paysaathi.app.data.repository.TransactionRepository
import com.paysaathi.app.data.repository.UserRepository
import com.paysaathi.app.domain.export.InsightsReportExporter
import com.paysaathi.app.domain.export.TransactionCsvExporter
import com.paysaathi.app.domain.insights.InsightsTimePeriod
import com.paysaathi.app.domain.insights.TransactionInsightsCalculator
import com.paysaathi.app.domain.model.AppSettings
import com.paysaathi.app.domain.model.AuthResult
import com.paysaathi.app.domain.model.NotificationCategory
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.model.TextScaleMode
import com.paysaathi.app.domain.model.ThemeMode
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.safety.QrSafetyAnalyzer
import com.paysaathi.app.domain.upi.UpiParseResult
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.domain.upi.UpiQrParser
import com.paysaathi.app.ui.history.HistoryViewModel
import com.paysaathi.app.ui.history.TransactionAmountFilter
import com.paysaathi.app.ui.history.TransactionDateFilter
import com.paysaathi.app.ui.history.TransactionRiskFilter
import com.paysaathi.app.ui.history.TransactionSortOrder
import com.paysaathi.app.ui.history.TransactionStatusFilter
import com.paysaathi.app.ui.notifications.NotificationFilter
import com.paysaathi.app.ui.notifications.NotificationsViewModel
import com.paysaathi.app.ui.payment.PaymentStep
import com.paysaathi.app.ui.payment.PaymentViewModel
import com.paysaathi.app.ui.scanner.QrScannerStateMachine
import com.paysaathi.app.ui.scanner.QrScannerUiState
import com.paysaathi.app.ui.settings.SettingsViewModel
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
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

/**
 * Phase 10 final end-to-end JVM regression suite verifying core business logic,
 * state machines, security invariants, export sanitization, and ViewModel orchestration.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class Phase10FinalRegressionTest {

    private val testDispatcher = StandardTestDispatcher()

    private val fixedNowMillis: Long = Calendar.getInstance().apply {
        set(2026, Calendar.JUNE, 15, 11, 30, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun authRegistrationLoginRestoreUpdateAndLogout_endToEnd() = runTest(testDispatcher) {
        val userDao = RegressionUserDao()
        val sessionStorage = RegressionSessionStorage()
        val authRepo = AuthRepository(
            userDao = userDao,
            sessionStorage = sessionStorage,
            ioDispatcher = testDispatcher,
            timeProvider = { fixedNowMillis },
        )
        val userRepo = UserRepository(
            userDao = userDao,
            ioDispatcher = testDispatcher,
            timeProvider = { fixedNowMillis + 5_000L },
        )

        val regResult = authRepo.register(
            fullName = "Kavita Sharma",
            mobileNumber = "9811122233",
            email = "kavita@example.com",
            password = "SafeUser1",
            confirmPassword = "SafeUser1",
        )
        assertTrue(regResult is AuthResult.Success)

        val wrongLogin = authRepo.login("9811122233", "WrongPass9")
        assertTrue(wrongLogin is AuthResult.Error)
        assertNull(sessionStorage.getSessionUserId())

        val okLogin = authRepo.login("9811122233", "SafeUser1")
        assertTrue(okLogin is AuthResult.Success)
        val signedIn = (okLogin as AuthResult.Success).data
        assertEquals(signedIn.id, sessionStorage.getSessionUserId())

        val restored = authRepo.restoreSession()
        assertNotNull(restored)
        assertEquals("Kavita Sharma", restored?.fullName)

        val updated = userRepo.updateProfile(signedIn.id, "Kavita Verma", "k.verma@example.com")
        assertTrue(updated is AuthResult.Success)
        assertEquals("Kavita Verma", authRepo.restoreSession()?.fullName)

        authRepo.logout()
        assertNull(sessionStorage.getSessionUserId())
        assertNull(authRepo.restoreSession())
        assertNotNull(userDao.getUserByMobile("9811122233"))
    }

    @Test
    fun qrParserAndScannerStateMachine_validatePayloadsAndResetOnScanAgain() {
        val validUrl =
            "upi://pay?pa=kiranamed%2Bshop@okaxis&pn=Shanti%20Kirana&am=150.50&cu=INR&tn=Groceries&mc=5411&tr=REF99"
        val parsed = UpiQrParser.parse(validUrl)
        assertTrue(parsed is UpiParseResult.Valid)
        val details = (parsed as UpiParseResult.Valid).details
        assertEquals("kiranamed+shop@okaxis", details.payeeUpiId)
        assertEquals("Shanti Kirana", details.payeeName)
        assertEquals("150.50", details.amount)
        assertEquals("INR", details.currency)

        assertTrue(UpiQrParser.parse("https://malicious.example.com/pay") is UpiParseResult.Unsupported)
        assertTrue(UpiQrParser.parse("upi://pay?pa=bad..id@bank&am=10") is UpiParseResult.Invalid)
        assertTrue(UpiQrParser.parse("upi://pay?pa=shop@upi&am=1e2") is UpiParseResult.Invalid)

        val scannedEvents = mutableListOf<UpiPaymentDetails>()
        val machine = QrScannerStateMachine(
            initialHasPermission = true,
            onValidUpiScanned = { scannedEvents += it },
        )

        assertEquals(QrScannerUiState.Scanning, machine.uiState)
        assertTrue(machine.isAnalyzingEnabled)

        machine.onQrDetected(validUrl)
        assertTrue(machine.uiState is QrScannerUiState.ValidUpiQr)
        assertFalse(machine.isAnalyzingEnabled)
        assertTrue(machine.isScanLocked)
        assertEquals(1, scannedEvents.size)

        // Duplicate scan while locked must be ignored
        machine.onQrDetected("upi://pay?pa=other@ybl&am=10")
        assertEquals(1, scannedEvents.size)

        // Scan Again reset unlocks analyzer immediately
        machine.resetForScanAgain(hasCameraPermission = true)
        assertEquals(QrScannerUiState.Scanning, machine.uiState)
        assertTrue(machine.isAnalyzingEnabled)
        assertFalse(machine.isScanLocked)

        machine.onQrDetected("upi://pay?pa=tea@ybl&pn=Tea%20Stall&am=25.00")
        assertEquals(2, scannedEvents.size)
    }

    @Test
    fun qrSafetyAnalyzerAndPaymentFlow_enforceHighRiskAckAndTrackTotals() = runTest(testDispatcher) {
        val txnDao = RegressionTransactionDao()
        val txnRepo = TransactionRepository(
            transactionDao = txnDao,
            ioDispatcher = testDispatcher,
            timeProvider = { fixedNowMillis },
        )
        val paymentViewModel = PaymentViewModel(txnRepo, simulationDelayMillis = 0L)

        // High-risk QR with editable amount
        val suspiciousQr = UpiPaymentDetails(
            payeeUpiId = "helpdesk.refund@upi",
            payeeName = "Bank Customer Care",
            amount = null,
            currency = "INR",
            transactionNote = "Urgent OTP KYC refund fee",
            merchantCode = null,
            transactionRef = null,
        )
        paymentViewModel.startFromScannedQr(suspiciousQr)
        paymentViewModel.onAmountInputChanged("2000.00")
        assertEquals(QrRiskLevel.HIGH_RISK, paymentViewModel.uiState.value.draft?.safetyResult?.riskLevel)

        // Blocked without high-risk acknowledgment
        assertFalse(paymentViewModel.proceedToConfirmation())
        assertEquals(PaymentStep.PREVIEW, paymentViewModel.uiState.value.step)

        // Acknowledge, then edit amount -> must invalidate prior acknowledgment!
        paymentViewModel.setHighRiskAcknowledged(true)
        assertTrue(paymentViewModel.uiState.value.draft?.highRiskAcknowledged == true)
        paymentViewModel.onAmountInputChanged("55000.00")
        assertFalse(paymentViewModel.uiState.value.draft?.highRiskAcknowledged == true)
        assertFalse(paymentViewModel.proceedToConfirmation())

        // Re-acknowledge for updated ₹55,000.00 amount -> proceed & simulate failure first
        paymentViewModel.setHighRiskAcknowledged(true)
        assertTrue(paymentViewModel.proceedToConfirmation())
        assertEquals(PaymentStep.CONFIRMATION, paymentViewModel.uiState.value.step)

        paymentViewModel.setSimulateFailure(true)
        paymentViewModel.confirmPayment()
        advanceUntilIdle()

        assertEquals(PaymentStep.RESULT, paymentViewModel.uiState.value.step)
        val failedTxn = paymentViewModel.uiState.value.lastResultTransaction
        assertEquals(SimulatedTransactionStatus.SIMULATED_FAILED, failedTxn?.status)
        assertEquals(0L, txnRepo.getValidTotalPaise())

        // Simulate successful low-risk payment -> included in valid total
        paymentViewModel.startFromScannedQr(
            UpiPaymentDetails(
                payeeUpiId = "shanti@okaxis",
                payeeName = "Shanti Store",
                amount = "350.00",
                currency = "INR",
                transactionNote = "Groceries",
                merchantCode = "5411",
                transactionRef = "INV-1",
            )
        )
        assertTrue(paymentViewModel.proceedToConfirmation())
        paymentViewModel.confirmPayment()
        advanceUntilIdle()

        val successTxn = paymentViewModel.uiState.value.lastResultTransaction
        assertEquals(SimulatedTransactionStatus.SIMULATED_SUCCESS, successTxn?.status)
        assertEquals(35_000L, txnRepo.getValidTotalPaise())
        assertEquals("₹350.00", PaymentAmountValidator.formatInr(txnRepo.getValidTotalPaise()))
    }

    @Test
    fun historyInsightsCsvFormulaProtectionNotificationsAndSettingsReset_regression() =
        runTest(testDispatcher) {
            val txnDao = RegressionTransactionDao()
            val txnRepo = TransactionRepository(
                transactionDao = txnDao,
                ioDispatcher = testDispatcher,
                timeProvider = { fixedNowMillis },
            )
            val notifDao = RegressionNotificationDao()
            val notifRepo = NotificationRepository(
                notificationDao = notifDao,
                ioDispatcher = testDispatcher,
                timeProvider = { fixedNowMillis },
            )
            val settingsStorage = RegressionSettingsStorage()

            val historyVm = HistoryViewModel(txnRepo, timeProvider = { fixedNowMillis })
            val notifVm = NotificationsViewModel(notifRepo)
            val settingsVm = SettingsViewModel(settingsStorage)
            val collectNotif = backgroundScope.launch { notifVm.uiState.collect {} }
            val collectSettings = backgroundScope.launch { settingsVm.settingsState.collect {} }

            // Insert sample transactions + a formula-injection test payload
            txnRepo.generateSampleDemoTransactions(DemoSampleGenerationMode.SMALL_SAMPLE_SET)
            val formulaRiskQr = UpiPaymentDetails(
                payeeUpiId = "alert@upi",
                payeeName = "=CMD|'/C calc'!A0",
                amount = "120.00",
                currency = "INR",
                transactionNote = "+SUM(A1:A2)",
                merchantCode = null,
                transactionRef = null,
            )
            val formulaTxn = txnRepo.simulateAndRecordPayment(
                request = com.paysaathi.app.domain.model.SimulatedPaymentRequest(
                    recipientName = formulaRiskQr.payeeName,
                    recipientUpiId = formulaRiskQr.payeeUpiId,
                    amountPaise = 12_000L,
                    safetyRiskLevel = QrRiskLevel.CAUTION,
                    safetyRiskScore = 20,
                    safetyWarningSummary = "Test warning",
                    transactionNote = formulaRiskQr.transactionNote,
                ),
                processingDelayMillis = 0L,
            )

            // Verify CSV formula neutralization
            val csv = TransactionCsvExporter.exportToCsv(listOf(formulaTxn))
            assertTrue(csv.contains("'=CMD|'/C calc'!A0"))
            assertTrue(csv.contains("'+SUM(A1:A2)"))
            assertFalse(csv.contains(",=CMD"))

            advanceUntilIdle()
            assertEquals(7, historyVm.uiState.value.totalTransactionCount)

            // Filter & clear in HistoryViewModel
            historyVm.onStatusFilterChange(TransactionStatusFilter.SUCCESS)
            historyVm.onRiskFilterChange(TransactionRiskFilter.CAUTION)
            historyVm.onDateFilterChange(TransactionDateFilter.TODAY)
            historyVm.onAmountFilterChange(TransactionAmountFilter.UP_TO_500)
            historyVm.onSortOrderChange(TransactionSortOrder.AMOUNT_LOW)
            advanceUntilIdle()
            assertTrue(historyVm.uiState.value.hasActiveFilters)
            assertTrue(historyVm.uiState.value.transactions.any { it.id == formulaTxn.id })

            historyVm.clearFilters()
            advanceUntilIdle()
            assertFalse(historyVm.uiState.value.hasActiveFilters)

            // Insights + plain text report
            val insights = TransactionInsightsCalculator.calculate(
                allTransactions = historyVm.uiState.value.allTransactions,
                period = InsightsTimePeriod.ALL_TIME,
                nowMillis = fixedNowMillis,
            )
            val report = InsightsReportExporter.exportToPlainText(insights, fixedNowMillis)
            assertTrue(report.contains(InsightsReportExporter.DEMO_REPORT_BANNER))
            assertTrue(report.contains(InsightsReportExporter.DISCLAIMER_TEXT))

            // Notifications dedup + read + filter + clear
            notifRepo.recordSimulatedPaymentNotification(formulaTxn, enabled = true)
            notifRepo.recordSimulatedPaymentNotification(formulaTxn, enabled = true)
            advanceUntilIdle()
            val paymentAlerts = notifVm.uiState.value.allNotifications.filter {
                it.category == NotificationCategory.PAYMENT_SUCCESS
            }
            assertEquals(1, paymentAlerts.size)
            notifVm.selectFilter(NotificationFilter.PAYMENTS)
            advanceUntilIdle()
            assertEquals(1, notifVm.uiState.value.filteredNotifications.size)
            notifVm.markAllAsRead()
            advanceUntilIdle()
            assertEquals(0, notifVm.uiState.value.unreadCount)

            // Settings update & full demo reset
            settingsVm.setThemeMode(ThemeMode.DARK)
            settingsVm.setTextScaleMode(TextScaleMode.EXTRA_LARGE)
            advanceUntilIdle()
            assertEquals(ThemeMode.DARK, settingsVm.settingsState.value.themeMode)

            txnRepo.clearAllTransactions()
            notifVm.clearAll()
            settingsVm.resetDefaults()
            advanceUntilIdle()

            assertEquals(0, historyVm.uiState.value.totalTransactionCount)
            assertEquals(0, notifVm.uiState.value.allNotifications.size)
            assertEquals(AppSettings(), settingsVm.settingsState.value)

            collectNotif.cancel()
            collectSettings.cancel()
        }
}

private class RegressionUserDao : UserDao {
    private val users = MutableStateFlow<List<UserEntity>>(emptyList())
    private var nextId = 1L

    override suspend fun insertUser(user: UserEntity): Long {
        val id = if (user.id == 0L) nextId++ else user.id
        users.value = users.value + user.copy(id = id)
        return id
    }

    override suspend fun getUserByMobile(mobileNumber: String): UserEntity? =
        users.value.firstOrNull { it.mobileNumber == mobileNumber }

    override suspend fun getUserById(userId: Long): UserEntity? =
        users.value.firstOrNull { it.id == userId }

    override fun observeUserById(userId: Long): Flow<UserEntity?> =
        users.map { list -> list.firstOrNull { it.id == userId } }

    override suspend fun updateProfile(
        userId: Long,
        fullName: String,
        email: String,
        updatedAtMillis: Long,
    ): Int {
        var count = 0
        users.value = users.value.map {
            if (it.id == userId) {
                count++
                it.copy(fullName = fullName, email = email, updatedAtMillis = updatedAtMillis)
            } else {
                it
            }
        }
        return count
    }

    override suspend fun countUsers(): Int = users.value.size
}

private class RegressionSessionStorage : SessionStorage {
    private val active = MutableStateFlow<Long?>(null)
    override val sessionUserIdFlow: Flow<Long?> = active.asStateFlow()
    override suspend fun getSessionUserId(): Long? = active.value
    override suspend fun saveSessionUserId(userId: Long) {
        active.value = userId
    }
    override suspend fun clearSession() {
        active.value = null
    }
}

private class RegressionTransactionDao : SimulatedTransactionDao {
    private val records = MutableStateFlow<List<SimulatedTransactionEntity>>(emptyList())

    override suspend fun insertTransaction(transaction: SimulatedTransactionEntity) {
        records.value = records.value.filterNot { it.id == transaction.id } + transaction
    }

    override suspend fun insertTransactions(transactions: List<SimulatedTransactionEntity>) {
        val incoming = transactions.map { it.id }.toSet()
        records.value = records.value.filterNot { it.id in incoming } + transactions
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

private class RegressionNotificationDao : NotificationDao {
    private val items = MutableStateFlow<List<NotificationEntity>>(emptyList())

    override fun observeAllNotifications(): Flow<List<NotificationEntity>> =
        items.map { it.sortedByDescending { item -> item.timestampMillis } }

    override fun observeUnreadCount(): Flow<Int> =
        items.map { list -> list.count { !it.isRead } }

    override suspend fun insertIgnore(entity: NotificationEntity): Long {
        if (items.value.any { it.id == entity.id || it.dedupKey == entity.dedupKey }) return -1L
        items.value = items.value + entity
        return items.value.size.toLong()
    }

    override suspend fun insertAllIgnore(entities: List<NotificationEntity>) {
        entities.forEach { insertIgnore(it) }
    }

    override suspend fun getByDedupKey(dedupKey: String): NotificationEntity? =
        items.value.firstOrNull { it.dedupKey == dedupKey }

    override suspend fun markAsRead(id: String): Int {
        var updated = 0
        items.value = items.value.map {
            if (it.id == id && !it.isRead) {
                updated++
                it.copy(isRead = true)
            } else {
                it
            }
        }
        return updated
    }

    override suspend fun markAllAsRead(): Int {
        var updated = 0
        items.value = items.value.map {
            if (!it.isRead) {
                updated++
                it.copy(isRead = true)
            } else {
                it
            }
        }
        return updated
    }

    override suspend fun deleteNotification(id: String): Int {
        val before = items.value.size
        items.value = items.value.filterNot { it.id == id }
        return before - items.value.size
    }

    override suspend fun clearAll(): Int {
        val count = items.value.size
        items.value = emptyList()
        return count
    }

    override suspend fun countAll(): Int = items.value.size
}

private class RegressionSettingsStorage : SettingsStorage {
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
