package com.hostelcare.data.remote.api

import com.hostelcare.data.remote.dto.AggregatedRatingsDto
import com.hostelcare.data.remote.dto.ApiResponse
import com.hostelcare.data.remote.dto.ComplaintDto
import com.hostelcare.data.remote.dto.CreateMessComplaintRequest
import com.hostelcare.data.remote.dto.MenuDto
import com.hostelcare.data.remote.dto.RateMealRequest
import com.hostelcare.data.remote.dto.UpvoteResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface MessApi {

    @GET("mess/menu")
    suspend fun getMenu(
        @Query("date") date: String? = null
    ): Response<ApiResponse<List<MenuDto>>>

    @POST("mess/menu/{menuId}/rate")
    suspend fun rateMeal(
        @Path("menuId") menuId: String,
        @Body request: RateMealRequest
    ): Response<ApiResponse<Any>>

    @GET("mess/menu/{menuId}/ratings")
    suspend fun getAggregatedRatings(
        @Path("menuId") menuId: String
    ): Response<ApiResponse<AggregatedRatingsDto>>

    @POST("mess/complaints")
    suspend fun createMessComplaint(
        @Body request: CreateMessComplaintRequest
    ): Response<ApiResponse<ComplaintDto>>

    @POST("mess/complaints/{id}/upvote")
    suspend fun upvoteComplaint(
        @Path("id") id: String
    ): Response<ApiResponse<UpvoteResponseDto>>

    @DELETE("mess/complaints/{id}/upvote")
    suspend fun removeUpvote(
        @Path("id") id: String
    ): Response<ApiResponse<UpvoteResponseDto>>

    @POST("mess/menu")
    suspend fun createMenu(
        @Body request: com.hostelcare.data.remote.dto.CreateMenuRequest
    ): Response<ApiResponse<MenuDto>>

    @retrofit2.http.PATCH("mess/menu/{id}")
    suspend fun updateMenu(
        @Path("id") id: String,
        @Body request: com.hostelcare.data.remote.dto.UpdateMenuRequest
    ): Response<ApiResponse<MenuDto>>

    @DELETE("mess/menu/{id}")
    suspend fun deleteMenu(
        @Path("id") id: String
    ): Response<ApiResponse<Any>>
}
