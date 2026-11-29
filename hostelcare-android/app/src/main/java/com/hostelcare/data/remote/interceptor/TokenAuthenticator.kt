package com.hostelcare.data.remote.interceptor

import com.google.gson.Gson
import com.hostelcare.BuildConfig
import com.hostelcare.data.local.preferences.TokenStore
import com.hostelcare.data.remote.dto.ApiResponse
import com.hostelcare.data.remote.dto.RefreshTokenRequest
import com.hostelcare.data.remote.dto.TokenRefreshData
import com.hostelcare.util.CertificatePinnerProvider
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import timber.log.Timber
import java.util.concurrent.TimeUnit

class TokenAuthenticator(
    private val tokenStore: TokenStore,
    private val gson: Gson
) : Authenticator {

    private val refreshClient = OkHttpClient.Builder()
        .certificatePinner(CertificatePinnerProvider.create())
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
    private val lock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        // Stop if the failed request was already the refresh endpoint itself
        if (response.request.url.encodedPath.contains("/auth/refresh")) {
            Timber.w("401 encountered on refresh endpoint itself. Aborting retry.")
            tokenStore.clear()
            return null
        }

        // Limit retry count to avoid infinite loops
        if (responseCount(response) >= 3) {
            Timber.w("Too many 401 retries. Clearing tokens.")
            tokenStore.clear()
            return null
        }

        synchronized(lock) {
            val currentAccessToken = tokenStore.getAccessToken()
            val requestToken = response.request.header("Authorization")?.removePrefix("Bearer ")?.trim()

            // If another thread already refreshed the token, retry with the updated token
            if (currentAccessToken != null && currentAccessToken != requestToken) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentAccessToken")
                    .build()
            }

            val currentRefreshToken = tokenStore.getRefreshToken()
            if (currentRefreshToken.isNullOrBlank()) {
                Timber.w("No refresh token available. Logging out.")
                tokenStore.clear()
                return null
            }

            // Attempt to refresh the access token synchronously
            val newTokens = performTokenRefresh(currentRefreshToken)
            return if (newTokens != null) {
                tokenStore.saveTokens(newTokens.accessToken, newTokens.refreshToken)
                response.request.newBuilder()
                    .header("Authorization", "Bearer ${newTokens.accessToken}")
                    .build()
            } else {
                Timber.w("Token refresh failed. Clearing tokens.")
                tokenStore.clear()
                null
            }
        }
    }

    private fun performTokenRefresh(refreshToken: String): TokenRefreshData? {
        return try {
            val refreshRequestBody = gson.toJson(RefreshTokenRequest(refreshToken))
                .toRequestBody("application/json; charset=utf-8".toMediaType())

            val refreshUrl = BuildConfig.BASE_URL.trimEnd('/') + "/auth/refresh"
            val refreshRequest = Request.Builder()
                .url(refreshUrl)
                .post(refreshRequestBody)
                .build()

            val refreshResponse = refreshClient.newCall(refreshRequest).execute()
            if (!refreshResponse.isSuccessful) {
                Timber.e("Refresh call failed with HTTP code: ${refreshResponse.code}")
                return null
            }

            val bodyString = refreshResponse.body?.string() ?: return null
            val apiResponseType = object : com.google.gson.reflect.TypeToken<ApiResponse<TokenRefreshData>>() {}.type
            val apiResponse: ApiResponse<TokenRefreshData> = gson.fromJson(bodyString, apiResponseType)

            if (apiResponse.success && apiResponse.data != null) {
                apiResponse.data
            } else {
                Timber.e("Refresh response unsuccessful: ${apiResponse.error ?: apiResponse.message}")
                null
            }
        } catch (e: Exception) {
            Timber.e(e, "Exception during token refresh")
            null
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
