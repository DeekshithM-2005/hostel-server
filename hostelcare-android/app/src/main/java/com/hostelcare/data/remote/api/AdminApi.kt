package com.hostelcare.data.remote.api

import com.hostelcare.data.remote.dto.AdminUserDto
import com.hostelcare.data.remote.dto.AnalyticsOverviewDto
import com.hostelcare.data.remote.dto.ApiResponse
import com.hostelcare.data.remote.dto.AuditLogDto
import com.hostelcare.data.remote.dto.CategoryAnalyticsDto
import com.hostelcare.data.remote.dto.EscalatedComplaintDto
import com.hostelcare.data.remote.dto.EscalationTriggerResultDto
import com.hostelcare.data.remote.dto.MessRatingTrendDto
import com.hostelcare.data.remote.dto.RevealIdentityDto
import com.hostelcare.data.remote.dto.SlaBreachesDto
import com.hostelcare.data.remote.dto.UpdateUserStatusRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface AdminApi {

    @GET("admin/analytics/overview")
    suspend fun getAnalyticsOverview(): Response<ApiResponse<AnalyticsOverviewDto>>

    @GET("admin/analytics/categories")
    suspend fun getComplaintsByCategory(): Response<ApiResponse<List<CategoryAnalyticsDto>>>

    @GET("admin/analytics/sla-breaches")
    suspend fun getSlaBreaches(): Response<ApiResponse<SlaBreachesDto>>

    @GET("admin/analytics/mess-trends")
    suspend fun getMessRatingTrends(): Response<ApiResponse<List<MessRatingTrendDto>>>

    @GET("admin/escalations")
    suspend fun getEscalatedComplaints(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<ApiResponse<List<EscalatedComplaintDto>>>

    @POST("admin/escalations/trigger")
    suspend fun triggerEscalationCheck(): Response<ApiResponse<EscalationTriggerResultDto>>

    @GET("admin/complaints/{id}/reveal-identity")
    suspend fun revealAnonymousIdentity(
        @Path("id") complaintId: String
    ): Response<ApiResponse<RevealIdentityDto>>

    @GET("admin/users")
    suspend fun getUsers(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("role") role: String? = null,
        @Query("isActive") isActive: String? = null
    ): Response<ApiResponse<List<AdminUserDto>>>

    @PATCH("admin/users/{id}/status")
    suspend fun updateUserStatus(
        @Path("id") userId: String,
        @Body request: UpdateUserStatusRequest
    ): Response<ApiResponse<AdminUserDto>>

    @GET("admin/audit-logs")
    suspend fun getAuditLogs(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 30,
        @Query("action") action: String? = null
    ): Response<ApiResponse<List<AuditLogDto>>>
}
