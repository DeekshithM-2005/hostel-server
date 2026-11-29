package com.hostelcare.presentation.settings

import com.hostelcare.data.local.db.dao.ComplaintDao
import com.hostelcare.data.local.preferences.AppPreferences
import com.hostelcare.data.local.preferences.FontScaleOption
import com.hostelcare.data.local.preferences.ThemeMode
import com.hostelcare.data.local.preferences.UserAppSettings
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.repository.AuthRepository
import com.hostelcare.util.FcmTokenManager
import com.hostelcare.util.NotificationHelper
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var appPreferences: AppPreferences
    private lateinit var authRepository: AuthRepository
    private lateinit var fcmTokenManager: FcmTokenManager
    private lateinit var notificationHelper: NotificationHelper
    private lateinit var complaintDao: ComplaintDao
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        appPreferences = mockk(relaxed = true)
        authRepository = mockk(relaxed = true)
        fcmTokenManager = mockk(relaxed = true)
        notificationHelper = mockk(relaxed = true)
        complaintDao = mockk(relaxed = true)

        every { appPreferences.settingsFlow } returns MutableStateFlow(UserAppSettings())
        every { authRepository.isBiometricEnabled() } returns false

        viewModel = SettingsViewModel(
            appPreferences,
            authRepository,
            fcmTokenManager,
            notificationHelper,
            complaintDao
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `setThemeMode and setFontScale persist preferences`() = runTest(testDispatcher) {
        viewModel.setThemeMode(ThemeMode.DARK)
        viewModel.setFontScale(FontScaleOption.LARGE)
        advanceUntilIdle()

        coVerify { appPreferences.setThemeMode(ThemeMode.DARK) }
        coVerify { appPreferences.setFontScale(FontScaleOption.LARGE) }
    }

    @Test
    fun `syncFcmToken invokes FcmTokenManager and updates status message`() = runTest(testDispatcher) {
        coEvery { fcmTokenManager.syncFcmToken() } returns NetworkResult.Success("fcm-token-1234567890")

        viewModel.syncFcmToken()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.statusMessage?.contains("registered") == true)
    }

    @Test
    fun `sendTestDeepLinkNotification posts notification with complaintId`() {
        viewModel.sendTestDeepLinkNotification("comp-777")

        verify {
            notificationHelper.showNotification(
                id = 9001,
                channelId = NotificationHelper.CHANNEL_ID_COMPLAINTS,
                title = any(),
                message = any(),
                complaintId = "comp-777"
            )
        }
    }

    @Test
    fun `clearOfflineCache clears Room database and notifies user`() = runTest(testDispatcher) {
        viewModel.clearOfflineCache()
        advanceUntilIdle()

        coVerify { complaintDao.clearAll() }
        assertEquals("Offline complaint cache cleared", viewModel.uiState.value.statusMessage)
    }
}
