package com.hostelcare.presentation.notification

import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.AppNotification
import com.hostelcare.domain.model.NotificationType
import com.hostelcare.domain.model.UnreadNotificationCount
import com.hostelcare.domain.repository.NotificationRepository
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var notificationRepository: NotificationRepository
    private lateinit var viewModel: NotificationViewModel

    private val sampleNotifications = listOf(
        AppNotification(
            id = "notif-1",
            userId = "user-1",
            title = "Complaint Resolved",
            body = "Your plumbing complaint in Room 204 was resolved.",
            type = NotificationType.STATUS_CHANGED,
            referenceId = "comp-1",
            isRead = false,
            createdAt = "2026-11-23T10:00:00Z"
        ),
        AppNotification(
            id = "notif-2",
            userId = "user-1",
            title = "New Comment Added",
            body = "Warden added a remark on your ticket.",
            type = NotificationType.COMMENT_ADDED,
            referenceId = "comp-1",
            isRead = true,
            createdAt = "2026-11-23T09:00:00Z"
        )
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        notificationRepository = mockk(relaxed = true)

        coEvery { notificationRepository.getNotifications(any(), any(), any()) } returns NetworkResult.Success(sampleNotifications)
        coEvery { notificationRepository.getUnreadCount() } returns NetworkResult.Success(UnreadNotificationCount(1))

        viewModel = NotificationViewModel(notificationRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state loads notifications and unread count`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.notifications.size)
        assertEquals(1, state.unreadCount)
    }

    @Test
    fun `toggleUnreadFilter filters unread notifications correctly`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.toggleUnreadFilter(true)
        val state = viewModel.uiState.value
        assertTrue(state.showUnreadOnly)
        assertEquals(1, state.filteredNotifications.size)
        assertEquals("notif-1", state.filteredNotifications.first().id)
    }

    @Test
    fun `markAsRead updates item state and decrements unread count`() = runTest(testDispatcher) {
        advanceUntilIdle()

        coEvery { notificationRepository.markAsRead("notif-1") } returns NetworkResult.Success(Unit)

        viewModel.markAsRead("notif-1")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        val updated = state.notifications.first { it.id == "notif-1" }
        assertTrue(updated.isRead)
        assertEquals(0, state.unreadCount)
    }

    @Test
    fun `markAllAsRead sets all items as read and resets unread count`() = runTest(testDispatcher) {
        advanceUntilIdle()

        coEvery { notificationRepository.markAllAsRead() } returns NetworkResult.Success(Unit)

        viewModel.markAllAsRead()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(0, state.unreadCount)
        assertTrue(state.notifications.all { it.isRead })
    }
}
