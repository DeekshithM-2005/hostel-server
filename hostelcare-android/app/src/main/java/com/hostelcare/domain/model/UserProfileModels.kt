package com.hostelcare.domain.model

data class RoomAllocationInfo(
    val allocationId: String,
    val roomNumber: String,
    val floor: Int,
    val blockName: String,
    val blockCode: String,
    val hostelName: String,
    val hostelCode: String
)

data class UserProfile(
    val id: String,
    val email: String,
    val firstName: String,
    val lastName: String,
    val role: Role,
    val phone: String?,
    val isActive: Boolean,
    val isEmailVerified: Boolean,
    val allocation: RoomAllocationInfo? = null
) {
    val fullName: String
        get() = "$firstName $lastName".trim()

    val initials: String
        get() {
            val f = firstName.firstOrNull()?.uppercase() ?: ""
            val l = lastName.firstOrNull()?.uppercase() ?: ""
            return if (f.isNotEmpty() || l.isNotEmpty()) "$f$l" else "U"
        }
}

data class StaffMember(
    val id: String,
    val email: String,
    val firstName: String,
    val lastName: String,
    val phone: String?,
    val role: Role = Role.STAFF
) {
    val fullName: String
        get() = "$firstName $lastName".trim()
}
