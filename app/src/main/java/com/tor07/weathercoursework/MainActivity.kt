package com.tor07.weathercoursework

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.widget.doOnTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.tor07.weathercoursework.data.local.CityPreferences
import com.tor07.weathercoursework.data.remote.CityApi
import com.tor07.weathercoursework.data.remote.ForecastApi
import com.tor07.weathercoursework.data.repository.WeatherRepositoryImpl
import com.tor07.weathercoursework.domain.model.City
import com.tor07.weathercoursework.domain.model.Weather
import com.tor07.weathercoursework.ui.UiError
import com.tor07.weathercoursework.ui.WeatherUiState
import com.tor07.weathercoursework.ui.WeatherViewModel
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {
    private val weatherViewModel: WeatherViewModel by viewModels {
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
        val retrofit = { baseUrl: String ->
            Retrofit.Builder().baseUrl(baseUrl).client(client).addConverterFactory(GsonConverterFactory.create()).build()
        }
        val cityApi = retrofit("https://api.api-ninjas.com/").create(CityApi::class.java)
        val forecastApi = retrofit("https://api.open-meteo.com/").create(ForecastApi::class.java)
        WeatherViewModel.Factory(WeatherRepositoryImpl(cityApi, forecastApi, CityPreferences(applicationContext)))
    }

    private val cityContainer by lazy { findViewById<LinearLayout>(R.id.cities_container) }
    private val suggestionsContainer by lazy { findViewById<LinearLayout>(R.id.suggestions_container) }
    private val hourlyContainer by lazy { findViewById<LinearLayout>(R.id.hourly_container) }
    private val dailyContainer by lazy { findViewById<LinearLayout>(R.id.daily_container) }
    private val searchInput by lazy { findViewById<TextInputEditText>(R.id.search_input) }
    private var applyingState = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<MaterialButton>(R.id.search_button).setOnClickListener { weatherViewModel.search(searchInput.text?.toString().orEmpty()) }
        searchInput.doOnTextChanged { text, _, _, _ -> if (text.isNullOrBlank()) weatherViewModel.search("") }
        searchInput.setOnEditorActionListener { _, _, _ ->
            weatherViewModel.search(searchInput.text?.toString().orEmpty())
            true
        }
        findViewById<MaterialButton>(R.id.refresh_button).setOnClickListener { weatherViewModel.refresh() }
        findViewById<MaterialSwitch>(R.id.theme_switch).setOnCheckedChangeListener { _, checked ->
            if (!applyingState) weatherViewModel.setDarkTheme(checked)
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                weatherViewModel.state.collect(::render)
            }
        }
    }

    private fun render(state: WeatherUiState) {
        val themeSwitch = findViewById<MaterialSwitch>(R.id.theme_switch)
        applyingState = true
        themeSwitch.isChecked = state.isDarkTheme
        applyingState = false
        val desiredMode = if (state.isDarkTheme) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        if (AppCompatDelegate.getDefaultNightMode() != desiredMode) AppCompatDelegate.setDefaultNightMode(desiredMode)

        val errorView = findViewById<TextView>(R.id.error_text)
        if (state.error == null) {
            errorView.visibility = View.GONE
        } else {
            errorView.visibility = View.VISIBLE
            errorView.text = errorText(state.error)
        }

        findViewById<TextView>(R.id.selected_city).text = state.selectedCity?.displayName ?: getString(R.string.empty_weather)
        state.weather?.let(::renderWeather) ?: clearWeather()
        renderCities(state.cities, state.selectedCity)
        renderSuggestions(state.suggestions)
        findViewById<MaterialButton>(R.id.refresh_button).isEnabled = !state.isLoading && state.selectedCity != null
        if (state.isLoading) findViewById<MaterialButton>(R.id.refresh_button).text = getString(R.string.loading)
        else findViewById<MaterialButton>(R.id.refresh_button).text = getString(R.string.refresh)
        if (state.isSearching && state.error == null) {
            val searchStatus = TextView(this).apply { text = getString(R.string.searching); setPadding(dp(12), dp(8), dp(12), dp(8)) }
            suggestionsContainer.addView(searchStatus)
        }
    }

    private fun renderCities(cities: List<City>, selected: City?) {
        cityContainer.removeAllViews()
        if (cities.isEmpty()) {
            cityContainer.addView(TextView(this).apply { text = getString(R.string.empty_cities); setPadding(dp(4), dp(8), dp(8), dp(8)) })
            return
        }
        cities.forEach { city ->
            val chip = Chip(this).apply {
                text = city.name
                isCheckable = true
                isChecked = city.id == selected?.id
                isCloseIconVisible = true
                contentDescription = city.displayName
                closeIconContentDescription = getString(R.string.remove_city, city.displayName)
                setOnClickListener { weatherViewModel.selectCity(city) }
                setOnCloseIconClickListener { weatherViewModel.removeCity(city) }
            }
            cityContainer.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        }
    }

    private fun renderSuggestions(cities: List<City>) {
        suggestionsContainer.removeAllViews()
        cities.forEach { city ->
            val row = MaterialCardView(this).apply {
                radius = dp(16).toFloat()
                cardElevation = 0f
                setCardBackgroundColor(com.google.android.material.color.MaterialColors.getColor(this@MainActivity, com.google.android.material.R.attr.colorSurfaceContainer, 0xFFE7E0EC.toInt()))
            }
            val content = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL; setPadding(dp(14), dp(4), dp(6), dp(4)) }
            val title = TextView(this).apply { text = city.displayName; textSize = 16f; contentDescription = city.displayName }
            content.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val add = MaterialButton(this).apply {
                text = getString(R.string.add_city)
                setOnClickListener { weatherViewModel.addCity(city); searchInput.setText("") }
            }
            content.addView(add)
            row.addView(content)
            suggestionsContainer.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
        }
    }

    private fun renderWeather(weather: Weather) {
        findViewById<TextView>(R.id.weather_icon).text = weatherEmoji(weather.weatherCode)
        findViewById<TextView>(R.id.temperature).text = getString(R.string.temperature_value, weather.temperature.toInt())
        findViewById<TextView>(R.id.condition).text = weatherCondition(weather.weatherCode)
        findViewById<TextView>(R.id.apparent_temperature).text = getString(R.string.feels_like, weather.apparentTemperature.toInt().toString())
        findViewById<TextView>(R.id.humidity).text = getString(R.string.percent_value, weather.relativeHumidity)
        findViewById<TextView>(R.id.wind).text = getString(R.string.wind_value, weather.windSpeed.toInt().toString())
        findViewById<TextView>(R.id.rain_chance).text = weather.precipitationProbability?.let { getString(R.string.percent_value, it) } ?: "—"
        val time = runCatching { Instant.ofEpochMilli(weather.fetchedAtEpochMillis).atZone(ZoneId.of(weather.timezone)).format(DateTimeFormatter.ofPattern("HH:mm · dd MMM", Locale.getDefault())) }
            .getOrElse { Instant.ofEpochMilli(weather.fetchedAtEpochMillis).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm · dd MMM", Locale.getDefault())) }
        findViewById<TextView>(R.id.updated_at).text = getString(R.string.updated_at, time)
        renderHourly(weather)
        renderDaily(weather)
    }

    private fun renderHourly(weather: Weather) {
        hourlyContainer.removeAllViews()
        weather.hourly.forEachIndexed { index, forecast ->
            val localTime = runCatching { LocalDateTime.parse(forecast.time).format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())) }.getOrDefault(forecast.time.takeLast(5))
            val card = MaterialCardView(this).apply {
                radius = dp(18).toFloat()
                cardElevation = 0f
                setCardBackgroundColor(com.google.android.material.color.MaterialColors.getColor(this@MainActivity, com.google.android.material.R.attr.colorSurfaceContainerHigh, 0xFFE2E2E9.toInt()))
            }
            val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = android.view.Gravity.CENTER; setPadding(dp(12), dp(12), dp(12), dp(12)) }
            content.addView(TextView(this).apply { text = if (index == 0) getString(R.string.current_conditions) else localTime; textSize = 12f })
            content.addView(TextView(this).apply { text = weatherEmoji(forecast.weatherCode); textSize = 25f; setPadding(0, dp(4), 0, dp(4)) })
            content.addView(TextView(this).apply { text = getString(R.string.hour_value, localTime, forecast.temperature.toInt()); textSize = 14f })
            forecast.precipitationProbability?.let { content.addView(TextView(this).apply { text = getString(R.string.hour_precip, it); textSize = 11f }) }
            card.addView(content)
            hourlyContainer.addView(card, LinearLayout.LayoutParams(dp(105), ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        }
    }

    private fun renderDaily(weather: Weather) {
        dailyContainer.removeAllViews()
        weather.daily.forEachIndexed { index, forecast ->
            val date = runCatching { LocalDate.parse(forecast.date).format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())) }.getOrDefault(forecast.date)
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL; setPadding(dp(10), dp(8), dp(10), dp(8)) }
            row.addView(TextView(this).apply { text = if (index == 0) getString(R.string.today) else date; textSize = 14f }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(TextView(this).apply { text = weatherEmoji(forecast.weatherCode); textSize = 22f; setPadding(dp(8), 0, dp(12), 0) })
            row.addView(TextView(this).apply { text = getString(R.string.day_value, date, forecast.minTemperature.toInt(), forecast.maxTemperature.toInt()); textSize = 15f })
            dailyContainer.addView(row)
        }
    }

    private fun clearWeather() {
        findViewById<TextView>(R.id.weather_icon).text = "🌤️"
        findViewById<TextView>(R.id.temperature).text = "—°"
        findViewById<TextView>(R.id.condition).text = getString(R.string.empty_weather)
        findViewById<TextView>(R.id.apparent_temperature).text = ""
        findViewById<TextView>(R.id.humidity).text = "—"
        findViewById<TextView>(R.id.wind).text = "—"
        findViewById<TextView>(R.id.rain_chance).text = "—"
        findViewById<TextView>(R.id.updated_at).text = getString(R.string.not_updated)
        hourlyContainer.removeAllViews()
        dailyContainer.removeAllViews()
    }

    private fun errorText(error: UiError): String = getString(when (error) {
        UiError.CONFIGURATION -> R.string.error_configuration
        UiError.INVALID_KEY -> R.string.error_invalid_key
        UiError.RATE_LIMIT -> R.string.error_rate_limit
        UiError.NETWORK -> R.string.error_network
        UiError.CITY_NOT_FOUND -> R.string.error_city_not_found
        UiError.EMPTY_RESPONSE -> R.string.error_empty
        UiError.SERVER -> R.string.error_server
        UiError.UNKNOWN -> R.string.error_unknown
    })

    private fun weatherCondition(code: Int): String = getString(when (code) {
        0 -> R.string.condition_clear
        1, 2 -> R.string.condition_partly_cloudy
        3 -> R.string.condition_cloudy
        45, 48 -> R.string.condition_fog
        in 51..57 -> R.string.condition_drizzle
        in 61..67, in 80..82 -> R.string.condition_rain
        in 71..77, in 85..86 -> R.string.condition_snow
        in 95..99 -> R.string.condition_thunderstorm
        else -> R.string.condition_cloudy
    })

    private fun weatherEmoji(code: Int): String = when (code) {
        0 -> "☀️"
        1, 2 -> "🌤️"
        3 -> "☁️"
        45, 48 -> "🌫️"
        in 51..67, in 80..82 -> "🌧️"
        in 71..77, in 85..86 -> "❄️"
        in 95..99 -> "⛈️"
        else -> "☁️"
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
