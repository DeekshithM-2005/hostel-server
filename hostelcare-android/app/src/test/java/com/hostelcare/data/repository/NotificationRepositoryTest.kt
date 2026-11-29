package com.hostelcare.data.repository

import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.data.remote.api.NotificationApi
import com.hostelcare.data.remote.dto.ApiMetaDto
import com.hostelcare.data.remote.dto.ApiResponse
import com.hostelcare.data.remote.dto.NotificationDto
import com.hostelcare.data.remote.dto.UnreadCountDto
import com.hostelcare.data.remote.dto.UpdateFcmTokenRequest
import com.hostelcare.domain.model.NotificationType
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

class NotificationRepositoryTest {

    private lateinit var api: NotificationApi
    private lateinit var repository: NotificationRepositoryImpl

    @Before
    fun setup() {
        api = mockk()
        repository = NotificationRepositoryImpl(api)
    }

    @Test
    fun `getNotificationsPage parses array data and top-level meta from backend format`() = runTest {
        val dtos = listOf(
            NotificationDto(
                id = "n-1",
                userId = "u-1",
                title = "Status Updated: #abc12345",
                body = "Status changed from OPEN to ASSIGNED",
                type = "ASSIGNMENT",
                referenceId = "comp-101",
                isRead = false,
                createdAt = "2026-11-29T10:15:00.000Z"
            ),
            NotificationDto(
                id = "n-2",
                userId = "u-1",
                title = "[ESCALATION] Breached SLA",
                body = "Escalated to admin",
                type = "ESCALATION",
                referenceId = "comp-102",
                isRead = true,
                createdAt = "2026-11-29T08:00:00.000Z"
            )
        )
        val response = ApiResponse(
            success = true,
            message = "OK",
            data = dtos,
            meta = ApiMetaDto(page = 1, limit = 20, total = 2, totalPages = 1, unreadCount = 1)
        )

        coEvery { api.getNotifications(1, 20, null) } returns Response.success(response)

        val result = repository.getNotificationsPage(page = 1, limit = 20, unreadOnly = null)

        assertTrue(result is NetworkResult.Success)
        val page = (result as NetworkResult.Success).data
        assertEquals(2, page.items.size)
        assertEquals(NotificationType.ASSIGNMENT, page.items[0].type)
        assertEquals(NotificationType.ESCALATION, page.items[1].type)
        assertEquals("comp-101", page.items[0].referenceId)
        assertEquals(1, page.unreadCount)
        assertFalse(page.hasNextPage)
    }

    @Test
    fun `getUnreadCount returns parsed count`() = runTest {
        coEvery { api.getUnreadCount() } returns Response.success(
            ApiResponse(success = true, data = UnreadCountDto(unreadCount = 4))
        )

        val res = repository.getUnreadCount()
        assertTrue(res is NetworkResult.Success)
        assertEquals(4, (res as NetworkResult.Success).data.count)
    }

    @Test
    fun `updateFcmToken calls backend with UpdateFcmTokenRequest`() = runTest {
        coEvery { api.updateFcmToken(UpdateFcmTokenRequest("fcm-xyz-123")) } returns
            Response.success(ApiResponse(success = true, message = "Registered"))

        val res = repository.updateFcmToken("fcm-xyz-123")
        assertTrue(res is NetworkResult.Success)
        coVerify { api.updateFcmToken(UpdateFcmTokenRequest("fcm-xyz-123")) }
    }
}
