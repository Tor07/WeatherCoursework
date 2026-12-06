package com.tor07.weathercoursework.data.repository

class InvalidApiKeyException(cause: Throwable? = null) : WeatherRepositoryException("Invalid API key", cause)
