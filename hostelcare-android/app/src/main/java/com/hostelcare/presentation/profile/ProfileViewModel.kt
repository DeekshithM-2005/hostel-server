package com.hostelcare.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.UserProfile
import com.hostelcare.domain.repository.AuthRepository
import com.hostelcare.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val profile: UserProfile? = null,
    val isLoading: Boolean = false,
    val isUpdating: Boolean = false,
    val isLoggingOut: Boolean = false,
    val isBiometricEnabled: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val showEditDialog: Boolean = false,
    val showLogoutConfirmDialog: Boolean = false
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProfileUiState(isBiometricEnabled = authRepository.isBiometricEnabled())
    )
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = userRepository.getProfile()) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            profile = result.data,
                            isLoading = false,
                            isBiometricEnabled = authRepository.isBiometricEnabled()
                        )
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun updateProfile(firstName: String, lastName: String, phone: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdating = true, errorMessage = null) }
            when (val result = userRepository.updateProfile(firstName, lastName, phone)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            profile = result.data,
                            isUpdating = false,
                            showEditDialog = false,
                            successMessage = "Profile updated successfully"
                        )
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(isUpdating = false, errorMessage = result.message) }
                }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun toggleBiometric(enabled: Boolean) {
        authRepository.setBiometricEnabled(enabled)
        _uiState.update { it.copy(isBiometricEnabled = enabled) }
    }

    fun openEditDialog() {
        _uiState.update { it.copy(showEditDialog = true) }
    }

    fun dismissEditDialog() {
        _uiState.update { it.copy(showEditDialog = false) }
    }

    fun promptLogout() {
        _uiState.update { it.copy(showLogoutConfirmDialog = true) }
    }

    fun dismissLogoutPrompt() {
        _uiState.update { it.copy(showLogoutConfirmDialog = false) }
    }

    fun logout(onComplete: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingOut = true) }
            authRepository.logout()
            _uiState.update { it.copy(isLoggingOut = false, showLogoutConfirmDialog = false) }
            onComplete()
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
