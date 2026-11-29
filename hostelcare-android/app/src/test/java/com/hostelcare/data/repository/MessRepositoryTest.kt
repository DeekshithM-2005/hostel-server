package com.hostelcare.data.repository

import com.hostelcare.data.local.db.dao.ComplaintDao
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.data.remote.api.ComplaintApi
import com.hostelcare.data.remote.api.MessApi
import com.hostelcare.data.remote.dto.ApiResponse
import com.hostelcare.data.remote.dto.ComplaintDto
import com.hostelcare.data.remote.dto.CreateMessComplaintRequest
import com.hostelcare.data.remote.dto.MenuDto
import com.hostelcare.data.remote.dto.RateMealRequest
import com.hostelcare.data.remote.dto.UpvoteResponseDto
import com.hostelcare.domain.model.MealType
import com.hostelcare.domain.model.Priority
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.util.Date

class MessRepositoryTest {

    private lateinit var messApi: MessApi
    private lateinit var complaintApi: ComplaintApi
    private lateinit var complaintDao: ComplaintDao
    private lateinit var repository: MessRepositoryImpl

    @Before
    fun setup() {
        messApi = mockk()
        complaintApi = mockk()
        complaintDao = mockk(relaxed = true)
        repository = MessRepositoryImpl(messApi, complaintApi, complaintDao)
    }

    @Test
    fun `getMenu returns mapped domain menu list`() = runTest {
        val dtos = listOf(
            MenuDto(
                id = "m-1",
                blockId = "b-1",
                menuDate = "2026-11-23",
                mealType = "LUNCH",
                items = listOf("Rice", "Dal", "Paneer"),
                averageRating = 4.2,
                ratingsCount = 25
            )
        )
        coEvery { messApi.getMenu(any()) } returns Response.success(ApiResponse(success = true, data = dtos))

        val result = repository.getMenu("2026-11-23")

        assertTrue(result is NetworkResult.Success)
        val menus = (result as NetworkResult.Success).data
        assertEquals(1, menus.size)
        assertEquals(MealType.LUNCH, menus.first().mealType)
        assertEquals(3, menus.first().items.size)
        assertEquals(4.2, menus.first().averageRating, 0.01)
    }

    @Test
    fun `rateMeal sends 1 to 5 rating and comment`() = runTest {
        coEvery {
            messApi.rateMeal("m-1", RateMealRequest(rating = 5, comment = "Great lunch!"))
        } returns Response.success(ApiResponse(success = true))

        val result = repository.rateMeal("m-1", 5, "Great lunch!")

        assertTrue(result is NetworkResult.Success)
        coVerify { messApi.rateMeal("m-1", match { it.rating == 5 && it.comment == "Great lunch!" }) }
    }

    @Test
    fun `createMessComplaint sets isAnonymous flag correctly`() = runTest {
        val createdDto = ComplaintDto(
            id = "c-mess-1",
            type = "MESS",
            category = "HYGIENE",
            title = "Unclean plates",
            description = "Plates in the mess rack were oily and had soap stains",
            priority = "HIGH",
            status = "OPEN",
            isAnonymous = true,
            studentId = "s-1",
            hostelId = "h-1",
            createdAt = Date(),
            updatedAt = Date()
        )
        coEvery {
            messApi.createMessComplaint(any())
        } returns Response.success(ApiResponse(success = true, data = createdDto))

        val result = repository.createMessComplaint(
            category = "HYGIENE",
            title = "Unclean plates",
            description = "Plates in the mess rack were oily and had soap stains",
            isAnonymous = true,
            priority = Priority.HIGH
        )

        assertTrue(result is NetworkResult.Success)
        val complaint = (result as NetworkResult.Success).data
        assertTrue(complaint.isAnonymous)
        assertEquals("HYGIENE", complaint.category)
        assertEquals(Priority.HIGH, complaint.priority)

        coVerify {
            messApi.createMessComplaint(match {
                it.isAnonymous && it.category == "HYGIENE" && it.priority == "HIGH"
            })
        }
    }

    @Test
    fun `toggleUpvote calls upvote when currently false`() = runTest {
        coEvery {
            messApi.upvoteComplaint("c-1")
        } returns Response.success(
            ApiResponse(success = true, data = UpvoteResponseDto("c-1", 12, true))
        )

        val result = repository.toggleUpvote("c-1", isCurrentlyUpvoted = false)

        assertTrue(result is NetworkResult.Success)
        val data = (result as NetworkResult.Success).data
        assertTrue(data.upvoted)
        assertEquals(12, data.upvotesCount)
        coVerify { messApi.upvoteComplaint("c-1") }
    }

    @Test
    fun `toggleUpvote calls removeUpvote when currently true`() = runTest {
        coEvery {
            messApi.removeUpvote("c-1")
        } returns Response.success(
            ApiResponse(success = true, data = UpvoteResponseDto("c-1", 11, false))
        )

        val result = repository.toggleUpvote("c-1", isCurrentlyUpvoted = true)

        assertTrue(result is NetworkResult.Success)
        val data = (result as NetworkResult.Success).data
        assertTrue(!data.upvoted)
        assertEquals(11, data.upvotesCount)
        coVerify { messApi.removeUpvote("c-1") }
    }

    @Test
    fun `getWeeklyRatingHistory returns 7 days of rating benchmarks`() {
        val history = repository.getWeeklyRatingHistory()
        assertEquals(7, history.size)
        assertTrue(history.all { it.averageRating in 1.0f..5.0f })
    }
}
