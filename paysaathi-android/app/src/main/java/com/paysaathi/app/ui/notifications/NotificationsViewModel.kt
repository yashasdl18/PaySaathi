package com.paysaathi.app.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.paysaathi.app.data.repository.NotificationRepository
import com.paysaathi.app.domain.model.AppNotification
import com.paysaathi.app.domain.model.NotificationCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class NotificationFilter(val label: String, val category: NotificationCategory?) {
    ALL("All", null),
    PAYMENTS("Payments", NotificationCategory.PAYMENT_SUCCESS),
    HIGH_RISK("High Risk QR", NotificationCategory.HIGH_RISK_QR),
    TIPS("Security Tips", NotificationCategory.SECURITY_TIP),
    INFO("App Info", NotificationCategory.APP_INFO),
}

data class NotificationsUiState(
    val allNotifications: List<AppNotification> = emptyList(),
    val filteredNotifications: List<AppNotification> = emptyList(),
    val unreadCount: Int = 0,
    val selectedFilter: NotificationFilter = NotificationFilter.ALL,
    val isLoading: Boolean = true,
)

class NotificationsViewModel(
    private val notificationRepository: NotificationRepository,
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(NotificationFilter.ALL)

    val uiState: StateFlow<NotificationsUiState> = combine(
        notificationRepository.observeNotifications(),
        notificationRepository.observeUnreadCount(),
        selectedFilter,
    ) { notifications, unreadCount, filter ->
        val filtered = when (filter) {
            NotificationFilter.ALL -> notifications
            NotificationFilter.PAYMENTS -> notifications.filter {
                it.category == NotificationCategory.PAYMENT_SUCCESS ||
                    it.category == NotificationCategory.PAYMENT_FAILED
            }
            NotificationFilter.HIGH_RISK -> notifications.filter {
                it.category == NotificationCategory.HIGH_RISK_QR
            }
            NotificationFilter.TIPS -> notifications.filter {
                it.category == NotificationCategory.SECURITY_TIP
            }
            NotificationFilter.INFO -> notifications.filter {
                it.category == NotificationCategory.APP_INFO
            }
        }
        NotificationsUiState(
            allNotifications = notifications,
            filteredNotifications = filtered,
            unreadCount = unreadCount,
            selectedFilter = filter,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = NotificationsUiState(),
    )

    init {
        viewModelScope.launch {
            notificationRepository.ensureDefaultEducationalNotifications()
        }
    }

    fun selectFilter(filter: NotificationFilter) {
        selectedFilter.value = filter
    }

    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            notificationRepository.markAsRead(notificationId)
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            notificationRepository.markAllAsRead()
        }
    }

    fun deleteNotification(notificationId: String) {
        viewModelScope.launch {
            notificationRepository.deleteNotification(notificationId)
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            notificationRepository.clearAll()
        }
    }

    companion object {
        fun provideFactory(notificationRepository: NotificationRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return NotificationsViewModel(notificationRepository = notificationRepository) as T
                }
            }
        }
    }
}
