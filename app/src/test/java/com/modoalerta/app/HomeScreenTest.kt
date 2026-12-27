package com.modoalerta.app

import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.modoalerta.app.data.NewsInfo
import com.modoalerta.app.data.NewsItem
import com.modoalerta.app.data.Snapshot
import com.modoalerta.app.data.SnapshotOrigin
import com.modoalerta.app.data.SnapshotParser
import com.modoalerta.app.ui.HomeScreen
import com.modoalerta.app.ui.HomeUiState
import com.modoalerta.app.ui.theme.ModoAlertaTheme
import java.time.OffsetDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class HomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val nowMillis: Long =
        OffsetDateTime.parse("2026-12-27T19:30:00-03:00").toInstant().toEpochMilli()

    private fun readResource(name: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream(name)) { "missing $name" }
            .bufferedReader()
            .use { it.readText() }

    private fun sampleSnapshot(newsCount: Int): Snapshot {
        val base = SnapshotParser.parse(readResource("snapshot_valid.json"))
        val news = NewsInfo(
            generatedAt = "2026-12-27T17:30:00-03:00",
            items = (1..newsCount).map { index ->
                NewsItem(
                    id = "id$index",
                    title = "Titular $index",
                    source = "ABC Color",
                    url = "https://www.abc.com.py/$index",
                    publishedAt = "2026-12-27T17:00:00-03:00",
                    snippet = "Extracto $index",
                )
            },
        )
        return base.copy(news = news)
    }

    private fun content(
        newsCount: Int = 0,
        origin: SnapshotOrigin = SnapshotOrigin.REMOTE,
        ageMillis: Long? = 2 * 60 * 60 * 1000L,
        isRefreshing: Boolean = false,
        showNews: Boolean = false,
        showSources: Boolean = false,
        selectedId: String = "asuncion",
    ): HomeUiState.Content = HomeUiState.Content(
        snapshot = sampleSnapshot(newsCount),
        selectedLocationId = selectedId,
        origin = origin,
        ageMillis = ageMillis,
        isRefreshing = isRefreshing,
        showNews = showNews,
        showSources = showSources,
    )

    private fun setScreen(
        state: HomeUiState,
        onSelectLocation: (String) -> Unit = {},
        onRefresh: () -> Unit = {},
        onShowNews: (Boolean) -> Unit = {},
        onShowSources: (Boolean) -> Unit = {},
        onRetry: () -> Unit = {},
        onOpenUrl: (String) -> Unit = {},
    ) {
        composeRule.setContent {
            ModoAlertaTheme {
                HomeScreen(
                    state = state,
                    onSelectLocation = onSelectLocation,
                    onRefresh = onRefresh,
                    onShowNews = onShowNews,
                    onShowSources = onShowSources,
                    onRetry = onRetry,
                    onOpenUrl = onOpenUrl,
                    nowMillis = nowMillis,
                )
            }
        }
    }

    @Test
    fun `content shows NERV-9 header river chart weather and empty news`() {
        setScreen(content(newsCount = 0))
        composeRule.onNodeWithText("MODO ALERTA").assertIsDisplayed()
        composeRule.onNodeWithText("MONITOR FLUVIAL // PY").assertExists()
        composeRule.onNodeWithText("LIVE").assertExists()
        composeRule.onNodeWithText("Asunción").assertExists()
        composeRule.onNodeWithText("SYS//RÍO").assertExists()
        composeRule.onNodeWithText("9,17 m").assertExists()
        composeRule.onNodeWithText("DESASTRE").assertExists()
        composeRule.onNodeWithText("NIVEL: SIAGUAPY", substring = true).assertExists()
        composeRule.onNodeWithText("TENDENCIA: DMH", substring = true).assertExists()
        composeRule.onNodeWithText("HOY = MÁX HISTÓRICO", substring = true).assertExists()
        composeRule.onNodeWithText("SIN TITULARES").assertExists()
        composeRule.onNodeWithText("NO ES ALERTA OFICIAL", substring = true).assertExists()
    }

    @Test
    fun `cache origin shows cache chip and saved data banner`() {
        setScreen(content(origin = SnapshotOrigin.CACHE, ageMillis = 2 * 60 * 60 * 1000L))
        composeRule.onNodeWithText("CACHÉ").assertExists()
        composeRule.onNodeWithText("Datos guardados", substring = true).assertExists()
    }

    @Test
    fun `bundled origin shows fallback chip and banner`() {
        setScreen(content(origin = SnapshotOrigin.BUNDLED, ageMillis = 5 * 60 * 60 * 1000L))
        composeRule.onNodeWithText("RESPALDO").assertExists()
        composeRule.onNodeWithText("Datos de respaldo", substring = true).assertExists()
    }

    @Test
    fun `refreshing shows sync chip`() {
        setScreen(content(isRefreshing = true))
        composeRule.onNodeWithText("SYNC…").assertExists()
    }

    @Test
    fun `feed button appears only when more than three news`() {
        setScreen(content(newsCount = 5))
        composeRule.onNodeWithText("Titular 1").assertExists()
        composeRule.onNodeWithText("Titular 3").assertExists()
        composeRule.onNodeWithText("Titular 4").assertDoesNotExist()
        composeRule.onNodeWithText("ABRIR FEED").assertExists()
    }

    @Test
    fun `no feed button with two news`() {
        setScreen(content(newsCount = 2))
        composeRule.onNodeWithText("Titular 2").assertExists()
        composeRule.onNodeWithText("ABRIR FEED").assertDoesNotExist()
    }

    @Test
    fun `show news list displays all items and back button`() {
        var showNewsValue: Boolean? = null
        setScreen(content(newsCount = 5, showNews = true), onShowNews = { showNewsValue = it })
        composeRule.onNodeWithText("Titular 5").assertExists()
        composeRule.onNodeWithText("VOLVER").performClick()
        assertEquals(false, showNewsValue)
        composeRule.onNodeWithText("SIN RESUMEN GENERADO POR IA", substring = true).assertExists()
    }

    @Test
    fun `open feed invokes callback`() {
        var showNewsValue: Boolean? = null
        setScreen(content(newsCount = 5), onShowNews = { showNewsValue = it })
        composeRule.onNodeWithText("ABRIR FEED").performScrollTo().performClick()
        assertEquals(true, showNewsValue)
    }

    @Test
    fun `safe news url invokes open callback`() {
        val opened = mutableListOf<String>()
        setScreen(content(newsCount = 2), onOpenUrl = { opened.add(it) })
        composeRule.onNodeWithText("Titular 1").performScrollTo().performClick()
        assertEquals(listOf("https://www.abc.com.py/1"), opened)
    }

    @Test
    fun `unsafe news url is not clickable`() {
        val base = content(newsCount = 0)
        val unsafeSnapshot = base.snapshot.copy(
            news = NewsInfo(
                generatedAt = "2026-12-27T17:30:00-03:00",
                items = listOf(
                    NewsItem(
                        id = "bad1",
                        title = "Titular inseguro",
                        source = "ABC Color",
                        url = "javascript:alert(1)",
                        publishedAt = "2026-12-27T17:00:00-03:00",
                        snippet = "x",
                    ),
                ),
            ),
        )
        var opened = 0
        setScreen(base.copy(snapshot = unsafeSnapshot), onOpenUrl = { opened++ })
        composeRule.onNodeWithText("Titular inseguro").performScrollTo().assertHasNoClickAction()
        assertEquals(0, opened)
    }

    @Test
    fun `error state offers retry`() {
        var retries = 0
        setScreen(HomeUiState.Error("No se pudieron cargar los datos"), onRetry = { retries++ })
        composeRule.onNodeWithText("SIN ENLACE").assertExists()
        composeRule.onNodeWithText("No se pudieron cargar los datos").assertExists()
        composeRule.onNodeWithText("REINTENTAR").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `loading state shows init message`() {
        setScreen(HomeUiState.Loading)
        composeRule.onNodeWithText("INICIALIZANDO SNAPSHOT…").assertExists()
    }

    @Test
    fun `sources dialog opens and closes`() {
        var closed = 0
        setScreen(content(showSources = true), onShowSources = { show -> if (!show) closed++ })
        composeRule.onNodeWithText("FUENTES Y AVISOS").assertExists()
        composeRule.onNodeWithText("CERRAR").performClick()
        assertEquals(1, closed)
    }

    @Test
    fun `river chart exposes accessibility description`() {
        setScreen(content())
        composeRule.onNodeWithContentDescription("Perfil de altura de Asunción", substring = true).assertExists()
    }

    @Test
    fun `key controls meet minimum touch height`() {
        setScreen(content(newsCount = 5))
        composeRule.onNodeWithText("FUENTES").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Ubicación Asunción, seleccionada")
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("ABRIR FEED").performScrollTo().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("ACTUALIZAR").performScrollTo().assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `selecting a station invokes callback`() {
        val selected = mutableListOf<String>()
        setScreen(content(), onSelectLocation = { selected.add(it) })
        composeRule.onNodeWithContentDescription("Ubicación Pilar").performScrollTo().performClick()
        assertTrue(selected.contains("pilar"))
    }
}
