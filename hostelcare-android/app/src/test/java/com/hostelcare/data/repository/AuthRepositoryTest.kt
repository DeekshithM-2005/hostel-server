package com.hostelcare.data.repository

import com.google.gson.Gson
import com.hostelcare.data.local.db.dao.ComplaintDao
import com.hostelcare.data.local.preferences.TokenStore
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.data.remote.api.AuthApi
import com.hostelcare.data.remote.dto.ApiResponse
import com.hostelcare.data.remote.dto.AuthResponseData
import com.hostelcare.data.remote.dto.LoginRequest
import com.hostelcare.data.remote.dto.LogoutRequest
import com.hostelcare.data.remote.dto.UserDto
import com.hostelcare.domain.model.Role
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

class AuthRepositoryTest {

    private lateinit var authApi: AuthApi
    private lateinit var tokenStore: TokenStore
    private lateinit var complaintDao: ComplaintDao
    private lateinit var repository: AuthRepositoryImpl
    private val gson = Gson()

    @Before
    fun setup() {
        authApi = mockk()
        tokenStore = mockk(relaxed = true)
        complaintDao = mockk(relaxed = true)
        every { tokenStore.isLoggedIn } returns MutableStateFlow(false)
        every { tokenStore.getRefreshToken() } returns "refresh-token-abc"
        repository = AuthRepositoryImpl(authApi, tokenStore, gson, complaintDao)
    }

    @Test
    fun `login success saves tokens and user info and returns domain user`() = runTest {
        val userDto = UserDto(
            id = "user-123",
            email = "student@college.edu",
            name = "Test Student",
            role = "STUDENT",
            roomNumber = "A-101"
        )
        val authData = AuthResponseData(
            user = userDto,
            accessToken = "access-token-xyz",
            refreshToken = "refresh-token-abc"
        )
        val apiResponse = ApiResponse(
            success = true,
            data = authData
        )

        coEvery {
            authApi.login(LoginRequest("student@college.edu", "Password123!"))
        } returns Response.success(apiResponse)

        val result = repository.login("student@college.edu", "Password123!")

        assertTrue(result is NetworkResult.Success)
        val user = (result as NetworkResult.Success).data
        assertEquals("user-123", user.id)
        assertEquals("student@college.edu", user.email)
        assertEquals(Role.STUDENT, user.role)

        coVerify {
            tokenStore.saveTokens("access-token-xyz", "refresh-token-abc")
            tokenStore.saveUserInfo("user-123", "student@college.edu", "Test Student", Role.STUDENT)
        }
    }

    @Test
    fun `login error returns NetworkResult Error with error message`() = runTest {
        val errorResponseJson = """
            {
                "success": false,
                "error": "Invalid email or password"
            }
        """.trimIndent()

        val responseBody = errorResponseJson.toResponseBody("application/json".toMediaType())
        coEvery {
            authApi.login(any())
        } returns Response.error(401, responseBody)

        val result = repository.login("student@college.edu", "WrongPass")

        assertTrue(result is NetworkResult.Error)
        val errorResult = result as NetworkResult.Error
        assertEquals("Invalid email or password", errorResult.message)
        assertEquals(401, errorResult.code)
    }

    @Test
    fun `logout revokes refresh token clears token store and wipes local cache`() = runTest {
        coEvery { authApi.logout(LogoutRequest("refresh-token-abc")) } returns Response.success(ApiResponse(success = true))

        val result = repository.logout()

        assertTrue(result is NetworkResult.Success)
        coVerify {
            authApi.logout(LogoutRequest("refresh-token-abc"))
            tokenStore.clear()
            complaintDao.clearAll()
        }
    }
}
