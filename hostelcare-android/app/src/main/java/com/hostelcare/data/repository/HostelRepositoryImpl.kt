package com.hostelcare.data.repository

import com.google.gson.Gson
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.data.remote.api.HostelApi
import com.hostelcare.data.remote.dto.ApiResponse
import com.hostelcare.data.remote.dto.AssignMessManagerRequest
import com.hostelcare.data.remote.dto.AssignWardenRequest
import com.hostelcare.data.remote.dto.CreateBlockRequest
import com.hostelcare.data.remote.dto.CreateHostelRequest
import com.hostelcare.data.remote.dto.CreateRoomRequest
import com.hostelcare.domain.model.HostelBlockDetail
import com.hostelcare.domain.model.HostelItem
import com.hostelcare.domain.model.HostelRoomDetail
import com.hostelcare.domain.repository.HostelRepository
import retrofit2.Response
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HostelRepositoryImpl @Inject constructor(
    private val api: HostelApi,
    private val gson: Gson
) : HostelRepository {

    override suspend fun getAllHostels(): NetworkResult<List<HostelItem>> =
        execute(apiCall = { api.getAllHostels() }) { list -> list.map { it.toDomain() } }

    override suspend fun createHostel(
        name: String,
        code: String,
        address: String?
    ): NetworkResult<HostelItem> =
        execute(apiCall = { api.createHostel(CreateHostelRequest(name, code.uppercase(), address)) }) { it.toDomain() }

    override suspend fun getBlocksByHostel(hostelId: String): NetworkResult<List<HostelBlockDetail>> =
        execute(apiCall = { api.getBlocksByHostel(hostelId) }) { list -> list.map { it.toDomain() } }

    override suspend fun createBlock(
        hostelId: String,
        name: String,
        code: String
    ): NetworkResult<HostelBlockDetail> =
        execute(apiCall = { api.createBlock(hostelId, CreateBlockRequest(name, code.uppercase())) }) { it.toDomain() }

    override suspend fun assignWarden(blockId: String, wardenId: String): NetworkResult<HostelBlockDetail> =
        execute(apiCall = { api.assignWarden(blockId, AssignWardenRequest(wardenId)) }) { it.toDomain() }

    override suspend fun assignMessManager(
        blockId: String,
        messManagerId: String
    ): NetworkResult<HostelBlockDetail> =
        execute(apiCall = { api.assignMessManager(blockId, AssignMessManagerRequest(messManagerId)) }) { it.toDomain() }

    override suspend fun getRoomsByBlock(blockId: String): NetworkResult<List<HostelRoomDetail>> =
        execute(apiCall = { api.getRoomsByBlock(blockId) }) { list -> list.map { it.toDomain() } }

    override suspend fun createRoom(
        blockId: String,
        number: String,
        floor: Int,
        capacity: Int
    ): NetworkResult<HostelRoomDetail> =
        execute(apiCall = { api.createRoom(blockId, CreateRoomRequest(number, floor, capacity)) }) { it.toDomain() }

    private suspend fun <Dto, Domain> execute(
        apiCall: suspend () -> Response<ApiResponse<Dto>>,
        mapper: (Dto) -> Domain
    ): NetworkResult<Domain> {
        return try {
            val response = apiCall()
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                NetworkResult.Success(mapper(body.data))
            } else {
                val errorStr = response.errorBody()?.string()
                val parsed = errorStr?.let {
                    runCatching { gson.fromJson(it, ApiResponse::class.java) }.getOrNull()
                }
                val message = parsed?.error ?: parsed?.message ?: body?.message ?: "Hostel request failed (${response.code()})"
                NetworkResult.Error(message, response.code())
            }
        } catch (e: Exception) {
            Timber.e(e, "Hostel API call failed")
            NetworkResult.Error(e.localizedMessage ?: "Network error", cause = e)
        }
    }
}
