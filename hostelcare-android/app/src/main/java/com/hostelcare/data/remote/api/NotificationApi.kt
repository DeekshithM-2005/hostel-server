package com.hostelcare.data.remote.api

import com.hostelcare.data.remote.dto.ApiResponse
import com.hostelcare.data.remote.dto.NotificationDto
import com.hostelcare.data.remote.dto.UnreadCountDto
import com.hostelcare.data.remote.dto.UpdateFcmTokenRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface NotificationApi {

    @GET("notifications")
    suspend fun getNotifications(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("unreadOnly") unreadOnly: Boolean? = null
    ): Response<ApiResponse<List<NotificationDto>>>

    @GET("notifications/unread-count")
    suspend fun getUnreadCount(): Response<ApiResponse<UnreadCountDto>>

    @PATCH("notifications/read-all")
    suspend fun markAllAsRead(): Response<ApiResponse<Any>>

    @PATCH("notifications/{id}/read")
    suspend fun markAsRead(
        @Path("id") id: String
    ): Response<ApiResponse<NotificationDto>>

    @POST("notifications/fcm-token")
    suspend fun updateFcmToken(
        @Body request: UpdateFcmTokenRequest
    ): Response<ApiResponse<Any>>
}
