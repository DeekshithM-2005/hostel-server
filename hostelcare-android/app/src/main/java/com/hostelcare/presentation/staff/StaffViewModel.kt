package com.hostelcare.presentation.staff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.repository.ComplaintRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StaffUiState(
    val assignedComplaints: List<Complaint> = emptyList(),
    val filteredComplaints: List<Complaint> = emptyList(),
    val selectedFilter: ComplaintStatus? = null,
    val isLoading: Boolean = false,
    val isUpdating: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val selectedComplaintForResolution: Complaint? = null,
    val showResolveDialog: Boolean = false
) {
    val totalAssigned: Int get() = assignedComplaints.size
    val pendingCount: Int get() = assignedComplaints.count { it.status == ComplaintStatus.ASSIGNED }
    val inProgressCount: Int get() = assignedComplaints.count { it.status == ComplaintStatus.IN_PROGRESS }
    val resolvedCount: Int get() = assignedComplaints.count { it.status == ComplaintStatus.RESOLVED || it.status == ComplaintStatus.CLOSED }
}

@HiltViewModel
class StaffViewModel @Inject constructor(
    private val complaintRepository: ComplaintRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StaffUiState())
    val uiState: StateFlow<StaffUiState> = _uiState.asStateFlow()

    init {
        loadAssignedTickets()
    }

    fun loadAssignedTickets() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = complaintRepository.refreshComplaints()) {
                is NetworkResult.Success -> {
                    val tickets = result.data
                    _uiState.update { state ->
                        state.copy(
                            assignedComplaints = tickets,
                            filteredComplaints = filterTickets(tickets, state.selectedFilter),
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

    fun setFilter(status: ComplaintStatus?) {
        _uiState.update { state ->
            state.copy(
                selectedFilter = status,
                filteredComplaints = filterTickets(state.assignedComplaints, status)
            )
        }
    }

    private fun filterTickets(list: List<Complaint>, status: ComplaintStatus?): List<Complaint> {
        return if (status == null) list else list.filter { it.status == status }
    }

    fun startWork(complaintId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdating = true, errorMessage = null) }
            val result = complaintRepository.updateComplaintStatus(
                id = complaintId,
                status = ComplaintStatus.IN_PROGRESS,
                comment = "Staff member has commenced maintenance work"
            )
            when (result) {
                is NetworkResult.Success -> {
                    _uiState.update { state ->
                        val updated = state.assignedComplaints.map { if (it.id == complaintId) result.data else it }
                        state.copy(
                            assignedComplaints = updated,
                            filteredComplaints = filterTickets(updated, state.selectedFilter),
                            isUpdating = false,
                            successMessage = "Ticket marked as In Progress"
                        )
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isUpdating = false, errorMessage = result.message) }
                }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun openResolveDialog(complaint: Complaint) {
        _uiState.update {
            it.copy(
                selectedComplaintForResolution = complaint,
                showResolveDialog = true
            )
        }
    }

    fun dismissResolveDialog() {
        _uiState.update {
            it.copy(
                selectedComplaintForResolution = null,
                showResolveDialog = false
            )
        }
    }

    fun resolveTicket(resolutionNotes: String) {
        val complaint = _uiState.value.selectedComplaintForResolution ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isUpdating = true, errorMessage = null) }
            val result = complaintRepository.updateComplaintStatus(
                id = complaint.id,
                status = ComplaintStatus.RESOLVED,
                comment = resolutionNotes
            )
            when (result) {
                is NetworkResult.Success -> {
                    _uiState.update { state ->
                        val updated = state.assignedComplaints.map { if (it.id == complaint.id) result.data else it }
                        state.copy(
                            assignedComplaints = updated,
                            filteredComplaints = filterTickets(updated, state.selectedFilter),
                            isUpdating = false,
                            showResolveDialog = false,
                            selectedComplaintForResolution = null,
                            successMessage = "Ticket resolved successfully!"
                        )
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isUpdating = false, errorMessage = result.message) }
                }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
