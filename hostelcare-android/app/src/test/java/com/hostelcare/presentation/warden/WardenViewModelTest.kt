package com.hostelcare.presentation.warden

import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.ComplaintType
import com.hostelcare.domain.model.Priority
import com.hostelcare.domain.model.StaffMember
import com.hostelcare.domain.repository.ComplaintRepository
import com.hostelcare.domain.repository.UserRepository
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.Date

@OptIn(ExperimentalCoroutinesApi::class)
class WardenViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var complaintRepository: ComplaintRepository
    private lateinit var userRepository: UserRepository
    private lateinit var viewModel: WardenViewModel

    private val sampleComplaint = Complaint(
        id = "comp-1",
        type = ComplaintType.ROOM,
        category = "PLUMBING",
        title = "Water leakage in Room 204",
        description = "Pipe is leaking near the sink",
        priority = Priority.HIGH,
        status = ComplaintStatus.OPEN,
        studentId = "stud-1",
        hostelId = "hostel-1",
        blockId = "block-1",
        roomNumber = "204",
        createdAt = Date()
    )

    private val sampleStaff = StaffMember(
        id = "staff-1",
        email = "plumber@campus.edu",
        firstName = "Ramesh",
        lastName = "Kumar",
        phone = "+919876543210"
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        complaintRepository = mockk(relaxed = true)
        userRepository = mockk(relaxed = true)

        coEvery { complaintRepository.refreshComplaints() } returns NetworkResult.Success(listOf(sampleComplaint))
        coEvery { userRepository.getStaff() } returns NetworkResult.Success(listOf(sampleStaff))

        viewModel = WardenViewModel(complaintRepository, userRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadData populates complaints and staff list`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.complaints.size)
        assertEquals(1, state.openCount)
        assertEquals(1, state.staffMembers.size)
        assertEquals("Ramesh Kumar", state.staffMembers.first().fullName)
    }

    @Test
    fun `filterByStatus filters complaints correctly`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.setStatusFilter(ComplaintStatus.IN_PROGRESS)
        assertEquals(0, viewModel.uiState.value.filteredComplaints.size)

        viewModel.setStatusFilter(ComplaintStatus.OPEN)
        assertEquals(1, viewModel.uiState.value.filteredComplaints.size)

        viewModel.setStatusFilter(null)
        assertEquals(1, viewModel.uiState.value.filteredComplaints.size)
    }

    @Test
    fun `open and dismiss status dialog updates state`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.openStatusTransitionDialog(sampleComplaint)
        assertEquals(true, viewModel.uiState.value.showStatusDialog)
        assertEquals(sampleComplaint.id, viewModel.uiState.value.selectedComplaintForAction?.id)

        viewModel.dismissStatusDialog()
        assertEquals(false, viewModel.uiState.value.showStatusDialog)
        assertNull(viewModel.uiState.value.selectedComplaintForAction)
    }

    @Test
    fun `updateComplaintStatus transitions ticket to ASSIGNED with staff`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val assignedComplaint = sampleComplaint.copy(
            status = ComplaintStatus.ASSIGNED,
            assignedToId = sampleStaff.id
        )
        coEvery {
            complaintRepository.updateComplaintStatus(
                id = sampleComplaint.id,
                status = ComplaintStatus.ASSIGNED,
                comment = "Assigned to plumbing staff",
                assignedTo = sampleStaff.id
            )
        } returns NetworkResult.Success(assignedComplaint)

        viewModel.openStatusTransitionDialog(sampleComplaint)
        viewModel.updateComplaintStatus(
            newStatus = ComplaintStatus.ASSIGNED,
            comment = "Assigned to plumbing staff",
            assignedStaffId = sampleStaff.id
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(false, state.showStatusDialog)
        assertEquals(ComplaintStatus.ASSIGNED, state.complaints.first().status)
        assertNotNull(state.successMessage)
    }
}
