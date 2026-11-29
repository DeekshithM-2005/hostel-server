package com.hostelcare.domain.repository

import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.HostelBlockDetail
import com.hostelcare.domain.model.HostelItem
import com.hostelcare.domain.model.HostelRoomDetail

interface HostelRepository {
    suspend fun getAllHostels(): NetworkResult<List<HostelItem>>
    suspend fun createHostel(name: String, code: String, address: String?): NetworkResult<HostelItem>
    suspend fun getBlocksByHostel(hostelId: String): NetworkResult<List<HostelBlockDetail>>
    suspend fun createBlock(hostelId: String, name: String, code: String): NetworkResult<HostelBlockDetail>
    suspend fun assignWarden(blockId: String, wardenId: String): NetworkResult<HostelBlockDetail>
    suspend fun assignMessManager(blockId: String, messManagerId: String): NetworkResult<HostelBlockDetail>
    suspend fun getRoomsByBlock(blockId: String): NetworkResult<List<HostelRoomDetail>>
    suspend fun createRoom(blockId: String, number: String, floor: Int, capacity: Int): NetworkResult<HostelRoomDetail>
}
