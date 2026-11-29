package com.hostelcare.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.hostelcare.data.local.db.dao.ComplaintDao
import com.hostelcare.data.local.db.entity.ComplaintEntity
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.data.remote.api.ComplaintApi
import com.hostelcare.data.remote.dto.AddCommentRequest
import com.hostelcare.data.remote.dto.ComplaintDto
import com.hostelcare.data.remote.dto.ReopenComplaintRequest
import com.hostelcare.domain.model.Attachment
import com.hostelcare.domain.model.Comment
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.ComplaintType
import com.hostelcare.domain.model.Priority
import com.hostelcare.domain.model.StatusHistory
import com.hostelcare.domain.repository.ComplaintRepository
import com.hostelcare.util.ImageCompressor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ComplaintRepositoryImpl @Inject constructor(
    private val complaintApi: ComplaintApi,
    private val complaintDao: ComplaintDao
) : ComplaintRepository {

    override fun getComplaintsPaged(
        status: ComplaintStatus?,
        priority: Priority?,
        category: String?,
        search: String?
    ): Flow<PagingData<Complaint>> {
        return Pager(
            config = PagingConfig(
                pageSize = 10,
                prefetchDistance = 2,
                enablePlaceholders = false
            ),
            pagingSourceFactory = {
                ComplaintPagingSource(
                    api = complaintApi,
                    dao = complaintDao,
                    status = status,
                    priority = priority,
                    category = category,
                    search = search
                )
            }
        ).flow
    }

    override fun getOfflineComplaints(): Flow<List<Complaint>> {
        return complaintDao.getAllComplaints().map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun getComplaintById(id: String): NetworkResult<Complaint> {
        return try {
            val response = complaintApi.getComplaintById(id)
            if (response.isSuccessful && response.body()?.success == true) {
                val dto = response.body()?.data
                if (dto != null) {
                    val domainComplaint = dto.toDomain()
                    // Update cache
                    complaintDao.insertComplaint(ComplaintEntity.fromDomain(domainComplaint))
                    NetworkResult.Success(domainComplaint)
                } else {
                    fallbackFromCache(id, "Complaint not found on server")
                }
            } else {
                fallbackFromCache(id, response.body()?.error ?: "Failed to fetch complaint")
            }
        } catch (e: Exception) {
            Timber.e(e, "Network error fetching complaint $id, checking cache")
            fallbackFromCache(id, e.localizedMessage ?: "Network error")
        }
    }

    override suspend fun createRoomComplaint(
        category: String,
        title: String,
        description: String,
        priority: Priority,
        imageFiles: List<File>
    ): NetworkResult<Complaint> {
        return try {
            val categoryPart = category.toRequestBody("text/plain".toMediaTypeOrNull())
            val titlePart = title.toRequestBody("text/plain".toMediaTypeOrNull())
            val descPart = description.toRequestBody("text/plain".toMediaTypeOrNull())
            val priorityPart = priority.name.toRequestBody("text/plain".toMediaTypeOrNull())

            val imageParts = imageFiles.map { file ->
                ImageCompressor.toMultipartPart(file, "images")
            }

            val response = complaintApi.createComplaint(
                category = categoryPart,
                title = titlePart,
                description = descPart,
                priority = priorityPart,
                images = imageParts.ifEmpty { null }
            )

            if (response.isSuccessful && response.body()?.success == true) {
                val created = response.body()?.data?.toDomain()
                if (created != null) {
                    complaintDao.insertComplaint(ComplaintEntity.fromDomain(created))
                    NetworkResult.Success(created)
                } else {
                    NetworkResult.Error("No complaint data returned from server")
                }
            } else {
                NetworkResult.Error(
                    response.body()?.error ?: "Failed to create complaint (${response.code()})",
                    code = response.code()
                )
            }
        } catch (e: Exception) {
            Timber.e(e, "Error creating room complaint")
            NetworkResult.Error(e.localizedMessage ?: "Network error creating complaint", cause = e)
        }
    }

    override suspend fun reopenComplaint(id: String, reason: String): NetworkResult<Complaint> {
        return try {
            val response = complaintApi.reopenComplaint(id, ReopenComplaintRequest(reason))
            if (response.isSuccessful && response.body()?.success == true) {
                val updated = response.body()?.data?.toDomain()
                if (updated != null) {
                    complaintDao.insertComplaint(ComplaintEntity.fromDomain(updated))
                    NetworkResult.Success(updated)
                } else {
                    NetworkResult.Error("No updated complaint data returned")
                }
            } else {
                NetworkResult.Error(
                    response.body()?.error ?: "Failed to reopen complaint",
                    code = response.code()
                )
            }
        } catch (e: Exception) {
            Timber.e(e, "Error reopening complaint")
            NetworkResult.Error(e.localizedMessage ?: "Network error reopening complaint", cause = e)
        }
    }

    override suspend fun addComment(id: String, comment: String, isInternal: Boolean): NetworkResult<Comment> {
        return try {
            val response = complaintApi.addComment(id, AddCommentRequest(content = comment, isInternal = isInternal))
            if (response.isSuccessful && response.body()?.success == true) {
                val commentDto = response.body()?.data
                if (commentDto != null) {
                    val domainComment = Comment(
                        id = commentDto.id,
                        complaintId = commentDto.complaintId,
                        userId = commentDto.userId,
                        userName = commentDto.userName,
                        userRole = commentDto.userRole,
                        comment = commentDto.comment,
                        isInternal = commentDto.isInternal,
                        createdAt = commentDto.createdAt
                    )
                    NetworkResult.Success(domainComment)
                } else {
                    NetworkResult.Error("Comment could not be added")
                }
            } else {
                NetworkResult.Error(response.body()?.error ?: "Failed to add comment")
            }
        } catch (e: Exception) {
            Timber.e(e, "Error adding comment")
            NetworkResult.Error(e.localizedMessage ?: "Network error adding comment", cause = e)
        }
    }

    override suspend fun updateComplaintStatus(
        id: String,
        status: ComplaintStatus,
        comment: String?,
        assignedTo: String?
    ): NetworkResult<Complaint> {
        return try {
            val response = complaintApi.updateComplaintStatus(
                id = id,
                request = com.hostelcare.data.remote.dto.UpdateComplaintStatusRequest(
                    status = status.name,
                    comment = comment,
                    assignedTo = assignedTo
                )
            )
            if (response.isSuccessful && response.body()?.data != null) {
                val complaint = response.body()!!.data!!.toDomain()
                complaintDao.insertComplaint(ComplaintEntity.fromDomain(complaint))
                NetworkResult.Success(complaint)
            } else {
                NetworkResult.Error(response.body()?.message ?: response.body()?.error ?: "Failed to update complaint status")
            }
        } catch (e: Exception) {
            Timber.e(e, "Error updating status")
            NetworkResult.Error(e.localizedMessage ?: "Network error updating status", cause = e)
        }
    }

    override suspend fun refreshComplaints(): NetworkResult<List<Complaint>> {
        return try {
            val response = complaintApi.getComplaints(page = 1, limit = 20)
            if (response.isSuccessful && response.body()?.success == true) {
                val complaints = response.body()?.data?.complaints?.map { it.toDomain() } ?: emptyList()
                complaintDao.insertComplaints(complaints.map { ComplaintEntity.fromDomain(it) })
                NetworkResult.Success(complaints)
            } else {
                NetworkResult.Error(response.body()?.error ?: "Failed to refresh complaints")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.localizedMessage ?: "Failed to refresh complaints", cause = e)
        }
    }

    private suspend fun fallbackFromCache(id: String, fallbackErrorMessage: String): NetworkResult<Complaint> {
        val cached = complaintDao.getComplaintByIdSync(id)
        return if (cached != null) {
            NetworkResult.Success(cached.toDomain())
        } else {
            NetworkResult.Error(fallbackErrorMessage)
        }
    }

    private fun ComplaintDto.toDomain(): Complaint = Complaint(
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
