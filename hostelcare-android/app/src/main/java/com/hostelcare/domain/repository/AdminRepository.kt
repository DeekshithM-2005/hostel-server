package com.hostelcare.domain.repository

import com.hostelcare.data.remote.NetworkResult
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

interface AdminRepository {
    suspend fun getAnalyticsOverview(): NetworkResult<AnalyticsOverview>
    suspend fun getComplaintsByCategory(): NetworkResult<List<CategoryAnalytics>>
    suspend fun getSlaBreaches(): NetworkResult<SlaBreachSummary>
    suspend fun getMessRatingTrends(): NetworkResult<List<MessRatingTrend>>
    suspend fun getEscalatedComplaints(page: Int = 1, limit: Int = 30): NetworkResult<List<EscalatedComplaint>>
    suspend fun triggerEscalationCheck(): NetworkResult<EscalationTriggerResult>
    suspend fun revealAnonymousIdentity(complaintId: String): NetworkResult<RevealedIdentity>
    suspend fun getUsers(
        page: Int = 1,
        limit: Int = 50,
        role: Role? = null,
        isActive: Boolean? = null
    ): NetworkResult<AdminUserPage>
    suspend fun updateUserStatus(userId: String, isActive: Boolean): NetworkResult<AdminUser>
    suspend fun getAuditLogs(page: Int = 1, limit: Int = 30): NetworkResult<List<AuditLogEntry>>
}
