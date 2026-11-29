package com.hostelcare.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.hostelcare.domain.model.AdminUser
import com.hostelcare.domain.model.AnalyticsOverview
import com.hostelcare.domain.model.AuditLogEntry
import com.hostelcare.domain.model.CategoryAnalytics
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.ComplaintType
import com.hostelcare.domain.model.EscalatedComplaint
import com.hostelcare.domain.model.EscalationTriggerResult
import com.hostelcare.domain.model.MessRatingTrend
import com.hostelcare.domain.model.Priority
import com.hostelcare.domain.model.PriorityBreachStat
import com.hostelcare.domain.model.RevealedIdentity
import com.hostelcare.domain.model.Role
import com.hostelcare.domain.model.SlaBreachItem
import com.hostelcare.domain.model.SlaBreachSummary

data class AnalyticsOverviewDto(
    @SerializedName("totalComplaints") val totalComplaints: Int = 0,
    @SerializedName("open") val open: Int = 0,
    @SerializedName("inProgress") val inProgress: Int = 0,
    @SerializedName("resolved") val resolved: Int = 0,
    @SerializedName("escalated") val escalated: Int = 0,
    @SerializedName("avgResolutionHours") val avgResolutionHours: Double = 0.0
) {
    fun toDomain() = AnalyticsOverview(
        totalComplaints = totalComplaints,
        open = open,
        inProgress = inProgress,
        resolved = resolved,
        escalated = escalated,
        avgResolutionHours = avgResolutionHours
    )
}

data class CategoryAnalyticsDto(
    @SerializedName("category") val category: String,
    @SerializedName("total") val total: Int = 0,
    @SerializedName("open") val open: Int = 0,
    @SerializedName("inProgress") val inProgress: Int = 0,
    @SerializedName("resolved") val resolved: Int = 0,
    @SerializedName("escalated") val escalated: Int = 0,
    @SerializedName("avgResolutionHours") val avgResolutionHours: Double = 0.0
) {
    fun toDomain() = CategoryAnalytics(
        category = category,
        total = total,
        open = open,
        inProgress = inProgress,
        resolved = resolved,
        escalated = escalated,
        avgResolutionHours = avgResolutionHours
    )
}

data class PriorityBreachCountDto(
    @SerializedName("total") val total: Int = 0,
    @SerializedName("breached") val breached: Int = 0
)

data class SlaBreachItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("priority") val priority: String,
    @SerializedName("blockName") val blockName: String = "",
    @SerializedName("status") val status: String,
    @SerializedName("hoursToResolutionOrEscalation") val hoursToResolutionOrEscalation: Double = 0.0,
    @SerializedName("slaThresholdHours") val slaThresholdHours: Int = 72
) {
    fun toDomain() = SlaBreachItem(
        id = id,
        title = title,
        priority = runCatching { Priority.valueOf(priority.uppercase()) }.getOrDefault(Priority.MEDIUM),
        blockName = blockName,
        status = runCatching { ComplaintStatus.valueOf(status.uppercase()) }.getOrDefault(ComplaintStatus.OPEN),
        hoursElapsed = hoursToResolutionOrEscalation,
        slaThresholdHours = slaThresholdHours
    )
}

data class SlaBreachesDto(
    @SerializedName("totalComplaints") val totalComplaints: Int = 0,
    @SerializedName("totalBreaches") val totalBreaches: Int = 0,
    @SerializedName("breachRatePercentage") val breachRatePercentage: Double = 0.0,
    @SerializedName("breachesByPriority") val breachesByPriority: Map<String, PriorityBreachCountDto> = emptyMap(),
    @SerializedName("recentBreaches") val recentBreaches: List<SlaBreachItemDto> = emptyList()
) {
    fun toDomain(): SlaBreachSummary {
        val priorityStats = listOf(Priority.CRITICAL, Priority.HIGH, Priority.MEDIUM, Priority.LOW).map { p ->
            val stat = breachesByPriority[p.name]
            PriorityBreachStat(
                priority = p,
                total = stat?.total ?: 0,
                breached = stat?.breached ?: 0
            )
        }
        return SlaBreachSummary(
            totalComplaints = totalComplaints,
            totalBreaches = totalBreaches,
            breachRatePercentage = breachRatePercentage,
            breachesByPriority = priorityStats,
            recentBreaches = recentBreaches.map { it.toDomain() }
        )
    }
}

data class MessRatingTrendDto(
    @SerializedName("hostelId") val hostelId: String,
    @SerializedName("hostelName") val hostelName: String,
    @SerializedName("hostelCode") val hostelCode: String,
    @SerializedName("blockId") val blockId: String,
    @SerializedName("blockName") val blockName: String,
    @SerializedName("averageRating") val averageRating: Double = 0.0,
    @SerializedName("totalRatings") val totalRatings: Int = 0,
    @SerializedName("mealTypeAverages") val mealTypeAverages: Map<String, Double> = emptyMap(),
    @SerializedName("messComplaintsCount") val messComplaintsCount: Int = 0
) {
    fun toDomain() = MessRatingTrend(
        hostelId = hostelId,
        hostelName = hostelName,
        hostelCode = hostelCode,
        blockId = blockId,
        blockName = blockName,
        averageRating = averageRating,
        totalRatings = totalRatings,
        mealTypeAverages = mealTypeAverages,
        messComplaintsCount = messComplaintsCount
    )
}

