package com.tor07.weathercoursework.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tor07.weathercoursework.data.repository.ApiKeyMissingException
import com.tor07.weathercoursework.data.repository.ApiLimitException
import com.tor07.weathercoursework.data.repository.EmptyForecastException
import com.tor07.weathercoursework.data.repository.InvalidApiKeyException
import com.tor07.weathercoursework.data.repository.NetworkUnavailableException
import com.tor07.weathercoursework.data.repository.UnknownCityException
import com.tor07.weathercoursework.data.repository.WeatherRepositoryException
import com.tor07.weathercoursework.domain.model.City
import com.tor07.weathercoursework.domain.model.Weather
import com.tor07.weathercoursework.domain.repository.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WeatherViewModel(private val repository: WeatherRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(WeatherUiState())
    val state: StateFlow<WeatherUiState> = mutableState.asStateFlow()
    private var weatherRequestId = 0
    private var citySearchId = 0

    init {
        viewModelScope.launch {
            repository.savedCities.collectLatest { cities ->
                mutableState.update { old ->
                    val selection = old.selectedCity?.takeIf { oldCity -> cities.any { it.id == oldCity.id } }
                        ?: old.cities.firstOrNull { it.id == old.selectedCity?.id }?.let { cities.firstOrNull { city -> city.id == it.id } }
                        ?: cities.firstOrNull()
                    old.copy(cities = cities, selectedCity = selection)
                }
                val selected = mutableState.value.selectedCity
                if (selected != null && mutableState.value.weather == null) refresh()
            }
        }
        viewModelScope.launch {
            repository.lastSelectedCityId.collectLatest { id ->
                val city = mutableState.value.cities.firstOrNull { it.id == id }
                if (city != null && city.id != mutableState.value.selectedCity?.id) selectCity(city)
            }
        }
        viewModelScope.launch { repository.darkTheme.collectLatest { dark -> mutableState.update { it.copy(isDarkTheme = dark) } } }
    }

    fun search(query: String) {
        if (query.isBlank()) { mutableState.update { it.copy(suggestions = emptyList(), error = null) }; return }
        val requestId = ++citySearchId
        viewModelScope.launch {
            mutableState.update { it.copy(isSearching = true, suggestions = emptyList(), error = null) }
            runCatching { repository.searchCity(query) }
                .onSuccess { cities -> if (requestId == citySearchId) mutableState.update { it.copy(isSearching = false, suggestions = cities, error = null) } }
                .onFailure { error -> if (requestId == citySearchId) mutableState.update { it.copy(isSearching = false, error = error.toUiError()) } }
        }
    }

    fun addCity(city: City) {
        viewModelScope.launch {
            repository.addCity(city)
            mutableState.update { it.copy(suggestions = emptyList(), error = null, selectedCity = city, weather = null) }
            repository.selectCity(city)
            refresh()
        }
    }

    fun removeCity(city: City) {
        viewModelScope.launch {
            repository.removeCity(city)
            mutableState.update { state ->
                val next = state.cities.firstOrNull { it.id != city.id }
                state.copy(selectedCity = if (state.selectedCity?.id == city.id) next else state.selectedCity, weather = if (state.selectedCity?.id == city.id) null else state.weather)
            }
            mutableState.value.selectedCity?.let { next -> repository.selectCity(next); refresh() }
        }
    }

    fun selectCity(city: City) {
        mutableState.update { it.copy(selectedCity = city, weather = null, error = null) }
        viewModelScope.launch { repository.selectCity(city); refresh() }
    }

    fun refresh() {
        val city = mutableState.value.selectedCity ?: return
        val requestId = ++weatherRequestId
        viewModelScope.launch {
            mutableState.update { it.copy(isLoading = true, error = null) }
            runCatching { repository.getWeather(city) }
                .onSuccess { weather -> if (requestId == weatherRequestId && mutableState.value.selectedCity?.id == city.id) mutableState.update { it.copy(weather = weather, isLoading = false, error = null) } }
                .onFailure { error -> if (requestId == weatherRequestId && mutableState.value.selectedCity?.id == city.id) mutableState.update { it.copy(isLoading = false, error = error.toUiError()) } }
        }
    }

    fun setDarkTheme(enabled: Boolean) { viewModelScope.launch { repository.setDarkTheme(enabled) } }

    private fun Throwable.toUiError(): UiError = when (this) {
        is ApiKeyMissingException -> UiError.CONFIGURATION
        is InvalidApiKeyException -> UiError.INVALID_KEY
        is ApiLimitException -> UiError.RATE_LIMIT
        is NetworkUnavailableException -> UiError.NETWORK
        is UnknownCityException -> UiError.CITY_NOT_FOUND
        is EmptyForecastException -> UiError.EMPTY_RESPONSE
        is WeatherRepositoryException -> UiError.SERVER
        else -> UiError.UNKNOWN
    }

    class Factory(private val repository: WeatherRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = WeatherViewModel(repository) as T
    }
}
