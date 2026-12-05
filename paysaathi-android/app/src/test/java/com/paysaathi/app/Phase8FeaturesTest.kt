package com.paysaathi.app

import com.paysaathi.app.data.local.NotificationDao
import com.paysaathi.app.data.local.NotificationEntity
import com.paysaathi.app.data.local.SessionStorage
import com.paysaathi.app.data.local.SettingsStorage
import com.paysaathi.app.data.local.UserDao
import com.paysaathi.app.data.local.UserEntity
import com.paysaathi.app.data.repository.AuthRepository
import com.paysaathi.app.data.repository.NotificationRepository
import com.paysaathi.app.domain.model.AppSettings
import com.paysaathi.app.domain.model.AuthResult
import com.paysaathi.app.domain.model.NotificationCategory
import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.model.TextScaleMode
import com.paysaathi.app.domain.model.ThemeMode
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.safety.QrSafetyAnalyzer
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.notifications.NotificationFilter
import com.paysaathi.app.ui.notifications.NotificationsViewModel
import com.paysaathi.app.ui.settings.SettingsViewModel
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

@OptIn(ExperimentalCoroutinesApi::class)
class Phase8FeaturesTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var notificationDao: InMemoryNotificationDao
    private lateinit var notificationRepository: NotificationRepository
    private lateinit var settingsStorage: InMemorySettingsStorage

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        notificationDao = InMemoryNotificationDao()
        notificationRepository = NotificationRepository(
            notificationDao = notificationDao,
            ioDispatcher = testDispatcher,
            timeProvider = { 1_750_000_000_000L },
        )
        settingsStorage = InMemorySettingsStorage()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun paymentAndHighRiskNotifications_respectPreferences_andDeduplicate() = runTest(testDispatcher) {
        val successTxn = SimulatedTransaction(
            id = "PS-DEMO-1001",
            recipientName = "Asha Kirana",
            recipientUpiId = "asha@okaxis",
            amountPaise = 25000L,
            paySathiDemoRef = "PSREF-1001",
            timestampMillis = 1_750_000_000_000L,
            status = SimulatedTransactionStatus.SIMULATED_SUCCESS,
        )
        val failedTxn = successTxn.copy(
            id = "PS-DEMO-1002",
            status = SimulatedTransactionStatus.SIMULATED_FAILED,
            failureReason = "Simulated user-selected failure",
        )

        // Disabled preference suppresses insert
        assertNull(
            notificationRepository.recordSimulatedPaymentNotification(successTxn, enabled = false)
        )
        assertEquals(0, notificationDao.countAll())

        // Enabled inserts success & failure notifications and deduplicates repeats
        val savedSuccess = notificationRepository.recordSimulatedPaymentNotification(successTxn, enabled = true)
        val duplicateSuccess = notificationRepository.recordSimulatedPaymentNotification(successTxn, enabled = true)
        val savedFailure = notificationRepository.recordSimulatedPaymentNotification(failedTxn, enabled = true)

        assertNotNull(savedSuccess)
        assertNull(duplicateSuccess)
        assertNotNull(savedFailure)
        assertEquals(NotificationCategory.PAYMENT_SUCCESS, savedSuccess!!.category)
        assertEquals(NotificationCategory.PAYMENT_FAILED, savedFailure!!.category)

        // High-risk QR creates alert; low-risk QR does not
        val lowRiskQr = UpiPaymentDetails(
            payeeUpiId = "tea@okaxis",
            payeeName = "Local Tea Stall",
            amount = "20.00",
            currency = "INR",
            transactionNote = null,
            merchantCode = null,
            transactionRef = null,
        )
        val lowResult = QrSafetyAnalyzer.analyze(lowRiskQr)
        assertEquals(QrRiskLevel.LOW_RISK_INDICATORS, lowResult.riskLevel)
        assertNull(notificationRepository.recordHighRiskQrNotification(lowRiskQr, lowResult, enabled = true))

        val highRiskQr = UpiPaymentDetails(
            payeeUpiId = "refund.support@upi",
            payeeName = "Bank Customer Care",
            amount = "65000.00",
            currency = "INR",
            transactionNote = "Urgent OTP PIN KYC blocked refund",
            merchantCode = null,
            transactionRef = null,
        )
        val highResult = QrSafetyAnalyzer.analyze(highRiskQr)
        assertEquals(QrRiskLevel.HIGH_RISK, highResult.riskLevel)

        // Disabled suppresses high-risk insert; enabled inserts once & deduplicates identical QR scan
        assertNull(notificationRepository.recordHighRiskQrNotification(highRiskQr, highResult, enabled = false))
        val savedHighRisk = notificationRepository.recordHighRiskQrNotification(highRiskQr, highResult, enabled = true)
        val duplicateHighRisk = notificationRepository.recordHighRiskQrNotification(highRiskQr, highResult, enabled = true)

        assertNotNull(savedHighRisk)
        assertNull(duplicateHighRisk)
        assertEquals(NotificationCategory.HIGH_RISK_QR, savedHighRisk!!.category)
        assertEquals(3, notificationDao.countAll())
    }

    @Test
    fun notificationsViewModel_filtersMarksReadDeletesAndClears() = runTest(testDispatcher) {
        val viewModel = NotificationsViewModel(notificationRepository)
        val collector = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        // Default educational seeds should exist once (2 unread)
        assertEquals(2, viewModel.uiState.value.allNotifications.size)
        assertEquals(2, viewModel.uiState.value.unreadCount)

        // Idempotent re-seed does not duplicate
        notificationRepository.ensureDefaultEducationalNotifications()
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.allNotifications.size)

        // Filter to TIPS only
        viewModel.selectFilter(NotificationFilter.TIPS)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.filteredNotifications.size)
        assertEquals(NotificationCategory.SECURITY_TIP, viewModel.uiState.value.filteredNotifications.first().category)

        // Mark single as read -> unread count drops to 1
        val tipId = viewModel.uiState.value.filteredNotifications.first().id
        viewModel.markAsRead(tipId)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.unreadCount)

        // Mark all as read -> unread count drops to 0
        viewModel.markAllAsRead()
        advanceUntilIdle()
        assertEquals(0, viewModel.uiState.value.unreadCount)

        // Delete one -> 1 remaining
        viewModel.selectFilter(NotificationFilter.ALL)
        viewModel.deleteNotification(tipId)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.allNotifications.size)

        // Clear all -> 0 remaining
        viewModel.clearAll()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.allNotifications.isEmpty())
        collector.cancel()
    }

    @Test
    fun settingsViewModel_updatesPreferencesAndResetsDefaults() = runTest(testDispatcher) {
        val viewModel = SettingsViewModel(settingsStorage)
        val collector = backgroundScope.launch { viewModel.settingsState.collect {} }
        advanceUntilIdle()

        assertEquals(ThemeMode.SYSTEM, viewModel.settingsState.value.themeMode)
        assertTrue(viewModel.settingsState.value.paymentNotificationsEnabled)
        assertFalse(viewModel.settingsState.value.systemNotificationsEnabled)

        viewModel.setThemeMode(ThemeMode.DARK)
        viewModel.setTextScaleMode(TextScaleMode.EXTRA_LARGE)
        viewModel.setPaymentNotificationsEnabled(false)
        viewModel.setHighRiskAlertsEnabled(false)
        viewModel.setSystemNotificationsEnabled(true)
        viewModel.setShowSecurityPreCheckTips(false)
        viewModel.setHapticFeedbackEnabled(false)
        advanceUntilIdle()

        val updated = viewModel.settingsState.value
        assertEquals(ThemeMode.DARK, updated.themeMode)
        assertEquals(TextScaleMode.EXTRA_LARGE, updated.textScaleMode)
        assertFalse(updated.paymentNotificationsEnabled)
        assertFalse(updated.highRiskAlertsEnabled)
        assertTrue(updated.systemNotificationsEnabled)
        assertFalse(updated.showSecurityPreCheckTips)
        assertFalse(updated.hapticFeedbackEnabled)

        viewModel.resetDefaults()
        advanceUntilIdle()
        assertEquals(AppSettings(), viewModel.settingsState.value)
        collector.cancel()
    }

    @Test
    fun logout_clearsSessionOnly_andPreservesUserAccount() = runTest(testDispatcher) {
        val userDao = InMemoryUserDao()
        val sessionStorage = InMemorySessionStorage()
        val authRepo = AuthRepository(userDao, sessionStorage, testDispatcher)

        val reg = authRepo.register(
            fullName = "Meera Patel",
            mobileNumber = "9820012345",
            email = "meera@example.com",
            password = "SafePass9",
            confirmPassword = "SafePass9",
        )
        assertTrue(reg is AuthResult.Success)
        assertTrue(authRepo.login("9820012345", "SafePass9") is AuthResult.Success)
        assertNotNull(sessionStorage.getSessionUserId())

        val userCountBeforeLogout = userDao.countUsers()
        authRepo.logout()
        assertNull(sessionStorage.getSessionUserId())
        assertEquals(userCountBeforeLogout, userDao.countUsers())
        assertTrue(userDao.countUsers() >= 1)
        assertNotNull(userDao.getUserByMobile("9820012345"))
    }

    private class InMemoryNotificationDao : NotificationDao {
        private val state = MutableStateFlow<List<NotificationEntity>>(emptyList())

        override fun observeAllNotifications(): Flow<List<NotificationEntity>> =
            state.map { list -> list.sortedByDescending { it.timestampMillis } }

        override fun observeUnreadCount(): Flow<Int> =
            state.map { list -> list.count { !it.isRead } }

        override suspend fun insertIgnore(entity: NotificationEntity): Long {
            val current = state.value
            if (current.any { it.id == entity.id || it.dedupKey == entity.dedupKey }) {
                return -1L
            }
            state.value = current + entity
            return (current.size + 1).toLong()
        }

        override suspend fun insertAllIgnore(entities: List<NotificationEntity>) {
            entities.forEach { insertIgnore(it) }
        }

        override suspend fun getByDedupKey(dedupKey: String): NotificationEntity? =
            state.value.firstOrNull { it.dedupKey == dedupKey }

        override suspend fun markAsRead(id: String): Int {
            var updated = 0
            state.value = state.value.map {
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
            state.value = state.value.map {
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
            val before = state.value.size
            state.value = state.value.filterNot { it.id == id }
            return before - state.value.size
        }

        override suspend fun clearAll(): Int {
            val count = state.value.size
            state.value = emptyList()
            return count
        }

        override suspend fun countAll(): Int = state.value.size
    }

    private class InMemorySettingsStorage : SettingsStorage {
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

    private class InMemoryUserDao : UserDao {
        private val usersFlow = MutableStateFlow<List<UserEntity>>(emptyList())
        private var nextId = 1L

        override suspend fun insertUser(user: UserEntity): Long {
            val id = if (user.id == 0L) nextId++ else user.id
            usersFlow.value = usersFlow.value + user.copy(id = id)
            return id
        }

        override suspend fun getUserByMobile(mobileNumber: String): UserEntity? =
            usersFlow.value.firstOrNull { it.mobileNumber == mobileNumber }

        override suspend fun getUserById(userId: Long): UserEntity? =
            usersFlow.value.firstOrNull { it.id == userId }

        override fun observeUserById(userId: Long): Flow<UserEntity?> =
            usersFlow.map { list -> list.firstOrNull { it.id == userId } }

        override suspend fun updateProfile(
            userId: Long,
            fullName: String,
            email: String,
            updatedAtMillis: Long,
        ): Int = 0

        override suspend fun countUsers(): Int = usersFlow.value.size
    }

    private class InMemorySessionStorage : SessionStorage {
        private val state = MutableStateFlow<Long?>(null)
        override val sessionUserIdFlow: Flow<Long?> = state.asStateFlow()
        override suspend fun getSessionUserId(): Long? = state.value
        override suspend fun saveSessionUserId(userId: Long) {
            state.value = userId
        }
        override suspend fun clearSession() {
            state.value = null
        }
    }
}
