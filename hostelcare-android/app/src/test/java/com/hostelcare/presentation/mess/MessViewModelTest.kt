package com.hostelcare.presentation.mess

import androidx.paging.PagingData
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.data.remote.dto.UpvoteResponseDto
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.ComplaintType
import com.hostelcare.domain.model.DailyRatingHistory
import com.hostelcare.domain.model.MealType
import com.hostelcare.domain.model.Menu
import com.hostelcare.domain.model.Priority
import com.hostelcare.domain.repository.MessRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Date

@OptIn(ExperimentalCoroutinesApi::class)
class MessViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: MessRepository
    private lateinit var viewModel: MessViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk()
        every { repository.getWeeklyRatingHistory() } returns listOf(
            DailyRatingHistory("Mon", 4.2f),
            DailyRatingHistory("Tue", 4.0f)
        )
        every { repository.getPublicMessComplaints() } returns flowOf(PagingData.empty())
        coEvery { repository.getMenu(any()) } returns NetworkResult.Success(emptyList())

        viewModel = MessViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `viewModel loads weekly history and initializes default meal type`() {
        assertEquals(2, viewModel.weeklyHistory.size)
        assertNotNull(viewModel.selectedMealType.value)
    }

    @Test
    fun `rateMeal calls repository and sets ratingState to Success`() = runTest {
        coEvery { repository.rateMeal("m-1", 5, "Delicious") } returns NetworkResult.Success(Unit)

        viewModel.rateMeal("m-1", 5, "Delicious")
        advanceUntilIdle()

        assertTrue(viewModel.ratingState.value is NetworkResult.Success)
        coVerify { repository.rateMeal("m-1", 5, "Delicious") }
    }

    @Test
    fun `createMessComplaint calls repository and updates complaintState`() = runTest {
        val complaint = Complaint(
            id = "c-1",
            type = ComplaintType.MESS,
            category = "HYGIENE",
            title = "Food was cold",
            description = "Dinner served cold after 9pm",
            priority = Priority.MEDIUM,
            status = ComplaintStatus.OPEN,
            isAnonymous = true,
            studentId = "s-1",
            hostelId = "h-1"
        )
        coEvery {
            repository.createMessComplaint(any(), any(), any(), any(), any(), any())
        } returns NetworkResult.Success(complaint)

        viewModel.createMessComplaint(
            category = "HYGIENE",
            title = "Food was cold",
            description = "Dinner served cold after 9pm",
            isAnonymous = true,
            priority = Priority.MEDIUM
        )
        advanceUntilIdle()

        assertTrue(viewModel.complaintState.value is NetworkResult.Success)
        val created = (viewModel.complaintState.value as NetworkResult.Success).data
        assertTrue(created.isAnonymous)
        assertEquals("HYGIENE", created.category)
    }

    @Test
    fun `toggleUpvote performs optimistic update and calls repository`() = runTest {
        coEvery {
            repository.toggleUpvote("c-1", false)
        } returns NetworkResult.Success(UpvoteResponseDto("c-1", 11, true))

        viewModel.toggleUpvote("c-1", currentUpvotesCount = 10)

        // Verify optimistic state immediately
        assertEquals(true, viewModel.upvotedMap["c-1"])
        assertEquals(11, viewModel.upvoteCounts["c-1"])

        advanceUntilIdle()

        // Reconciled with server result
        assertEquals(true, viewModel.upvotedMap["c-1"])
        assertEquals(11, viewModel.upvoteCounts["c-1"])
        coVerify { repository.toggleUpvote("c-1", false) }
    }
}
