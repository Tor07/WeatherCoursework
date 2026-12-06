package com.tor07.weathercoursework.data.repository

class WeatherServerException(cause: Throwable? = null) : WeatherRepositoryException("Weather service failed", cause)