data class EscalatedUserRefDto(
    @SerializedName("id") val id: String,
    @SerializedName("firstName") val firstName: String,
    @SerializedName("lastName") val lastName: String,
    @SerializedName("email") val email: String? = null,
    @SerializedName("phone") val phone: String? = null
)

data class EscalatedBlockRefDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("wardenId") val wardenId: String? = null
)

data class EscalatedComplaintDto(
    @SerializedName("id") val id: String,
    @SerializedName("type") val type: String,
    @SerializedName("category") val category: String,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String,
    @SerializedName("priority") val priority: String,
    @SerializedName("status") val status: String,
    @SerializedName("isAnonymous") val isAnonymous: Boolean = false,
    @SerializedName("createdAt") val createdAt: String,
    @SerializedName("escalatedAt") val escalatedAt: String? = null,
    @SerializedName("block") val block: EscalatedBlockRefDto? = null,
    @SerializedName("student") val student: EscalatedUserRefDto? = null,
    @SerializedName("assignee") val assignee: EscalatedUserRefDto? = null
) {
    fun toDomain(): EscalatedComplaint {
        val displayStudent = if (isAnonymous) {
            "Anonymous Student"
        } else {
            student?.let { "${it.firstName} ${it.lastName}".trim() }
        }
        return EscalatedComplaint(
            id = id,
            type = runCatching { ComplaintType.valueOf(type.uppercase()) }.getOrDefault(ComplaintType.ROOM),
            category = category,
            title = title,
            description = description,
            priority = runCatching { Priority.valueOf(priority.uppercase()) }.getOrDefault(Priority.HIGH),
            status = runCatching { ComplaintStatus.valueOf(status.uppercase()) }.getOrDefault(ComplaintStatus.ESCALATED),
            isAnonymous = isAnonymous,
            createdAt = createdAt,
            escalatedAt = escalatedAt,
            blockName = block?.name,
            studentName = displayStudent,
            studentEmail = if (isAnonymous) null else student?.email,
            assigneeName = assignee?.let { "${it.firstName} ${it.lastName}".trim() }
        )
    }
}

data class EscalationTriggerResultDto(
    @SerializedName("totalChecked") val totalChecked: Int = 0,
    @SerializedName("escalatedCount") val escalatedCount: Int = 0,
    @SerializedName("warnedCount") val warnedCount: Int = 0,
    @SerializedName("escalatedIds") val escalatedIds: List<String> = emptyList()
) {
    fun toDomain() = EscalationTriggerResult(
        totalChecked = totalChecked,
        escalatedCount = escalatedCount,
        warnedCount = warnedCount,
        escalatedIds = escalatedIds
    )
}

data class RevealIdentityDto(
    @SerializedName("complaintId") val complaintId: String,
    @SerializedName("isAnonymous") val isAnonymous: Boolean = true,
    @SerializedName("student") val student: EscalatedUserRefDto
) {
    fun toDomain() = RevealedIdentity(
        complaintId = complaintId,
        studentId = student.id,
        fullName = "${student.firstName} ${student.lastName}".trim(),
        email = student.email.orEmpty(),
        phone = student.phone
    )
}

data class AdminUserDto(
    @SerializedName("id") val id: String,
    @SerializedName("email") val email: String,
    @SerializedName("firstName") val firstName: String,
    @SerializedName("lastName") val lastName: String,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("role") val role: String,
    @SerializedName("isActive") val isActive: Boolean = true,
    @SerializedName("isEmailVerified") val isEmailVerified: Boolean = false,
    @SerializedName("createdAt") val createdAt: String? = null
) {
    fun toDomain() = AdminUser(
        id = id,
        email = email,
        firstName = firstName,
        lastName = lastName,
        phone = phone,
        role = runCatching { Role.valueOf(role.uppercase()) }.getOrDefault(Role.STUDENT),
        isActive = isActive,
        isEmailVerified = isEmailVerified,
        createdAt = createdAt
    )
}

data class UpdateUserStatusRequest(
    @SerializedName("isActive") val isActive: Boolean
)

data class AuditLogUserRefDto(
    @SerializedName("id") val id: String,
    @SerializedName("email") val email: String,
    @SerializedName("firstName") val firstName: String,
    @SerializedName("lastName") val lastName: String,
    @SerializedName("role") val role: String
)

data class AuditLogDto(
    @SerializedName("id") val id: String,
    @SerializedName("userId") val userId: String? = null,
    @SerializedName("action") val action: String,
    @SerializedName("entityType") val entityType: String,
    @SerializedName("entityId") val entityId: String? = null,
    @SerializedName("createdAt") val createdAt: String,
    @SerializedName("user") val user: AuditLogUserRefDto? = null
) {
    fun toDomain() = AuditLogEntry(
        id = id,
        userId = userId,
        actorEmail = user?.email,
        actorRole = user?.role,
        action = action,
        entityType = entityType,
        entityId = entityId,
        createdAt = createdAt
    )
}
