package com.example.data.model

import com.squareup.moshi.JsonClass

// Domain classes to represent parsed/cached weather data in our Compose UI easily.
data class WeatherData(
    val cityName: String,
    val country: String,
    val temperature: Double,
    val feelsLike: Double,
    val minTemp: Double,
    val maxTemp: Double,
    val humidity: Int,
    val windSpeed: Double,
    val condition: String, // e.g. "Sunny", "Cloudy", "Rainy", "Snowy", "Stormy", "Mist"
    val conditionDescription: String,
    val iconCode: String,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long = System.currentTimeMillis()
)

data class ForecastDay(
    val dateText: String,     // e.g. "Segunda-feira", "28 de Maio"
    val minTemp: Double,
    val maxTemp: Double,
    val averageTemp: Double,
    val condition: String,
    val conditionDescription: String,
    val iconCode: String
)

data class WeatherResult(
    val current: WeatherData,
    val forecast: List<ForecastDay>
)

// Retrofit/Moshi API structures for OpenWeatherMap current weather

@JsonClass(generateAdapter = true)
data class CurrentWeatherResponse(
    val coord: CoordResponse?,
    val weather: List<WeatherDescriptionResponse>?,
    val main: MainResponse?,
    val wind: WindResponse?,
    val sys: SysResponse?,
    val name: String?,
    val cod: Int?
)

@JsonClass(generateAdapter = true)
data class CoordResponse(
    val lon: Double?,
    val lat: Double?
)

@JsonClass(generateAdapter = true)
data class WeatherDescriptionResponse(
    val main: String?,
    val description: String?,
    val icon: String?
)

@JsonClass(generateAdapter = true)
data class MainResponse(
    val temp: Double?,
    val feels_like: Double?,
    val temp_min: Double?,
    val temp_max: Double?,
    val pressure: Int?,
    val humidity: Int?
)

@JsonClass(generateAdapter = true)
data class WindResponse(
    val speed: Double?,
    val deg: Double?
)

@JsonClass(generateAdapter = true)
data class SysResponse(
    val country: String?,
    val sunrise: Long?,
    val sunset: Long?
)

// Retrofit/Moshi API structures for OpenWeatherMap 5-day forecast

@JsonClass(generateAdapter = true)
data class ForecastResponse(
    val list: List<ForecastItemResponse>?,
    val city: ForecastCityResponse?
)

@JsonClass(generateAdapter = true)
data class ForecastItemResponse(
    val dt: Long?,
    val main: MainResponse?,
    val weather: List<WeatherDescriptionResponse>?,
    val wind: WindResponse?,
    val dt_txt: String?
)

@JsonClass(generateAdapter = true)
data class ForecastCityResponse(
    val name: String?,
    val coord: CoordResponse?,
    val country: String?
)

// Geocoding API response for city search suggestions
@JsonClass(generateAdapter = true)
data class GeocodingResponse(
    val name: String?,
    val lat: Double?,
    val lon: Double?,
    val country: String?,
    val state: String? = null
)

// Domain model for city suggestions shown to the user
data class CitySuggestion(
    val name: String,
    val state: String?,
    val country: String,
    val lat: Double,
    val lon: Double
)

// Custom exception thrown when a searched city is not found (HTTP 404)
class CityNotFoundException(
    val query: String,
    val suggestions: List<CitySuggestion>
) : Exception("Cidade '$query' não encontrada")
