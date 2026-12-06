package com.tor07.weathercoursework.domain.model

data class HourForecast(val time: String, val temperature: Double, val precipitationProbability: Int?, val weatherCode: Int = 0)
