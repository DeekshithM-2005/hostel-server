package com.hostelcare.data.remote.api

import com.hostelcare.data.remote.dto.ApiResponse
import com.hostelcare.data.remote.dto.AuthResponseData
import com.hostelcare.data.remote.dto.ForgotPasswordRequest
import com.hostelcare.data.remote.dto.LoginRequest
import com.hostelcare.data.remote.dto.LogoutRequest
import com.hostelcare.data.remote.dto.RefreshTokenRequest
import com.hostelcare.data.remote.dto.RegisterRequest
import com.hostelcare.data.remote.dto.ResetPasswordRequest
import com.hostelcare.data.remote.dto.TokenRefreshData
import com.hostelcare.data.remote.dto.UserDto
import com.hostelcare.data.remote.dto.VerifyOtpRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface AuthApi {

    @POST("auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): Response<ApiResponse<Any>>

    @POST("auth/verify-otp")
    suspend fun verifyOtp(
        @Body request: VerifyOtpRequest
    ): Response<ApiResponse<AuthResponseData>>

    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<ApiResponse<AuthResponseData>>

    @POST("auth/refresh")
    suspend fun refresh(
        @Body request: RefreshTokenRequest
    ): Response<ApiResponse<TokenRefreshData>>

    @POST("auth/logout")
    suspend fun logout(
        @Body request: LogoutRequest = LogoutRequest()
    ): Response<ApiResponse<Any>>

    @POST("auth/forgot-password")
    suspend fun forgotPassword(
        @Body request: ForgotPasswordRequest
    ): Response<ApiResponse<Any>>

    @POST("auth/reset-password")
    suspend fun resetPassword(
        @Body request: ResetPasswordRequest
    ): Response<ApiResponse<Any>>

    @GET("users/me")
    suspend fun getProfile(): Response<ApiResponse<UserDto>>
}
