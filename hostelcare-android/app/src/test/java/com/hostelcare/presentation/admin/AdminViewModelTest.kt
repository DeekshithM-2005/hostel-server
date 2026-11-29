package com.hostelcare.presentation.admin

import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.AdminUser
import com.hostelcare.domain.model.AdminUserPage
import com.hostelcare.domain.model.AnalyticsOverview
import com.hostelcare.domain.model.CategoryAnalytics
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.ComplaintType
import com.hostelcare.domain.model.EscalatedComplaint
import com.hostelcare.domain.model.EscalationTriggerResult
import com.hostelcare.domain.model.HostelItem
import com.hostelcare.domain.model.MessRatingTrend
import com.hostelcare.domain.model.Priority
import com.hostelcare.domain.model.RevealedIdentity
import com.hostelcare.domain.model.Role
import com.hostelcare.domain.model.SlaBreachSummary
import com.hostelcare.domain.repository.AdminRepository
import com.hostelcare.domain.repository.HostelRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var adminRepository: AdminRepository
    private lateinit var hostelRepository: HostelRepository
    private lateinit var viewModel: AdminViewModel

    private val sampleUsers = listOf(
        AdminUser("u1", "warden@college.edu", "Suresh", "Patel", null, Role.WARDEN, true, true, null),
        AdminUser("u2", "student@college.edu", "Asha", "Nair", null, Role.STUDENT, true, true, null)
    )

    private val sampleEscalated = EscalatedComplaint(
        id = "c-esc-1",
        type = ComplaintType.MESS,
        category = "HYGIENE",
        title = "Unhygienic kitchen utensils",
        description = "Dirty trays served in mess",
        priority = Priority.HIGH,
        status = ComplaintStatus.ESCALATED,
        isAnonymous = true,
        createdAt = "2026-11-27T09:00:00Z",
        escalatedAt = "2026-11-29T09:00:00Z",
        blockName = "Block A",
        studentName = "Anonymous Student",
        studentEmail = null,
        assigneeName = null
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        adminRepository = mockk(relaxed = true)
        hostelRepository = mockk(relaxed = true)

        coEvery { adminRepository.getAnalyticsOverview() } returns NetworkResult.Success(
            AnalyticsOverview(totalComplaints = 42, open = 8, inProgress = 10, resolved = 22, escalated = 2, avgResolutionHours = 18.5)
        )
        coEvery { adminRepository.getComplaintsByCategory() } returns NetworkResult.Success(
            listOf(CategoryAnalytics("ELECTRICAL", 15, 2, 3, 10, 0, 14.2))
        )
        coEvery { adminRepository.getSlaBreaches() } returns NetworkResult.Success(
            SlaBreachSummary(totalComplaints = 42, totalBreaches = 4, breachRatePercentage = 9.5)
        )
        coEvery { adminRepository.getMessRatingTrends() } returns NetworkResult.Success(
            listOf(MessRatingTrend("h1", "Himalaya", "HIM", "b1", "Block A", 4.2, 30, emptyMap(), 2))
        )
        coEvery { adminRepository.getEscalatedComplaints(any(), any()) } returns NetworkResult.Success(listOf(sampleEscalated))
        coEvery { adminRepository.getUsers(any(), any(), any(), any()) } returns NetworkResult.Success(
            AdminUserPage(items = sampleUsers, page = 1, total = 2, totalPages = 1)
        )
        coEvery { hostelRepository.getAllHostels() } returns NetworkResult.Success(
            listOf(HostelItem("h1", "Himalaya", "HIM", "North Campus", true, emptyList()))
        )

        viewModel = AdminViewModel(adminRepository, hostelRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial load populates analytics escalations hostels and users`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(42, state.overview.totalComplaints)
        assertEquals(18.5, state.overview.avgResolutionHours, 0.01)
        assertEquals(1, state.categoryAnalytics.size)
        assertEquals(1, state.escalatedComplaints.size)
        assertEquals(1, state.hostels.size)
        assertEquals(2, state.users.size)
        assertEquals(1, state.wardensList.size)
    }

    @Test
    fun `triggerEscalationCheck reloads data and records trigger result`() = runTest(testDispatcher) {
        advanceUntilIdle()
        val triggerRes = EscalationTriggerResult(totalChecked = 12, escalatedCount = 2, warnedCount = 3, escalatedIds = listOf("c1", "c2"))
        coEvery { adminRepository.triggerEscalationCheck() } returns NetworkResult.Success(triggerRes)

        viewModel.triggerEscalationCheck()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.lastTriggerResult?.escalatedCount)
        assertNotNull(state.successMessage)
    }

    @Test
    fun `revealAnonymousIdentity retrieves audit-logged student identity`() = runTest(testDispatcher) {
        advanceUntilIdle()
        val revealed = RevealedIdentity("c-esc-1", "u2", "Asha Nair", "student@college.edu", "+919999999999")
        coEvery { adminRepository.revealAnonymousIdentity("c-esc-1") } returns NetworkResult.Success(revealed)

        viewModel.revealAnonymousIdentity("c-esc-1")
        advanceUntilIdle()

        assertEquals("Asha Nair", viewModel.uiState.value.revealedIdentity?.fullName)
    }

    @Test
    fun `user filtering and status toggle update filteredUsers cleanly`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.setUserRoleFilter(Role.WARDEN)
        assertEquals(1, viewModel.uiState.value.filteredUsers.size)
        assertEquals("Suresh Patel", viewModel.uiState.value.filteredUsers.first().fullName)

        viewModel.setUserRoleFilter(null)
        viewModel.setUserSearchQuery("asha")
        assertEquals(1, viewModel.uiState.value.filteredUsers.size)

        val target = viewModel.uiState.value.filteredUsers.first()
        coEvery { adminRepository.updateUserStatus(target.id, false) } returns NetworkResult.Success(target.copy(isActive = false))

        viewModel.toggleUserStatus(target)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.users.first { it.id == target.id }.isActive)
        coVerify { adminRepository.updateUserStatus(target.id, false) }
    }

    @Test
    fun `createHostel delegates to HostelRepository and refreshes list`() = runTest(testDispatcher) {
        advanceUntilIdle()
        val created = HostelItem("h2", "Nilgiri", "NIL", "South Wing", true, emptyList())
        coEvery { hostelRepository.createHostel("Nilgiri", "NIL", "South Wing") } returns NetworkResult.Success(created)

        viewModel.createHostel("Nilgiri", "NIL", "South Wing")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.successMessage?.contains("Nilgiri") == true)
        coVerify { hostelRepository.createHostel("Nilgiri", "NIL", "South Wing") }
    }
}
