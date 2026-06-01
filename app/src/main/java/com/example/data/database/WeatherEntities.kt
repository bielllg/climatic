package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val cityQuery: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val id: Int = 1, // Only 1 cached weather (the latest)
    val cityName: String,
    val country: String,
    val temperature: Double,
    val feelsLike: Double,
    val minTemp: Double,
    val maxTemp: Double,
    val humidity: Int,
    val windSpeed: Double,
    val condition: String,
    val conditionDescription: String,
    val iconCode: String,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long,
    val forecastJson: String // Cached JSON representation of the 5-day forecast
)
