package com.example.resqnet.weather

import android.content.Context
import com.google.gson.Gson
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

import java.util.Locale
import kotlin.math.roundToInt

class WeatherRepository(
    private val context: Context,
    private val cache: WeatherCache = WeatherCache(context)
) {
    private val apiKey: String = context.getString(com.example.resqnet.R.string.openweather_api_key)

    private val gson: Gson = Gson()
    private val api: OpenWeatherApi = Retrofit.Builder()
        .baseUrl("https://api.openweathermap.org/")
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(OpenWeatherApi::class.java)

    suspend fun getCurrentWeather(lat: Double, lon: Double): Result<WeatherUiState> {
        return runCatching {
            val resp = api.getCurrentWeather(
                lat = lat,
                lon = lon,
                apiKey = apiKey,
                units = "metric"
            )
            val oneCall = runCatching {
                api.getOneCall(
                    lat = lat,
                    lon = lon,
                    apiKey = apiKey,
                    units = "metric"
                )
            }.getOrNull()
            val first = resp.weather.firstOrNull()
            val icon = first?.icon
            val main = first?.main ?: ""
            val rainMm = resp.rain?.oneHour ?: resp.rain?.threeHours
            val pop = oneCall?.hourly?.firstOrNull()?.pop
            val rainChance = pop?.let { (it * 100).roundToInt().coerceIn(0, 100) }
            val risk = computeRainRisk(main = main, rainMm = rainMm)
            WeatherUiState(
                locationName = resp.name ?: "Current location",
                iconCode = icon,
                tempC = resp.main.temp,
                feelsLikeC = resp.main.feelsLike,
                humidity = resp.main.humidity,
                windSpeedKmh = (resp.wind?.speed ?: 0.0),
                pressureHpa = resp.main.pressure,
                rainMmLastHour = rainMm,
                rainChancePct = rainChance,
                riskLevel = risk.level,
                riskLabel = risk.label,
                isFromCache = false
            )
        }.recover { throwable ->
            cache.load()?.copy(isFromCache = true) ?: throw throwable
        }
    }

    private data class Risk(val level: RainRiskLevel, val label: String)

    private fun computeRainRisk(main: String, rainMm: Double?): Risk {
        val m = main.lowercase(Locale.ROOT)
        val thunder = m.contains("thunder")
        val rain = rainMm ?: 0.0

        return when {
            thunder || rain >= 20.0 -> Risk(RainRiskLevel.HIGH, "High rain/flood risk")
            rain >= 5.0 -> Risk(RainRiskLevel.MEDIUM, "Moderate rain/flood risk")
            rain > 0.0 -> Risk(RainRiskLevel.LOW, "Low rain/flood risk")
            else -> Risk(RainRiskLevel.LOW, "Low rain/flood risk")
        }
    }
}
