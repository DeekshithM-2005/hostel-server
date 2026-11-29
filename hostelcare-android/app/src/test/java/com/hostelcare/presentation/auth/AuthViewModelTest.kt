package com.hostelcare.presentation.auth

import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.Role
import com.hostelcare.domain.model.User
import com.hostelcare.domain.repository.AuthRepository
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var authRepository: AuthRepository
    private lateinit var viewModel: AuthViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        authRepository = mockk(relaxed = true)
        every { authRepository.isBiometricEnabled() } returns false
        every { authRepository.getRememberedEmail() } returns "remembered@college.edu"
        every { authRepository.hasValidSession() } returns false
        every { authRepository.getCurrentRole() } returns Role.STUDENT

        viewModel = AuthViewModel(authRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is Idle and remembered email is loaded`() {
        assertTrue(viewModel.uiState.value is AuthUiState.Idle)
        assertEquals("remembered@college.edu", viewModel.rememberedEmail)
        assertFalse(viewModel.isBiometricEnabled)
    }

    @Test
    fun `login success sets Success state and persists preferences`() = runTest {
        val user = User(
            id = "u1",
            email = "student@college.edu",
            name = "Student One",
            role = Role.STUDENT
        )
        coEvery {
            authRepository.login("student@college.edu", "Password123!")
        } returns NetworkResult.Success(user)

        viewModel.login(
            email = "student@college.edu",
            password = "Password123!",
            rememberEmail = true,
            enableBiometric = true
        )

        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is AuthUiState.Success)
        val successState = viewModel.uiState.value as AuthUiState.Success
        assertEquals(Role.STUDENT, successState.role)
        assertEquals("student@college.edu", successState.user?.email)

        coVerify {
            authRepository.setRememberedEmail("student@college.edu")
            authRepository.setBiometricEnabled(true)
        }
    }

    @Test
    fun `login 429 rate limit triggers countdown timer and isRateLimit flag`() = runTest {
        coEvery {
            authRepository.login(any(), any())
        } returns NetworkResult.Error("Too many attempts", code = 429)

        viewModel.login("student@college.edu", "WrongPassword")

        // Advance just enough to process the API call and start the timer
        testScheduler.advanceTimeBy(100L)

        assertTrue(viewModel.uiState.value is AuthUiState.Error)
        val errorState = viewModel.uiState.value as AuthUiState.Error
        assertTrue(errorState.isRateLimit)
        assertTrue(errorState.retryAfterSeconds > 0)
        assertTrue(viewModel.rateLimitSeconds.value > 0)

        // Advance time through the entire 60s cooldown
        testScheduler.advanceTimeBy(65_000L)
        assertEquals(0, viewModel.rateLimitSeconds.value)
        assertTrue(viewModel.uiState.value is AuthUiState.Idle)
    }

    @Test
    fun `register success sets Success state with message`() = runTest {
        coEvery {
            authRepository.register("student@college.edu", "Password123!", "John", null, "A-101")
        } returns NetworkResult.Success("OTP sent to your email")

        viewModel.register(
            name = "John",
            email = "student@college.edu",
            password = "Password123!",
            phone = null,
            roomNumber = "A-101"
        )

        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is AuthUiState.Success)
        val successState = viewModel.uiState.value as AuthUiState.Success
        assertEquals("OTP sent to your email", successState.message)
    }

    @Test
    fun `verifyOtp success sets Success state and role`() = runTest {
        val user = User(
            id = "u1",
            email = "student@college.edu",
            name = "John",
            role = Role.WARDEN
        )
        coEvery {
            authRepository.verifyOtp("student@college.edu", "123456")
        } returns NetworkResult.Success(user)

        viewModel.verifyOtp("student@college.edu", "123456")

        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is AuthUiState.Success)
        val successState = viewModel.uiState.value as AuthUiState.Success
        assertEquals(Role.WARDEN, successState.role)
    }
}
