package com.modoalerta.app.data

import java.net.URI
import java.time.LocalDate
import java.time.OffsetDateTime
import kotlinx.serialization.json.Json

object SnapshotParser {
    val EXPECTED_IDS: List<String> = listOf(
        "asuncion",
        "concepcion",
        "villeta",
        "pilar",
        "encarnacion",
        "ciudad_del_este",
    )

    private val allowedStatuses = setOf("normal", "alerta", "critico", "desastre", "sin_dato")
    private val allowedConditions = setOf("clear", "cloudy", "rain", "storm", "unknown")
    private val allowedSources = setOf("SIAGUAPY", "DMH", "SEN")
    private val allowedMilestoneKinds = setOf("min_historico", "ayer", "actual", "max_historico")
    private val allowedRecords = setOf("max_equal", "new_max")

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    fun parse(raw: String): Snapshot {
        val decoded = try {
            json.decodeFromString<Snapshot>(raw)
        } catch (e: Exception) {
            throw SnapshotParseException("JSON inválido", e)
        }
        if (decoded.schemaVersion != 1) {
            throw SnapshotParseException("schema_version no soportado: ${decoded.schemaVersion}")
        }
        val generatedAt = decoded.generatedAt?.takeIf(::isOffsetDateTime)
            ?: throw SnapshotParseException("generated_at inválido")
        if (decoded.locations.map { it.id } != EXPECTED_IDS) {
            throw SnapshotParseException("ubicaciones esperadas ausentes o en orden incorrecto")
        }
        return decoded.copy(
            generatedAt = generatedAt,
            locations = decoded.locations.map(::sanitizeLocation),
            news = decoded.news?.let(::sanitizeNews),
        )
    }

    private fun sanitizeLocation(location: LocationSnapshot): LocationSnapshot = location.copy(
        name = sanitizeText(location.name, 80) ?: "",
        department = sanitizeText(location.department, 80),
        riverName = sanitizeText(location.riverName, 80),
        latitude = location.latitude.sanitize(-90.0..90.0),
        longitude = location.longitude.sanitize(-180.0..180.0),
        river = location.river?.let(::sanitizeRiver),
        weather = location.weather?.let(::sanitizeWeather),
    )

    private fun sanitizeRiver(river: RiverInfo): RiverInfo = river.copy(
        station = sanitizeText(river.station, 80),
        level = river.level?.let(::sanitizeLevel),
        trend = river.trend?.let(::sanitizeTrend),
        milestones = sanitizeMilestones(river.milestones),
    )

    private fun sanitizeMilestones(milestones: List<RiverMilestone>): List<RiverMilestone> {
        val seenKinds = mutableSetOf<String>()
        val cleaned = milestones.mapNotNull { milestone ->
            val kind = milestone.kind.takeIf { it in allowedMilestoneKinds } ?: return@mapNotNull null
            val value = milestone.valueM.sanitize(-5.0..45.0) ?: return@mapNotNull null
            val observedAt = milestone.observedAt?.takeIf(::isLocalDate) ?: return@mapNotNull null
            val source = milestone.source?.takeIf { it in allowedSources } ?: return@mapNotNull null
            if (kind == "ayer" && !milestone.derived) return@mapNotNull null
            if (!seenKinds.add(kind)) return@mapNotNull null
            val record = milestone.record?.takeIf { it in allowedRecords && kind == "actual" }
            milestone.copy(
                kind = kind,
                valueM = value,
                observedAt = observedAt,
                source = source,
                derived = kind == "ayer",
                record = record,
            )
        }.take(6)
        val hasRecord = cleaned.any { it.kind == "actual" && it.record != null }
        return if (hasRecord) cleaned.filterNot { it.kind == "max_historico" } else cleaned
    }

    private fun sanitizeLevel(level: RiverLevel): RiverLevel = level.copy(
        valueM = level.valueM.sanitize(-5.0..45.0),
        status = level.status.takeIf { it in allowedStatuses } ?: "sin_dato",
        observedAt = level.observedAt?.takeIf(::isLocalDate),
        source = level.source?.takeIf { it in allowedSources },
        sourceUrl = level.sourceUrl?.takeIf(::isHttpsUrl),
    )

