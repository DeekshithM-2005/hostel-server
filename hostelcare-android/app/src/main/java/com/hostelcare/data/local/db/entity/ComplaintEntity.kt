package com.hostelcare.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.hostelcare.domain.model.Attachment
import com.hostelcare.domain.model.Comment
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.ComplaintType
import com.hostelcare.domain.model.Priority
import com.hostelcare.domain.model.StatusHistory
import java.util.Date

@Entity(tableName = "complaints")
data class ComplaintEntity(
    @PrimaryKey
    val id: String,
    val type: ComplaintType,
    val category: String,
    val title: String,
    val description: String,
    val priority: Priority,
    val status: ComplaintStatus,
    val isAnonymous: Boolean,
    val studentId: String,
    val hostelId: String,
    val blockId: String?,
    val roomNumber: String?,
    val assignedToId: String?,
    val upvotesCount: Int = 0,
    val createdAt: Date,
    val updatedAt: Date,
    val attachments: List<Attachment> = emptyList(),
    val statusHistory: List<StatusHistory> = emptyList(),
    val comments: List<Comment> = emptyList()
) {
    fun toDomain(): Complaint = Complaint(
        id = id,
        type = type,
        category = category,
        title = title,
        description = description,
        priority = priority,
        status = status,
        isAnonymous = isAnonymous,
        studentId = studentId,
        hostelId = hostelId,
        blockId = blockId,
        roomNumber = roomNumber,
        assignedToId = assignedToId,
        upvotesCount = upvotesCount,
        createdAt = createdAt,
        updatedAt = updatedAt,
        attachments = attachments,
        statusHistory = statusHistory,
        comments = comments
    )

    companion object {
        fun fromDomain(complaint: Complaint): ComplaintEntity = ComplaintEntity(
            id = complaint.id,
            type = complaint.type,
            category = complaint.category,
            title = complaint.title,
            description = complaint.description,
            priority = complaint.priority,
            status = complaint.status,
            isAnonymous = complaint.isAnonymous,
            studentId = complaint.studentId,
            hostelId = complaint.hostelId,
            blockId = complaint.blockId,
            roomNumber = complaint.roomNumber,
            assignedToId = complaint.assignedToId,
            upvotesCount = complaint.upvotesCount,
            createdAt = complaint.createdAt,
            updatedAt = complaint.updatedAt,
            attachments = complaint.attachments,
            statusHistory = complaint.statusHistory,
            comments = complaint.comments
        )
    }
}
