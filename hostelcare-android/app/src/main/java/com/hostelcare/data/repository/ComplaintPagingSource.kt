package com.hostelcare.data.repository

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.hostelcare.data.local.db.dao.ComplaintDao
import com.hostelcare.data.local.db.entity.ComplaintEntity
import com.hostelcare.data.remote.api.ComplaintApi
import com.hostelcare.data.remote.dto.ComplaintDto
import com.hostelcare.domain.model.Attachment
import com.hostelcare.domain.model.Comment
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.ComplaintType
import com.hostelcare.domain.model.Priority
import com.hostelcare.domain.model.StatusHistory
import timber.log.Timber

class ComplaintPagingSource(
    private val api: ComplaintApi,
    private val dao: ComplaintDao,
    private val status: ComplaintStatus? = null,
    private val priority: Priority? = null,
    private val category: String? = null,
    private val search: String? = null
) : PagingSource<Int, Complaint>() {

    override fun getRefreshKey(state: PagingState<Int, Complaint>): Int? {
        return state.anchorPosition?.let { anchor ->
            state.closestPageToPosition(anchor)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(anchor)?.nextKey?.minus(1)
        }
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Complaint> {
        val page = params.key ?: 1
        return try {
            val response = api.getComplaints(
                page = page,
                limit = params.loadSize,
                status = status?.name,
                priority = priority?.name,
                category = category,
                search = search
            )

            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()?.data
                val dtos = data?.complaints ?: emptyList()
                val complaints = dtos.map { it.toDomain() }

                // Cache page 1 to Room for offline reading
                if (page == 1 && status == null && search.isNullOrBlank()) {
                    dao.insertComplaints(complaints.map { ComplaintEntity.fromDomain(it) })
                }

                val totalPages = data?.pagination?.totalPages ?: 1
                val nextKey = if (page >= totalPages || complaints.isEmpty()) null else page + 1
                val prevKey = if (page <= 1) null else page - 1

                LoadResult.Page(
                    data = complaints,
                    prevKey = prevKey,
                    nextKey = nextKey
                )
            } else {
                val errorMsg = response.body()?.error ?: "Failed to load complaints (${response.code()})"
                LoadResult.Error(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Timber.e(e, "Error loading complaints page $page")
            LoadResult.Error(e)
        }
    }

    private fun ComplaintDto.toDomain(): Complaint {
        return Complaint(
            id = id,
            type = runCatching { ComplaintType.valueOf(type) }.getOrDefault(ComplaintType.ROOM),
            category = category,
            title = title,
            description = description,
            priority = runCatching { Priority.valueOf(priority) }.getOrDefault(Priority.MEDIUM),
            status = runCatching { ComplaintStatus.valueOf(status) }.getOrDefault(ComplaintStatus.OPEN),
            isAnonymous = isAnonymous,
            studentId = studentId,
            hostelId = hostelId,
            blockId = blockId,
            roomNumber = roomNumber,
            assignedToId = assignedToId,
            upvotesCount = upvotesCount,
            createdAt = createdAt,
            updatedAt = updatedAt,
            attachments = attachments?.map {
                Attachment(
                    id = it.id,
                    complaintId = it.complaintId,
                    fileKey = it.fileKey,
                    fileUrl = it.fileUrl,
                    originalName = it.originalName,
                    mimeType = it.mimeType,
                    fileSize = it.fileSize,
                    createdAt = it.createdAt
                )
            } ?: emptyList(),
            statusHistory = statusHistory?.map {
                StatusHistory(
                    id = it.id,
                    complaintId = it.complaintId,
                    fromStatus = it.fromStatus?.let { s -> runCatching { ComplaintStatus.valueOf(s) }.getOrNull() },
                    toStatus = runCatching { ComplaintStatus.valueOf(it.toStatus) }.getOrDefault(ComplaintStatus.OPEN),
                    changedById = it.changedById,
                    changedByName = it.changedByName,
                    reason = it.reason,
                    createdAt = it.createdAt
                )
            } ?: emptyList(),
            comments = comments?.map {
                Comment(
                    id = it.id,
                    complaintId = it.complaintId,
                    userId = it.userId,
                    userName = it.userName,
                    userRole = it.userRole,
                    comment = it.comment,
                    isInternal = it.isInternal,
                    createdAt = it.createdAt
                )
            } ?: emptyList()
        )
    }
}
