package com.hostelcare.data.repository

import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.data.remote.api.NotificationApi
import com.hostelcare.data.remote.dto.UpdateFcmTokenRequest
import com.hostelcare.domain.model.AppNotification
import com.hostelcare.domain.model.NotificationPage
import com.hostelcare.domain.model.UnreadNotificationCount
import com.hostelcare.domain.repository.NotificationRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepositoryImpl @Inject constructor(
    private val api: NotificationApi
) : NotificationRepository {

    override suspend fun getNotifications(
        page: Int,
        limit: Int,
        unreadOnly: Boolean?
    ): NetworkResult<List<AppNotification>> {
        return when (val result = getNotificationsPage(page, limit, unreadOnly)) {
            is NetworkResult.Success -> NetworkResult.Success(result.data.items)
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    override suspend fun getNotificationsPage(
        page: Int,
        limit: Int,
        unreadOnly: Boolean?
    ): NetworkResult<NotificationPage> {
        return try {
            val response = api.getNotifications(page = page, limit = limit, unreadOnly = unreadOnly)
            val body = response.body()
            if (response.isSuccessful && body?.data != null) {
                val items = body.data.map { it.toDomain() }
                val meta = body.meta
                NetworkResult.Success(
                    NotificationPage(
                        items = items,
                        page = meta?.page ?: page,
                        totalPages = meta?.totalPages ?: 1,
                        unreadCount = meta?.unreadCount
                    )
                )
            } else {
                NetworkResult.Error(
                    body?.message ?: body?.error ?: "Failed to fetch notifications (${response.code()})",
                    code = response.code()
                )
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.localizedMessage ?: "Failed to fetch notifications", cause = e)
        }
    }

    override suspend fun getUnreadCount(): NetworkResult<UnreadNotificationCount> {
        return try {
            val response = api.getUnreadCount()
            if (response.isSuccessful && response.body()?.data != null) {
                NetworkResult.Success(response.body()!!.data!!.toDomain())
            } else {
                NetworkResult.Error(
                    response.body()?.message ?: "Failed to fetch unread count",
                    code = response.code()
                )
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.localizedMessage ?: "Failed to fetch unread count", cause = e)
        }
    }

    override suspend fun markAllAsRead(): NetworkResult<Unit> {
        return try {
            val response = api.markAllAsRead()
            if (response.isSuccessful) {
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.body()?.message ?: "Failed to mark all as read")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.localizedMessage ?: "Failed to mark all as read", cause = e)
        }
    }

    override suspend fun markAsRead(id: String): NetworkResult<Unit> {
        return try {
            val response = api.markAsRead(id)
            if (response.isSuccessful) {
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.body()?.message ?: "Failed to mark as read")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.localizedMessage ?: "Failed to mark as read", cause = e)
        }
    }

    override suspend fun updateFcmToken(token: String): NetworkResult<Unit> {
        return try {
            val response = api.updateFcmToken(UpdateFcmTokenRequest(fcmToken = token))
            if (response.isSuccessful) {
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.body()?.message ?: "Failed to update FCM token")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.localizedMessage ?: "Failed to update FCM token", cause = e)
        }
    }
}
