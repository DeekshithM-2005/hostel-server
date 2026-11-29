package com.hostelcare.presentation.mess

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.AggregatedRatings
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.MealType
import com.hostelcare.domain.model.Menu
import com.hostelcare.domain.repository.ComplaintRepository
import com.hostelcare.domain.repository.MessRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class MessManagerUiState(
    val selectedDate: String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
    val selectedMealType: MealType = MealType.BREAKFAST,
    val menus: List<Menu> = emptyList(),
    val currentMenu: Menu? = null,
    val aggregatedRatings: AggregatedRatings? = null,
    val messComplaints: List<Complaint> = emptyList(),
    val isLoadingMenu: Boolean = false,
    val isLoadingRatings: Boolean = false,
    val isLoadingComplaints: Boolean = false,
    val isSavingMenu: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val showAddEditMenuDialog: Boolean = false
)

@HiltViewModel
class MessManagerViewModel @Inject constructor(
    private val messRepository: MessRepository,
    private val complaintRepository: ComplaintRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MessManagerUiState())
    val uiState: StateFlow<MessManagerUiState> = _uiState.asStateFlow()

    init {
        loadDailyMenu(_uiState.value.selectedDate)
        loadMessComplaints()
    }

    fun selectDate(date: String) {
        _uiState.update { it.copy(selectedDate = date) }
        loadDailyMenu(date)
    }

    fun selectMealType(mealType: MealType) {
        _uiState.update { state ->
            val match = state.menus.firstOrNull { it.mealType == mealType }
            state.copy(selectedMealType = mealType, currentMenu = match)
        }
        _uiState.value.currentMenu?.let { loadRatings(it.id) }
    }

    fun loadDailyMenu(date: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMenu = true, errorMessage = null) }
            when (val result = messRepository.getMenu(date)) {
                is NetworkResult.Success -> {
                    val menus = result.data
                    val current = menus.firstOrNull { it.mealType == _uiState.value.selectedMealType }
                    _uiState.update {
                        it.copy(
                            menus = menus,
                            currentMenu = current,
                            isLoadingMenu = false
                        )
                    }
                    current?.let { loadRatings(it.id) }
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isLoadingMenu = false, errorMessage = result.message) }
                }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun loadRatings(menuId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRatings = true) }
            when (val result = messRepository.getAggregatedRatings(menuId)) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(aggregatedRatings = result.data, isLoadingRatings = false) }
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isLoadingRatings = false) }
                }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun loadMessComplaints() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingComplaints = true) }
            when (val result = complaintRepository.refreshComplaints()) {
                is NetworkResult.Success -> {
                    val messOnly = result.data.filter { it.type.name == "MESS" }
                    _uiState.update { it.copy(messComplaints = messOnly, isLoadingComplaints = false) }
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isLoadingComplaints = false) }
                }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun saveMenu(items: List<String>) {
        val state = _uiState.value
        val existingMenu = state.currentMenu

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingMenu = true, errorMessage = null) }
            val result = if (existingMenu != null) {
                messRepository.updateMenu(existingMenu.id, items)
            } else {
                messRepository.createMenu(
                    date = state.selectedDate,
                    mealType = state.selectedMealType.name,
                    items = items
                )
            }

            when (result) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSavingMenu = false,
                            showAddEditMenuDialog = false,
                            successMessage = "Menu saved successfully for ${state.selectedMealType.displayName}!"
                        )
                    }
                    loadDailyMenu(state.selectedDate)
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isSavingMenu = false, errorMessage = result.message) }
                }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun resolveMessComplaint(complaintId: String, resolutionComment: String) {
        viewModelScope.launch {
            when (val result = complaintRepository.updateComplaintStatus(
                id = complaintId,
                status = ComplaintStatus.RESOLVED,
                comment = resolutionComment
            )) {
                is NetworkResult.Success -> {
                    _uiState.update { s ->
                        s.copy(
                            messComplaints = s.messComplaints.map { if (it.id == complaintId) result.data else it },
                            successMessage = "Complaint marked as resolved"
                        )
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(errorMessage = result.message) }
                }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun showDialog(show: Boolean) {
        _uiState.update { it.copy(showAddEditMenuDialog = show) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
