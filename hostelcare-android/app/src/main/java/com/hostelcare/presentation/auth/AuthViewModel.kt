package com.hostelcare.presentation.auth

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.Role
import com.hostelcare.domain.model.User
import com.hostelcare.domain.repository.AuthRepository
import com.hostelcare.util.BiometricAuthManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Loading : AuthUiState
    data class Success(
        val message: String? = null,
        val role: Role? = null,
        val user: User? = null
    ) : AuthUiState
    data class Error(
        val message: String,
        val isRateLimit: Boolean = false,
        val retryAfterSeconds: Int = 0
    ) : AuthUiState
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _rateLimitSeconds = MutableStateFlow(0)
    val rateLimitSeconds: StateFlow<Int> = _rateLimitSeconds.asStateFlow()

    private var countdownJob: Job? = null

    val isBiometricEnabled: Boolean
        get() = authRepository.isBiometricEnabled()

    val rememberedEmail: String?
        get() = authRepository.getRememberedEmail()

    fun resetState() {
        if (_uiState.value !is AuthUiState.Loading) {
            _uiState.value = AuthUiState.Idle
        }
    }

    fun hasValidSession(): Boolean = authRepository.hasValidSession()

    fun getCurrentRole(): Role? = authRepository.getCurrentRole()

    fun login(
        email: String,
        password: String,
        rememberEmail: Boolean = true,
        enableBiometric: Boolean = false
    ) {
        if (_rateLimitSeconds.value > 0) return

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            when (val result = authRepository.login(email.trim(), password)) {
                is NetworkResult.Success -> {
                    if (rememberEmail) {
                        authRepository.setRememberedEmail(email.trim())
                    }
                    if (enableBiometric) {
                        authRepository.setBiometricEnabled(true)
                    }
                    _uiState.value = AuthUiState.Success(
                        role = result.data.role,
                        user = result.data
                    )
                }
                is NetworkResult.Error -> {
                    handleError(result.message, result.code)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun loginWithBiometrics(
        activity: FragmentActivity,
        onSuccess: (Role) -> Unit
    ) {
        if (!BiometricAuthManager.isBiometricAvailable(activity)) {
            _uiState.value = AuthUiState.Error("Biometric authentication is not supported or enrolled on this device.")
            return
        }

        BiometricAuthManager.showBiometricPrompt(
            activity = activity,
            title = "HostelCare Biometric Unlock",
            subtitle = "Verify your fingerprint or face to continue",
            onSuccess = {
                val role = authRepository.getCurrentRole() ?: Role.STUDENT
                _uiState.value = AuthUiState.Success(role = role)
                onSuccess(role)
            },
            onError = { error ->
                _uiState.value = AuthUiState.Error(error)
            },
            onCancel = {
                Timber.d("Biometric prompt cancelled by user")
            }
        )
    }

    fun register(
        name: String,
        email: String,
        password: String,
        phone: String?,
        roomNumber: String?
    ) {
        if (_rateLimitSeconds.value > 0) return

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            when (val result = authRepository.register(
                email = email.trim(),
                password = password,
                name = name.trim(),
                phone = phone?.trim()?.ifBlank { null },
                roomNumber = roomNumber?.trim()?.ifBlank { null }
            )) {
                is NetworkResult.Success -> {
                    authRepository.setRememberedEmail(email.trim())
                    _uiState.value = AuthUiState.Success(message = result.data)
                }
                is NetworkResult.Error -> {
                    handleError(result.message, result.code)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun verifyOtp(email: String, otp: String) {
        if (_rateLimitSeconds.value > 0) return

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            when (val result = authRepository.verifyOtp(email.trim(), otp.trim())) {
                is NetworkResult.Success -> {
                    _uiState.value = AuthUiState.Success(
                        role = result.data.role,
                        user = result.data
                    )
                }
                is NetworkResult.Error -> {
                    handleError(result.message, result.code)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun resendOtp(email: String) {
        if (_rateLimitSeconds.value > 0) return

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            // In HostelCare, re-requesting OTP is triggered via forgotPassword or register flow
            when (val result = authRepository.forgotPassword(email.trim())) {
                is NetworkResult.Success -> {
                    _uiState.value = AuthUiState.Success(message = "New OTP sent to $email")
                    startCountdownTimer(60)
                }
                is NetworkResult.Error -> {
                    handleError(result.message, result.code)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun forgotPassword(email: String) {
        if (_rateLimitSeconds.value > 0) return

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            when (val result = authRepository.forgotPassword(email.trim())) {
                is NetworkResult.Success -> {
                    _uiState.value = AuthUiState.Success(message = result.data)
                }
                is NetworkResult.Error -> {
                    handleError(result.message, result.code)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun resetPassword(email: String, otp: String, newPassword: String) {
        if (_rateLimitSeconds.value > 0) return

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            when (val result = authRepository.resetPassword(email.trim(), otp.trim(), newPassword)) {
                is NetworkResult.Success -> {
                    _uiState.value = AuthUiState.Success(message = result.data)
                }
                is NetworkResult.Error -> {
                    handleError(result.message, result.code)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun setBiometricPreference(enabled: Boolean) {
        authRepository.setBiometricEnabled(enabled)
    }

    private fun handleError(message: String, code: Int?) {
        if (code == 429) {
            val countdown = 60 // 60 seconds rate-limit cooldown
            startCountdownTimer(countdown)
            _uiState.value = AuthUiState.Error(
                message = "Too many requests. Please wait $countdown seconds.",
                isRateLimit = true,
                retryAfterSeconds = countdown
            )
        } else {
            _uiState.value = AuthUiState.Error(message = message)
        }
    }

    private fun startCountdownTimer(seconds: Int) {
        countdownJob?.cancel()
        _rateLimitSeconds.value = seconds
        countdownJob = viewModelScope.launch {
            for (i in seconds downTo 1) {
                _rateLimitSeconds.value = i
                delay(1000L)
            }
            _rateLimitSeconds.value = 0
            if (_uiState.value is AuthUiState.Error && (_uiState.value as AuthUiState.Error).isRateLimit) {
                _uiState.value = AuthUiState.Idle
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        countdownJob?.cancel()
    }
}
