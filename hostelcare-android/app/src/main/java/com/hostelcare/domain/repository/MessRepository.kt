package com.hostelcare.domain.repository

import androidx.paging.PagingData
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.data.remote.dto.UpvoteResponseDto
import com.hostelcare.domain.model.AggregatedRatings
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.DailyRatingHistory
import com.hostelcare.domain.model.Menu
import com.hostelcare.domain.model.Priority
import kotlinx.coroutines.flow.Flow

interface MessRepository {

    suspend fun getMenu(date: String? = null): NetworkResult<List<Menu>>

    suspend fun createMenu(
        date: String,
        mealType: String,
        items: List<String>,
        blockId: String? = null
    ): NetworkResult<Menu>

    suspend fun updateMenu(
        id: String,
        items: List<String>
    ): NetworkResult<Menu>

    suspend fun deleteMenu(id: String): NetworkResult<Unit>

    suspend fun rateMeal(
        menuId: String,
        rating: Int,
        comment: String? = null
    ): NetworkResult<Unit>

    suspend fun getAggregatedRatings(menuId: String): NetworkResult<AggregatedRatings>

    suspend fun createMessComplaint(
        category: String,
        title: String,
        description: String,
        isAnonymous: Boolean,
        priority: Priority = Priority.MEDIUM,
        subcategory: String? = null
    ): NetworkResult<Complaint>

    fun getPublicMessComplaints(): Flow<PagingData<Complaint>>

    suspend fun toggleUpvote(id: String, isCurrentlyUpvoted: Boolean): NetworkResult<UpvoteResponseDto>

    fun getWeeklyRatingHistory(): List<DailyRatingHistory>
}
