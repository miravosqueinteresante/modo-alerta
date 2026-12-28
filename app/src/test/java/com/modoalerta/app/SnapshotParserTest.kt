package com.modoalerta.app

import com.modoalerta.app.data.SnapshotParser
import com.modoalerta.app.data.SnapshotParseException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SnapshotParserTest {
    private fun readResource(name: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream(name)) { "missing $name" }
            .bufferedReader()
            .use { it.readText() }

    @Test
    fun `parses valid snapshot`() {
        val snapshot = SnapshotParser.parse(readResource("snapshot_valid.json"))
        assertEquals(1, snapshot.schemaVersion)
        assertEquals(SnapshotParser.EXPECTED_IDS, snapshot.locations.map { it.id })
        val asuncion = snapshot.locations.first()
        assertEquals("Asunción", asuncion.name)
        assertEquals(9.17, asuncion.river?.level?.valueM)
        assertEquals("desastre", asuncion.river?.level?.status)
        assertEquals("SIAGUAPY", asuncion.river?.level?.source)
        assertEquals(8.0, asuncion.river?.trend?.changeCm)
        assertEquals("DMH", asuncion.river?.trend?.source)
        assertEquals("Río Paraguay", asuncion.riverName)
        assertEquals("Río Paraná", snapshot.locations[4].riverName)
        assertEquals("cloudy", asuncion.weather?.condition)
        assertEquals(34.2, asuncion.weather?.apparentTemperatureC)
        assertEquals(78.0, asuncion.weather?.relativeHumidityPct)
        assertEquals(92.0, asuncion.weather?.cloudCoverPct)
        assertEquals(0.4, asuncion.weather?.precipitationMm)
        assertEquals(63.0, asuncion.weather?.weatherCode)
        assertEquals(12.5, asuncion.weather?.windSpeedKmh)
        assertEquals(3, asuncion.weather?.hourly?.size)
        assertEquals(65.0, asuncion.weather?.hourly?.get(1)?.precipitationProbabilityPct)
        assertEquals("https://www.abc.com.py/x", snapshot.news?.items?.first()?.url)
        assertEquals("ABC Color", snapshot.news?.items?.first()?.source)

        // Thresholds and crisis hub sections.
        assertEquals(4.5, asuncion.river?.thresholds?.alertaM)
        assertEquals(5.5, asuncion.river?.thresholds?.criticoM)
        assertEquals(8.0, asuncion.river?.thresholds?.desastreM)
        assertEquals("SIAGUAPY", asuncion.river?.thresholds?.source)
        assertNull(snapshot.locations[4].river?.thresholds)
        val crisis = snapshot.crisis!!
        assertEquals("DMH", crisis.forecast?.organismo)
        assertEquals("2026-12-23", crisis.forecast?.emitidoEn)
        assertEquals(3, crisis.forecast?.estaciones?.size)
        assertEquals(9.5, crisis.forecast?.estaciones?.first()?.minM)
        assertEquals(9.7, crisis.forecast?.estaciones?.first()?.maxM)
        assertTrue(crisis.emergencyContacts?.items.orEmpty().any { it.id == "911" && it.dial == "911" })
        assertTrue(crisis.emergencyContacts?.items.orEmpty().any { it.id == "132" })
        assertTrue(crisis.emergencyContacts?.items.orEmpty().any { it.id == "141" })
        assertTrue(crisis.emergencyContacts?.items.orEmpty().any { it.id == "pilar_whatsapp" && it.kind == "whatsapp" })
        assertEquals(3, crisis.shelters?.asuncion?.items?.size)
        assertEquals("REF-002", crisis.shelters?.asuncion?.items?.first()?.id)
        assertEquals("Cañadon Chaqueño", crisis.shelters?.asuncion?.items?.first()?.nombre)
        assertEquals(5, crisis.shelters?.references?.size)
        assertEquals(230, crisis.shelters?.nationalContext?.count)
        assertEquals(3, crisis.guidance?.sections?.antes?.size)
        assertEquals(3, crisis.guidance?.sections?.durante?.size)
        assertEquals(4, crisis.guidance?.sections?.despues?.size)
        assertEquals(2, crisis.basinRain?.basins?.size)
        assertEquals(30, crisis.basinRain?.basins?.first()?.points?.first()?.daily?.size)
        assertEquals(2, crisis.basinRain?.officialLinks?.size)
        assertEquals("Lluvias con tormentas", crisis.officialAlerts?.dmhAviso?.fenomeno)
        assertTrue(crisis.roadsServices?.links.orEmpty().any { it.id == "mopc_rutas" })
        assertTrue(crisis.officialAlerts?.links.orEmpty().any { it.id == "satsen" })
    }

    @Test
    fun `crisis sections are optional and sanitize invalid thresholds contacts shelters and links`() {
        val raw = readResource("snapshot_valid.json")
            .replace("\"desastre_m\": 8.0", "\"desastre_m\": 1.0")
            .replace("\"dial\": \"132\"", "\"dial\": \"132 bad\"")
            .replace("\"https://mopc.gov.py/servicios/estado-de-las-rutas/\"", "\"http://mopc.gov.py/rutas\"")
            .replace("\"valid_until\": \"2026-12-30T23:59:59-03:00\"", "\"valid_until\": \"no-es-fecha\"")
        val snapshot = SnapshotParser.parse(raw)
        val asuncion = snapshot.locations.first()
        assertNull(asuncion.river?.thresholds)
        val crisis = snapshot.crisis!!
        assertTrue(crisis.emergencyContacts?.items.orEmpty().none { it.id == "132" })
        assertTrue(crisis.emergencyContacts?.items.orEmpty().any { it.id == "911" })
        assertNull(crisis.shelters?.validUntil)
        assertTrue(crisis.roadsServices?.links.orEmpty().none { it.id == "mopc_rutas" })
        assertTrue(crisis.officialAlerts?.links.orEmpty().any { it.id == "satsen" })
        assertNull(SnapshotParser.parse(readResource("snapshot_partial.json")).crisis)
    }

    @Test
    fun `parses optional river milestones`() {
        val snapshot = SnapshotParser.parse(readResource("snapshot_valid.json"))
        val milestones = snapshot.locations.first().river?.milestones.orEmpty()
        assertEquals(3, milestones.size)
        assertEquals("min_historico", milestones[0].kind)
        assertEquals(-1.61, milestones[0].valueM)
        assertEquals("ayer", milestones[1].kind)
        assertTrue(milestones[1].derived)
        assertEquals("actual", milestones[2].kind)
        assertEquals("max_equal", milestones[2].record)
        assertTrue(snapshot.locations[2].river?.milestones.isNullOrEmpty())
    }

    @Test
    fun `sanitizes invalid milestones and drops max when actual has record`() {
        val raw = readResource("snapshot_valid.json").replace(
            "\"record\": \"max_equal\"}",
            "\"record\": \"max_equal\"}, {" +
                "\"kind\": \"max_historico\", \"value_m\": 9.50, \"observed_at\": \"1983-06-13\", \"source\": \"DMH\"}, {" +
                "\"kind\": \"otro\", \"value_m\": 9.0, \"observed_at\": \"2026-12-27\", \"source\": \"DMH\"}, {" +
                "\"kind\": \"actual\", \"value_m\": 9.0, \"observed_at\": \"2026-12-27\", \"source\": \"DMH\"}",
        )
        val milestones = SnapshotParser.parse(raw).locations.first().river?.milestones.orEmpty()
        assertEquals(listOf("min_historico", "ayer", "actual"), milestones.map { it.kind })
        assertEquals("max_equal", milestones.last().record)
    }

    @Test
    fun `missing river weather and news become null or empty`() {
        val snapshot = SnapshotParser.parse(readResource("snapshot_partial.json"))
        assertNull(snapshot.locations.first().river)
        assertNull(snapshot.locations.first().weather)
        assertNull(snapshot.news)
        assertTrue(snapshot.locations.drop(1).all { it.river == null && it.weather == null })
    }

    @Test
    fun `invalid enums ranges and urls are sanitized or dropped`() {
        val raw = readResource("snapshot_valid.json")
            .replace("\"desastre\"", "\"inundado\"")
            .replace("9.17", "999.0")
            .replace("https://www.abc.com.py/x", "javascript:alert(1)")
            .replace("\"condition\": \"cloudy\"", "\"condition\": \"lava\"")
        val snapshot = SnapshotParser.parse(raw)
        val asuncion = snapshot.locations.first()
        assertEquals("sin_dato", asuncion.river?.level?.status)
        assertNull(asuncion.river?.level?.valueM)
        assertEquals("unknown", asuncion.weather?.condition)
        assertEquals(1, snapshot.news?.items?.size)
        assertTrue(snapshot.news?.items?.all { it.url?.startsWith("https://") == true } == true)
    }

    @Test
    fun `non finite and out of range numbers become null`() {
        val raw = readResource("snapshot_valid.json")
            .replace("\"change_cm\": 8.0", "\"change_cm\": 9999.0")
            .replace("\"temperature_c\": 29.8,", "\"temperature_c\": 150.0,")
        val snapshot = SnapshotParser.parse(raw)
        val asuncion = snapshot.locations.first()
        assertNull(asuncion.river?.trend?.changeCm)
        assertNull(asuncion.weather?.temperatureC)
    }

    @Test
    fun `weather rain fields are sanitized by range and integrality`() {
        val raw = readResource("snapshot_valid.json")
            .replace("\"apparent_temperature_c\": 34.2", "\"apparent_temperature_c\": 150.0")
            .replace("\"relative_humidity_pct\": 78.0", "\"relative_humidity_pct\": 120.0")
            .replace("\"cloud_cover_pct\": 92.0", "\"cloud_cover_pct\": -5.0")
            .replace("\"precipitation_mm\": 0.4,", "\"precipitation_mm\": -1.0,")
            .replace("\"weather_code\": 63", "\"weather_code\": 63.5")
            .replace("\"wind_speed_kmh\": 12.5", "\"wind_speed_kmh\": 999.0")
            .replace("\"precipitation_probability_pct\": 65.0", "\"precipitation_probability_pct\": 150.0")
        val weather = SnapshotParser.parse(raw).locations.first().weather
        assertNull(weather?.apparentTemperatureC)
        assertNull(weather?.relativeHumidityPct)
        assertNull(weather?.cloudCoverPct)
        assertNull(weather?.precipitationMm)
        assertNull(weather?.weatherCode)
        assertNull(weather?.windSpeedKmh)
        assertNull(weather?.hourly?.get(1)?.precipitationProbabilityPct)
        // The rest of the hourly entry survives.
        assertEquals(29.0, weather?.hourly?.get(1)?.temperatureC)
    }

    @Test
    fun `malformed json schema two missing id and bad generated_at throw`() {
        assertThrows(SnapshotParseException::class.java) { SnapshotParser.parse("{") }
        assertThrows(SnapshotParseException::class.java) {
            SnapshotParser.parse(
                readResource("snapshot_valid.json")
                    .replace("\"schema_version\": 1", "\"schema_version\": 2"),
            )
        }
        assertThrows(SnapshotParseException::class.java) {
            SnapshotParser.parse(
                readResource("snapshot_valid.json").replace("\"id\": \"pilar\"", "\"id\": \"otro\""),
            )
        }
        assertThrows(SnapshotParseException::class.java) {
            SnapshotParser.parse(
                readResource("snapshot_valid.json")
                    .replace("2026-12-27T17:30:00-03:00", "no-es-fecha"),
            )
        }
    }
}
