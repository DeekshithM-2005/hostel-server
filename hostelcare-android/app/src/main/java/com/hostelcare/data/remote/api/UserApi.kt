package com.hostelcare.data.remote.api

import com.hostelcare.data.remote.dto.ApiResponse
import com.hostelcare.data.remote.dto.StaffUserDto
import com.hostelcare.data.remote.dto.UpdateProfileRequest
import com.hostelcare.data.remote.dto.UserProfileDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH

interface UserApi {

    @GET("users/me")
    suspend fun getProfile(): Response<ApiResponse<UserProfileDto>>

    @PATCH("users/me")
    suspend fun updateProfile(
        @Body request: UpdateProfileRequest
    ): Response<ApiResponse<UserProfileDto>>

    @GET("users/staff")
    suspend fun getStaff(): Response<ApiResponse<List<StaffUserDto>>>
}
