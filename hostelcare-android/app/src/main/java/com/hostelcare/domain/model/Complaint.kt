package com.hostelcare.domain.model

import java.util.Date
import java.util.concurrent.TimeUnit

data class Complaint(
    val id: String,
    val type: ComplaintType,
    val category: String,
    val title: String,
    val description: String,
    val priority: Priority,
    val status: ComplaintStatus,
    val isAnonymous: Boolean = false,
    val studentId: String,
    val hostelId: String,
    val blockId: String? = null,
    val roomNumber: String? = null,
    val assignedToId: String? = null,
    val upvotesCount: Int = 0,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date(),
    val attachments: List<Attachment> = emptyList(),
    val statusHistory: List<StatusHistory> = emptyList(),
    val comments: List<Comment> = emptyList()
) {
    /**
     * Business rule: Reopen is allowed only within 7 days of being marked RESOLVED
     */
    val canReopen: Boolean
        get() {
            if (status != ComplaintStatus.RESOLVED) return false
            val diffMs = System.currentTimeMillis() - updatedAt.time
            val diffDays = TimeUnit.MILLISECONDS.toDays(diffMs)
            return diffDays <= 7
        }
}

data class Attachment(
    val id: String,
    val complaintId: String,
    val fileKey: String,
    val fileUrl: String?,
    val originalName: String,
    val mimeType: String,
    val fileSize: Long,
    val createdAt: Date
)

data class StatusHistory(
    val id: String,
    val complaintId: String,
    val fromStatus: ComplaintStatus?,
    val toStatus: ComplaintStatus,
    val changedById: String,
    val changedByName: String? = null,
    val reason: String? = null,
    val createdAt: Date
)

data class Comment(
    val id: String,
    val complaintId: String,
    val userId: String,
    val userName: String? = null,
    val userRole: String? = null,
    val comment: String,
    val isInternal: Boolean = false,
    val createdAt: Date
)
