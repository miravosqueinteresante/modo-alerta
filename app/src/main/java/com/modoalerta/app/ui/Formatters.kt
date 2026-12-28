package com.modoalerta.app.ui

import com.modoalerta.app.data.ForecastInfo
import com.modoalerta.app.data.HourlyWeather
import com.modoalerta.app.data.RainBasin
import com.modoalerta.app.data.SheltersInfo
import com.modoalerta.app.data.WeatherInfo
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val TZ: ZoneId = ZoneId.of("America/Asuncion")

private fun parseOffset(iso: String?): OffsetDateTime? =
    iso?.let { runCatching { OffsetDateTime.parse(it) }.getOrNull() }

private fun nowOffset(nowMillis: Long): OffsetDateTime =
    Instant.ofEpochMilli(nowMillis).atZone(TZ).toOffsetDateTime()

fun formatLevel(levelM: Double?): String {
    if (levelM == null || !levelM.isFinite()) return "Sin dato"
    return String.format(Locale.US, "%.2f", levelM).replace('.', ',') + " m"
}

fun formatTrend(trendCm: Double?): String {
    if (trendCm == null || !trendCm.isFinite()) return "Sin dato"
    val rounded = trendCm.roundToInt()
    return when {
        rounded > 0 -> "+$rounded cm"
        rounded < 0 -> "$rounded cm"
        else -> "0 cm"
    }
}

fun trendArrow(trendCm: Double?): String = when {
    trendCm == null || !trendCm.isFinite() || trendCm == 0.0 -> "→"
    trendCm > 0 -> "↑"
    else -> "↓"
}

fun statusLabel(status: String?): String = when (status) {
    "normal" -> "Normal"
    "alerta" -> "Alerta"
    "critico" -> "Crítico"
    "desastre" -> "Desastre"
    else -> "Sin dato"
}

fun conditionLabel(condition: String?): String = when (condition) {
    "clear" -> "Despejado"
    "cloudy" -> "Nublado"
    "rain" -> "Lluvia"
    "storm" -> "Tormenta"
    else -> "Sin dato"
}

fun weatherCodeLabel(weatherCode: Double?): String? {
    if (weatherCode == null || !weatherCode.isFinite()) return null
    return when (weatherCode.toInt()) {
        0 -> "Despejado"
        1 -> "Mayormente despejado"
        2 -> "Parcialmente nublado"
        3 -> "Cubierto"
        45, 48 -> "Niebla"
        51, 53, 55 -> "Llovizna"
        56, 57 -> "Llovizna helada"
        61 -> "Lluvia débil"
        63 -> "Lluvia"
        65 -> "Lluvia fuerte"
        66, 67 -> "Lluvia helada"
        71, 73, 75, 77 -> "Nieve"
        80 -> "Chaparrones débiles"
        81 -> "Chaparrones"
        82 -> "Chaparrones fuertes"
        85, 86 -> "Chaparrones de nieve"
        95 -> "Tormenta"
        96, 99 -> "Tormenta con granizo"
        else -> null
    }
}

fun weatherConditionLabel(weather: WeatherInfo?): String =
    weatherCodeLabel(weather?.weatherCode) ?: conditionLabel(weather?.condition)

fun rainNowLabel(weather: WeatherInfo?): String? {
    val mm = weather?.precipitationMm?.takeIf { it.isFinite() && it >= 0.0 } ?: return null
    return if (mm > 0.05) "Lloviendo ahora · ${formatMm(mm)}" else "Sin precipitación ahora"
}

fun formatPercent(value: Double?): String {
    if (value == null || !value.isFinite()) return "Sin dato"
    return "${value.roundToInt()} %"
}

fun formatWind(value: Double?): String {
    if (value == null || !value.isFinite()) return "Sin dato"
    return String.format(Locale.US, "%.1f", value).replace('.', ',') + " km/h"
}

