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
        assertEquals("cloudy", asuncion.weather?.condition)
        assertEquals(3, asuncion.weather?.hourly?.size)
        assertEquals("https://www.abc.com.py/x", snapshot.news?.items?.first()?.url)
        assertEquals("ABC Color", snapshot.news?.items?.first()?.source)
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
        assertTrue(snapshot.locations[1].river?.milestones.isNullOrEmpty())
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
