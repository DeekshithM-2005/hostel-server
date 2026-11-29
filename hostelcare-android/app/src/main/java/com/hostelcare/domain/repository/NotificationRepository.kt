package com.hostelcare.domain.repository

import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.AppNotification
import com.hostelcare.domain.model.NotificationPage
import com.hostelcare.domain.model.UnreadNotificationCount

interface NotificationRepository {
    suspend fun getNotifications(
        page: Int = 1,
        limit: Int = 20,
        unreadOnly: Boolean? = null
    ): NetworkResult<List<AppNotification>>

    suspend fun getNotificationsPage(
        page: Int = 1,
        limit: Int = 20,
        unreadOnly: Boolean? = null
    ): NetworkResult<NotificationPage>

    suspend fun getUnreadCount(): NetworkResult<UnreadNotificationCount>
    suspend fun markAllAsRead(): NetworkResult<Unit>
    suspend fun markAsRead(id: String): NetworkResult<Unit>
    suspend fun updateFcmToken(token: String): NetworkResult<Unit>
}
