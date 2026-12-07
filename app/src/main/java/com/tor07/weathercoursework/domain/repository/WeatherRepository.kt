package com.tor07.weathercoursework.domain.repository

import com.tor07.weathercoursework.domain.model.City
import com.tor07.weathercoursework.domain.model.Weather
import kotlinx.coroutines.flow.Flow

interface WeatherRepository {
    val savedCities: Flow<List<City>>
    val lastSelectedCityId: Flow<String?>
    val darkTheme: Flow<Boolean>
    suspend fun searchCity(query: String): List<City>
    suspend fun addCity(city: City)
    suspend fun removeCity(city: City)
    suspend fun selectCity(city: City)
    suspend fun setDarkTheme(enabled: Boolean)
    suspend fun getWeather(city: City): Weather
}
