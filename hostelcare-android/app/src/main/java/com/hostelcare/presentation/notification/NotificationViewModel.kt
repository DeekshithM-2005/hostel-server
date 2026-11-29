package com.hostelcare.presentation.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.AppNotification
import com.hostelcare.domain.repository.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationUiState(
    val notifications: List<AppNotification> = emptyList(),
    val filteredNotifications: List<AppNotification> = emptyList(),
    val unreadCount: Int = 0,
    val showUnreadOnly: Boolean = false,
    val currentPage: Int = 1,
    val canLoadMore: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isMarkingRead: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationUiState())
    val uiState: StateFlow<NotificationUiState> = _uiState.asStateFlow()

    companion object {
        private const val PAGE_SIZE = 20
    }

    init {
        loadData()
    }

    fun loadData() {
        loadNotifications()
        loadUnreadCount()
    }

    fun loadNotifications() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, currentPage = 1) }
            val unreadParam = if (_uiState.value.showUnreadOnly) true else null
            when (val result = notificationRepository.getNotifications(page = 1, limit = PAGE_SIZE, unreadOnly = unreadParam)) {
                is NetworkResult.Success -> {
                    val items = result.data
                    _uiState.update { state ->
                        state.copy(
                            notifications = items,
                            filteredNotifications = if (state.showUnreadOnly) items.filter { !it.isRead } else items,
                            currentPage = 1,
                            canLoadMore = items.size >= PAGE_SIZE,
                            isLoading = false
                        )
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun loadMoreNotifications() {
        val state = _uiState.value
        if (state.isLoading || state.isLoadingMore || !state.canLoadMore) return

        viewModelScope.launch {
            val nextPage = state.currentPage + 1
            _uiState.update { it.copy(isLoadingMore = true) }
            val unreadParam = if (state.showUnreadOnly) true else null
            when (val result = notificationRepository.getNotifications(page = nextPage, limit = PAGE_SIZE, unreadOnly = unreadParam)) {
                is NetworkResult.Success -> {
                    val more = result.data
                    _uiState.update { s ->
                        val merged = (s.notifications + more).distinctBy { it.id }
                        s.copy(
                            notifications = merged,
                            filteredNotifications = if (s.showUnreadOnly) merged.filter { !it.isRead } else merged,
                            currentPage = nextPage,
                            canLoadMore = more.size >= PAGE_SIZE,
                            isLoadingMore = false
                        )
                    }
                }
                is NetworkResult.Error -> _uiState.update { it.copy(isLoadingMore = false) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun loadUnreadCount() {
        viewModelScope.launch {
            when (val result = notificationRepository.getUnreadCount()) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(unreadCount = result.data.count) }
                }
                else -> {}
            }
        }
    }

    fun toggleUnreadFilter(unreadOnly: Boolean) {
        _uiState.update { state ->
            state.copy(
                showUnreadOnly = unreadOnly,
                filteredNotifications = if (unreadOnly) state.notifications.filter { !it.isRead } else state.notifications
            )
        }
    }

    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            val wasUnread = _uiState.value.notifications.any { it.id == notificationId && !it.isRead }
            val result = notificationRepository.markAsRead(notificationId)
            if (result is NetworkResult.Success) {
                _uiState.update { state ->
                    val updatedList = state.notifications.map {
                        if (it.id == notificationId) it.copy(isRead = true) else it
                    }
                    val newCount = if (wasUnread) maxOf(0, state.unreadCount - 1) else state.unreadCount
                    state.copy(
                        notifications = updatedList,
                        filteredNotifications = if (state.showUnreadOnly) updatedList.filter { !it.isRead } else updatedList,
                        unreadCount = newCount
                    )
                }
            }
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            _uiState.update { it.copy(isMarkingRead = true) }
            val result = notificationRepository.markAllAsRead()
            if (result is NetworkResult.Success) {
                _uiState.update { state ->
                    val updatedList = state.notifications.map { it.copy(isRead = true) }
                    state.copy(
                        notifications = updatedList,
                        filteredNotifications = if (state.showUnreadOnly) emptyList() else updatedList,
                        unreadCount = 0,
                        isMarkingRead = false
                    )
                }
            } else {
                _uiState.update { it.copy(isMarkingRead = false) }
            }
        }
    }

    fun registerFcmToken(token: String) {
        viewModelScope.launch {
            notificationRepository.updateFcmToken(token)
        }
    }
}
