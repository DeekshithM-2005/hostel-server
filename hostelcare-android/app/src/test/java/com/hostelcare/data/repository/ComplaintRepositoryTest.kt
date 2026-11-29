package com.hostelcare.data.repository

import com.hostelcare.data.local.db.dao.ComplaintDao
import com.hostelcare.data.local.db.entity.ComplaintEntity
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.data.remote.api.ComplaintApi
import com.hostelcare.data.remote.dto.AddCommentRequest
import com.hostelcare.data.remote.dto.ApiResponse
import com.hostelcare.data.remote.dto.CommentDto
import com.hostelcare.data.remote.dto.ComplaintDto
import com.hostelcare.data.remote.dto.ReopenComplaintRequest
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.ComplaintType
import com.hostelcare.domain.model.Priority
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.util.Date

class ComplaintRepositoryTest {

    private lateinit var api: ComplaintApi
    private lateinit var dao: ComplaintDao
    private lateinit var repository: ComplaintRepositoryImpl

    private val sampleDto = ComplaintDto(
        id = "c-101",
        type = "ROOM",
        category = "ELECTRICAL",
        title = "Fan not working",
        description = "Ceiling fan stopped spinning",
        priority = "HIGH",
        status = "OPEN",
        isAnonymous = false,
        studentId = "s-1",
        hostelId = "h-1",
        blockId = "b-1",
        roomNumber = "B-302",
        createdAt = Date(),
        updatedAt = Date()
    )

    @Before
    fun setup() {
        api = mockk()
        dao = mockk(relaxed = true)
        repository = ComplaintRepositoryImpl(api, dao)
    }

    @Test
    fun `getComplaintById online caches complaint to Room and returns domain model`() = runTest {
        coEvery { api.getComplaintById("c-101") } returns Response.success(
            ApiResponse(success = true, data = sampleDto)
        )

        val result = repository.getComplaintById("c-101")

        assertTrue(result is NetworkResult.Success)
        val complaint = (result as NetworkResult.Success).data
        assertEquals("c-101", complaint.id)
        assertEquals(ComplaintStatus.OPEN, complaint.status)
        assertEquals(Priority.HIGH, complaint.priority)

        coVerify { dao.insertComplaint(any()) }
    }

    @Test
    fun `getComplaintById on network failure falls back to Room offline cache`() = runTest {
        coEvery { api.getComplaintById("c-101") } throws Exception("No Internet Connection")

        val cachedEntity = ComplaintEntity(
            id = "c-101",
            type = ComplaintType.ROOM,
            category = "ELECTRICAL",
            title = "Fan not working (Offline)",
            description = "Ceiling fan stopped spinning",
            priority = Priority.HIGH,
            status = ComplaintStatus.OPEN,
            isAnonymous = false,
            studentId = "s-1",
            hostelId = "h-1",
            blockId = "b-1",
            roomNumber = "B-302",
            assignedToId = null,
            createdAt = Date(),
            updatedAt = Date()
        )
        coEvery { dao.getComplaintByIdSync("c-101") } returns cachedEntity

        val result = repository.getComplaintById("c-101")

        assertTrue(result is NetworkResult.Success)
        val complaint = (result as NetworkResult.Success).data
        assertEquals("Fan not working (Offline)", complaint.title)
    }

    @Test
    fun `reopenComplaint updates status and saves to Room cache`() = runTest {
        val reopenedDto = sampleDto.copy(status = "REOPENED")
        coEvery {
            api.reopenComplaint("c-101", ReopenComplaintRequest("Still broken"))
        } returns Response.success(ApiResponse(success = true, data = reopenedDto))

        val result = repository.reopenComplaint("c-101", "Still broken")

        assertTrue(result is NetworkResult.Success)
        assertEquals(ComplaintStatus.REOPENED, (result as NetworkResult.Success).data.status)
        coVerify { dao.insertComplaint(any()) }
    }

    @Test
    fun `addComment returns comment domain model`() = runTest {
        val commentDto = CommentDto(
            id = "com-1",
            complaintId = "c-101",
            userId = "s-1",
            userName = "Student One",
            userRole = "STUDENT",
            comment = "Please expedite this",
            createdAt = Date()
        )
        coEvery {
            api.addComment("c-101", AddCommentRequest("Please expedite this"))
        } returns Response.success(ApiResponse(success = true, data = commentDto))

        val result = repository.addComment("c-101", "Please expedite this")

        assertTrue(result is NetworkResult.Success)
        assertEquals("Please expedite this", (result as NetworkResult.Success).data.comment)
    }
}
