package com.hostelcare.util

import com.google.firebase.messaging.FirebaseMessaging
import com.hostelcare.data.local.preferences.AppPreferences
import com.hostelcare.data.local.preferences.TokenStore
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.repository.NotificationRepository
import kotlinx.coroutines.suspendCancellableCoroutine
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Coordinates retrieving the Firebase Cloud Messaging token (with resilient fallback when
 * Firebase project credentials are not bundled in local builds) and registering it with the backend.
 */
@Singleton
class FcmTokenManager @Inject constructor(
    private val notificationRepository: NotificationRepository,
    private val appPreferences: AppPreferences,
    private val tokenStore: TokenStore
) {

    suspend fun syncFcmToken(): NetworkResult<String> {
        if (tokenStore.getAccessToken().isNullOrBlank()) {
            return NetworkResult.Error("Cannot sync FCM token without active session")
        }
        if (!appPreferences.isPushEnabled()) {
            Timber.d("Push notifications disabled in app settings; skipping FCM token sync")
            return NetworkResult.Error("Push notifications disabled by user")
        }

        val token = fetchRegistrationToken()
        return when (val result = notificationRepository.updateFcmToken(token)) {
            is NetworkResult.Success -> {
                appPreferences.setSyncedFcmToken(token)
                Timber.d("FCM token registered with backend")
                NetworkResult.Success(token)
            }
            is NetworkResult.Error -> {
                Timber.w("Failed to register FCM token with backend: ${result.message}")
                result
            }
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun handleRefreshedToken(newToken: String) {
        if (newToken.isBlank()) return
        if (tokenStore.getAccessToken().isNullOrBlank() || !appPreferences.isPushEnabled()) {
            return
        }
        when (val result = notificationRepository.updateFcmToken(newToken)) {
            is NetworkResult.Success -> appPreferences.setSyncedFcmToken(newToken)
            is NetworkResult.Error -> Timber.w("Failed to upload refreshed FCM token: ${result.message}")
            NetworkResult.Loading -> Unit
        }
    }

    private suspend fun fetchRegistrationToken(): String {
        val firebaseToken = runCatching {
            suspendCancellableCoroutine<String?> { continuation ->
                FirebaseMessaging.getInstance().token
                    .addOnSuccessListener { token ->
                        if (continuation.isActive) continuation.resume(token)
                    }
                    .addOnFailureListener { e ->
                        Timber.w(e, "FirebaseMessaging token fetch failed; using local fallback seed")
                        if (continuation.isActive) continuation.resume(null)
                    }
            }
        }.getOrElse { e ->
            Timber.d("FirebaseApp not initialized (${e.message}); using local fallback push token")
            null
        }

        return if (!firebaseToken.isNullOrBlank()) {
            firebaseToken
        } else {
            appPreferences.getOrCreateDeviceTokenSeed()
        }
    }
}
