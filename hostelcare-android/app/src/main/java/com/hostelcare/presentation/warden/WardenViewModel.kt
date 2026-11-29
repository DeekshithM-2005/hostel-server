package com.hostelcare.presentation.warden

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.StaffMember
import com.hostelcare.domain.repository.ComplaintRepository
import com.hostelcare.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WardenUiState(
    val complaints: List<Complaint> = emptyList(),
    val filteredComplaints: List<Complaint> = emptyList(),
    val staffMembers: List<StaffMember> = emptyList(),
    val selectedStatusFilter: ComplaintStatus? = null,
    val isLoading: Boolean = false,
    val isActionLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val selectedComplaintForAction: Complaint? = null,
    val showStatusDialog: Boolean = false
) {
    val totalCount: Int get() = complaints.size
    val openCount: Int get() = complaints.count { it.status == ComplaintStatus.OPEN }
    val inProgressCount: Int get() = complaints.count { it.status == ComplaintStatus.IN_PROGRESS || it.status == ComplaintStatus.ASSIGNED }
    val escalatedCount: Int get() = complaints.count { it.status == ComplaintStatus.ESCALATED }
    val resolvedCount: Int get() = complaints.count { it.status == ComplaintStatus.RESOLVED || it.status == ComplaintStatus.CLOSED }
}

@HiltViewModel
class WardenViewModel @Inject constructor(
    private val complaintRepository: ComplaintRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WardenUiState())
    val uiState: StateFlow<WardenUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        loadComplaints()
        loadStaffMembers()
    }

    fun loadComplaints() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = complaintRepository.refreshComplaints()) {
                is NetworkResult.Success -> {
                    val list = result.data
                    _uiState.update { state ->
                        state.copy(
                            complaints = list,
                            filteredComplaints = filterComplaints(list, state.selectedStatusFilter),
                            isLoading = false
                        )
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun loadStaffMembers() {
        viewModelScope.launch {
            when (val result = userRepository.getStaff()) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(staffMembers = result.data) }
                }
                is NetworkResult.Error -> {
                    // Non-fatal, staff can be reloaded
                }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun setStatusFilter(status: ComplaintStatus?) {
        _uiState.update { state ->
            state.copy(
                selectedStatusFilter = status,
                filteredComplaints = filterComplaints(state.complaints, status)
            )
        }
    }

    private fun filterComplaints(list: List<Complaint>, status: ComplaintStatus?): List<Complaint> {
        return if (status == null) list else list.filter { it.status == status }
    }

    fun openStatusTransitionDialog(complaint: Complaint) {
        _uiState.update {
            it.copy(
                selectedComplaintForAction = complaint,
                showStatusDialog = true,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun dismissStatusDialog() {
        _uiState.update {
            it.copy(
                selectedComplaintForAction = null,
                showStatusDialog = false
            )
        }
    }

    fun updateComplaintStatus(
        newStatus: ComplaintStatus,
        comment: String?,
        assignedStaffId: String? = null
    ) {
        val complaint = _uiState.value.selectedComplaintForAction ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }
            val result = complaintRepository.updateComplaintStatus(
                id = complaint.id,
                status = newStatus,
                comment = comment,
                assignedTo = assignedStaffId
            )
            when (result) {
                is NetworkResult.Success -> {
                    _uiState.update { state ->
                        val updatedList = state.complaints.map {
                            if (it.id == complaint.id) result.data else it
                        }
                        state.copy(
                            complaints = updatedList,
                            filteredComplaints = filterComplaints(updatedList, state.selectedStatusFilter),
                            isActionLoading = false,
                            showStatusDialog = false,
                            selectedComplaintForAction = null,
                            successMessage = "Complaint status updated to ${newStatus.displayName}"
                        )
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isActionLoading = false, errorMessage = result.message) }
                }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
