package com.hostelcare.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.hostelcare.domain.model.BlockStaffRef
import com.hostelcare.domain.model.HostelBlockDetail
import com.hostelcare.domain.model.HostelItem
import com.hostelcare.domain.model.HostelRoomDetail
import com.hostelcare.domain.model.RoomOccupant

data class BlockStaffRefDto(
    @SerializedName("id") val id: String,
    @SerializedName("firstName") val firstName: String,
    @SerializedName("lastName") val lastName: String,
    @SerializedName("email") val email: String
) {
    fun toDomain() = BlockStaffRef(
        id = id,
        firstName = firstName,
        lastName = lastName,
        email = email
    )
}

data class BlockCountDto(
    @SerializedName("rooms") val rooms: Int = 0,
    @SerializedName("complaints") val complaints: Int = 0
)

data class AdminBlockDto(
    @SerializedName("id") val id: String,
    @SerializedName("hostelId") val hostelId: String,
    @SerializedName("name") val name: String,
    @SerializedName("code") val code: String,
    @SerializedName("wardenId") val wardenId: String? = null,
    @SerializedName("messManagerId") val messManagerId: String? = null,
    @SerializedName("isActive") val isActive: Boolean = true,
    @SerializedName("warden") val warden: BlockStaffRefDto? = null,
    @SerializedName("messManager") val messManager: BlockStaffRefDto? = null,
    @SerializedName("_count") val count: BlockCountDto? = null
) {
    fun toDomain() = HostelBlockDetail(
        id = id,
        hostelId = hostelId,
        name = name,
        code = code,
        wardenId = wardenId,
        messManagerId = messManagerId,
        warden = warden?.toDomain(),
        messManager = messManager?.toDomain(),
        roomsCount = count?.rooms ?: 0,
        complaintsCount = count?.complaints ?: 0,
        isActive = isActive
    )
}

data class AdminHostelDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("code") val code: String,
    @SerializedName("address") val address: String? = null,
    @SerializedName("isActive") val isActive: Boolean = true,
    @SerializedName("blocks") val blocks: List<AdminBlockDto> = emptyList()
) {
    fun toDomain() = HostelItem(
        id = id,
        name = name,
        code = code,
        address = address,
        isActive = isActive,
        blocks = blocks.map { it.toDomain() }
    )
}

data class RoomAllocationUserDto(
    @SerializedName("id") val id: String,
    @SerializedName("firstName") val firstName: String,
    @SerializedName("lastName") val lastName: String,
    @SerializedName("email") val email: String
) {
    fun toDomain() = RoomOccupant(
        id = id,
        firstName = firstName,
        lastName = lastName,
        email = email
    )
}

data class RoomAllocationItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("userId") val userId: String,
    @SerializedName("user") val user: RoomAllocationUserDto? = null
)

data class AdminRoomDto(
    @SerializedName("id") val id: String,
    @SerializedName("blockId") val blockId: String,
    @SerializedName("number") val number: String,
    @SerializedName("floor") val floor: Int = 0,
    @SerializedName("capacity") val capacity: Int = 2,
    @SerializedName("isActive") val isActive: Boolean = true,
    @SerializedName("roomAllocations") val roomAllocations: List<RoomAllocationItemDto> = emptyList()
) {
    fun toDomain() = HostelRoomDetail(
        id = id,
        blockId = blockId,
        number = number,
        floor = floor,
        capacity = capacity,
        isActive = isActive,
        occupants = roomAllocations.mapNotNull { it.user?.toDomain() }
    )
}

data class CreateHostelRequest(
    @SerializedName("name") val name: String,
    @SerializedName("code") val code: String,
    @SerializedName("address") val address: String? = null
)

data class CreateBlockRequest(
    @SerializedName("name") val name: String,
    @SerializedName("code") val code: String,
    @SerializedName("wardenId") val wardenId: String? = null,
    @SerializedName("messManagerId") val messManagerId: String? = null
)

data class CreateRoomRequest(
    @SerializedName("number") val number: String,
    @SerializedName("floor") val floor: Int,
    @SerializedName("capacity") val capacity: Int
)

data class AssignWardenRequest(
    @SerializedName("wardenId") val wardenId: String
)

data class AssignMessManagerRequest(
    @SerializedName("messManagerId") val messManagerId: String
)
