package com.tor07.weathercoursework.domain.model

data class Weather(
    val temperature: Double,
    val apparentTemperature: Double,
    val relativeHumidity: Int,
    val windSpeed: Double,
    val precipitationProbability: Int?,
    val weatherCode: Int,
    val observedAt: String,
    val timezone: String,
    val hourly: List<HourForecast>,
    val daily: List<DayForecast>,
    val fetchedAtEpochMillis: Long = System.currentTimeMillis()
)
