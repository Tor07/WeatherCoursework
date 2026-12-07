package com.tor07.weathercoursework.data.remote

import com.tor07.weathercoursework.domain.model.DayForecast
import com.tor07.weathercoursework.domain.model.HourForecast
import com.tor07.weathercoursework.domain.model.Weather

object WeatherMapper {
    fun map(dto: ForecastDto, fetchedAt: Long = System.currentTimeMillis()): Weather {
        val current = requireNotNull(dto.current) { "Forecast has no current conditions" }
        val hourly = dto.hourly
        val daily = dto.daily
        val hourlyStart = hourly?.time?.indexOfFirst { it >= current.time.orEmpty() }?.takeIf { it >= 0 } ?: 0
        return Weather(
            temperature = requireNotNull(current.temperature),
            apparentTemperature = current.apparentTemperature ?: current.temperature,
            relativeHumidity = current.relativeHumidity ?: 0,
            windSpeed = current.windSpeed ?: 0.0,
            precipitationProbability = hourly?.precipitationProbability?.getOrNull(hourlyStart),
            weatherCode = current.weatherCode ?: 0,
            observedAt = current.time.orEmpty(),
            timezone = dto.timezone.orEmpty(),
            hourly = hourly?.let { data ->
                val count = minOf(data.time.orEmpty().size, data.temperature.orEmpty().size)
                (hourlyStart until minOf(count, hourlyStart + 24)).mapNotNull { index ->
                    val temp = data.temperature?.getOrNull(index) ?: return@mapNotNull null
                    HourForecast(data.time?.getOrNull(index).orEmpty(), temp, data.precipitationProbability?.getOrNull(index), data.weatherCode?.getOrNull(index) ?: 0)
                }
            }.orEmpty(),
            daily = daily?.let { data ->
                val count = minOf(data.time.orEmpty().size, data.minTemperature.orEmpty().size, data.maxTemperature.orEmpty().size)
                (0 until minOf(count, 7)).mapNotNull { index ->
                    val low = data.minTemperature?.getOrNull(index) ?: return@mapNotNull null
                    val high = data.maxTemperature?.getOrNull(index) ?: return@mapNotNull null
                    DayForecast(data.time?.getOrNull(index).orEmpty(), low, high, data.weatherCode?.getOrNull(index) ?: 0)
                }
            }.orEmpty(),
            fetchedAtEpochMillis = fetchedAt
        )
    }
}
