package com.tor07.weathercoursework.data.repository

import retrofit2.HttpException
import java.io.IOException
import kotlinx.coroutines.CancellationException

object WeatherErrorMapper {
    fun from(error: Throwable): WeatherRepositoryException {
        if (error is CancellationException) throw error
        return when (error) {
        is WeatherRepositoryException -> error
        is IOException -> NetworkUnavailableException(error)
        is HttpException -> fromHttpCode(error.code(), error)
        else -> WeatherServerException(error)
        }
    }

    fun fromHttpCode(code: Int, cause: Throwable? = null): WeatherRepositoryException = when (code) {
        401, 403 -> InvalidApiKeyException(cause)
        404 -> UnknownCityException()
        429 -> ApiLimitException(cause)
        else -> WeatherServerException(cause)
    }
}
