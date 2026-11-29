package com.hostelcare.util

import com.hostelcare.data.local.preferences.TokenStore
import com.hostelcare.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Enforces automatic session expiry after prolonged user inactivity or backgrounding.
 * When triggered during an active session, revokes remote/local tokens and notifies the UI
 * to redirect safely back to the login screen.
 */
@Singleton
class SessionTimeoutManager @Inject constructor(
    private val tokenStore: TokenStore,
    private val authRepository: AuthRepository
) {

    private val lastActivityAtMs = AtomicLong(System.currentTimeMillis())

    private val _sessionTimedOut = MutableStateFlow(false)
    val sessionTimedOut: StateFlow<Boolean> = _sessionTimedOut.asStateFlow()

    var timeoutDurationMs: Long = DEFAULT_INACTIVITY_TIMEOUT_MS

    fun recordUserActivity(nowMs: Long = System.currentTimeMillis()) {
        lastActivityAtMs.set(nowMs)
    }

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (tokenStore.getAccessToken().isNullOrBlank()) return false
        return (nowMs - lastActivityAtMs.get()) >= timeoutDurationMs
    }

    suspend fun checkAndEnforceTimeout(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!isExpired(nowMs)) return false
        authRepository.logout()
        _sessionTimedOut.value = true
        return true
    }

    fun consumeTimeoutNotice() {
        _sessionTimedOut.value = false
    }

    companion object {
        const val DEFAULT_INACTIVITY_TIMEOUT_MS: Long = 15 * 60 * 1000L // 15 minutes
    }
}
