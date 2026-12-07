package com.tor07.weathercoursework.domain.model

data class City(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String? = null
) {
    val id: String get() = "${name.lowercase()}|${country.lowercase()}"
    val displayName: String get() = if (country.isBlank()) name else "$name, $country"
}
