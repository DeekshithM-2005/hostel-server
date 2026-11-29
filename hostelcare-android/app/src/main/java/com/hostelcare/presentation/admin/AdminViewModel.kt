package com.hostelcare.presentation.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.AdminUser
import com.hostelcare.domain.model.AnalyticsOverview
import com.hostelcare.domain.model.AuditLogEntry
import com.hostelcare.domain.model.CategoryAnalytics
import com.hostelcare.domain.model.EscalatedComplaint
import com.hostelcare.domain.model.EscalationTriggerResult
import com.hostelcare.domain.model.HostelBlockDetail
import com.hostelcare.domain.model.HostelItem
import com.hostelcare.domain.model.HostelRoomDetail
import com.hostelcare.domain.model.MessRatingTrend
import com.hostelcare.domain.model.RevealedIdentity
import com.hostelcare.domain.model.Role
import com.hostelcare.domain.model.SlaBreachSummary
import com.hostelcare.domain.repository.AdminRepository
import com.hostelcare.domain.repository.HostelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AdminUiState(
    // Analytics
    val overview: AnalyticsOverview = AnalyticsOverview(),
    val categoryAnalytics: List<CategoryAnalytics> = emptyList(),
    val slaBreaches: SlaBreachSummary = SlaBreachSummary(),
    val messTrends: List<MessRatingTrend> = emptyList(),
    val isLoadingAnalytics: Boolean = false,
    val analyticsError: String? = null,

    // Escalations & Audit
    val escalatedComplaints: List<EscalatedComplaint> = emptyList(),
    val isLoadingEscalations: Boolean = false,
    val lastTriggerResult: EscalationTriggerResult? = null,
    val revealedIdentity: RevealedIdentity? = null,
    val auditLogs: List<AuditLogEntry> = emptyList(),
    val isLoadingAuditLogs: Boolean = false,

    // Hostels, Blocks, Rooms
    val hostels: List<HostelItem> = emptyList(),
    val selectedHostel: HostelItem? = null,
    val blocks: List<HostelBlockDetail> = emptyList(),
    val selectedBlock: HostelBlockDetail? = null,
    val rooms: List<HostelRoomDetail> = emptyList(),
    val isLoadingHostels: Boolean = false,
    val isLoadingBlocks: Boolean = false,
    val isLoadingRooms: Boolean = false,

    // Users
    val users: List<AdminUser> = emptyList(),
    val filteredUsers: List<AdminUser> = emptyList(),
    val selectedRoleFilter: Role? = null,
    val selectedActiveFilter: Boolean? = null,
    val userSearchQuery: String = "",
    val wardensList: List<AdminUser> = emptyList(),
    val messManagersList: List<AdminUser> = emptyList(),
    val isLoadingUsers: Boolean = false,

    // Global action state
    val isActionLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class AdminViewModel @Inject constructor(
    private val adminRepository: AdminRepository,
    private val hostelRepository: HostelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        loadAnalytics()
        loadEscalations()
        loadHostels()
        loadUsers()
    }

    fun loadAnalytics() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAnalytics = true, analyticsError = null) }
            val overviewDef = async { adminRepository.getAnalyticsOverview() }
            val categoriesDef = async { adminRepository.getComplaintsByCategory() }
            val slaDef = async { adminRepository.getSlaBreaches() }
            val messDef = async { adminRepository.getMessRatingTrends() }

            val overviewRes = overviewDef.await()
            val categoriesRes = categoriesDef.await()
            val slaRes = slaDef.await()
            val messRes = messDef.await()

            val firstError = listOf(overviewRes, categoriesRes, slaRes, messRes)
                .filterIsInstance<NetworkResult.Error>()
                .firstOrNull()?.message

            _uiState.update { state ->
                state.copy(
                    overview = (overviewRes as? NetworkResult.Success)?.data ?: state.overview,
                    categoryAnalytics = (categoriesRes as? NetworkResult.Success)?.data ?: state.categoryAnalytics,
                    slaBreaches = (slaRes as? NetworkResult.Success)?.data ?: state.slaBreaches,
                    messTrends = (messRes as? NetworkResult.Success)?.data ?: state.messTrends,
                    isLoadingAnalytics = false,
                    analyticsError = firstError
                )
            }
        }
    }

    fun loadEscalations() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingEscalations = true) }
            when (val res = adminRepository.getEscalatedComplaints()) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(escalatedComplaints = res.data, isLoadingEscalations = false)
                }
                is NetworkResult.Error -> _uiState.update {
                    it.copy(isLoadingEscalations = false, errorMessage = res.message)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun triggerEscalationCheck() {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true) }
            when (val res = adminRepository.triggerEscalationCheck()) {
                is NetworkResult.Success -> {
                    val data = res.data
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            lastTriggerResult = data,
                            successMessage = "Checked ${data.totalChecked} tickets: ${data.escalatedCount} escalated, ${data.warnedCount} warned"
                        )
                    }
                    loadEscalations()
                    loadAnalytics()
                }
                is NetworkResult.Error -> _uiState.update {
                    it.copy(isActionLoading = false, errorMessage = res.message)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun revealAnonymousIdentity(complaintId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true) }
            when (val res = adminRepository.revealAnonymousIdentity(complaintId)) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(
                        isActionLoading = false,
                        revealedIdentity = res.data,
                        successMessage = "Identity revealed and logged to audit trail"
                    )
                }
                is NetworkResult.Error -> _uiState.update {
                    it.copy(isActionLoading = false, errorMessage = res.message)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun clearRevealedIdentity() {
        _uiState.update { it.copy(revealedIdentity = null) }
    }

    fun loadAuditLogs() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAuditLogs = true) }
            when (val res = adminRepository.getAuditLogs()) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(auditLogs = res.data, isLoadingAuditLogs = false)
                }
                is NetworkResult.Error -> _uiState.update {
                    it.copy(isLoadingAuditLogs = false, errorMessage = res.message)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    // ─── Hostels, Blocks, Rooms ────────────────────────────────────

    fun loadHostels() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHostels = true) }
            when (val res = hostelRepository.getAllHostels()) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(hostels = res.data, isLoadingHostels = false)
                }
                is NetworkResult.Error -> _uiState.update {
                    it.copy(isLoadingHostels = false, errorMessage = res.message)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun selectHostel(hostel: HostelItem?) {
        _uiState.update { it.copy(selectedHostel = hostel, blocks = emptyList(), selectedBlock = null, rooms = emptyList()) }
        if (hostel != null) {
            loadBlocksForHostel(hostel.id)
        }
    }

    fun loadBlocksForHostel(hostelId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBlocks = true) }
            when (val res = hostelRepository.getBlocksByHostel(hostelId)) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(blocks = res.data, isLoadingBlocks = false)
                }
                is NetworkResult.Error -> _uiState.update {
                    it.copy(isLoadingBlocks = false, errorMessage = res.message)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun selectBlockForRooms(block: HostelBlockDetail?) {
        _uiState.update { it.copy(selectedBlock = block, rooms = emptyList()) }
        if (block != null) {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingRooms = true) }
                when (val res = hostelRepository.getRoomsByBlock(block.id)) {
                    is NetworkResult.Success -> _uiState.update {
                        it.copy(rooms = res.data, isLoadingRooms = false)
                    }
                    is NetworkResult.Error -> _uiState.update {
                        it.copy(isLoadingRooms = false, errorMessage = res.message)
                    }
                    NetworkResult.Loading -> Unit
                }
            }
        }
    }

    fun createHostel(name: String, code: String, address: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true) }
            when (val res = hostelRepository.createHostel(name.trim(), code.trim(), address?.trim()?.ifBlank { null })) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            successMessage = "Hostel ${res.data.name} created"
                        )
                    }
                    loadHostels()
                }
                is NetworkResult.Error -> _uiState.update {
                    it.copy(isActionLoading = false, errorMessage = res.message)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun createBlock(hostelId: String, name: String, code: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true) }
            when (val res = hostelRepository.createBlock(hostelId, name.trim(), code.trim())) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            successMessage = "Block ${res.data.name} added"
                        )
                    }
                    loadBlocksForHostel(hostelId)
                    loadHostels()
                }
                is NetworkResult.Error -> _uiState.update {
                    it.copy(isActionLoading = false, errorMessage = res.message)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun assignWarden(blockId: String, wardenId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true) }
            when (val res = hostelRepository.assignWarden(blockId, wardenId)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(isActionLoading = false, successMessage = "Warden assigned to block")
                    }
                    _uiState.value.selectedHostel?.id?.let { loadBlocksForHostel(it) }
                }
                is NetworkResult.Error -> _uiState.update {
                    it.copy(isActionLoading = false, errorMessage = res.message)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun assignMessManager(blockId: String, messManagerId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true) }
            when (val res = hostelRepository.assignMessManager(blockId, messManagerId)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(isActionLoading = false, successMessage = "Mess Manager assigned to block")
                    }
                    _uiState.value.selectedHostel?.id?.let { loadBlocksForHostel(it) }
                }
                is NetworkResult.Error -> _uiState.update {
                    it.copy(isActionLoading = false, errorMessage = res.message)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun createRoom(blockId: String, number: String, floor: Int, capacity: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true) }
            when (val res = hostelRepository.createRoom(blockId, number.trim(), floor, capacity)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(isActionLoading = false, successMessage = "Room ${res.data.number} created")
                    }
                    _uiState.value.selectedBlock?.let { selectBlockForRooms(it) }
                    _uiState.value.selectedHostel?.id?.let { loadBlocksForHostel(it) }
                }
                is NetworkResult.Error -> _uiState.update {
                    it.copy(isActionLoading = false, errorMessage = res.message)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    // ─── Users Management ──────────────────────────────────────────

    fun loadUsers() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingUsers = true) }
            when (val res = adminRepository.getUsers(page = 1, limit = 100)) {
                is NetworkResult.Success -> {
                    val allUsers = res.data.items
                    _uiState.update { state ->
                        state.copy(
                            users = allUsers,
                            filteredUsers = applyUserFilters(
                                allUsers,
                                state.selectedRoleFilter,
                                state.selectedActiveFilter,
                                state.userSearchQuery
                            ),
                            wardensList = allUsers.filter { it.role == Role.WARDEN && it.isActive },
                            messManagersList = allUsers.filter { it.role == Role.MESS_MANAGER && it.isActive },
                            isLoadingUsers = false
                        )
                    }
                }
                is NetworkResult.Error -> _uiState.update {
                    it.copy(isLoadingUsers = false, errorMessage = res.message)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun setUserRoleFilter(role: Role?) {
        _uiState.update { state ->
            state.copy(
                selectedRoleFilter = role,
                filteredUsers = applyUserFilters(state.users, role, state.selectedActiveFilter, state.userSearchQuery)
            )
        }
    }

    fun setUserActiveFilter(isActive: Boolean?) {
        _uiState.update { state ->
            state.copy(
                selectedActiveFilter = isActive,
                filteredUsers = applyUserFilters(state.users, state.selectedRoleFilter, isActive, state.userSearchQuery)
            )
        }
    }

    fun setUserSearchQuery(query: String) {
        _uiState.update { state ->
            state.copy(
                userSearchQuery = query,
                filteredUsers = applyUserFilters(state.users, state.selectedRoleFilter, state.selectedActiveFilter, query)
            )
        }
    }

    fun toggleUserStatus(user: AdminUser) {
        viewModelScope.launch {
            val targetStatus = !user.isActive
            _uiState.update { it.copy(isActionLoading = true) }
            when (val res = adminRepository.updateUserStatus(user.id, targetStatus)) {
                is NetworkResult.Success -> {
                    _uiState.update { state ->
                        val updatedUsers = state.users.map {
                            if (it.id == user.id) it.copy(isActive = res.data.isActive) else it
                        }
                        state.copy(
                            users = updatedUsers,
                            filteredUsers = applyUserFilters(
                                updatedUsers,
                                state.selectedRoleFilter,
                                state.selectedActiveFilter,
                                state.userSearchQuery
                            ),
                            wardensList = updatedUsers.filter { it.role == Role.WARDEN && it.isActive },
                            messManagersList = updatedUsers.filter { it.role == Role.MESS_MANAGER && it.isActive },
                            isActionLoading = false,
                            successMessage = "${user.fullName} ${if (targetStatus) "activated" else "deactivated"}"
                        )
                    }
                }
                is NetworkResult.Error -> _uiState.update {
                    it.copy(isActionLoading = false, errorMessage = res.message)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    private fun applyUserFilters(
        list: List<AdminUser>,
        role: Role?,
        activeOnly: Boolean?,
        query: String
    ): List<AdminUser> {
        val q = query.trim().lowercase()
        return list.filter { u ->
            (role == null || u.role == role) &&
                (activeOnly == null || u.isActive == activeOnly) &&
                (q.isEmpty() || u.fullName.lowercase().contains(q) || u.email.lowercase().contains(q))
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
