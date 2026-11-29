package com.hostelcare.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class FontScaleOption(val scale: Float) {
    SMALL(0.85f),
    DEFAULT(1.0f),
    LARGE(1.15f),
    EXTRA_LARGE(1.30f);

    companion object {
        fun fromScale(value: Float): FontScaleOption {
            return entries.minByOrNull { kotlin.math.abs(it.scale - value) } ?: DEFAULT
        }
    }
}

data class UserAppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val fontScale: FontScaleOption = FontScaleOption.DEFAULT,
    val pushNotificationsEnabled: Boolean = true,
    val syncedFcmToken: String? = null
)

private val Context.appSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hostelcare_app_settings"
)

/**
 * DataStore-backed user preferences for theme, accessibility font scale, and FCM push settings.
 */
@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val dataStore = context.appSettingsDataStore

    val settingsFlow: Flow<UserAppSettings> = dataStore.data.map { prefs ->
        val themeStr = prefs[KEY_THEME_MODE] ?: ThemeMode.SYSTEM.name
        val theme = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.SYSTEM)
        val scaleVal = prefs[KEY_FONT_SCALE] ?: FontScaleOption.DEFAULT.scale
        val pushEnabled = prefs[KEY_PUSH_ENABLED] ?: true
        val token = prefs[KEY_SYNCED_FCM_TOKEN]

        UserAppSettings(
            themeMode = theme,
            fontScale = FontScaleOption.fromScale(scaleVal),
            pushNotificationsEnabled = pushEnabled,
            syncedFcmToken = token
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setFontScale(option: FontScaleOption) {
        dataStore.edit { it[KEY_FONT_SCALE] = option.scale }
    }

    suspend fun setPushNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_PUSH_ENABLED] = enabled }
    }

    suspend fun setSyncedFcmToken(token: String?) {
        dataStore.edit { prefs ->
            if (token != null) {
                prefs[KEY_SYNCED_FCM_TOKEN] = token
            } else {
                prefs.remove(KEY_SYNCED_FCM_TOKEN)
            }
        }
    }

    suspend fun isPushEnabled(): Boolean =
        dataStore.data.map { it[KEY_PUSH_ENABLED] ?: true }.first()

    suspend fun getOrCreateDeviceTokenSeed(): String {
        val current = dataStore.data.map { it[KEY_DEV_TOKEN_SEED] }.first()
        if (!current.isNullOrBlank()) return current
        val generated = "fcm_android_${java.util.UUID.randomUUID()}"
        dataStore.edit { it[KEY_DEV_TOKEN_SEED] = generated }
        return generated
    }

    companion object {
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_FONT_SCALE = floatPreferencesKey("font_scale")
        private val KEY_PUSH_ENABLED = booleanPreferencesKey("push_notifications_enabled")
        private val KEY_SYNCED_FCM_TOKEN = stringPreferencesKey("synced_fcm_token")
        private val KEY_DEV_TOKEN_SEED = stringPreferencesKey("dev_fcm_token_seed")
    }
}
