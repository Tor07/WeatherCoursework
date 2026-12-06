package com.tor07.weathercoursework.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.tor07.weathercoursework.domain.model.City
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.weatherPreferences by preferencesDataStore(name = "weather_preferences")

class CityPreferences(private val context: Context, private val gson: Gson = Gson()) {
    private val citiesKey = stringPreferencesKey("cities_json")
    private val selectedKey = stringPreferencesKey("selected_city_id")
    private val darkThemeKey = booleanPreferencesKey("dark_theme")

    val cities: Flow<List<City>> = context.weatherPreferences.data.map { preferences -> decodeCities(preferences[citiesKey], gson) }
    val selectedCityId: Flow<String?> = context.weatherPreferences.data.map { it[selectedKey] }
    val darkTheme: Flow<Boolean> = context.weatherPreferences.data.map { it[darkThemeKey] ?: false }

    suspend fun add(city: City) {
        context.weatherPreferences.edit { preferences ->
            val cities = decodeCities(preferences[citiesKey], gson).toMutableList()
            if (cities.none { it.id == city.id }) cities.add(city)
            preferences[citiesKey] = gson.toJson(cities)
            if (preferences[selectedKey] == null) preferences[selectedKey] = city.id
        }
    }

    suspend fun remove(city: City) {
        context.weatherPreferences.edit { preferences ->
            val cities = decodeCities(preferences[citiesKey], gson).filterNot { it.id == city.id }
            preferences[citiesKey] = gson.toJson(cities)
            if (preferences[selectedKey] == city.id) preferences.remove(selectedKey)
        }
    }

    suspend fun select(city: City) { context.weatherPreferences.edit { it[selectedKey] = city.id } }
    suspend fun setDarkTheme(enabled: Boolean) { context.weatherPreferences.edit { it[darkThemeKey] = enabled } }

    companion object {
        fun encodeCities(cities: List<City>, gson: Gson = Gson()): String = gson.toJson(cities)
        fun decodeCities(json: String?, gson: Gson = Gson()): List<City> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                gson.fromJson<List<City>>(json, object : TypeToken<List<City>>() {}.type).orEmpty()
            }.getOrDefault(emptyList())
        }
    }
}
