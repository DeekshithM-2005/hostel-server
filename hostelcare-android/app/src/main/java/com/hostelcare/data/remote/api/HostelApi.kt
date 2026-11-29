package com.hostelcare.data.remote.api

import com.hostelcare.data.remote.dto.AdminBlockDto
import com.hostelcare.data.remote.dto.AdminHostelDto
import com.hostelcare.data.remote.dto.AdminRoomDto
import com.hostelcare.data.remote.dto.ApiResponse
import com.hostelcare.data.remote.dto.AssignMessManagerRequest
import com.hostelcare.data.remote.dto.AssignWardenRequest
import com.hostelcare.data.remote.dto.CreateBlockRequest
import com.hostelcare.data.remote.dto.CreateHostelRequest
import com.hostelcare.data.remote.dto.CreateRoomRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

interface HostelApi {

    @GET("hostels")
    suspend fun getAllHostels(): Response<ApiResponse<List<AdminHostelDto>>>

    @POST("hostels")
    suspend fun createHostel(
        @Body request: CreateHostelRequest
    ): Response<ApiResponse<AdminHostelDto>>

    @GET("hostels/{hostelId}/blocks")
    suspend fun getBlocksByHostel(
        @Path("hostelId") hostelId: String
    ): Response<ApiResponse<List<AdminBlockDto>>>

    @POST("hostels/{hostelId}/blocks")
    suspend fun createBlock(
        @Path("hostelId") hostelId: String,
        @Body request: CreateBlockRequest
    ): Response<ApiResponse<AdminBlockDto>>

    @PATCH("blocks/{id}/assign-warden")
    suspend fun assignWarden(
        @Path("id") blockId: String,
        @Body request: AssignWardenRequest
    ): Response<ApiResponse<AdminBlockDto>>

    @PATCH("blocks/{id}/assign-mess-manager")
    suspend fun assignMessManager(
        @Path("id") blockId: String,
        @Body request: AssignMessManagerRequest
    ): Response<ApiResponse<AdminBlockDto>>

    @GET("blocks/{blockId}/rooms")
    suspend fun getRoomsByBlock(
        @Path("blockId") blockId: String
    ): Response<ApiResponse<List<AdminRoomDto>>>

    @POST("blocks/{blockId}/rooms")
    suspend fun createRoom(
        @Path("blockId") blockId: String,
        @Body request: CreateRoomRequest
    ): Response<ApiResponse<AdminRoomDto>>
}
