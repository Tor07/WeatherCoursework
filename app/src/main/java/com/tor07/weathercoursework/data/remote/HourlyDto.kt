package com.tor07.weathercoursework.data.remote

import com.google.gson.annotations.SerializedName

data class HourlyDto(
    val time: List<String>?,
    @SerializedName("temperature_2m") val temperature: List<Double?>?,
    @SerializedName("precipitation_probability") val precipitationProbability: List<Int?>?,
    @SerializedName("weather_code") val weatherCode: List<Int?>? = null
)
