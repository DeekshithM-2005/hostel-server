package com.hostelcare.domain.model

enum class NotificationType {
    // Backend Prisma enum values
    COMPLAINT_UPDATE,
    ASSIGNMENT,
    ESCALATION,
    MENU,
    SYSTEM,

    // Legacy / granular event mappings
    COMPLAINT_CREATED,
    STATUS_CHANGED,
    COMMENT_ADDED,
    ESCALATED,
    ANNOUNCEMENT,
    OTHER
}

data class AppNotification(
    val id: String,
    val userId: String,
    val title: String,
    val body: String,
    val type: NotificationType,
    val referenceId: String?,
    val isRead: Boolean,
    val createdAt: String
)

data class UnreadNotificationCount(
    val count: Int
)

data class NotificationPage(
    val items: List<AppNotification>,
    val page: Int,
    val totalPages: Int,
    val unreadCount: Int? = null
) {
    val hasNextPage: Boolean get() = page < totalPages
}
