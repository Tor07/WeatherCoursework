package com.tor07.weathercoursework.data.repository

import com.tor07.weathercoursework.BuildConfig
import com.tor07.weathercoursework.data.local.CityPreferences
import com.tor07.weathercoursework.data.remote.CityApi
import com.tor07.weathercoursework.data.remote.ForecastApi
import com.tor07.weathercoursework.data.remote.WeatherMapper
import com.tor07.weathercoursework.domain.model.City
import com.tor07.weathercoursework.domain.model.Weather
import com.tor07.weathercoursework.domain.repository.WeatherRepository
import kotlinx.coroutines.flow.Flow

class WeatherRepositoryImpl(
    private val cityApi: CityApi,
    private val forecastApi: ForecastApi,
    private val preferences: CityPreferences,
    private val apiKey: String = BuildConfig.API_NINJAS_KEY
) : WeatherRepository {
    override val savedCities = preferences.cities
    override val lastSelectedCityId = preferences.selectedCityId
    override val darkTheme = preferences.darkTheme

    override suspend fun searchCity(query: String): List<City> {
        if (apiKey.isBlank()) throw ApiKeyMissingException()
        if (query.isBlank()) return emptyList()
        val response = try { cityApi.searchCities(apiKey, query.trim()) } catch (error: Exception) { throw WeatherErrorMapper.from(error) }
        if (!response.isSuccessful) throw WeatherErrorMapper.fromHttpCode(response.code())
        val matches = response.body().orEmpty().mapNotNull { item ->
            val name = item.name?.takeIf(String::isNotBlank) ?: return@mapNotNull null
            val latitude = item.latitude ?: return@mapNotNull null
            val longitude = item.longitude ?: return@mapNotNull null
            City(name, item.country.orEmpty(), latitude, longitude)
        }
        if (matches.isEmpty()) throw UnknownCityException()
        return matches
    }

    override suspend fun addCity(city: City) = preferences.add(city)
    override suspend fun removeCity(city: City) = preferences.remove(city)
    override suspend fun selectCity(city: City) = preferences.select(city)
    override suspend fun setDarkTheme(enabled: Boolean) = preferences.setDarkTheme(enabled)

    override suspend fun getWeather(city: City): Weather {
        val dto = try { forecastApi.forecast(city.latitude, city.longitude) } catch (error: Exception) { throw WeatherErrorMapper.from(error) }
        try {
            val weather = WeatherMapper.map(dto)
            if (weather.daily.isEmpty()) throw EmptyForecastException()
            return weather
        } catch (error: WeatherRepositoryException) { throw error }
        catch (error: Exception) { throw EmptyForecastException() }
    }
}
