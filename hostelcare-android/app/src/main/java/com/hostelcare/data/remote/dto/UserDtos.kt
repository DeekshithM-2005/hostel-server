package com.hostelcare.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.hostelcare.domain.model.Role
import com.hostelcare.domain.model.RoomAllocationInfo
import com.hostelcare.domain.model.StaffMember
import com.hostelcare.domain.model.UserProfile

data class RoomDto(
    @SerializedName("id") val id: String,
    @SerializedName("number") val number: String,
    @SerializedName("floor") val floor: Int
)

data class BlockDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("code") val code: String
)

data class HostelDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("code") val code: String
)

data class RoomAllocationDto(
    @SerializedName("allocationId") val allocationId: String,
    @SerializedName("allocatedAt") val allocatedAt: String? = null,
    @SerializedName("room") val room: RoomDto? = null,
    @SerializedName("block") val block: BlockDto? = null,
    @SerializedName("hostel") val hostel: HostelDto? = null
) {
    fun toDomain(): RoomAllocationInfo? {
        if (room == null || block == null || hostel == null) return null
        return RoomAllocationInfo(
            allocationId = allocationId,
            roomNumber = room.number,
            floor = room.floor,
            blockName = block.name,
            blockCode = block.code,
            hostelName = hostel.name,
            hostelCode = hostel.code
        )
    }
}

data class UserProfileDto(
    @SerializedName("id") val id: String,
    @SerializedName("email") val email: String,
    @SerializedName("firstName") val firstName: String,
    @SerializedName("lastName") val lastName: String,
    @SerializedName("role") val role: String,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("isActive") val isActive: Boolean = true,
    @SerializedName("isEmailVerified") val isEmailVerified: Boolean = false,
    @SerializedName("allocation") val allocation: RoomAllocationDto? = null
) {
    fun toDomain(): UserProfile {
        val mappedRole = try {
            Role.valueOf(role)
        } catch (_: Exception) {
            Role.STUDENT
        }
        return UserProfile(
            id = id,
            email = email,
            firstName = firstName,
            lastName = lastName,
            role = mappedRole,
            phone = phone,
            isActive = isActive,
            isEmailVerified = isEmailVerified,
            allocation = allocation?.toDomain()
        )
    }
}

data class UpdateProfileRequest(
    @SerializedName("firstName") val firstName: String? = null,
    @SerializedName("lastName") val lastName: String? = null,
    @SerializedName("phone") val phone: String? = null
)

data class StaffUserDto(
    @SerializedName("id") val id: String,
    @SerializedName("email") val email: String,
    @SerializedName("firstName") val firstName: String,
    @SerializedName("lastName") val lastName: String,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("role") val role: String = "STAFF",
    @SerializedName("isActive") val isActive: Boolean = true
) {
    fun toDomain(): StaffMember {
        return StaffMember(
            id = id,
            email = email,
            firstName = firstName,
            lastName = lastName,
            phone = phone,
            role = Role.STAFF
        )
    }
}
