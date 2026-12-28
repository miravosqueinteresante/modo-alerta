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
            crisis = decoded.crisis?.let(::sanitizeCrisis),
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
        thresholds = sanitizeThresholds(river.thresholds),
    )

    private fun sanitizeThresholds(thresholds: RiverThresholds?): RiverThresholds? {
        if (thresholds == null) return null
        val alerta = thresholds.alertaM.sanitize(-5.0..45.0) ?: return null
        val critico = thresholds.criticoM.sanitize(-5.0..45.0) ?: return null
        val desastre = thresholds.desastreM.sanitize(-5.0..45.0) ?: return null
        if (!(alerta < critico && critico < desastre)) return null
        if (thresholds.source != "SIAGUAPY") return null
        val sourceUrl = thresholds.sourceUrl?.takeIf(::isHttpsUrl) ?: return null
        return thresholds.copy(
            alertaM = alerta,
            criticoM = critico,
            desastreM = desastre,
            source = "SIAGUAPY",
            sourceUrl = sourceUrl,
        )
    }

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

    private fun sanitizeCrisis(crisis: CrisisInfo): CrisisInfo = crisis.copy(
        forecast = sanitizeForecast(crisis.forecast),
        emergencyContacts = sanitizeEmergencyContacts(crisis.emergencyContacts),
        shelters = sanitizeShelters(crisis.shelters),
        roadsServices = sanitizeRoadsServices(crisis.roadsServices),
        officialAlerts = sanitizeOfficialAlerts(crisis.officialAlerts),
        guidance = sanitizeGuidance(crisis.guidance),
        basinRain = sanitizeBasinRain(crisis.basinRain),
    )

    private fun sanitizeForecast(forecast: ForecastInfo?): ForecastInfo? {
        if (forecast == null) return null
        val stations = forecast.estaciones.mapNotNull { station ->
            val id = station.locationId?.takeIf { it in EXPECTED_IDS } ?: return@mapNotNull null
            val low = station.minM.sanitize(-5.0..45.0) ?: return@mapNotNull null
            val high = station.maxM.sanitize(-5.0..45.0) ?: return@mapNotNull null
            if (low > high) return@mapNotNull null
            val since = station.picoDesde?.takeIf(::isLocalDate)
            val until = station.picoHasta?.takeIf(::isLocalDate)
            if (since != null && until != null && since > until) return@mapNotNull null
            station.copy(
                locationId = id,
                minM = low,
                maxM = high,
                picoDesde = since,
                picoHasta = until,
                incertidumbreM = station.incertidumbreM.sanitize(0.0..5.0),
            )
        }
        return forecast.copy(
            organismo = sanitizeText(forecast.organismo, 40),
            titulo = sanitizeText(forecast.titulo, 160),
            emitidoEn = forecast.emitidoEn?.takeIf(::isLocalDate),
            validoHasta = forecast.validoHasta?.takeIf(::isLocalDate),
            fuenteUrl = forecast.fuenteUrl?.takeIf(::isHttpsUrl),
            verifiedAt = forecast.verifiedAt?.takeIf(::isLocalDate),
            nota = sanitizeText(forecast.nota, 300),
            estaciones = stations,
        )
    }

    private fun sanitizeEmergencyContacts(info: EmergencyContactsInfo?): EmergencyContactsInfo? {
        if (info == null) return null
        val kinds = setOf("short_code", "phone", "whatsapp")
        val scopes = setOf("national", "city")
        val costs = setOf("free", "not_verified")
        val confidences = setOf("verified", "partial")
        val items = info.items.mapNotNull { item ->
            val id = item.id.takeIf { Regex("[a-z0-9_]{2,40}").matches(it) } ?: return@mapNotNull null
            val dial = item.dial.takeIf { Regex("[0-9+*#]{2,20}").matches(it) } ?: return@mapNotNull null
            val kind = item.kind.takeIf { it in kinds } ?: return@mapNotNull null
            val scope = item.scope.takeIf { it in scopes } ?: return@mapNotNull null
            val cityId = item.cityId?.takeIf { it in EXPECTED_IDS }
            if (scope == "city" && cityId == null) return@mapNotNull null
            item.copy(
                id = id,
                label = sanitizeText(item.label, 120) ?: return@mapNotNull null,
                number = sanitizeText(item.number, 30) ?: return@mapNotNull null,
                dial = dial,
                kind = kind,
                scope = scope,
                cityId = cityId,
                cost = item.cost?.takeIf { it in costs },
                confidence = item.confidence?.takeIf { it in confidences },
                verifiedAt = item.verifiedAt?.takeIf(::isLocalDate),
                sourceUrl = item.sourceUrl?.takeIf(::isHttpsUrl),
                note = sanitizeText(item.note, 220),
            )
        }.distinctBy { it.id }
        return info.copy(
            generatedAt = info.generatedAt?.takeIf(::isOffsetDateTime),
            verifiedAt = info.verifiedAt?.takeIf(::isLocalDate),
            sourceNote = sanitizeText(info.sourceNote, 300),
            items = items,
        )
    }

    private fun sanitizeShelters(shelters: SheltersInfo?): SheltersInfo? {
        if (shelters == null) return null
        val allowedMapsHosts = setOf("maps.app.goo.gl", "maps.google.com", "www.google.com", "goo.gl")
        fun sanitizeMapsUrl(url: String?): String? {
            if (url == null || !isHttpsUrl(url)) return null
            val host = runCatching { URI(url).host?.lowercase() }.getOrNull()
            return url.takeIf { host in allowedMapsHosts }
        }
        val city = shelters.asuncion?.let { c ->
            c.copy(
                sourceName = sanitizeText(c.sourceName, 160),
                sourceUrl = c.sourceUrl?.takeIf(::isHttpsUrl),
                sourceCutoff = c.sourceCutoff?.takeIf(::isLocalDate),
                tipo = sanitizeText(c.tipo, 60),
                nota = sanitizeText(c.nota, 300),
                items = c.items.mapNotNull { item ->
                    val id = sanitizeText(item.id, 90) ?: return@mapNotNull null
                    val nombre = sanitizeText(item.nombre, 120) ?: return@mapNotNull null
                    val lat = item.lat.sanitize(-90.0..90.0)
                    val lon = item.lon.sanitize(-180.0..180.0)
                    val hasCoords = lat != null && lon != null
                    item.copy(
                        id = id,
                        nombre = nombre,
                        zona = sanitizeText(item.zona, 100),
                        grupo = sanitizeText(item.grupo, 60),
                        mapsUrl = sanitizeMapsUrl(item.mapsUrl),
                        capacidadFamilias = item.capacidadFamilias?.takeIf { it in 0..1_000_000 },
                        familiasReportadas = item.familiasReportadas?.takeIf { it in 0..1_000_000 },
                        familiasFecha = item.familiasFecha?.takeIf(::isLocalDate),
                        lat = if (hasCoords) lat else null,
                        lon = if (hasCoords) lon else null,
                    )
                }.distinctBy { it.id }.take(500),
            )
        }
        val references = shelters.references.mapNotNull { ref ->
            val cityId = ref.cityId?.takeIf { it in EXPECTED_IDS } ?: return@mapNotNull null
            val cityName = sanitizeText(ref.cityName, 60) ?: return@mapNotNull null
            val title = sanitizeText(ref.title, 160) ?: return@mapNotNull null
            val description = sanitizeText(ref.description, 500) ?: return@mapNotNull null
            ref.copy(
                cityId = cityId,
                cityName = cityName,
                title = title,
                description = description,
                tipo = sanitizeText(ref.tipo, 60),
                sourceName = sanitizeText(ref.sourceName, 160),
                sourceUrl = ref.sourceUrl?.takeIf(::isHttpsUrl),
                date = sanitizeText(ref.date, 30),
                nota = sanitizeText(ref.nota, 220),
            )
        }.take(20)
        val national = shelters.nationalContext?.let { ctx ->
            ctx.copy(
                count = ctx.count?.takeIf { it in 0..100_000 },
                label = sanitizeText(ctx.label, 160),
                source = sanitizeText(ctx.source, 120),
                sourceUrl = ctx.sourceUrl?.takeIf(::isHttpsUrl),
                date = sanitizeText(ctx.date, 30),
                note = sanitizeText(ctx.note, 220),
            )
        }
        return shelters.copy(
            generatedAt = shelters.generatedAt?.takeIf(::isOffsetDateTime),
            sourceCutoff = shelters.sourceCutoff?.takeIf(::isLocalDate),
            verifiedAt = shelters.verifiedAt?.takeIf(::isLocalDate),
            validUntil = shelters.validUntil?.takeIf(::isOffsetDateTime),
            nationalContext = national,
            asuncion = city,
            references = references,
        )
    }

    private fun sanitizeLinks(links: List<CrisisLink>): List<CrisisLink> =
        links.mapNotNull { link ->
            val id = sanitizeText(link.id, 60) ?: return@mapNotNull null
            val label = sanitizeText(link.label, 160) ?: return@mapNotNull null
            val url = link.url.takeIf(::isHttpsUrl) ?: return@mapNotNull null
            link.copy(
                id = id,
                label = label,
                url = url,
                kind = sanitizeText(link.kind, 40),
                note = sanitizeText(link.note, 220),
            )
        }.distinctBy { it.id }.take(25)

    private fun sanitizeRoadsServices(section: RoadsServicesInfo?): RoadsServicesInfo? {
        if (section == null) return null
        val events = section.events.mapNotNull { event ->
            val id = sanitizeText(event.id, 80) ?: return@mapNotNull null
            val descripcion = sanitizeText(event.descripcion, 400) ?: return@mapNotNull null
            val fuenteUrl = event.fuenteUrl?.takeIf(::isHttpsUrl) ?: return@mapNotNull null
            val vigencia = event.vigenciaHasta?.takeIf(::isOffsetDateTime) ?: return@mapNotNull null
            event.copy(
                id = id,
                tipo = sanitizeText(event.tipo, 40),
                jurisdiccion = sanitizeText(event.jurisdiccion, 80),
                ubicacion = sanitizeText(event.ubicacion, 160),
                estado = sanitizeText(event.estado, 40),
                descripcion = descripcion,
                fuenteNombre = sanitizeText(event.fuenteNombre, 160),
                fuenteUrl = fuenteUrl,
                fechaReporteFuente = event.fechaReporteFuente?.takeIf { isOffsetDateTime(it) || isLocalDate(it) },
                verificadoEn = event.verificadoEn?.takeIf(::isLocalDate),
                vigenciaHasta = vigencia,
            )
        }.take(50)
        return section.copy(
            updatedAt = section.updatedAt?.takeIf(::isOffsetDateTime),
            links = sanitizeLinks(section.links),
            events = events,
        )
    }

    private fun sanitizeOfficialAlerts(section: OfficialAlertsInfo?): OfficialAlertsInfo? {
        if (section == null) return null
        val aviso = section.dmhAviso?.let { a ->
            val fenomeno = sanitizeText(a.fenomeno, 300) ?: return@let null
            val zona = sanitizeText(a.zona, 200) ?: return@let null
            val departamentos = sanitizeText(a.departamentos, 300) ?: return@let null
            a.copy(
                fenomeno = fenomeno,
                fecha = a.fecha?.takeIf(::isLocalDate),
                hora = sanitizeText(a.hora, 20),
                emitidoEn = a.emitidoEn?.takeIf(::isOffsetDateTime),
                zona = zona,
                departamentos = departamentos,
                fuenteUrl = a.fuenteUrl?.takeIf(::isHttpsUrl),
            )
        }
        return section.copy(
            fetchedAt = section.fetchedAt?.takeIf(::isOffsetDateTime),
            dmhAviso = aviso,
            links = sanitizeLinks(section.links),
        )
    }

    private fun sanitizeGuidance(guidance: GuidanceInfo?): GuidanceInfo? {
        if (guidance == null) return null
        fun sanitizeItems(items: List<GuidanceItem>): List<GuidanceItem> =
            items.mapNotNull { item ->
                val title = sanitizeText(item.title, 80) ?: return@mapNotNull null
                val text = sanitizeText(item.text, 700) ?: return@mapNotNull null
                GuidanceItem(title = title, text = text)
            }.take(8)
        return guidance.copy(
            version = sanitizeText(guidance.version, 40),
            attribution = sanitizeText(guidance.attribution, 400),
            disclaimer = sanitizeText(guidance.disclaimer, 300),
            sections = guidance.sections?.let { s ->
                GuidanceSections(
                    antes = sanitizeItems(s.antes),
                    durante = sanitizeItems(s.durante),
                    despues = sanitizeItems(s.despues),
                )
            },
        )
    }

    private fun sanitizeBasinRain(info: BasinRainInfo?): BasinRainInfo? {
        if (info == null) return null
        val basins = info.basins.mapNotNull { basin ->
            val id = sanitizeText(basin.id, 40) ?: return@mapNotNull null
            val name = sanitizeText(basin.name, 120) ?: return@mapNotNull null
            val points = basin.points.mapNotNull { point ->
                val pointName = sanitizeText(point.name, 80) ?: return@mapNotNull null
                val daily = point.daily.mapNotNull { entry ->
                    val date = entry.date?.takeIf(::isLocalDate) ?: return@mapNotNull null
                    val mm = entry.mm.sanitize(0.0..500.0) ?: return@mapNotNull null
                    DailyRain(date = date, mm = mm)
                }.sortedBy { it.date }.distinctBy { it.date }.takeLast(31)
                if (daily.size < 30) return@mapNotNull null
                RainPoint(
                    name = pointName,
                    lat = point.lat.sanitize(-90.0..90.0),
                    lon = point.lon.sanitize(-180.0..180.0),
                    daily = daily,
                )
            }
            if (points.size < 2) return@mapNotNull null
            RainBasin(id = id, name = name, points = points.take(4))
        }.take(4)
        return info.copy(
            modeledAt = info.modeledAt?.takeIf(::isOffsetDateTime),
            provider = info.provider?.takeIf { it == "Open-Meteo" },
            sourceUrl = info.sourceUrl?.takeIf(::isHttpsUrl),
            label = sanitizeText(info.label, 220),
            basins = basins,
            officialLinks = sanitizeLinks(info.officialLinks),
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
