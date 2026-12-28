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
    val crisis: CrisisInfo? = null,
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
    val thresholds: RiverThresholds? = null,
)

@Serializable
data class RiverThresholds(
    @SerialName("alerta_m") val alertaM: Double? = null,
    @SerialName("critico_m") val criticoM: Double? = null,
    @SerialName("desastre_m") val desastreM: Double? = null,
    val source: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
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

@Serializable
data class CrisisInfo(
    val forecast: ForecastInfo? = null,
    @SerialName("emergency_contacts") val emergencyContacts: EmergencyContactsInfo? = null,
    val shelters: SheltersInfo? = null,
    @SerialName("roads_services") val roadsServices: RoadsServicesInfo? = null,
    @SerialName("official_alerts") val officialAlerts: OfficialAlertsInfo? = null,
    val guidance: GuidanceInfo? = null,
    @SerialName("basin_rain") val basinRain: BasinRainInfo? = null,
)

@Serializable
data class ForecastInfo(
    val organismo: String? = null,
    val titulo: String? = null,
    @SerialName("emitido_en") val emitidoEn: String? = null,
    @SerialName("valido_hasta") val validoHasta: String? = null,
    @SerialName("fuente_url") val fuenteUrl: String? = null,
    @SerialName("verified_at") val verifiedAt: String? = null,
    val nota: String? = null,
    val estaciones: List<ForecastStation> = emptyList(),
)

@Serializable
data class ForecastStation(
    @SerialName("location_id") val locationId: String? = null,
    @SerialName("min_m") val minM: Double? = null,
    @SerialName("max_m") val maxM: Double? = null,
    @SerialName("pico_desde") val picoDesde: String? = null,
    @SerialName("pico_hasta") val picoHasta: String? = null,
    @SerialName("incertidumbre_m") val incertidumbreM: Double? = null,
)

@Serializable
data class EmergencyContactsInfo(
    @SerialName("generated_at") val generatedAt: String? = null,
    @SerialName("verified_at") val verifiedAt: String? = null,
    @SerialName("source_note") val sourceNote: String? = null,
    val items: List<EmergencyContact> = emptyList(),
)

@Serializable
data class EmergencyContact(
    val id: String = "",
    val label: String = "",
    val number: String = "",
    val dial: String = "",
    val kind: String = "phone",
    val scope: String = "national",
    @SerialName("city_id") val cityId: String? = null,
    val cost: String? = null,
    val confidence: String? = null,
    @SerialName("verified_at") val verifiedAt: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
    val note: String? = null,
)

@Serializable
data class SheltersInfo(
    @SerialName("generated_at") val generatedAt: String? = null,
    @SerialName("source_cutoff") val sourceCutoff: String? = null,
    @SerialName("verified_at") val verifiedAt: String? = null,
    @SerialName("valid_until") val validUntil: String? = null,
    @SerialName("national_context") val nationalContext: NationalShelterContext? = null,
    val asuncion: ShelterCity? = null,
    val references: List<ShelterReference> = emptyList(),
)

@Serializable
data class NationalShelterContext(
    val count: Int? = null,
    val label: String? = null,
    val source: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
    val date: String? = null,
    val note: String? = null,
)

@Serializable
data class ShelterCity(
    @SerialName("source_name") val sourceName: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
    @SerialName("source_cutoff") val sourceCutoff: String? = null,
    val tipo: String? = null,
    val nota: String? = null,
    val items: List<ShelterItem> = emptyList(),
)

@Serializable
data class ShelterItem(
    val id: String = "",
    val nombre: String = "",
    val zona: String? = null,
    val grupo: String? = null,
    @SerialName("maps_url") val mapsUrl: String? = null,
    @SerialName("capacidad_familias") val capacidadFamilias: Int? = null,
    @SerialName("familias_reportadas") val familiasReportadas: Int? = null,
    @SerialName("familias_fecha") val familiasFecha: String? = null,
    val lat: Double? = null,
    val lon: Double? = null,
)

@Serializable
data class ShelterReference(
    @SerialName("city_id") val cityId: String? = null,
    @SerialName("city_name") val cityName: String? = null,
    val title: String? = null,
    val description: String? = null,
    val tipo: String? = null,
    @SerialName("source_name") val sourceName: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
    val date: String? = null,
    val nota: String? = null,
)

@Serializable
data class CrisisLink(
    val id: String = "",
    val label: String = "",
    val url: String = "",
    val kind: String? = null,
    val note: String? = null,
)

@Serializable
data class RoadsServicesInfo(
    @SerialName("updated_at") val updatedAt: String? = null,
    val links: List<CrisisLink> = emptyList(),
    val events: List<RoadEvent> = emptyList(),
)

@Serializable
data class RoadEvent(
    val id: String = "",
    val tipo: String? = null,
    val jurisdiccion: String? = null,
    val ubicacion: String? = null,
    val estado: String? = null,
    val descripcion: String? = null,
    @SerialName("fuente_nombre") val fuenteNombre: String? = null,
    @SerialName("fuente_url") val fuenteUrl: String? = null,
    @SerialName("fecha_reporte_fuente") val fechaReporteFuente: String? = null,
    @SerialName("verificado_en") val verificadoEn: String? = null,
    @SerialName("vigencia_hasta") val vigenciaHasta: String? = null,
)

@Serializable
data class OfficialAlertsInfo(
    @SerialName("fetched_at") val fetchedAt: String? = null,
    @SerialName("dmh_aviso") val dmhAviso: DmhAviso? = null,
    val links: List<CrisisLink> = emptyList(),
)

@Serializable
data class DmhAviso(
    val fenomeno: String? = null,
    val fecha: String? = null,
    val hora: String? = null,
    @SerialName("emitido_en") val emitidoEn: String? = null,
    val zona: String? = null,
    val departamentos: String? = null,
    @SerialName("fuente_url") val fuenteUrl: String? = null,
)

@Serializable
data class GuidanceInfo(
    val version: String? = null,
    val attribution: String? = null,
    val disclaimer: String? = null,
    val sections: GuidanceSections? = null,
)

@Serializable
data class GuidanceSections(
    val antes: List<GuidanceItem> = emptyList(),
    val durante: List<GuidanceItem> = emptyList(),
    val despues: List<GuidanceItem> = emptyList(),
)

@Serializable
data class GuidanceItem(
    val title: String = "",
    val text: String = "",
)

@Serializable
data class BasinRainInfo(
    @SerialName("modeled_at") val modeledAt: String? = null,
    val provider: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
    val label: String? = null,
    val basins: List<RainBasin> = emptyList(),
    @SerialName("official_links") val officialLinks: List<CrisisLink> = emptyList(),
)

@Serializable
data class RainBasin(
    val id: String = "",
    val name: String = "",
    val points: List<RainPoint> = emptyList(),
)

@Serializable
data class RainPoint(
    val name: String = "",
    val lat: Double? = null,
    val lon: Double? = null,
    val daily: List<DailyRain> = emptyList(),
)

@Serializable
data class DailyRain(
    val date: String? = null,
    val mm: Double? = null,
)

class SnapshotParseException(message: String, cause: Throwable? = null) : Exception(message, cause)
