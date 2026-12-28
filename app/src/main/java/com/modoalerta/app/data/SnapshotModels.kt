package com.modoalerta.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Snapshot(
    @SerialName("schema_version") val schemaVersion: Int,
    @SerialName("generated_at") val generatedAt: String? = null,
    val timezone: String? = null,
    val locations: List<LocationSnapshot> = emptyList(),
    val news: NewsInfo? = null,
)

@Serializable
data class LocationSnapshot(
    val id: String = "",
    val name: String = "",
    val department: String? = null,
    @SerialName("river_name") val riverName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val river: RiverInfo? = null,
    val weather: WeatherInfo? = null,
)

@Serializable
data class RiverInfo(
    val station: String? = null,
    val level: RiverLevel? = null,
    val trend: RiverTrend? = null,
    val milestones: List<RiverMilestone> = emptyList(),
)

@Serializable
data class RiverMilestone(
    val kind: String = "",
    @SerialName("value_m") val valueM: Double? = null,
    @SerialName("observed_at") val observedAt: String? = null,
    val source: String? = null,
    val derived: Boolean = false,
    val record: String? = null,
)

@Serializable
data class RiverLevel(
    @SerialName("value_m") val valueM: Double? = null,
    val status: String = "sin_dato",
    @SerialName("observed_at") val observedAt: String? = null,
    val source: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
)

@Serializable
data class RiverTrend(
    @SerialName("change_cm") val changeCm: Double? = null,
    val period: String? = null,
    @SerialName("observed_at") val observedAt: String? = null,
    val source: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
)

@Serializable
data class WeatherInfo(
    @SerialName("modeled_at") val modeledAt: String? = null,
    @SerialName("valid_from") val validFrom: String? = null,
    @SerialName("valid_until") val validUntil: String? = null,
    @SerialName("temperature_c") val temperatureC: Double? = null,
    @SerialName("apparent_temperature_c") val apparentTemperatureC: Double? = null,
    @SerialName("relative_humidity_pct") val relativeHumidityPct: Double? = null,
    @SerialName("cloud_cover_pct") val cloudCoverPct: Double? = null,
    @SerialName("precipitation_mm") val precipitationMm: Double? = null,
    @SerialName("weather_code") val weatherCode: Double? = null,
    @SerialName("wind_speed_kmh") val windSpeedKmh: Double? = null,
    val condition: String = "unknown",
    val hourly: List<HourlyWeather> = emptyList(),
    val source: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
)

@Serializable
data class HourlyWeather(
    val time: String? = null,
    @SerialName("precipitation_mm") val precipitationMm: Double? = null,
    @SerialName("temperature_c") val temperatureC: Double? = null,
    @SerialName("precipitation_probability_pct") val precipitationProbabilityPct: Double? = null,
)

@Serializable
data class NewsInfo(
    @SerialName("generated_at") val generatedAt: String? = null,
    val items: List<NewsItem> = emptyList(),
)

@Serializable
data class NewsItem(
    val id: String = "",
    val title: String = "",
    val source: String? = null,
    val url: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    val snippet: String? = null,
)

class SnapshotParseException(message: String, cause: Throwable? = null) : Exception(message, cause)
