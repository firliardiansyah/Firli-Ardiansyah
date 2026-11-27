package com.firli.modulku.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.modulKuPrefs by preferencesDataStore(name = "modulku_session_prefs")

data class AppSessionSettings(
    val userId: String = "",
    val userEmail: String = "",
    val accessToken: String = "",
    val isSupabaseSession: Boolean = false,
    val darkThemeOverride: Boolean? = null, // null = follow system
    val notificationsEnabled: Boolean = true,
    val lastSyncMillis: Long = 0L
)

class SessionPreferences(private val context: Context) {
    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val IS_SUPABASE = booleanPreferencesKey("is_supabase_session")
        val DARK_THEME = stringPreferencesKey("dark_theme_mode") // SYSTEM, LIGHT, DARK
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val LAST_SYNC = longPreferencesKey("last_sync_millis")
    }

    val settingsFlow: Flow<AppSessionSettings> = context.modulKuPrefs.data.map { prefs ->
        val themeRaw = prefs[Keys.DARK_THEME] ?: "SYSTEM"
        val darkOverride = when (themeRaw) {
            "DARK" -> true
            "LIGHT" -> false
            else -> null
        }
        AppSessionSettings(
            userId = prefs[Keys.USER_ID].orEmpty(),
            userEmail = prefs[Keys.USER_EMAIL].orEmpty(),
            accessToken = prefs[Keys.ACCESS_TOKEN].orEmpty(),
            isSupabaseSession = prefs[Keys.IS_SUPABASE] ?: false,
            darkThemeOverride = darkOverride,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            lastSyncMillis = prefs[Keys.LAST_SYNC] ?: 0L
        )
    }

    suspend fun saveSession(
        userId: String,
        email: String,
        accessToken: String,
        isSupabase: Boolean
    ) {
        context.modulKuPrefs.edit { prefs ->
            prefs[Keys.USER_ID] = userId
            prefs[Keys.USER_EMAIL] = email
            prefs[Keys.ACCESS_TOKEN] = accessToken
            prefs[Keys.IS_SUPABASE] = isSupabase
        }
    }

    suspend fun clearSession() {
        context.modulKuPrefs.edit { prefs ->
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.USER_EMAIL)
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs[Keys.IS_SUPABASE] = false
        }
    }

    suspend fun setThemeMode(darkOverride: Boolean?) {
        context.modulKuPrefs.edit { prefs ->
            prefs[Keys.DARK_THEME] = when (darkOverride) {
                true -> "DARK"
                false -> "LIGHT"
                null -> "SYSTEM"
            }
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.modulKuPrefs.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun updateLastSync(millis: Long) {
        context.modulKuPrefs.edit { it[Keys.LAST_SYNC] = millis }
    }
}
