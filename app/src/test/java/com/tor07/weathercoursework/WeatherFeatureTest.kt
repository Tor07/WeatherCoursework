package com.tor07.weathercoursework

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.tor07.weathercoursework.data.local.CityPreferences
import com.tor07.weathercoursework.data.remote.CurrentDto
import com.tor07.weathercoursework.data.remote.CityApi
import com.tor07.weathercoursework.data.remote.DailyDto
import com.tor07.weathercoursework.data.remote.ForecastDto
import com.tor07.weathercoursework.data.remote.HourlyDto
import com.tor07.weathercoursework.data.remote.WeatherMapper
import com.tor07.weathercoursework.data.repository.ApiLimitException
import com.tor07.weathercoursework.data.repository.InvalidApiKeyException
import com.tor07.weathercoursework.data.repository.NetworkUnavailableException
import com.tor07.weathercoursework.data.repository.WeatherServerException
import com.tor07.weathercoursework.data.repository.WeatherErrorMapper
import com.tor07.weathercoursework.domain.model.City
import com.tor07.weathercoursework.domain.model.Weather
import com.tor07.weathercoursework.domain.repository.WeatherRepository
import com.tor07.weathercoursework.ui.UiError
import com.tor07.weathercoursework.ui.WeatherViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherFeatureTest {
    @get:Rule val instantTaskExecutorRule = InstantTaskExecutorRule()
    private val city = City("Ижевск", "RU", 56.85, 53.2)

    @Before fun setUp() { Dispatchers.setMain(StandardTestDispatcher()) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun mapsCurrentHourlyAndSevenDayForecast() {
        val dto = ForecastDto(
            timezone = "Europe/Samara",
            current = CurrentDto(12.4, 10.1, 68, 11.0, 0.0, 2, "2026-12-06T14:00"),
            hourly = HourlyDto(listOf("2026-12-06T14:00", "2026-12-06T15:00"), listOf(12.4, 11.0), listOf(10, 30)),
            daily = DailyDto(listOf("2026-12-06", "2026-12-07"), listOf(4.0, 2.0), listOf(13.0, 9.0), listOf(2, 3))
        )
        val result = WeatherMapper.map(dto, 123L)
        assertEquals(12.4, result.temperature, 0.0)
        assertEquals(10.1, result.apparentTemperature, 0.0)
        assertEquals(30, result.hourly[1].precipitationProbability)
        assertEquals(2, result.daily.size)
        assertEquals("Europe/Samara", result.timezone)
        assertEquals(123L, result.fetchedAtEpochMillis)
    }

    @Test fun mapperRejectsMissingCurrentConditions() {
        val error = runCatching { WeatherMapper.map(ForecastDto("UTC", null, null, null)) }.exceptionOrNull()
        assertNotNull(error)
    }

    @Test fun hourlyForecastStartsNowAndCoversNextTwentyFourHours() {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")
        val start = LocalDateTime.parse("2026-12-06T00:00")
        val times = (0..47).map { start.plusHours(it.toLong()).format(formatter) }
        val dto = ForecastDto(
            timezone = "Europe/Samara",
            current = CurrentDto(12.0, 12.0, 60, 8.0, 0.0, 1, "2026-12-06T14:00"),
            hourly = HourlyDto(times, times.map { 12.0 }, times.map { 10 }),
            daily = DailyDto(listOf("2026-12-06"), listOf(4.0), listOf(13.0), listOf(1))
        )
        val weather = WeatherMapper.map(dto)
        assertEquals(24, weather.hourly.size)
        assertEquals("2026-12-06T14:00", weather.hourly.first().time)
        assertEquals("2026-12-07T13:00", weather.hourly.last().time)
        assertEquals(10, weather.precipitationProbability)
    }

    @Test fun mapsNetworkAndApiStatusErrors() {
        assertTrue(WeatherErrorMapper.from(IOException("offline")) is NetworkUnavailableException)
        assertTrue(WeatherErrorMapper.fromHttpCode(401) is InvalidApiKeyException)
        assertTrue(WeatherErrorMapper.fromHttpCode(429) is ApiLimitException)
        assertTrue(WeatherErrorMapper.fromHttpCode(404) is WeatherServerException)
    }

    @Test fun cityApiSendsSupportedNameQueryAndDeserializesArray() = runTest {
        val server = MockWebServer()
        server.enqueue(MockResponse().setHeader("Content-Type", "application/json")
            .setBody("[{\"name\":\"Rome\",\"country\":\"IT\",\"latitude\":41.9,\"longitude\":12.5}]"))
        server.start()
        try {
            val api = Retrofit.Builder().baseUrl(server.url("/")).addConverterFactory(GsonConverterFactory.create())
                .build().create(CityApi::class.java)
            val response = api.searchCities("unit-test-key", "Rome")
            val request = server.takeRequest()
            assertEquals("GET", request.method)
            assertEquals("/v1/city?name=Rome", request.path)
            assertEquals("unit-test-key", request.getHeader("X-Api-Key"))
            assertEquals("Rome", response.body()?.first()?.name)
        } finally {
            server.shutdown()
        }
    }

    @Test fun savedCitySerializationRoundTrips() {
        val cities = listOf(city, City("London", "GB", 51.5, -0.1, "Europe/London"))
        val stored = CityPreferences.encodeCities(cities)
        assertEquals(cities, CityPreferences.decodeCities(stored))
        assertTrue(CityPreferences.decodeCities("not-json").isEmpty())
    }

    @Test fun viewModelAddsSelectsAndLoadsCity() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = FakeWeatherRepository()
        val viewModel = WeatherViewModel(repository)
        viewModel.addCity(city)
        advanceUntilIdle()
        assertEquals(city.id, viewModel.state.value.selectedCity?.id)
        assertNotNull(viewModel.state.value.weather)
        assertEquals(city.id, repository.lastSelectedCityId.value)
    }

    @Test fun viewModelTurnsNetworkFailureIntoVisibleError() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = FakeWeatherRepository().apply { nextWeatherError = NetworkUnavailableException() }
        val viewModel = WeatherViewModel(repository)
        viewModel.addCity(city)
        advanceUntilIdle()
        assertEquals(UiError.NETWORK, viewModel.state.value.error)
    }

    private class FakeWeatherRepository : WeatherRepository {
        private val cities = MutableStateFlow<List<City>>(emptyList())
        override val savedCities: Flow<List<City>> = cities
        override val lastSelectedCityId = MutableStateFlow<String?>(null)
        override val darkTheme = MutableStateFlow(false)
        var nextWeatherError: Exception? = null
        override suspend fun searchCity(query: String): List<City> = if (query.equals("unknown", true)) emptyList() else listOf(City("Ижевск", "RU", 56.85, 53.2))
        override suspend fun addCity(city: City) { cities.value = cities.value + city }
        override suspend fun removeCity(city: City) { cities.value = cities.value.filterNot { it.id == city.id } }
        override suspend fun selectCity(city: City) { lastSelectedCityId.value = city.id }
        override suspend fun setDarkTheme(enabled: Boolean) { darkTheme.value = enabled }
        override suspend fun getWeather(city: City): Weather {
            nextWeatherError?.let { throw it }
            return Weather(10.0, 9.0, 60, 8.0, 20, 1, "2026-12-06T10:00", "Europe/Samara", emptyList(), emptyList(), 123L)
        }
    }
}
