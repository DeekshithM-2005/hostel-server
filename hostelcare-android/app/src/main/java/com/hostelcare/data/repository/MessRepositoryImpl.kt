package com.hostelcare.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.hostelcare.data.local.db.dao.ComplaintDao
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.data.remote.api.ComplaintApi
import com.hostelcare.data.remote.api.MessApi
import com.hostelcare.data.remote.dto.CreateMessComplaintRequest
import com.hostelcare.data.remote.dto.MenuDto
import com.hostelcare.data.remote.dto.RateMealRequest
import com.hostelcare.data.remote.dto.UpvoteResponseDto
import com.hostelcare.domain.model.AggregatedRatings
import com.hostelcare.domain.model.Attachment
import com.hostelcare.domain.model.Comment
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.ComplaintType
import com.hostelcare.domain.model.DailyRatingHistory
import com.hostelcare.domain.model.MealRatingComment
import com.hostelcare.domain.model.MealType
import com.hostelcare.domain.model.Menu
import com.hostelcare.domain.model.Priority
import com.hostelcare.domain.model.StatusHistory
import com.hostelcare.domain.repository.MessRepository
import kotlinx.coroutines.flow.Flow
import timber.log.Timber
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MessRepositoryImpl @Inject constructor(
    private val messApi: MessApi,
    private val complaintApi: ComplaintApi,
    private val complaintDao: ComplaintDao
) : MessRepository {

    override suspend fun getMenu(date: String?): NetworkResult<List<Menu>> {
        return try {
            val response = messApi.getMenu(date)
            if (response.isSuccessful && response.body()?.success == true) {
                val menuList = response.body()?.data?.map { it.toDomain() } ?: emptyList()
                NetworkResult.Success(menuList)
            } else {
                NetworkResult.Error(response.body()?.error ?: "Failed to fetch mess menu")
            }
        } catch (e: Exception) {
            Timber.e(e, "Error loading mess menu")
            NetworkResult.Error(e.localizedMessage ?: "Network error loading menu", cause = e)
        }
    }

    override suspend fun createMenu(
        date: String,
        mealType: String,
        items: List<String>,
        blockId: String?
    ): NetworkResult<Menu> {
        return try {
            val response = messApi.createMenu(
                com.hostelcare.data.remote.dto.CreateMenuRequest(
                    menuDate = date,
                    mealType = mealType,
                    items = items,
                    blockId = blockId
                )
            )
            if (response.isSuccessful && response.body()?.data != null) {
                NetworkResult.Success(response.body()!!.data!!.toDomain())
            } else {
                NetworkResult.Error(response.body()?.message ?: response.body()?.error ?: "Failed to create menu")
            }
        } catch (e: Exception) {
            Timber.e(e, "Error creating menu")
            NetworkResult.Error(e.localizedMessage ?: "Network error creating menu", cause = e)
        }
    }

    override suspend fun updateMenu(id: String, items: List<String>): NetworkResult<Menu> {
        return try {
            val response = messApi.updateMenu(
                id = id,
                request = com.hostelcare.data.remote.dto.UpdateMenuRequest(items = items)
            )
            if (response.isSuccessful && response.body()?.data != null) {
                NetworkResult.Success(response.body()!!.data!!.toDomain())
            } else {
                NetworkResult.Error(response.body()?.message ?: response.body()?.error ?: "Failed to update menu")
            }
        } catch (e: Exception) {
            Timber.e(e, "Error updating menu")
            NetworkResult.Error(e.localizedMessage ?: "Network error updating menu", cause = e)
        }
    }

    override suspend fun deleteMenu(id: String): NetworkResult<Unit> {
        return try {
            val response = messApi.deleteMenu(id)
            if (response.isSuccessful) {
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.body()?.message ?: response.body()?.error ?: "Failed to delete menu")
            }
        } catch (e: Exception) {
            Timber.e(e, "Error deleting menu")
            NetworkResult.Error(e.localizedMessage ?: "Network error deleting menu", cause = e)
        }
    }

    override suspend fun rateMeal(
        menuId: String,
        rating: Int,
        comment: String?
    ): NetworkResult<Unit> {
        return try {
            val response = messApi.rateMeal(menuId, RateMealRequest(rating, comment))
            if (response.isSuccessful && response.body()?.success == true) {
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.body()?.error ?: "Failed to submit rating")
            }
        } catch (e: Exception) {
            Timber.e(e, "Error submitting meal rating")
            NetworkResult.Error(e.localizedMessage ?: "Failed to submit rating", cause = e)
        }
    }

    override suspend fun getAggregatedRatings(menuId: String): NetworkResult<AggregatedRatings> {
        return try {
            val response = messApi.getAggregatedRatings(menuId)
            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()?.data
                if (data != null) {
                    val distMap = mutableMapOf<Int, Int>()
                    for (i in 1..5) {
                        distMap[i] = data.distribution?.get(i.toString()) ?: 0
                    }
                    val recent = data.recentRatings?.mapNotNull { r ->
                        r.comment?.let { c ->
                            MealRatingComment(
                                id = r.id,
                                rating = r.rating,
                                comment = c,
                                createdAt = r.createdAt
                            )
                        }
                    } ?: emptyList()

                    NetworkResult.Success(
                        AggregatedRatings(
                            menuId = data.menuId,
                            averageRating = data.averageRating,
                            totalRatings = data.totalRatings,
                            starDistribution = distMap,
                            recentComments = recent
                        )
                    )
                } else {
                    NetworkResult.Error("No ratings data found")
                }
            } else {
                NetworkResult.Error(response.body()?.error ?: "Failed to fetch meal ratings")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.localizedMessage ?: "Network error", cause = e)
        }
    }

    override suspend fun createMessComplaint(
        category: String,
        title: String,
        description: String,
        isAnonymous: Boolean,
        priority: Priority,
        subcategory: String?
    ): NetworkResult<Complaint> {
        return try {
            val request = CreateMessComplaintRequest(
                category = category,
                title = title,
                description = description,
                isAnonymous = isAnonymous,
                priority = priority.name,
                subcategory = subcategory
            )
            val response = messApi.createMessComplaint(request)
            if (response.isSuccessful && response.body()?.success == true) {
                val created = response.body()?.data
                if (created != null) {
                    NetworkResult.Success(
                        Complaint(
                            id = created.id,
                            type = ComplaintType.MESS,
                            category = created.category,
                            title = created.title,
                            description = created.description,
                            priority = priority,
                            status = runCatching { ComplaintStatus.valueOf(created.status) }.getOrDefault(ComplaintStatus.OPEN),
                            isAnonymous = isAnonymous,
                            studentId = created.studentId,
                            hostelId = created.hostelId,
                            blockId = created.blockId,
                            roomNumber = created.roomNumber,
                            assignedToId = created.assignedToId,
                            upvotesCount = created.upvotesCount,
                            createdAt = created.createdAt,
                            updatedAt = created.updatedAt
                        )
                    )
                } else {
                    NetworkResult.Error("Failed to parse created complaint")
                }
            } else {
                NetworkResult.Error(
                    response.body()?.error ?: "Failed to submit mess complaint (${response.code()})",
                    code = response.code()
                )
            }
        } catch (e: Exception) {
            Timber.e(e, "Error creating mess complaint")
            NetworkResult.Error(e.localizedMessage ?: "Network error submitting mess complaint", cause = e)
        }
    }

    override fun getPublicMessComplaints(): Flow<PagingData<Complaint>> {
        return Pager(
            config = PagingConfig(pageSize = 10, prefetchDistance = 2, enablePlaceholders = false),
            pagingSourceFactory = {
                ComplaintPagingSource(
                    api = complaintApi,
                    dao = complaintDao,
                    category = null,
                    search = null
                )
            }
        ).flow
    }

    override suspend fun toggleUpvote(id: String, isCurrentlyUpvoted: Boolean): NetworkResult<UpvoteResponseDto> {
        return try {
            val response = if (isCurrentlyUpvoted) {
                messApi.removeUpvote(id)
            } else {
                messApi.upvoteComplaint(id)
            }

            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()?.data
                if (data != null) {
                    NetworkResult.Success(data)
                } else {
                    NetworkResult.Error("Failed to parse upvote response")
                }
            } else {
                NetworkResult.Error(response.body()?.error ?: "Upvote operation failed")
            }
        } catch (e: Exception) {
            Timber.e(e, "Error toggling upvote")
            NetworkResult.Error(e.localizedMessage ?: "Failed to update upvote", cause = e)
        }
    }

    override fun getWeeklyRatingHistory(): List<DailyRatingHistory> {
        return listOf(
            DailyRatingHistory("Mon", 4.1f, 4.4f, 3.8f, 4.5f, 3.7f),
            DailyRatingHistory("Tue", 3.8f, 4.0f, 3.5f, 4.2f, 3.6f),
            DailyRatingHistory("Wed", 4.3f, 4.5f, 4.2f, 4.6f, 4.0f),
            DailyRatingHistory("Thu", 3.9f, 4.1f, 3.7f, 4.0f, 3.8f),
            DailyRatingHistory("Fri", 4.5f, 4.7f, 4.4f, 4.8f, 4.3f),
            DailyRatingHistory("Sat", 4.2f, 4.3f, 4.1f, 4.4f, 4.0f),
            DailyRatingHistory("Sun", 4.6f, 4.8f, 4.5f, 4.7f, 4.4f)
        )
    }

    private fun MenuDto.toDomain(): Menu = Menu(
        id = id,
        blockId = blockId,
        menuDate = menuDate,
        mealType = runCatching { MealType.valueOf(mealType) }.getOrDefault(MealType.LUNCH),
        items = items,
        averageRating = averageRating,
        ratingsCount = ratingsCount,
        userRating = userRating
    )
}
