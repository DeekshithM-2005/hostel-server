package com.hostelcare.data.remote.api

import com.hostelcare.data.remote.dto.AddCommentRequest
import com.hostelcare.data.remote.dto.ApiResponse
import com.hostelcare.data.remote.dto.CommentDto
import com.hostelcare.data.remote.dto.ComplaintDto
import com.hostelcare.data.remote.dto.ComplaintListResponseData
import com.hostelcare.data.remote.dto.ReopenComplaintRequest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ComplaintApi {

    @GET("complaints")
    suspend fun getComplaints(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 10,
        @Query("status") status: String? = null,
        @Query("priority") priority: String? = null,
        @Query("type") type: String? = null,
        @Query("category") category: String? = null,
        @Query("search") search: String? = null
    ): Response<ApiResponse<ComplaintListResponseData>>

    @GET("complaints/{id}")
    suspend fun getComplaintById(
        @Path("id") id: String
    ): Response<ApiResponse<ComplaintDto>>

    @Multipart
    @POST("complaints")
    suspend fun createComplaint(
        @Part("category") category: RequestBody,
        @Part("title") title: RequestBody,
        @Part("description") description: RequestBody,
        @Part("priority") priority: RequestBody,
        @Part("isAnonymous") isAnonymous: RequestBody? = null,
        @Part images: List<MultipartBody.Part>? = null
    ): Response<ApiResponse<ComplaintDto>>

    @POST("complaints/{id}/reopen")
    suspend fun reopenComplaint(
        @Path("id") id: String,
        @Body request: ReopenComplaintRequest
    ): Response<ApiResponse<ComplaintDto>>

    @POST("complaints/{id}/comments")
    suspend fun addComment(
        @Path("id") id: String,
        @Body request: AddCommentRequest
    ): Response<ApiResponse<CommentDto>>

    @GET("complaints/{id}/comments")
    suspend fun getComments(
        @Path("id") id: String
    ): Response<ApiResponse<List<CommentDto>>>

    @retrofit2.http.PATCH("complaints/{id}/status")
    suspend fun updateComplaintStatus(
        @Path("id") id: String,
        @Body request: com.hostelcare.data.remote.dto.UpdateComplaintStatusRequest
    ): Response<ApiResponse<ComplaintDto>>
}
