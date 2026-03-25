package com.example.resqnet.weather

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.Gson

class WeatherCache(context: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        context,
        "resqnet_weather_cache",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private val gson = Gson()

    fun save(state: WeatherUiState) {
        prefs.edit()
            .putString(KEY_WEATHER_JSON, gson.toJson(state))
            .apply()
    }

    fun load(): WeatherUiState? {
        val json = prefs.getString(KEY_WEATHER_JSON, null) ?: return null
        return runCatching { gson.fromJson(json, WeatherUiState::class.java) }.getOrNull()
    }

    companion object {
        private const val KEY_WEATHER_JSON = "weather_json"
    }
}

