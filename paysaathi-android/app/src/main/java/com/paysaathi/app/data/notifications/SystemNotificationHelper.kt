package com.paysaathi.app.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.paysaathi.app.R
import com.paysaathi.app.domain.model.AppNotification

/**
 * Optional, non-intrusive Android notification channel helper (Android 13+ compatible).
 * In-app notifications always work regardless of OS permission; system notifications are
 * only posted when explicitly enabled in Settings AND POST_NOTIFICATIONS is granted.
 */
object SystemNotificationHelper {

    const val CHANNEL_ID = "paysathi_safety_alerts"
    private const val CHANNEL_NAME = "PaySathi Demo & Safety Alerts"
    private const val CHANNEL_DESC = "Local demo payment confirmations and offline high-risk QR alerts."

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = CHANNEL_DESC
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun showIfPermitted(
        context: Context,
        notification: AppNotification?,
        systemNotificationsEnabled: Boolean,
    ) {
        if (!systemNotificationsEnabled || notification == null) return
        if (!hasNotificationPermission(context)) return

        try {
            ensureChannel(context)
            val androidNotification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(notification.title)
                .setContentText(notification.message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(notification.message))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()

            NotificationManagerCompat.from(context)
                .notify(notification.id.hashCode(), androidNotification)
        } catch (_: SecurityException) {
            // Gracefully ignore if notification permission was revoked
        } catch (_: Exception) {
            // System notifications are strictly optional; in-app Room persistence remains intact
        }
    }
}
