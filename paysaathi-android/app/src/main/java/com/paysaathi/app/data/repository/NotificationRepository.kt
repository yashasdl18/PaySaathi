package com.paysaathi.app.data.repository

import com.paysaathi.app.data.local.NotificationDao
import com.paysaathi.app.data.local.NotificationEntity
import com.paysaathi.app.data.local.toDomainModel
import com.paysaathi.app.domain.model.AppNotification
import com.paysaathi.app.domain.model.NotificationCategory
import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.safety.QrSafetyResult
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Room-backed repository managing in-app notifications with dedupKey-based deduplication
 * so duplicate identical alerts are never inserted repeatedly.
 */
class NotificationRepository(
    private val notificationDao: NotificationDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
) {

    fun observeNotifications(): Flow<List<AppNotification>> =
        notificationDao.observeAllNotifications().map { list ->
            list.map { it.toDomainModel() }
        }

    fun observeUnreadCount(): Flow<Int> = notificationDao.observeUnreadCount()

    suspend fun ensureDefaultEducationalNotifications() = withContext(ioDispatcher) {
        if (notificationDao.countAll() > 0) return@withContext
        val now = timeProvider()
        val seeds = listOf(
            NotificationEntity(
                id = "seed-security-tip-pin",
                dedupKey = "seed_security_tip_upi_pin_v1",
                category = NotificationCategory.SECURITY_TIP.name,
                title = "Security Tip: UPI PIN Is Only for Paying",
                message = "Never enter your UPI PIN or scan a QR code to receive money or claim a refund.",
                timestampMillis = now,
                isRead = false,
                relatedTransactionId = null,
            ),
            NotificationEntity(
                id = "seed-app-info-demo",
                dedupKey = "seed_app_info_demo_mode_v1",
                category = NotificationCategory.APP_INFO.name,
                title = "PaySathi Demo Simulation Mode Active",
                message = "PaySathi runs strictly offline in demo mode. No real UPI transfers or bank connections occur.",
                timestampMillis = now - 1_000L,
                isRead = false,
                relatedTransactionId = null,
            ),
        )
        notificationDao.insertAllIgnore(seeds)
    }

    suspend fun recordSimulatedPaymentNotification(
        transaction: SimulatedTransaction,
        enabled: Boolean,
    ): AppNotification? = withContext(ioDispatcher) {
        if (!enabled) return@withContext null

        val isSuccess = transaction.status == SimulatedTransactionStatus.SIMULATED_SUCCESS
        val category = if (isSuccess) {
            NotificationCategory.PAYMENT_SUCCESS
        } else {
            NotificationCategory.PAYMENT_FAILED
        }
        val title = if (isSuccess) {
            "Simulated Payment Successful (DEMO)"
        } else {
            "Simulated Payment Failed (DEMO)"
        }
        val recipientLabel = transaction.displayRecipientName
        val message = if (isSuccess) {
            "Demo payment of ${transaction.formattedAmount} to $recipientLabel was recorded locally. No real money was transferred."
        } else {
            "Demo payment of ${transaction.formattedAmount} to $recipientLabel did not succeed (simulated failure). No money was transferred."
        }

        val entity = NotificationEntity(
            id = "notif-${UUID.randomUUID().toString().take(12)}",
            dedupKey = "txn_${transaction.id}_${transaction.status.name}",
            category = category.name,
            title = title,
            message = message,
            timestampMillis = timeProvider(),
            isRead = false,
            relatedTransactionId = transaction.id,
        )
        val insertedRow = notificationDao.insertIgnore(entity)
        if (insertedRow == -1L) null else entity.toDomainModel()
    }

    suspend fun recordHighRiskQrNotification(
        details: UpiPaymentDetails,
        safetyResult: QrSafetyResult,
        enabled: Boolean,
    ): AppNotification? = withContext(ioDispatcher) {
        if (!enabled || safetyResult.riskLevel != QrRiskLevel.HIGH_RISK) return@withContext null

        val normalizedUpi = details.payeeUpiId.trim().lowercase()
        val normalizedAmount = details.amount?.trim().orEmpty()
        val dedupKey = "high_risk_${normalizedUpi}_${normalizedAmount}_${safetyResult.riskScore}_${safetyResult.warningSummary.hashCode()}"
        val recipient = details.payeeName?.takeIf { it.isNotBlank() } ?: details.payeeUpiId

        val entity = NotificationEntity(
            id = "notif-${UUID.randomUUID().toString().take(12)}",
            dedupKey = dedupKey,
            category = NotificationCategory.HIGH_RISK_QR.name,
            title = "High-Risk QR Indicators Detected",
            message = "Offline QR check flagged strong warning signs for $recipient (${details.payeeUpiId}, Score ${safetyResult.riskScore}/100): ${safetyResult.warningSummary}. Verify recipient independently before paying.",
            timestampMillis = timeProvider(),
            isRead = false,
            relatedTransactionId = null,
        )
        val insertedRow = notificationDao.insertIgnore(entity)
        if (insertedRow == -1L) null else entity.toDomainModel()
    }

    suspend fun markAsRead(notificationId: String) = withContext(ioDispatcher) {
        notificationDao.markAsRead(notificationId)
    }

    suspend fun markAllAsRead() = withContext(ioDispatcher) {
        notificationDao.markAllAsRead()
    }

    suspend fun deleteNotification(notificationId: String) = withContext(ioDispatcher) {
        notificationDao.deleteNotification(notificationId)
    }

    suspend fun clearAll() = withContext(ioDispatcher) {
        notificationDao.clearAll()
    }
}
