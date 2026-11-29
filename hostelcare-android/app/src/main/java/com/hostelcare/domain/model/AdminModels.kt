package com.hostelcare.domain.model

data class AnalyticsOverview(
    val totalComplaints: Int = 0,
    val open: Int = 0,
    val inProgress: Int = 0,
    val resolved: Int = 0,
    val escalated: Int = 0,
    val avgResolutionHours: Double = 0.0
)

data class CategoryAnalytics(
    val category: String,
    val total: Int,
    val open: Int,
    val inProgress: Int,
    val resolved: Int,
    val escalated: Int,
    val avgResolutionHours: Double
)

data class PriorityBreachStat(
    val priority: Priority,
    val total: Int,
    val breached: Int
)

data class SlaBreachItem(
    val id: String,
    val title: String,
    val priority: Priority,
    val blockName: String,
    val status: ComplaintStatus,
    val hoursElapsed: Double,
    val slaThresholdHours: Int
)

data class SlaBreachSummary(
    val totalComplaints: Int = 0,
    val totalBreaches: Int = 0,
    val breachRatePercentage: Double = 0.0,
    val breachesByPriority: List<PriorityBreachStat> = emptyList(),
    val recentBreaches: List<SlaBreachItem> = emptyList()
)

data class MessRatingTrend(
    val hostelId: String,
    val hostelName: String,
    val hostelCode: String,
    val blockId: String,
    val blockName: String,
    val averageRating: Double,
    val totalRatings: Int,
    val mealTypeAverages: Map<String, Double>,
    val messComplaintsCount: Int
)

data class EscalatedComplaint(
    val id: String,
    val type: ComplaintType,
    val category: String,
    val title: String,
    val description: String,
    val priority: Priority,
    val status: ComplaintStatus,
    val isAnonymous: Boolean,
    val createdAt: String,
    val escalatedAt: String?,
    val blockName: String?,
    val studentName: String?,
    val studentEmail: String?,
    val assigneeName: String?
)

data class EscalationTriggerResult(
    val totalChecked: Int,
    val escalatedCount: Int,
    val warnedCount: Int,
    val escalatedIds: List<String>
)

data class RevealedIdentity(
    val complaintId: String,
    val studentId: String,
    val fullName: String,
    val email: String,
    val phone: String?
)

data class AdminUser(
    val id: String,
    val email: String,
    val firstName: String,
    val lastName: String,
    val phone: String?,
    val role: Role,
    val isActive: Boolean,
    val isEmailVerified: Boolean,
    val createdAt: String?
) {
    val fullName: String get() = "$firstName $lastName".trim()
    val initials: String
        get() {
            val f = firstName.firstOrNull()?.uppercase() ?: ""
            val l = lastName.firstOrNull()?.uppercase() ?: ""
            return if (f.isNotEmpty() || l.isNotEmpty()) "$f$l" else "U"
        }
}

data class AdminUserPage(
    val items: List<AdminUser>,
    val page: Int,
    val total: Int,
    val totalPages: Int
)

data class AuditLogEntry(
    val id: String,
    val userId: String?,
    val actorEmail: String?,
    val actorRole: String?,
    val action: String,
    val entityType: String,
    val entityId: String?,
    val createdAt: String
)

data class BlockStaffRef(
    val id: String,
    val firstName: String,
    val lastName: String,
    val email: String
) {
    val fullName: String get() = "$firstName $lastName".trim()
}

data class HostelBlockDetail(
    val id: String,
    val hostelId: String,
    val name: String,
    val code: String,
    val wardenId: String? = null,
    val messManagerId: String? = null,
    val warden: BlockStaffRef? = null,
    val messManager: BlockStaffRef? = null,
    val roomsCount: Int = 0,
    val complaintsCount: Int = 0,
    val isActive: Boolean = true
)

data class HostelItem(
    val id: String,
    val name: String,
    val code: String,
    val address: String?,
    val isActive: Boolean,
    val blocks: List<HostelBlockDetail> = emptyList()
)

data class RoomOccupant(
    val id: String,
    val firstName: String,
    val lastName: String,
    val email: String
) {
    val fullName: String get() = "$firstName $lastName".trim()
}

data class HostelRoomDetail(
    val id: String,
    val blockId: String,
    val number: String,
    val floor: Int,
    val capacity: Int,
    val isActive: Boolean,
    val occupants: List<RoomOccupant> = emptyList()
)
