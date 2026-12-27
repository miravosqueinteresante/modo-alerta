package com.modoalerta.app

import com.modoalerta.app.data.SelectedLocationStore
import com.modoalerta.app.data.SnapshotOrigin
import com.modoalerta.app.data.SnapshotParser
import com.modoalerta.app.data.SnapshotRemote
import com.modoalerta.app.data.SnapshotRepository
import com.modoalerta.app.data.SnapshotStorage
import com.modoalerta.app.ui.HomeUiState
import com.modoalerta.app.ui.HomeViewModel
import java.io.IOException
import java.time.OffsetDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private class FakeSelectedLocationStore(initial: String? = null) : SelectedLocationStore {
        private val flow = MutableStateFlow(initial)
        override val selectedId: Flow<String?> = flow
        val value: String? get() = flow.value
        override suspend fun set(id: String) {
            flow.value = id
        }
    }

    private class FakeStorage(
        var cache: String? = null,
        var bundled: String? = null,
    ) : SnapshotStorage {
        override fun readCache(): String? = cache
        override fun writeCache(raw: String) {
            cache = raw
        }
        override fun readBundled(): String? = bundled
    }

    private fun millis(iso: String): Long = OffsetDateTime.parse(iso).toInstant().toEpochMilli()

    private fun snapshotJson(generatedAt: String): String {
        val locations = SnapshotParser.EXPECTED_IDS.joinToString(",") { id ->
            """{"id":"$id","name":"$id","river":{"station":"$id","level":{"value_m":9.0,"status":"sin_dato","observed_at":"2026-12-27","source":"DMH","source_url":"https://www.meteorologia.gov.py/nivel-rio/indexconvencional.php"},"trend":{"change_cm":1.0,"period":"24h","observed_at":"2026-12-27","source":"DMH","source_url":"https://www.meteorologia.gov.py/nivel-rio/indexconvencional.php"}},"weather":{"modeled_at":"2026-12-27T17:00:00-03:00","valid_from":"2026-12-27T17:00:00-03:00","valid_until":"2026-12-28T17:00:00-03:00","temperature_c":30.0,"condition":"rain","hourly":[{"time":"2026-12-27T17:00:00-03:00","precipitation_mm":1.0,"temperature_c":30.0}],"source":"Open-Meteo","source_url":"https://open-meteo.com/"}}"""
        }
        return """{"schema_version":1,"generated_at":"$generatedAt","timezone":"America/Asuncion","locations":[$locations],"news":null}"""
    }

    private fun repository(
        remote: SnapshotRemote,
        storage: FakeStorage,
        nowIso: String = "2026-12-27T17:30:00-03:00",
    ): SnapshotRepository = SnapshotRepository(
        remote = remote,
        storage = storage,
        parser = SnapshotParser,
        clock = { millis(nowIso) },
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial load picks saved location`() = runTest {
        val store = FakeSelectedLocationStore("pilar")
        val storage = FakeStorage(bundled = snapshotJson("2026-12-27T12:00:00-03:00"))
        val repo = repository(
            remote = SnapshotRemote { snapshotJson("2026-12-27T17:30:00-03:00") },
            storage = storage,
        )
        val viewModel = HomeViewModel(repo, store)
        val state = viewModel.state.value
        assertTrue(state is HomeUiState.Content)
        state as HomeUiState.Content
        assertEquals("pilar", state.selectedLocationId)
        assertEquals(SnapshotOrigin.REMOTE, state.origin)
        assertEquals(6, state.snapshot.locations.size)
    }

    @Test
    fun `unknown saved id falls back to first location`() = runTest {
        val store = FakeSelectedLocationStore("desconocido")
        val storage = FakeStorage(bundled = snapshotJson("2026-12-27T12:00:00-03:00"))
        val repo = repository(
            remote = SnapshotRemote { snapshotJson("2026-12-27T17:30:00-03:00") },
            storage = storage,
        )
        val viewModel = HomeViewModel(repo, store)
        val state = viewModel.state.value as HomeUiState.Content
        assertEquals("asuncion", state.selectedLocationId)
    }

    @Test
    fun `selectLocation updates state and persists`() = runTest {
        val store = FakeSelectedLocationStore(null)
        val storage = FakeStorage(bundled = snapshotJson("2026-12-27T12:00:00-03:00"))
        val repo = repository(
            remote = SnapshotRemote { snapshotJson("2026-12-27T17:30:00-03:00") },
            storage = storage,
        )
        val viewModel = HomeViewModel(repo, store)
        viewModel.selectLocation("pilar")
        val state = viewModel.state.value as HomeUiState.Content
        assertEquals("pilar", state.selectedLocationId)
        assertEquals("pilar", store.value)
    }

    @Test
    fun `selectLocation ignores unknown id`() = runTest {
        val store = FakeSelectedLocationStore(null)
        val storage = FakeStorage(bundled = snapshotJson("2026-12-27T12:00:00-03:00"))
        val repo = repository(
            remote = SnapshotRemote { snapshotJson("2026-12-27T17:30:00-03:00") },
            storage = storage,
        )
        val viewModel = HomeViewModel(repo, store)
        viewModel.selectLocation("no-existe")
        val state = viewModel.state.value as HomeUiState.Content
        assertEquals("asuncion", state.selectedLocationId)
        assertEquals(null, store.value)
    }

    @Test
    fun `refresh keeps content and updates origin when remote fails`() = runTest {
        var calls = 0
        val remote = SnapshotRemote {
            calls++
            if (calls == 1) snapshotJson("2026-12-27T17:30:00-03:00") else throw IOException("offline")
        }
        val store = FakeSelectedLocationStore("pilar")
        val storage = FakeStorage(bundled = snapshotJson("2026-12-27T12:00:00-03:00"))
        val repo = repository(remote = remote, storage = storage)
        val viewModel = HomeViewModel(repo, store)
        viewModel.setShowNews(true)
        viewModel.refresh()
        val state = viewModel.state.value as HomeUiState.Content
        assertEquals("pilar", state.selectedLocationId)
        assertEquals(SnapshotOrigin.CACHE, state.origin)
        assertFalse(state.isRefreshing)
        assertTrue(state.showNews)
    }

    @Test
    fun `all sources failing exposes Error`() = runTest {
        val store = FakeSelectedLocationStore(null)
        val storage = FakeStorage(cache = null, bundled = null)
        val repo = repository(remote = SnapshotRemote { throw IOException("offline") }, storage = storage)
        val viewModel = HomeViewModel(repo, store)
        val state = viewModel.state.value
        assertTrue(state is HomeUiState.Error)
        assertTrue((state as HomeUiState.Error).message.isNotBlank())
    }

    @Test
    fun `showNews and showSources toggle flags`() = runTest {
        val store = FakeSelectedLocationStore(null)
        val storage = FakeStorage(bundled = snapshotJson("2026-12-27T12:00:00-03:00"))
        val repo = repository(
            remote = SnapshotRemote { snapshotJson("2026-12-27T17:30:00-03:00") },
            storage = storage,
        )
        val viewModel = HomeViewModel(repo, store)
        viewModel.setShowNews(true)
        viewModel.setShowSources(true)
        var state = viewModel.state.value as HomeUiState.Content
        assertTrue(state.showNews)
        assertTrue(state.showSources)
        viewModel.setShowNews(false)
        viewModel.setShowSources(false)
        state = viewModel.state.value as HomeUiState.Content
        assertFalse(state.showNews)
        assertFalse(state.showSources)
    }
}
