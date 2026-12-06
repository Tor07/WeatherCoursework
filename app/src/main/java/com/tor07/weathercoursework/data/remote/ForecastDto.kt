package com.tor07.weathercoursework.data.remote

import com.google.gson.annotations.SerializedName

data class ForecastDto(
    val timezone: String?,
    @SerializedName("current") val current: CurrentDto?,
    @SerializedName("hourly") val hourly: HourlyDto?,
    @SerializedName("daily") val daily: DailyDto?
)
