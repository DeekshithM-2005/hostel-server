package com.hostelcare.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.hostelcare.domain.model.AppNotification
import com.hostelcare.domain.model.NotificationType
import com.hostelcare.domain.model.UnreadNotificationCount

data class NotificationDto(
    @SerializedName("id") val id: String,
    @SerializedName("userId") val userId: String,
    @SerializedName("title") val title: String,
    @SerializedName("body") val body: String,
    @SerializedName("type") val type: String,
    @SerializedName("referenceId") val referenceId: String? = null,
    @SerializedName("isRead") val isRead: Boolean = false,
    @SerializedName("createdAt") val createdAt: String
) {
    fun toDomain(): AppNotification {
        val mappedType = runCatching {
            NotificationType.valueOf(type.uppercase())
        }.getOrDefault(NotificationType.OTHER)

        return AppNotification(
            id = id,
            userId = userId,
            title = title,
            body = body,
            type = mappedType,
            referenceId = referenceId,
            isRead = isRead,
            createdAt = createdAt
        )
    }
}

data class UnreadCountDto(
    @SerializedName("unreadCount") val unreadCount: Int = 0
) {
    fun toDomain(): UnreadNotificationCount = UnreadNotificationCount(count = unreadCount)
}

data class UpdateFcmTokenRequest(
    @SerializedName("fcmToken") val fcmToken: String
)