fun formatAge(ageMillis: Long?): String {
    if (ageMillis == null) return "antigüedad desconocida"
    val millis = ageMillis.coerceAtLeast(0L)
    if (millis < 60_000L) return "recién"
    val minutes = millis / 60_000L
    return when {
        minutes < 60 -> "hace $minutes min"
        minutes < 24 * 60 -> "hace ${minutes / 60} h"
        else -> "hace ${minutes / (24 * 60)} d"
    }
}

fun formatRelativeTime(isoDateTime: String?, nowMillis: Long): String {
    val parsed = parseOffset(isoDateTime) ?: return "antigüedad desconocida"
    return formatAge((nowMillis - parsed.toInstant().toEpochMilli()).coerceAtLeast(0L))
}

fun formatDate(isoDate: String?): String {
    val parsed = isoDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return "Sin dato"
    return parsed.format(DateTimeFormatter.ofPattern("dd/MM", Locale.US))
}

fun formatDateFull(isoDate: String?): String {
    val parsed = isoDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return "Sin dato"
    return parsed.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US))
}

fun formatDateTime(isoDateTime: String?): String {
    val parsed = parseOffset(isoDateTime) ?: return "Sin dato"
    return parsed.atZoneSameInstant(TZ).format(DateTimeFormatter.ofPattern("dd/MM HH:mm", Locale.US))
}

fun formatMm(value: Double?): String {
    if (value == null || !value.isFinite()) return "Sin dato"
    val rounded = (value * 10.0).roundToInt() / 10.0
    val text = if (rounded == rounded.toLong().toDouble()) {
        rounded.toLong().toString()
    } else {
        String.format(Locale.US, "%.1f", rounded).replace('.', ',')
    }
    return "$text mm"
}

fun formatTemp(value: Double?): String {
    if (value == null || !value.isFinite()) return "Sin dato"
    return String.format(Locale.US, "%.1f", value).replace('.', ',') + " °C"
}

fun isForecastExpired(weather: WeatherInfo?, nowMillis: Long): Boolean {
    if (weather == null) return true
    val validUntil = parseOffset(weather.validUntil) ?: return true
    return Instant.ofEpochMilli(nowMillis).isAfter(validUntil.toInstant())
}

private fun futureEntries(
    weather: WeatherInfo?,
    nowMillis: Long,
    hours: Int,
    minEntries: Int,
): List<Pair<OffsetDateTime, HourlyWeather>>? {
    if (weather == null || isForecastExpired(weather, nowMillis)) return null
    val now = nowOffset(nowMillis)
    val end = now.plusHours(hours.toLong())
    val entries = weather.hourly.mapNotNull { entry ->
        val time = parseOffset(entry.time) ?: return@mapNotNull null
        if (time.isBefore(now) || !time.isBefore(end)) null else time to entry
    }
    return entries.takeIf { it.size >= minEntries }
}

fun rainNext3h(weather: WeatherInfo?, nowMillis: Long): Double? =
    sumPrecipitation(futureEntries(weather, nowMillis, hours = 3, minEntries = 1))

fun rainNext24h(weather: WeatherInfo?, nowMillis: Long): Double? =
    sumPrecipitation(futureEntries(weather, nowMillis, hours = 24, minEntries = 12))

/** Pico horario de probabilidad de precipitación en las próximas 3 horas. */
fun rainProbabilityNext3h(weather: WeatherInfo?, nowMillis: Long): Double? =
    maxPrecipitationProbability(futureEntries(weather, nowMillis, hours = 3, minEntries = 1))

/** Pico horario de probabilidad de precipitación en las próximas 24 horas. */
fun rainProbabilityNext24h(weather: WeatherInfo?, nowMillis: Long): Double? =
    maxPrecipitationProbability(futureEntries(weather, nowMillis, hours = 24, minEntries = 12))

private fun maxPrecipitationProbability(
    entries: List<Pair<OffsetDateTime, HourlyWeather>>?,
): Double? {
    if (entries == null) return null
    val values = entries.map { (_, entry) ->
        entry.precipitationProbabilityPct?.takeIf { it.isFinite() && it in 0.0..100.0 } ?: return null
    }
    return values.maxOrNull()
}

