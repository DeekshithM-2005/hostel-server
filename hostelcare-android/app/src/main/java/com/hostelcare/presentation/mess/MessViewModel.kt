package com.hostelcare.presentation.mess

import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.DailyRatingHistory
import com.hostelcare.domain.model.MealType
import com.hostelcare.domain.model.Menu
import com.hostelcare.domain.model.Priority
import com.hostelcare.domain.repository.MessRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class MessViewModel @Inject constructor(
    private val messRepository: MessRepository
) : ViewModel() {

    // Selected date and meal tab
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val selectedDate = MutableStateFlow(dateFormat.format(Date()))
    val selectedMealType = MutableStateFlow(determineCurrentMealType())

    // Menu state
    private val _menuState = MutableStateFlow<NetworkResult<List<Menu>>?>(null)
    val menuState: StateFlow<NetworkResult<List<Menu>>?> = _menuState.asStateFlow()

    // Rating submission state
    private val _ratingState = MutableStateFlow<NetworkResult<Unit>?>(null)
    val ratingState: StateFlow<NetworkResult<Unit>?> = _ratingState.asStateFlow()

    // Mess complaint creation state
    private val _complaintState = MutableStateFlow<NetworkResult<Complaint>?>(null)
    val complaintState: StateFlow<NetworkResult<Complaint>?> = _complaintState.asStateFlow()

    // Upvote tracking map (complaintId -> isUpvoted)
    val upvotedMap = mutableStateMapOf<String, Boolean>()
    val upvoteCounts = mutableStateMapOf<String, Int>()

    // Public feed
    val publicFeedFlow: Flow<PagingData<Complaint>> =
        messRepository.getPublicMessComplaints().cachedIn(viewModelScope)

    // Weekly history trend
    val weeklyHistory: List<DailyRatingHistory> = messRepository.getWeeklyRatingHistory()

    init {
        loadMenu(selectedDate.value)
    }

    fun setDate(date: String) {
        selectedDate.value = date
        loadMenu(date)
    }

    fun setMealType(mealType: MealType) {
        selectedMealType.value = mealType
    }

    fun loadMenu(date: String = selectedDate.value) {
        viewModelScope.launch {
            _menuState.value = NetworkResult.Loading
            _menuState.value = messRepository.getMenu(date)
        }
    }

    fun rateMeal(menuId: String, rating: Int, comment: String?) {
        viewModelScope.launch {
            _ratingState.value = NetworkResult.Loading
            val result = messRepository.rateMeal(menuId, rating, comment)
            _ratingState.value = result
            if (result is NetworkResult.Success) {
                // Refresh menu to reflect updated rating
                loadMenu()
            }
        }
    }

    fun createMessComplaint(
        category: String,
        title: String,
        description: String,
        isAnonymous: Boolean,
        priority: Priority
    ) {
        viewModelScope.launch {
            _complaintState.value = NetworkResult.Loading
            val result = messRepository.createMessComplaint(
                category = category,
                title = title,
                description = description,
                isAnonymous = isAnonymous,
                priority = priority
            )
            _complaintState.value = result
        }
    }

    fun toggleUpvote(complaintId: String, currentUpvotesCount: Int) {
        val currentlyUpvoted = upvotedMap[complaintId] ?: false
        val newUpvoted = !currentlyUpvoted

        // Optimistic UI update
        upvotedMap[complaintId] = newUpvoted
        val currentCount = upvoteCounts[complaintId] ?: currentUpvotesCount
        upvoteCounts[complaintId] = if (newUpvoted) currentCount + 1 else (currentCount - 1).coerceAtLeast(0)

        viewModelScope.launch {
            val result = messRepository.toggleUpvote(complaintId, currentlyUpvoted)
            if (result is NetworkResult.Success) {
                upvotedMap[complaintId] = result.data.upvoted
                upvoteCounts[complaintId] = result.data.upvotesCount
            } else {
                // Revert optimistic update
                upvotedMap[complaintId] = currentlyUpvoted
                upvoteCounts[complaintId] = currentCount
            }
        }
    }

    fun resetRatingState() {
        _ratingState.value = null
    }

    fun resetComplaintState() {
        _complaintState.value = null
    }

    private fun determineCurrentMealType(): MealType {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 0..10 -> MealType.BREAKFAST
            in 11..15 -> MealType.LUNCH
            in 16..18 -> MealType.SNACKS
            else -> MealType.DINNER
        }
    }
}
