package com.hostelcare.data.local.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.hostelcare.domain.model.Role
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber

interface TokenStore {
    fun getAccessToken(): String?
    fun getRefreshToken(): String?
    fun saveTokens(accessToken: String, refreshToken: String)
    fun getUserId(): String?
    fun getUserRole(): Role?
    fun getUserEmail(): String?
    fun getUserName(): String?
    fun saveUserInfo(id: String, email: String, name: String, role: Role)
    fun isBiometricEnabled(): Boolean
    fun setBiometricEnabled(enabled: Boolean)
    fun getRememberedEmail(): String?
    fun setRememberedEmail(email: String?)
    fun clear()
    val isLoggedIn: StateFlow<Boolean>
}

class SecureTokenStore(
    context: Context
) : TokenStore {

    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        Timber.e(e, "Failed to initialize EncryptedSharedPreferences, falling back to standard private prefs")
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _isLoggedIn = MutableStateFlow(!getAccessToken().isNullOrBlank())
    override val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    override fun getAccessToken(): String? = prefs.getString(KEY_ACCESS_TOKEN, null)

    override fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH_TOKEN, null)

    override fun saveTokens(accessToken: String, refreshToken: String) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .apply()
        _isLoggedIn.value = true
    }

    override fun getUserId(): String? = prefs.getString(KEY_USER_ID, null)

    override fun getUserRole(): Role? {
        val roleStr = prefs.getString(KEY_USER_ROLE, null) ?: return null
        return try {
            Role.valueOf(roleStr)
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    override fun getUserEmail(): String? = prefs.getString(KEY_USER_EMAIL, null)

    override fun getUserName(): String? = prefs.getString(KEY_USER_NAME, null)

    override fun saveUserInfo(id: String, email: String, name: String, role: Role) {
        prefs.edit()
            .putString(KEY_USER_ID, id)
            .putString(KEY_USER_EMAIL, email)
            .putString(KEY_USER_NAME, name)
            .putString(KEY_USER_ROLE, role.name)
            .apply()
    }

    override fun isBiometricEnabled(): Boolean = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)

    override fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    override fun getRememberedEmail(): String? = prefs.getString(KEY_REMEMBERED_EMAIL, null)

    override fun setRememberedEmail(email: String?) {
        prefs.edit().putString(KEY_REMEMBERED_EMAIL, email).apply()
    }

    override fun clear() {
        // Keep biometric and remembered email preferences across logout if user prefers
        val bio = isBiometricEnabled()
        val email = getRememberedEmail()
        prefs.edit().clear().apply()
        if (bio) setBiometricEnabled(true)
        if (email != null) setRememberedEmail(email)
        _isLoggedIn.value = false
    }

    companion object {
        private const val PREFS_NAME = "hostelcare_secure_prefs"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_REMEMBERED_EMAIL = "remembered_email"
    }
}
