package com.tor07.weathercoursework.data.repository

class NetworkUnavailableException(cause: Throwable? = null) : WeatherRepositoryException("Network unavailable", cause)
