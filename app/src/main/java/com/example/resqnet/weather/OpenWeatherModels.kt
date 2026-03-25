package com.example.resqnet.weather

import com.google.gson.annotations.SerializedName

data class OpenWeatherCurrentResponse(
    val weather: List<WeatherCondition>,
    val main: MainBlock,
    val wind: WindBlock?,
    val name: String?,
    val rain: RainBlock?
)

data class OpenWeatherOneCallResponse(
    val hourly: List<OneCallHour>?
)

data class OneCallHour(
    val pop: Double?
)

data class WeatherCondition(
    val main: String?,
    val description: String?,
    val icon: String?
)

data class MainBlock(
    val temp: Double,
    @SerializedName("feels_like") val feelsLike: Double,
    val humidity: Int,
    val pressure: Int
)

data class WindBlock(
    val speed: Double,
    val deg: Int?
)

data class RainBlock(
    @SerializedName("1h") val oneHour: Double?,
    @SerializedName("3h") val threeHours: Double?
)
