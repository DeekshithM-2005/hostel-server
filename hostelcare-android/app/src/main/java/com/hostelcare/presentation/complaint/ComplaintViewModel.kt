package com.hostelcare.presentation.complaint

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.hostelcare.data.local.preferences.TokenStore
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.Comment
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.Priority
import com.hostelcare.domain.repository.ComplaintRepository
import com.hostelcare.util.ImageCompressor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ComplaintViewModel @Inject constructor(
    private val complaintRepository: ComplaintRepository,
    private val tokenStore: TokenStore
) : ViewModel() {

    // Filter states
    val selectedStatus = MutableStateFlow<ComplaintStatus?>(null)
    val selectedPriority = MutableStateFlow<Priority?>(null)
    val searchQuery = MutableStateFlow("")

    val studentName: String = tokenStore.getUserName() ?: "Student"
    val studentEmail: String = tokenStore.getUserEmail() ?: ""
    val studentRoom: String = "Room B-302" // default/cached room

    // Offline cached complaints
    val offlineComplaints: StateFlow<List<Complaint>> = complaintRepository.getOfflineComplaints()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Paged complaints flow reacting to filters
    val complaintsPagingFlow: Flow<PagingData<Complaint>> = combine(
        selectedStatus,
        selectedPriority,
        searchQuery
    ) { status, priority, query ->
        Triple(status, priority, query)
    }.flatMapLatest { (status, priority, query) ->
        complaintRepository.getComplaintsPaged(
            status = status,
            priority = priority,
            search = query.ifBlank { null }
        )
    }.cachedIn(viewModelScope)

    // Detail state
    private val _detailState = MutableStateFlow<NetworkResult<Complaint>?>(null)
    val detailState: StateFlow<NetworkResult<Complaint>?> = _detailState.asStateFlow()

    // Create state
    private val _createState = MutableStateFlow<NetworkResult<Complaint>?>(null)
    val createState: StateFlow<NetworkResult<Complaint>?> = _createState.asStateFlow()

    // Reopen state
    private val _reopenState = MutableStateFlow<NetworkResult<Complaint>?>(null)
    val reopenState: StateFlow<NetworkResult<Complaint>?> = _reopenState.asStateFlow()

    // Add comment state
    private val _commentState = MutableStateFlow<NetworkResult<Comment>?>(null)
    val commentState: StateFlow<NetworkResult<Comment>?> = _commentState.asStateFlow()

    fun setStatusFilter(status: ComplaintStatus?) {
        selectedStatus.value = status
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun loadComplaintDetail(id: String) {
        viewModelScope.launch {
            _detailState.value = NetworkResult.Loading
            _detailState.value = complaintRepository.getComplaintById(id)
        }
    }

    fun createComplaint(
        context: Context,
        category: String,
        title: String,
        description: String,
        priority: Priority,
        imageUris: List<Uri>
    ) {
        viewModelScope.launch {
            _createState.value = NetworkResult.Loading

            // Compress image files
            val compressedFiles = mutableListOf<File>()
            for (uri in imageUris) {
                val file = ImageCompressor.compressImage(context, uri)
                if (file != null) {
                    compressedFiles.add(file)
                }
            }

            val result = complaintRepository.createRoomComplaint(
                category = category,
                title = title,
                description = description,
                priority = priority,
                imageFiles = compressedFiles
            )
            _createState.value = result
        }
    }

    fun reopenComplaint(id: String, reason: String) {
        viewModelScope.launch {
            _reopenState.value = NetworkResult.Loading
            val result = complaintRepository.reopenComplaint(id, reason)
            _reopenState.value = result
            if (result is NetworkResult.Success) {
                _detailState.value = NetworkResult.Success(result.data)
            }
        }
    }

    fun addComment(id: String, commentText: String) {
        if (commentText.isBlank()) return

        viewModelScope.launch {
            _commentState.value = NetworkResult.Loading
            val result = complaintRepository.addComment(id, commentText.trim())
            _commentState.value = result

            if (result is NetworkResult.Success) {
                // Refresh detail to show new comment in timeline
                loadComplaintDetail(id)
            }
        }
    }

    fun resetCreateState() {
        _createState.value = null
    }

    fun resetReopenState() {
        _reopenState.value = null
    }

    fun refresh() {
        viewModelScope.launch {
            complaintRepository.refreshComplaints()
        }
    }
}
