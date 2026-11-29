package com.hostelcare.data.remote.dto

import com.google.gson.annotations.SerializedName
import java.util.Date

data class ComplaintListResponseData(
    @SerializedName("complaints") val complaints: List<ComplaintDto>,
    @SerializedName("pagination") val pagination: PaginationDto
)

data class PaginationDto(
    @SerializedName("total") val total: Int,
    @SerializedName("page") val page: Int,
    @SerializedName("limit") val limit: Int,
    @SerializedName("totalPages") val totalPages: Int
)

data class ComplaintDto(
    @SerializedName("id") val id: String,
    @SerializedName("type") val type: String,
    @SerializedName("category") val category: String,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String,
    @SerializedName("priority") val priority: String,
    @SerializedName("status") val status: String,
    @SerializedName("isAnonymous") val isAnonymous: Boolean = false,
    @SerializedName("studentId") val studentId: String,
    @SerializedName("hostelId") val hostelId: String,
    @SerializedName("blockId") val blockId: String? = null,
    @SerializedName("roomNumber") val roomNumber: String? = null,
    @SerializedName("assignedToId") val assignedToId: String? = null,
    @SerializedName("upvotesCount") val upvotesCount: Int = 0,
    @SerializedName("createdAt") val createdAt: Date,
    @SerializedName("updatedAt") val updatedAt: Date,
    @SerializedName("attachments") val attachments: List<AttachmentDto>? = null,
    @SerializedName("statusHistory") val statusHistory: List<StatusHistoryDto>? = null,
    @SerializedName("comments") val comments: List<CommentDto>? = null
)

data class AttachmentDto(
    @SerializedName("id") val id: String,
    @SerializedName("complaintId") val complaintId: String,
    @SerializedName("fileKey") val fileKey: String,
    @SerializedName("fileUrl") val fileUrl: String?,
    @SerializedName("originalName") val originalName: String,
    @SerializedName("mimeType") val mimeType: String,
    @SerializedName("fileSize") val fileSize: Long,
    @SerializedName("createdAt") val createdAt: Date
)

data class StatusHistoryDto(
    @SerializedName("id") val id: String,
    @SerializedName("complaintId") val complaintId: String,
    @SerializedName("fromStatus") val fromStatus: String?,
    @SerializedName("toStatus") val toStatus: String,
    @SerializedName("changedById") val changedById: String,
    @SerializedName("changedByName") val changedByName: String? = null,
    @SerializedName("reason") val reason: String? = null,
    @SerializedName("createdAt") val createdAt: Date
)

data class CommentDto(
    @SerializedName("id") val id: String,
    @SerializedName("complaintId") val complaintId: String,
    @SerializedName("userId") val userId: String,
    @SerializedName("userName") val userName: String? = null,
    @SerializedName("userRole") val userRole: String? = null,
    @SerializedName("comment") val comment: String,
    @SerializedName("isInternal") val isInternal: Boolean = false,
    @SerializedName("createdAt") val createdAt: Date
)

data class AddCommentRequest(
    @SerializedName("content") val content: String,
    @SerializedName("isInternal") val isInternal: Boolean = false
)

data class UpdateComplaintStatusRequest(
    @SerializedName("status") val status: String,
    @SerializedName("comment") val comment: String? = null,
    @SerializedName("assignedTo") val assignedTo: String? = null
)

data class ReopenComplaintRequest(
    @SerializedName("comment") val comment: String
)
