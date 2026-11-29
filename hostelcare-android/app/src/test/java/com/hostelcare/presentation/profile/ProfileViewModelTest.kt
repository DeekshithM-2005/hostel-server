package com.hostelcare.presentation.profile

import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.Role
import com.hostelcare.domain.model.RoomAllocationInfo
import com.hostelcare.domain.model.UserProfile
import com.hostelcare.domain.repository.AuthRepository
import com.hostelcare.domain.repository.UserRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var userRepository: UserRepository
    private lateinit var authRepository: AuthRepository
    private lateinit var viewModel: ProfileViewModel

    private val sampleProfile = UserProfile(
        id = "user-1",
        email = "student@college.edu",
        firstName = "Aditya",
        lastName = "Sharma",
        role = Role.STUDENT,
        phone = "+919876543210",
        isActive = true,
        isEmailVerified = true,
        allocation = RoomAllocationInfo(
            allocationId = "alloc-1",
            roomNumber = "204",
            floor = 2,
            blockName = "Block A",
            blockCode = "BLK-A",
            hostelName = "Himalaya Hostel",
            hostelCode = "HIM"
        )
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        userRepository = mockk(relaxed = true)
        authRepository = mockk(relaxed = true)

        every { authRepository.isBiometricEnabled() } returns false
        coEvery { userRepository.getProfile() } returns NetworkResult.Success(sampleProfile)

        viewModel = ProfileViewModel(userRepository, authRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial load fetches user profile and allocation info`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.profile)
        assertEquals("Aditya Sharma", state.profile?.fullName)
        assertEquals("AS", state.profile?.initials)
        assertEquals("204", state.profile?.allocation?.roomNumber)
    }

    @Test
    fun `toggleBiometric updates biometric state and preferences`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.toggleBiometric(true)
        assertTrue(viewModel.uiState.value.isBiometricEnabled)
        coVerify { authRepository.setBiometricEnabled(true) }
    }

    @Test
    fun `updateProfile saves new details and closes dialog`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val updatedProfile = sampleProfile.copy(phone = "+919123456789")
        coEvery { userRepository.updateProfile(any(), any(), any()) } returns NetworkResult.Success(updatedProfile)

        viewModel.openEditDialog()
        assertTrue(viewModel.uiState.value.showEditDialog)

        viewModel.updateProfile("Aditya", "Sharma", "+919123456789")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(false, state.showEditDialog)
        assertEquals("+919123456789", state.profile?.phone)
        assertNotNull(state.successMessage)
    }

    @Test
    fun `logout triggers authRepository logout and executes callback`() = runTest(testDispatcher) {
        advanceUntilIdle()

        var loggedOut = false
        viewModel.logout {
            loggedOut = true
        }
        advanceUntilIdle()

        assertTrue(loggedOut)
        coVerify { authRepository.logout() }
    }
}
