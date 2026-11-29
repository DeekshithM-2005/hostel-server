package com.hostelcare.data.repository

import com.google.gson.Gson
import com.hostelcare.data.local.db.dao.ComplaintDao
import com.hostelcare.data.local.preferences.TokenStore
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.data.remote.api.AuthApi
import com.hostelcare.data.remote.dto.ApiResponse
import com.hostelcare.data.remote.dto.ForgotPasswordRequest
import com.hostelcare.data.remote.dto.LoginRequest
import com.hostelcare.data.remote.dto.LogoutRequest
import com.hostelcare.data.remote.dto.RegisterRequest
import com.hostelcare.data.remote.dto.ResetPasswordRequest
import com.hostelcare.data.remote.dto.UserDto
import com.hostelcare.data.remote.dto.VerifyOtpRequest
import com.hostelcare.domain.model.Role
import com.hostelcare.domain.model.User
import com.hostelcare.domain.repository.AuthRepository
import kotlinx.coroutines.flow.StateFlow
import retrofit2.Response
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val tokenStore: TokenStore,
    private val gson: Gson,
    private val complaintDao: ComplaintDao
) : AuthRepository {

    override val isLoggedIn: StateFlow<Boolean> = tokenStore.isLoggedIn

    override fun getCurrentRole(): Role? = tokenStore.getUserRole()

    override fun getCurrentUserId(): String? = tokenStore.getUserId()

    override fun getCurrentUserEmail(): String? = tokenStore.getUserEmail()

    override fun getCurrentUserName(): String? = tokenStore.getUserName()

    override fun isBiometricEnabled(): Boolean = tokenStore.isBiometricEnabled()

    override fun setBiometricEnabled(enabled: Boolean) = tokenStore.setBiometricEnabled(enabled)

    override fun getRememberedEmail(): String? = tokenStore.getRememberedEmail()

    override fun setRememberedEmail(email: String?) = tokenStore.setRememberedEmail(email)

    override fun hasValidSession(): Boolean = !tokenStore.getAccessToken().isNullOrBlank()

    override suspend fun login(email: String, password: String): NetworkResult<User> {
        return safeApiCall {
            authApi.login(LoginRequest(email, password))
        }.let { result ->
            when (result) {
                is NetworkResult.Success -> {
                    val authData = result.data.data
                    if (authData != null) {
                        tokenStore.saveTokens(authData.accessToken, authData.refreshToken)
                        val role = parseRole(authData.user.role)
                        tokenStore.saveUserInfo(
                            id = authData.user.id,
                            email = authData.user.email,
                            name = authData.user.name,
                            role = role
                        )
                        NetworkResult.Success(authData.user.toDomain(role))
                    } else {
                        NetworkResult.Error("Login response contained no user data")
                    }
                }
                is NetworkResult.Error -> NetworkResult.Error(result.message, result.code, result.cause)
                NetworkResult.Loading -> NetworkResult.Loading
            }
        }
    }

    override suspend fun register(
        email: String,
        password: String,
        name: String,
        phone: String?,
        roomNumber: String?
    ): NetworkResult<String> {
        return safeApiCall {
            authApi.register(RegisterRequest(email, password, name, phone, roomNumber))
        }.let { result ->
            when (result) {
                is NetworkResult.Success -> NetworkResult.Success(result.data.message ?: "Registration successful")
                is NetworkResult.Error -> NetworkResult.Error(result.message, result.code, result.cause)
                NetworkResult.Loading -> NetworkResult.Loading
            }
        }
    }

    override suspend fun verifyOtp(email: String, otp: String): NetworkResult<User> {
        return safeApiCall {
            authApi.verifyOtp(VerifyOtpRequest(email, otp))
        }.let { result ->
            when (result) {
                is NetworkResult.Success -> {
                    val authData = result.data.data
                    if (authData != null) {
                        tokenStore.saveTokens(authData.accessToken, authData.refreshToken)
                        val role = parseRole(authData.user.role)
                        tokenStore.saveUserInfo(
                            id = authData.user.id,
                            email = authData.user.email,
                            name = authData.user.name,
                            role = role
                        )
                        NetworkResult.Success(authData.user.toDomain(role))
                    } else {
                        NetworkResult.Error("OTP verification response contained no user data")
                    }
                }
                is NetworkResult.Error -> NetworkResult.Error(result.message, result.code, result.cause)
                NetworkResult.Loading -> NetworkResult.Loading
            }
        }
    }

    override suspend fun forgotPassword(email: String): NetworkResult<String> {
        return safeApiCall {
            authApi.forgotPassword(ForgotPasswordRequest(email))
        }.let { result ->
            when (result) {
                is NetworkResult.Success -> NetworkResult.Success(result.data.message ?: "Password reset instructions sent")
                is NetworkResult.Error -> NetworkResult.Error(result.message, result.code, result.cause)
                NetworkResult.Loading -> NetworkResult.Loading
            }
        }
    }

    override suspend fun resetPassword(
        email: String,
        otp: String,
        newPassword: String
    ): NetworkResult<String> {
        return safeApiCall {
            authApi.resetPassword(ResetPasswordRequest(email, otp, newPassword))
        }.let { result ->
            when (result) {
                is NetworkResult.Success -> NetworkResult.Success(result.data.message ?: "Password reset successful")
                is NetworkResult.Error -> NetworkResult.Error(result.message, result.code, result.cause)
                NetworkResult.Loading -> NetworkResult.Loading
            }
        }
    }

    override suspend fun logout(): NetworkResult<Unit> {
        val refreshToken = tokenStore.getRefreshToken()
        return try {
            authApi.logout(LogoutRequest(refreshToken = refreshToken))
            tokenStore.clear()
            runCatching { complaintDao.clearAll() }
            NetworkResult.Success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Error calling remote logout, clearing local state anyway")
            tokenStore.clear()
            runCatching { complaintDao.clearAll() }
            NetworkResult.Success(Unit)
        }
    }

    override suspend fun getProfile(): NetworkResult<User> {
        return safeApiCall {
            authApi.getProfile()
        }.let { result ->
            when (result) {
                is NetworkResult.Success -> {
                    val userDto = result.data.data
                    if (userDto != null) {
                        val role = parseRole(userDto.role)
                        NetworkResult.Success(userDto.toDomain(role))
                    } else {
                        NetworkResult.Error("No profile data received")
                    }
                }
                is NetworkResult.Error -> NetworkResult.Error(result.message, result.code, result.cause)
                NetworkResult.Loading -> NetworkResult.Loading
            }
        }
    }

    private suspend fun <T> safeApiCall(apiCall: suspend () -> Response<ApiResponse<T>>): NetworkResult<ApiResponse<T>> {
        return try {
            val response = apiCall()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                if (body.success) {
                    NetworkResult.Success(body)
                } else {
                    NetworkResult.Error(
                        message = body.error ?: body.message ?: "Operation failed",
                        code = response.code()
                    )
                }
            } else {
                val errorBodyStr = response.errorBody()?.string()
                val parsedError = errorBodyStr?.let {
                    runCatching {
                        gson.fromJson(it, ApiResponse::class.java)
                    }.getOrNull()
                }
                val errorMessage = parsedError?.error ?: parsedError?.message ?: "Request failed (${response.code()})"
                NetworkResult.Error(message = errorMessage, code = response.code())
            }
        } catch (e: Exception) {
            Timber.e(e, "API call threw exception")
            NetworkResult.Error(
                message = e.localizedMessage ?: "Network connection error",
                cause = e
            )
        }
    }

    private fun parseRole(roleString: String): Role {
        return runCatching { Role.valueOf(roleString.uppercase()) }.getOrDefault(Role.STUDENT)
    }

    private fun UserDto.toDomain(role: Role): User = User(
        id = id,
        email = email,
        name = name,
        role = role,
        hostelId = hostelId,
        blockId = blockId,
        roomNumber = roomNumber,
        phone = phone,
        isVerified = isVerified
    )
}
