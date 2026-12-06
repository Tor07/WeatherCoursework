package com.tor07.weathercoursework.data.remote

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface CityApi {
    @GET("v1/city")
    suspend fun searchCities(
        @Header("X-Api-Key") apiKey: String,
        @Query("name") name: String,
        @Query("limit") limit: Int = 10
    ): Response<List<CityDto>>
}
