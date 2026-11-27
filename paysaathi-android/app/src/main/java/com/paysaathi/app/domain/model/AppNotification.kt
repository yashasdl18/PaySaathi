package com.paysaathi.app.domain.model

enum class NotificationCategory(val label: String) {
    PAYMENT_SUCCESS("Simulated Payment"),
    PAYMENT_FAILED("Simulated Failure"),
    HIGH_RISK_QR("High Risk QR"),
    SECURITY_TIP("Security Tip"),
    APP_INFO("App Info"),
}

/**
 * Persisted in-app notification model for PaySathi demo alerts and security education.
 */
data class AppNotification(
    val id: String,
    val dedupKey: String,
    val category: NotificationCategory,
    val title: String,
    val message: String,
    val timestampMillis: Long,
    val isRead: Boolean,
    val relatedTransactionId: String? = null,
)
