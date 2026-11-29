package com.hostelcare.domain.repository

import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.Role
import com.hostelcare.domain.model.User
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val isLoggedIn: StateFlow<Boolean>
    fun getCurrentRole(): Role?
    fun getCurrentUserId(): String?
    fun getCurrentUserEmail(): String?
    fun getCurrentUserName(): String?
    fun isBiometricEnabled(): Boolean
    fun setBiometricEnabled(enabled: Boolean)
    fun getRememberedEmail(): String?
    fun setRememberedEmail(email: String?)
    fun hasValidSession(): Boolean

    suspend fun login(email: String, password: String): NetworkResult<User>
    suspend fun register(
        email: String,
        password: String,
        name: String,
        phone: String?,
        roomNumber: String?
    ): NetworkResult<String>
    suspend fun verifyOtp(email: String, otp: String): NetworkResult<User>
    suspend fun forgotPassword(email: String): NetworkResult<String>
    suspend fun resetPassword(email: String, otp: String, newPassword: String): NetworkResult<String>
    suspend fun logout(): NetworkResult<Unit>
    suspend fun getProfile(): NetworkResult<User>
}
