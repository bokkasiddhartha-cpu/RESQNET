package com.example.resqnet.backend

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SessionStore(context: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        context,
        "resqnet_secure_session",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun saveSession(jwt: String, refreshToken: String) {
        prefs.edit()
            .putString(KEY_JWT, jwt)
            .putString(KEY_REFRESH, refreshToken)
            .apply()
    }

    fun jwt(): String? = prefs.getString(KEY_JWT, null)

    fun saveProfile(name: String, role: String) {
        prefs.edit()
            .putString(KEY_NAME, name)
            .putString(KEY_ROLE, role)
            .apply()
    }

    fun profileName(): String? = prefs.getString(KEY_NAME, null)

    fun profileRole(): String? = prefs.getString(KEY_ROLE, null)

    fun notifications(): NotificationPrefs {
        return NotificationPrefs(
            sos = prefs.getBoolean(KEY_NOTIFY_SOS, true),
            weather = prefs.getBoolean(KEY_NOTIFY_WEATHER, true),
            mesh = prefs.getBoolean(KEY_NOTIFY_MESH, true),
            aiTips = prefs.getBoolean(KEY_NOTIFY_AI, true)
        )
    }

    fun saveNotifications(prefsModel: NotificationPrefs) {
        prefs.edit()
            .putBoolean(KEY_NOTIFY_SOS, prefsModel.sos)
            .putBoolean(KEY_NOTIFY_WEATHER, prefsModel.weather)
            .putBoolean(KEY_NOTIFY_MESH, prefsModel.mesh)
            .putBoolean(KEY_NOTIFY_AI, prefsModel.aiTips)
            .apply()
    }

    fun hasProfile(): Boolean {
        return !profileName().isNullOrBlank() && !profileRole().isNullOrBlank()
    }

    fun clear() = prefs.edit().clear().apply()

    companion object {
        private const val KEY_JWT = "jwt"
        private const val KEY_REFRESH = "refresh"
        private const val KEY_NAME = "profile_name"
        private const val KEY_ROLE = "profile_role"
        private const val KEY_NOTIFY_SOS = "notify_sos"
        private const val KEY_NOTIFY_WEATHER = "notify_weather"
        private const val KEY_NOTIFY_MESH = "notify_mesh"
        private const val KEY_NOTIFY_AI = "notify_ai_tips"
    }
}

data class NotificationPrefs(
    val sos: Boolean,
    val weather: Boolean,
    val mesh: Boolean,
    val aiTips: Boolean
)
