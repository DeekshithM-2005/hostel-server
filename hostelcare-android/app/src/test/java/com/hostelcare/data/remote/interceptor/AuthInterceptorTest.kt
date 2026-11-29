package com.hostelcare.data.remote.interceptor

import com.hostelcare.data.local.preferences.TokenStore
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class AuthInterceptorTest {

    private lateinit var tokenStore: TokenStore
    private lateinit var interceptor: AuthInterceptor
    private lateinit var chain: Interceptor.Chain

    @Before
    fun setup() {
        tokenStore = mockk(relaxed = true)
        interceptor = AuthInterceptor(tokenStore)
        chain = mockk()
    }

    @Test
    fun `intercept attaches Bearer token when accessToken exists for protected route`() {
        every { tokenStore.getAccessToken() } returns "mock-jwt-token"

        val request = Request.Builder()
            .url("https://api.college.edu/api/v1/complaints")
            .build()

        val capturedRequest = slot<Request>()
        every { chain.request() } returns request
        every { chain.proceed(capture(capturedRequest)) } returns dummyResponse(request)

        interceptor.intercept(chain)

        assertEquals("Bearer mock-jwt-token", capturedRequest.captured.header("Authorization"))
    }

    @Test
    fun `intercept does not attach Authorization header for auth login endpoint`() {
        every { tokenStore.getAccessToken() } returns "mock-jwt-token"

        val request = Request.Builder()
            .url("https://api.college.edu/api/v1/auth/login")
            .build()

        val capturedRequest = slot<Request>()
        every { chain.request() } returns request
        every { chain.proceed(capture(capturedRequest)) } returns dummyResponse(request)

        interceptor.intercept(chain)

        assertNull(capturedRequest.captured.header("Authorization"))
    }

    @Test
    fun `intercept does not attach Authorization header for auth register endpoint`() {
        every { tokenStore.getAccessToken() } returns "mock-jwt-token"

        val request = Request.Builder()
            .url("https://api.college.edu/api/v1/auth/register")
            .build()

        val capturedRequest = slot<Request>()
        every { chain.request() } returns request
        every { chain.proceed(capture(capturedRequest)) } returns dummyResponse(request)

        interceptor.intercept(chain)

        assertNull(capturedRequest.captured.header("Authorization"))
    }

    @Test
    fun `intercept does not attach header if token is null`() {
        every { tokenStore.getAccessToken() } returns null

        val request = Request.Builder()
            .url("https://api.college.edu/api/v1/complaints")
            .build()

        val capturedRequest = slot<Request>()
        every { chain.request() } returns request
        every { chain.proceed(capture(capturedRequest)) } returns dummyResponse(request)

        interceptor.intercept(chain)

        assertNull(capturedRequest.captured.header("Authorization"))
    }

    private fun dummyResponse(request: Request): Response {
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body("{}".toResponseBody("application/json".toMediaType()))
            .build()
    }
}