private fun sumPrecipitation(entries: List<Pair<OffsetDateTime, HourlyWeather>>?): Double? {
    if (entries == null) return null
    val values = entries.map { (_, entry) ->
        entry.precipitationMm?.takeIf { it.isFinite() && it >= 0.0 } ?: return null
    }
    return values.sum()
}

fun tempMax24h(weather: WeatherInfo?, nowMillis: Long): Double? =
    temperatureExtreme(weather, nowMillis, maximum = true)

fun tempMin24h(weather: WeatherInfo?, nowMillis: Long): Double? =
    temperatureExtreme(weather, nowMillis, maximum = false)

private fun formatMetersNumber(value: Double): String =
    String.format(Locale.US, "%.2f", value).replace('.', ',')

/** Human relation between current level and an official threshold. */
fun thresholdRelation(levelM: Double?, thresholdM: Double?): String {
    if (levelM == null || thresholdM == null || !levelM.isFinite() || !thresholdM.isFinite()) {
        return "Sin dato"
    }
    val diff = levelM - thresholdM
    if (abs(diff) < 0.005) return "en el umbral"
    val delta = formatMetersNumber(abs(diff)) + " m"
    return if (diff > 0) "$delta sobre" else "faltan $delta"
}

fun formatMeterRange(minM: Double?, maxM: Double?): String {
    if (minM == null || maxM == null || !minM.isFinite() || !maxM.isFinite()) return "Sin dato"
    return if (abs(minM - maxM) < 0.0001) {
        "${formatMetersNumber(minM)} m"
    } else {
        "${formatMetersNumber(minM)}–${formatMetersNumber(maxM)} m"
    }
}

fun formatPeakWindow(desde: String?, hasta: String?): String? {
    val start = desde?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val end = hasta?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    if (start == null && end == null) return null
    val fmt = DateTimeFormatter.ofPattern("dd/MM", Locale.US)
    return when {
        start != null && end != null && start == end -> start.format(fmt)
        start != null && end != null -> "${start.format(fmt)}–${end.format(fmt)}"
        start != null -> start.format(fmt)
        else -> end?.format(fmt)
    }
}

fun formatUncertainty(value: Double?): String? {
    if (value == null || !value.isFinite()) return null
    return "±" + String.format(Locale.US, "%.2f", value).replace('.', ',') + " m"
}

fun formatCount(value: Int?): String {
    if (value == null || value < 0) return "Sin dato"
    return String.format(Locale.US, "%,d", value).replace(',', '.')
}

fun isOfficialForecastExpired(forecast: ForecastInfo?, nowMillis: Long): Boolean {
    if (forecast == null) return true
    val validUntil = forecast.validoHasta?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return true
    return nowOffset(nowMillis).toLocalDate().isAfter(validUntil)
}

fun isShelterDirectoryExpired(shelters: SheltersInfo?, nowMillis: Long): Boolean {
    if (shelters == null) return true
    val validUntil = parseOffset(shelters.validUntil) ?: return true
    return Instant.ofEpochMilli(nowMillis).isAfter(validUntil.toInstant())
}

/** Simple average across proxy points of the last [days] daily rainfall values (mm). */
fun basinAverageLastDays(basin: RainBasin, days: Int): Double? {
    if (days <= 0) return null
    val totals = basin.points.mapNotNull { point ->
        val daily = point.daily.takeIf { it.size >= days } ?: return@mapNotNull null
        var total = 0.0
        for (entry in daily.takeLast(days)) {
            val mm = entry.mm?.takeIf { it.isFinite() && it >= 0.0 } ?: return@mapNotNull null
            total += mm
        }
        total
    }
    return if (totals.isEmpty()) null else totals.average()
}

private fun temperatureExtreme(weather: WeatherInfo?, nowMillis: Long, maximum: Boolean): Double? {
    val entries = futureEntries(weather, nowMillis, hours = 24, minEntries = 12) ?: return null
    val values = entries.map { (_, entry) ->
        entry.temperatureC?.takeIf { it.isFinite() } ?: return null
    }
    return if (maximum) values.maxOrNull() else values.minOrNull()
}
