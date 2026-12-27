package com.modoalerta.app

import com.modoalerta.app.data.SnapshotLoadResult
import com.modoalerta.app.data.SnapshotOrigin
import com.modoalerta.app.data.SnapshotParseException
import com.modoalerta.app.data.SnapshotParser
import com.modoalerta.app.data.SnapshotRemote
import com.modoalerta.app.data.SnapshotRepository
import com.modoalerta.app.data.SnapshotStorage
import java.io.File
import java.io.IOException
import java.time.OffsetDateTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class SnapshotRepositoryTest {
    private class FakeStorage(
        var cache: String? = null,
        var bundled: String? = null,
    ) : SnapshotStorage {
        var writeCount = 0
        override fun readCache(): String? = cache
        override fun writeCache(raw: String) {
            writeCount++
            cache = raw
        }
        override fun readBundled(): String? = bundled
    }

    private fun millis(iso: String): Long = OffsetDateTime.parse(iso).toInstant().toEpochMilli()

    private fun snapshotJson(
        generatedAt: String,
        riverCount: Int = 6,
        weatherCount: Int = 6,
    ): String {
        val ids = SnapshotParser.EXPECTED_IDS
        val locations = ids.mapIndexed { index, id ->
            val river = if (index < riverCount) {
                """{"station":"$id","level":{"value_m":9.0,"status":"sin_dato","observed_at":"2026-12-27","source":"DMH","source_url":"https://www.meteorologia.gov.py/nivel-rio/indexconvencional.php"},"trend":{"change_cm":1.0,"period":"24h","observed_at":"2026-12-27","source":"DMH","source_url":"https://www.meteorologia.gov.py/nivel-rio/indexconvencional.php"}}"""
            } else {
                "null"
            }
            val weather = if (index < weatherCount) {
                """{"modeled_at":"2026-12-27T17:00:00-03:00","valid_from":"2026-12-27T17:00:00-03:00","valid_until":"2026-12-28T17:00:00-03:00","temperature_c":30.0,"condition":"rain","hourly":[{"time":"2026-12-27T17:00:00-03:00","precipitation_mm":1.0,"temperature_c":30.0}],"source":"Open-Meteo","source_url":"https://open-meteo.com/"}"""
            } else {
                "null"
            }
            """{"id":"$id","name":"$id","river":$river,"weather":$weather}"""
        }.joinToString(",")
        return """{"schema_version":1,"generated_at":"$generatedAt","timezone":"America/Asuncion","locations":[$locations],"news":null}"""
    }

    private fun repository(
        remoteJson: String? = null,
        remoteThrows: Boolean = false,
        storage: FakeStorage,
        nowIso: String,
    ): SnapshotRepository {
        val remote = SnapshotRemote {
            if (remoteThrows) throw IOException("network down")
            remoteJson ?: throw IOException("no remote configured")
        }
        return SnapshotRepository(
            remote = remote,
            storage = storage,
            parser = SnapshotParser,
            clock = { millis(nowIso) },
        )
    }

    @Test
    fun `remote success returns remote and writes cache`() = runTest {
        val raw = snapshotJson("2026-12-27T17:30:00-03:00")
        val storage = FakeStorage(cache = null, bundled = snapshotJson("2026-12-27T10:00:00-03:00"))
        val result = repository(remoteJson = raw, storage = storage, nowIso = "2026-12-27T17:30:00-03:00").load()
        assertEquals(SnapshotOrigin.REMOTE, result.origin)
        assertEquals(raw, storage.cache)
        assertEquals(1, storage.writeCount)
        assertEquals(0L, result.ageMillis)
    }

    @Test
    fun `invalid remote falls back to cache without overwriting`() = runTest {
        val cache = snapshotJson("2026-12-27T17:00:00-03:00")
        val storage = FakeStorage(cache = cache, bundled = snapshotJson("2026-12-27T10:00:00-03:00"))
        val result = repository(remoteJson = "{", storage = storage, nowIso = "2026-12-27T17:30:00-03:00").load()
        assertEquals(SnapshotOrigin.CACHE, result.origin)
        assertEquals(cache, storage.cache)
        assertEquals(0, storage.writeCount)
        assertEquals(30 * 60 * 1000L, result.ageMillis)
    }

    @Test
    fun `older remote than cache is rejected`() = runTest {
        val cache = snapshotJson("2026-12-27T18:00:00-03:00")
        val storage = FakeStorage(cache = cache)
        val result = repository(
            remoteJson = snapshotJson("2026-12-27T17:00:00-03:00"),
            storage = storage,
            nowIso = "2026-12-27T19:00:00-03:00",
        ).load()
        assertEquals(SnapshotOrigin.CACHE, result.origin)
        assertEquals(cache, storage.cache)
        assertEquals(0, storage.writeCount)
    }

    @Test
    fun `future remote over ten minutes is rejected`() = runTest {
        val cache = snapshotJson("2026-12-27T16:30:00-03:00")
        val storage = FakeStorage(cache = cache)
        val result = repository(
            remoteJson = snapshotJson("2026-12-27T17:11:00-03:00"),
            storage = storage,
            nowIso = "2026-12-27T17:00:00-03:00",
        ).load()
        assertEquals(SnapshotOrigin.CACHE, result.origin)
        assertEquals(0, storage.writeCount)
    }

    @Test
    fun `remote with low coverage is rejected`() = runTest {
        val cache = snapshotJson("2026-12-27T17:00:00-03:00")
        val storage = FakeStorage(cache = cache)
        val result = repository(
            remoteJson = snapshotJson("2026-12-27T17:25:00-03:00", riverCount = 3, weatherCount = 6),
            storage = storage,
            nowIso = "2026-12-27T17:30:00-03:00",
        ).load()
        assertEquals(SnapshotOrigin.CACHE, result.origin)
        assertEquals(0, storage.writeCount)
    }

    @Test
    fun `failure without cache returns bundled`() = runTest {
        val storage = FakeStorage(cache = null, bundled = snapshotJson("2026-12-27T12:00:00-03:00"))
        val result = repository(remoteThrows = true, storage = storage, nowIso = "2026-12-27T17:30:00-03:00").load()
        assertEquals(SnapshotOrigin.BUNDLED, result.origin)
        assertEquals(5 * 60 * 60 * 1000L + 30 * 60 * 1000L, result.ageMillis)
    }

    @Test
    fun `invalid cache falls back to bundled`() = runTest {
        val storage = FakeStorage(cache = "{", bundled = snapshotJson("2026-12-27T12:00:00-03:00"))
        val result = repository(remoteThrows = true, storage = storage, nowIso = "2026-12-27T17:30:00-03:00").load()
        assertEquals(SnapshotOrigin.BUNDLED, result.origin)
    }

    @Test
    fun `all invalid throws SnapshotParseException`() = runTest {
        val storage = FakeStorage(cache = null, bundled = null)
        val repo = repository(remoteThrows = true, storage = storage, nowIso = "2026-12-27T17:30:00-03:00")
        try {
            repo.load()
            fail("expected SnapshotParseException")
        } catch (expected: SnapshotParseException) {
            assertTrue(expected.message!!.isNotBlank())
        }
    }

    @Test
    fun `bundled snapshot parses with six locations`() {
        val raw = File("src/main/assets/fallback_snapshot.json").readText()
        val snapshot = SnapshotParser.parse(raw)
        assertEquals(SnapshotParser.EXPECTED_IDS, snapshot.locations.map { it.id })
        assertTrue(snapshot.locations.count { it.river?.level != null } >= 4)
        assertTrue(snapshot.locations.count { it.weather?.hourly?.isNotEmpty() == true } >= 4)
    }
}
