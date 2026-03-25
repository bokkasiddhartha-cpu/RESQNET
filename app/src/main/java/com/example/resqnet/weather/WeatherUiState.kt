package com.example.resqnet.weather

data class WeatherUiState(
    val locationName: String,
    val iconCode: String?,
    val tempC: Double,
    val feelsLikeC: Double,
    val humidity: Int,
    val windSpeedKmh: Double,
    val pressureHpa: Int,
    val rainMmLastHour: Double?,
    val rainChancePct: Int?,
    val riskLevel: RainRiskLevel,
    val riskLabel: String,
    val isFromCache: Boolean = false
)

enum class RainRiskLevel { LOW, MEDIUM, HIGH }
