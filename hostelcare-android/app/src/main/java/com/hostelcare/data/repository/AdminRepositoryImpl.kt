package com.hostelcare.data.repository

import com.google.gson.Gson
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.data.remote.api.AdminApi
import com.hostelcare.data.remote.dto.ApiResponse
import com.hostelcare.data.remote.dto.UpdateUserStatusRequest
import com.hostelcare.domain.model.AdminUser
import com.hostelcare.domain.model.AdminUserPage
import com.hostelcare.domain.model.AnalyticsOverview
import com.hostelcare.domain.model.AuditLogEntry
import com.hostelcare.domain.model.CategoryAnalytics
import com.hostelcare.domain.model.EscalatedComplaint
import com.hostelcare.domain.model.EscalationTriggerResult
import com.hostelcare.domain.model.MessRatingTrend
import com.hostelcare.domain.model.RevealedIdentity
import com.hostelcare.domain.model.Role
import com.hostelcare.domain.model.SlaBreachSummary
import com.hostelcare.domain.repository.AdminRepository
import retrofit2.Response
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdminRepositoryImpl @Inject constructor(
    private val api: AdminApi,
    private val gson: Gson
) : AdminRepository {

    override suspend fun getAnalyticsOverview(): NetworkResult<AnalyticsOverview> =
        execute(apiCall = { api.getAnalyticsOverview() }) { it.toDomain() }

    override suspend fun getComplaintsByCategory(): NetworkResult<List<CategoryAnalytics>> =
        execute(apiCall = { api.getComplaintsByCategory() }) { list -> list.map { it.toDomain() } }

    override suspend fun getSlaBreaches(): NetworkResult<SlaBreachSummary> =
        execute(apiCall = { api.getSlaBreaches() }) { it.toDomain() }

    override suspend fun getMessRatingTrends(): NetworkResult<List<MessRatingTrend>> =
        execute(apiCall = { api.getMessRatingTrends() }) { list -> list.map { it.toDomain() } }

    override suspend fun getEscalatedComplaints(
        page: Int,
        limit: Int
    ): NetworkResult<List<EscalatedComplaint>> =
        execute(apiCall = { api.getEscalatedComplaints(page, limit) }) { list -> list.map { it.toDomain() } }

    override suspend fun triggerEscalationCheck(): NetworkResult<EscalationTriggerResult> =
        execute(apiCall = { api.triggerEscalationCheck() }) { it.toDomain() }

    override suspend fun revealAnonymousIdentity(complaintId: String): NetworkResult<RevealedIdentity> =
        execute(apiCall = { api.revealAnonymousIdentity(complaintId) }) { it.toDomain() }

    override suspend fun getUsers(
        page: Int,
        limit: Int,
        role: Role?,
        isActive: Boolean?
    ): NetworkResult<AdminUserPage> {
        return try {
            val response = api.getUsers(
                page = page,
                limit = limit,
                role = role?.name,
                isActive = isActive?.toString()
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                NetworkResult.Success(
                    AdminUserPage(
                        items = body.data.map { it.toDomain() },
                        page = body.meta?.page ?: page,
                        total = body.meta?.total ?: body.data.size,
                        totalPages = body.meta?.totalPages ?: 1
                    )
                )
            } else {
                NetworkResult.Error(parseError(response, "Failed to load users"), response.code())
            }
        } catch (e: Exception) {
            Timber.e(e, "Admin getUsers failed")
            NetworkResult.Error(e.localizedMessage ?: "Network error loading users", cause = e)
        }
    }

    override suspend fun updateUserStatus(userId: String, isActive: Boolean): NetworkResult<AdminUser> =
        execute(apiCall = { api.updateUserStatus(userId, UpdateUserStatusRequest(isActive)) }) { it.toDomain() }

    override suspend fun getAuditLogs(page: Int, limit: Int): NetworkResult<List<AuditLogEntry>> =
        execute(apiCall = { api.getAuditLogs(page, limit) }) { list -> list.map { it.toDomain() } }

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
                NetworkResult.Error(parseError(response, "Admin operation failed"), response.code())
            }
        } catch (e: Exception) {
            Timber.e(e, "Admin API call failed")
            NetworkResult.Error(e.localizedMessage ?: "Network error", cause = e)
        }
    }

    private fun <T> parseError(response: Response<ApiResponse<T>>, fallback: String): String {
        val errorStr = response.errorBody()?.string()
        val parsed = errorStr?.let {
            runCatching { gson.fromJson(it, ApiResponse::class.java) }.getOrNull()
        }
        return parsed?.error ?: parsed?.message ?: response.body()?.message ?: "$fallback (${response.code()})"
    }
}
