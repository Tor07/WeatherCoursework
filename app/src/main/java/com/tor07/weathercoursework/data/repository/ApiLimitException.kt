package com.tor07.weathercoursework.data.repository

class ApiLimitException(cause: Throwable? = null) : WeatherRepositoryException("API rate limit exceeded", cause)