    private fun sanitizeTrend(trend: RiverTrend): RiverTrend = trend.copy(
        changeCm = trend.changeCm.sanitize(-500.0..500.0),
        period = trend.period?.takeIf { it == "24h" },
        observedAt = trend.observedAt?.takeIf(::isLocalDate),
        source = trend.source?.takeIf { it in allowedSources },
        sourceUrl = trend.sourceUrl?.takeIf(::isHttpsUrl),
    )

    private fun sanitizeWeather(weather: WeatherInfo): WeatherInfo = weather.copy(
        modeledAt = weather.modeledAt?.takeIf(::isOffsetDateTime),
        validFrom = weather.validFrom?.takeIf(::isOffsetDateTime),
        validUntil = weather.validUntil?.takeIf(::isOffsetDateTime),
        temperatureC = weather.temperatureC.sanitize(-10.0..50.0),
        apparentTemperatureC = weather.apparentTemperatureC.sanitize(-10.0..50.0),
        relativeHumidityPct = weather.relativeHumidityPct.sanitize(0.0..100.0),
        cloudCoverPct = weather.cloudCoverPct.sanitize(0.0..100.0),
        precipitationMm = weather.precipitationMm.sanitize(0.0..500.0),
        weatherCode = weather.weatherCode
            ?.takeIf { it.isFinite() && it == it.toInt().toDouble() }
            ?.sanitize(0.0..99.0),
        windSpeedKmh = weather.windSpeedKmh.sanitize(0.0..300.0),
        condition = weather.condition.takeIf { it in allowedConditions } ?: "unknown",
        hourly = weather.hourly.mapNotNull(::sanitizeHourly),
        source = sanitizeText(weather.source, 60),
        sourceUrl = weather.sourceUrl?.takeIf(::isHttpsUrl),
    )

    private fun sanitizeHourly(hourly: HourlyWeather): HourlyWeather? {
        val time = hourly.time?.takeIf(::isOffsetDateTime) ?: return null
        return hourly.copy(
            time = time,
            precipitationMm = hourly.precipitationMm.sanitize(0.0..500.0),
            temperatureC = hourly.temperatureC.sanitize(-10.0..50.0),
            precipitationProbabilityPct = hourly.precipitationProbabilityPct.sanitize(0.0..100.0),
        )
    }

    private fun sanitizeNews(news: NewsInfo): NewsInfo = news.copy(
        generatedAt = news.generatedAt?.takeIf(::isOffsetDateTime),
        items = news.items.mapNotNull(::sanitizeNewsItem).take(8),
    )

    private fun sanitizeNewsItem(item: NewsItem): NewsItem? {
        val title = sanitizeText(item.title, 200) ?: return null
        val url = item.url?.trim()?.takeIf(::isHttpsUrl) ?: return null
        return item.copy(
            id = sanitizeText(item.id, 32) ?: "",
            title = title,
            source = sanitizeText(item.source, 80),
            url = url,
            publishedAt = item.publishedAt?.takeIf(::isOffsetDateTime),
            snippet = sanitizeText(item.snippet, 200),
        )
    }

    private fun sanitizeText(raw: String?, maxLength: Int): String? {
        val cleaned = raw
            ?.replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.take(maxLength)
        return cleaned?.takeIf { it.isNotEmpty() }
    }

    private fun Double?.sanitize(range: ClosedFloatingPointRange<Double>): Double? =
        this?.takeIf { it.isFinite() && it in range }

    private fun isLocalDate(value: String): Boolean =
        runCatching { LocalDate.parse(value) }.isSuccess

    private fun isOffsetDateTime(value: String): Boolean =
        runCatching { OffsetDateTime.parse(value) }.isSuccess

    private fun isHttpsUrl(value: String): Boolean {
        if (value.length > 2048) return false
        return runCatching {
            val uri = URI(value)
            uri.scheme.equals("https", ignoreCase = true) &&
                !uri.host.isNullOrBlank() &&
                uri.userInfo == null
        }.getOrDefault(false)
    }
}
