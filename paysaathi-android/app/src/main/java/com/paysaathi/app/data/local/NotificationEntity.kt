package com.paysaathi.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.paysaathi.app.domain.model.AppNotification
import com.paysaathi.app.domain.model.NotificationCategory

@Entity(
    tableName = "notifications",
    indices = [
        Index(value = ["dedupKey"], unique = true),
        Index(value = ["isRead"]),
        Index(value = ["timestampMillis"]),
    ],
)
data class NotificationEntity(
    @PrimaryKey
    val id: String,
    val dedupKey: String,
    val category: String,
    val title: String,
    val message: String,
    val timestampMillis: Long,
    val isRead: Boolean,
    val relatedTransactionId: String? = null,
)

fun NotificationEntity.toDomainModel(): AppNotification {
    val parsedCategory = runCatching {
        NotificationCategory.valueOf(category)
    }.getOrDefault(NotificationCategory.APP_INFO)

    return AppNotification(
        id = id,
        dedupKey = dedupKey,
        category = parsedCategory,
        title = title,
        message = message,
        timestampMillis = timestampMillis,
        isRead = isRead,
        relatedTransactionId = relatedTransactionId,
    )
}

fun AppNotification.toEntity(): NotificationEntity = NotificationEntity(
    id = id,
    dedupKey = dedupKey,
    category = category.name,
    title = title,
    message = message,
    timestampMillis = timestampMillis,
    isRead = isRead,
    relatedTransactionId = relatedTransactionId,
)
