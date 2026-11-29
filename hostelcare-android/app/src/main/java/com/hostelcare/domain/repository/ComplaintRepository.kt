package com.hostelcare.domain.repository

import androidx.paging.PagingData
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.Comment
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.Priority
import kotlinx.coroutines.flow.Flow
import java.io.File

interface ComplaintRepository {

    fun getComplaintsPaged(
        status: ComplaintStatus? = null,
        priority: Priority? = null,
        category: String? = null,
        search: String? = null
    ): Flow<PagingData<Complaint>>

    fun getOfflineComplaints(): Flow<List<Complaint>>

    suspend fun getComplaintById(id: String): NetworkResult<Complaint>

    suspend fun createRoomComplaint(
        category: String,
        title: String,
        description: String,
        priority: Priority,
        imageFiles: List<File> = emptyList()
    ): NetworkResult<Complaint>

    suspend fun reopenComplaint(id: String, reason: String): NetworkResult<Complaint>

    suspend fun addComment(id: String, comment: String, isInternal: Boolean = false): NetworkResult<Comment>

    suspend fun updateComplaintStatus(
        id: String,
        status: ComplaintStatus,
        comment: String? = null,
        assignedTo: String? = null
    ): NetworkResult<Complaint>

    suspend fun refreshComplaints(): NetworkResult<List<Complaint>>
}
