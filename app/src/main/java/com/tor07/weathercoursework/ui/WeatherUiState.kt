package com.tor07.weathercoursework.ui

import com.tor07.weathercoursework.domain.model.City
import com.tor07.weathercoursework.domain.model.Weather

data class WeatherUiState(
    val cities: List<City> = emptyList(),
    val selectedCity: City? = null,
    val suggestions: List<City> = emptyList(),
    val weather: Weather? = null,
    val isLoading: Boolean = false,
    val isSearching: Boolean = false,
    val error: UiError? = null,
    val isDarkTheme: Boolean = false
)
