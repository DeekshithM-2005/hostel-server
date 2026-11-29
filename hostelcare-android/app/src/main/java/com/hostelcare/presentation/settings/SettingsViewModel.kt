package com.hostelcare.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hostelcare.data.local.db.dao.ComplaintDao
import com.hostelcare.data.local.preferences.AppPreferences
import com.hostelcare.data.local.preferences.FontScaleOption
import com.hostelcare.data.local.preferences.ThemeMode
import com.hostelcare.data.local.preferences.UserAppSettings
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.repository.AuthRepository
import com.hostelcare.presentation.navigation.DeepLinkBus
import com.hostelcare.util.FcmTokenManager
import com.hostelcare.util.NotificationHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsActionUiState(
    val isBiometricEnabled: Boolean = false,
    val isSyncingFcm: Boolean = false,
    val isClearingCache: Boolean = false,
    val statusMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val appPreferences: AppPreferences,
    private val authRepository: AuthRepository,
    private val fcmTokenManager: FcmTokenManager,
    private val notificationHelper: NotificationHelper,
    private val complaintDao: ComplaintDao
) : ViewModel() {

    val appSettings: StateFlow<UserAppSettings> = appPreferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserAppSettings()
    )

    private val _uiState = MutableStateFlow(
        SettingsActionUiState(isBiometricEnabled = authRepository.isBiometricEnabled())
    )
    val uiState: StateFlow<SettingsActionUiState> = _uiState.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            appPreferences.setThemeMode(mode)
        }
    }

    fun setFontScale(option: FontScaleOption) {
        viewModelScope.launch {
            appPreferences.setFontScale(option)
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        authRepository.setBiometricEnabled(enabled)
        _uiState.update { it.copy(isBiometricEnabled = enabled) }
    }

    fun setPushNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            appPreferences.setPushNotificationsEnabled(enabled)
            if (enabled) {
                syncFcmToken()
            }
        }
    }

    fun syncFcmToken() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingFcm = true) }
            when (val res = fcmTokenManager.syncFcmToken()) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(
                        isSyncingFcm = false,
                        statusMessage = "Push device token registered (${res.data.take(12)}...)"
                    )
                }
                is NetworkResult.Error -> _uiState.update {
                    it.copy(isSyncingFcm = false, statusMessage = res.message)
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun sendTestDeepLinkNotification(targetComplaintId: String = "demo-ticket-101") {
        notificationHelper.showNotification(
            id = 9001,
            channelId = NotificationHelper.CHANNEL_ID_COMPLAINTS,
            title = "HostelCare Push Deep Link",
            message = "Tap this alert to open ticket #$targetComplaintId directly.",
            complaintId = targetComplaintId
        )
        _uiState.update {
            it.copy(statusMessage = "Test notification posted (deep link: ${DeepLinkBus.COMPLAINT_DEEP_LINK_BASE}/$targetComplaintId)")
        }
    }

    fun clearOfflineCache() {
        viewModelScope.launch {
            _uiState.update { it.copy(isClearingCache = true) }
            runCatching { complaintDao.clearAll() }
            _uiState.update {
                it.copy(
                    isClearingCache = false,
                    statusMessage = "Offline complaint cache cleared"
                )
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
