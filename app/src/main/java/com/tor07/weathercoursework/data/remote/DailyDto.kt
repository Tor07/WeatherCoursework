package com.tor07.weathercoursework.data.remote

import com.google.gson.annotations.SerializedName

data class DailyDto(
    val time: List<String>?,
    @SerializedName("temperature_2m_min") val minTemperature: List<Double?>?,
    @SerializedName("temperature_2m_max") val maxTemperature: List<Double?>?,
    @SerializedName("weather_code") val weatherCode: List<Int?>?
)
