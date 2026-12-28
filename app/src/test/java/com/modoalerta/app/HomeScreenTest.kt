package com.modoalerta.app

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.modoalerta.app.data.HourlyWeather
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

    private fun withRichWeather(snapshot: Snapshot): Snapshot {
        val weather = snapshot.locations.first().weather ?: return snapshot
        val hourly = (0 until 25).map { index ->
            val total = 20 + index
            val day = if (total >= 24) "2026-12-28" else "2026-12-27"
            val probability = if (index < 3) 60.0 + index * 10.0 else 30.0 + (index % 7) * 10.0
            HourlyWeather(
                time = day + "T" + "%02d".format(total % 24) + ":00:00-03:00",
                precipitationMm = if (index < 3) 0.5 else 0.2,
                temperatureC = 26.0 + (index % 5),
                precipitationProbabilityPct = probability,
            )
        }
        val rich = weather.copy(
            modeledAt = "2026-12-27T19:00:00-03:00",
            validFrom = "2026-12-27T20:00:00-03:00",
            validUntil = "2026-12-28T20:00:00-03:00",
            temperatureC = 26.5,
            apparentTemperatureC = 30.2,
            relativeHumidityPct = 78.0,
            cloudCoverPct = 92.0,
            precipitationMm = 0.4,
            weatherCode = 63.0,
            windSpeedKmh = 12.5,
            condition = "rain",
            hourly = hourly,
        )
        return snapshot.copy(
            locations = snapshot.locations.mapIndexed { index, location ->
                if (index == 0) location.copy(weather = rich) else location
            },
        )
    }

    private fun content(
        newsCount: Int = 0,
        origin: SnapshotOrigin = SnapshotOrigin.REMOTE,
        ageMillis: Long? = 2 * 60 * 60 * 1000L,
        isRefreshing: Boolean = false,
        showNews: Boolean = false,
        showSources: Boolean = false,
        showCrisis: Boolean = false,
        selectedId: String = "asuncion",
        richWeather: Boolean = false,
        snapshotOverride: Snapshot? = null,
    ): HomeUiState.Content = HomeUiState.Content(
        snapshot = snapshotOverride ?: (if (richWeather) withRichWeather(sampleSnapshot(newsCount)) else sampleSnapshot(newsCount)),
        selectedLocationId = selectedId,
        origin = origin,
        ageMillis = ageMillis,
        isRefreshing = isRefreshing,
        showNews = showNews,
        showSources = showSources,
        showCrisis = showCrisis,
    )

    private fun setScreen(
        state: HomeUiState,
        onSelectLocation: (String) -> Unit = {},
        onRefresh: () -> Unit = {},
        onShowNews: (Boolean) -> Unit = {},
        onShowSources: (Boolean) -> Unit = {},
        onRetry: () -> Unit = {},
        onOpenUrl: (String) -> Unit = {},
        onShowCrisis: (Boolean) -> Unit = {},
        onDial: (String) -> Unit = {},
        onOpenExternalUrl: (String) -> Unit = {},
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
                    onShowCrisis = onShowCrisis,
                    onDial = onDial,
                    onOpenExternalUrl = onOpenExternalUrl,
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
        // Level hero and the "HOY = MÁX HISTÓRICO" reference card both show 9,17 m.
        composeRule.onAllNodesWithText("9,17 m").assertCountEquals(2)
        composeRule.onNodeWithText("DESASTRE").assertExists()
        composeRule.onNodeWithText("NIVEL: SIAGUAPY", substring = true).assertExists()
        composeRule.onNodeWithText("TENDENCIA: DMH", substring = true).assertExists()
        // Legend ("HOY = MÁX HISTÓRICO · 27/12/26") and the highlighted reference card.
        composeRule.onAllNodesWithText("HOY = MÁX HISTÓRICO", substring = true).assertCountEquals(2)
        composeRule.onNodeWithText("SIN TITULARES").assertExists()
        composeRule.onNodeWithText("NO ES ALERTA OFICIAL", substring = true).assertExists()
    }

    @Test
    fun `weather panel shows rain-focused metrics condition and current rain`() {
        setScreen(content(richWeather = true))
        composeRule.onNodeWithText("LLUVIA").assertExists()
        composeRule.onNodeWithText("Lloviendo ahora · 0,4 mm").assertExists()
        composeRule.onNodeWithText("HUMEDAD").assertExists()
        composeRule.onNodeWithText("78 %").assertExists()
        composeRule.onNodeWithText("NUBOSIDAD").assertExists()
        composeRule.onNodeWithText("92 %").assertExists()
        composeRule.onNodeWithText("PROB. LLUVIA 3H").assertExists()
        composeRule.onNodeWithText("80 %").assertExists()
        composeRule.onNodeWithText("PROB. LLUVIA 24H").assertExists()
        composeRule.onNodeWithText("90 %").assertExists()
        composeRule.onNodeWithText("1,5 mm").assertExists()
        composeRule.onNodeWithText("5,7 mm").assertExists()
        composeRule.onNodeWithText("SENSACIÓN").assertExists()
        composeRule.onNodeWithText("30,2 °C").assertExists()
        composeRule.onNodeWithText("VIENTO").assertExists()
        composeRule.onNodeWithText("12,5 km/h").assertExists()
        composeRule.onNodeWithText("MÁX").assertExists()
        composeRule.onNodeWithText("30,0 °C").assertExists()
        composeRule.onNodeWithText("MÍN").assertExists()
        composeRule.onNodeWithText("26,0 °C").assertExists()
    }

    @Test
    fun `legacy weather fields show sin dato without inventing values`() {
        // Concepción keeps the old weather shape (no humidity/code/probability fields).
        setScreen(content(selectedId = "concepcion"))
        composeRule.onNodeWithText("SENSACIÓN").performScrollTo().assertExists()
        composeRule.onNodeWithText("VIENTO").assertExists()
        assertTrue(composeRule.onAllNodesWithText("Sin dato").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `encarnacion shows parana river alert-classification caveat and one day lag`() {
        setScreen(content(selectedId = "encarnacion"))
        composeRule.onNodeWithText("RÍO PARANÁ").assertExists()
        composeRule.onNodeWithText("SIN CLASIFICACIÓN DE ALERTA").assertExists()
        composeRule.onNodeWithContentDescription("Indicador de estado Sin clasificación de alerta").assertExists()
        composeRule.onNodeWithText("SIN ESTADO OFICIAL").assertDoesNotExist()
        composeRule.onNodeWithText("Nivel y tendencia oficiales: DMH/SEN.").assertExists()
        composeRule.onNodeWithText("SIAGUAPY no publica clasificación de alerta para el Río Paraná.").assertExists()
        composeRule.onNodeWithText("NIVEL: DMH · 26/12 · 1 DÍA DE REZAGO").assertExists()
        composeRule.onNodeWithText("TENDENCIA: DMH · 26/12 · 1 DÍA DE REZAGO").assertExists()
    }

    @Test
    fun `ciudad del este is labeled parana and also keeps alert-classification caveat`() {
        setScreen(content(selectedId = "ciudad_del_este"))
        composeRule.onNodeWithText("RÍO PARANÁ").assertExists()
        composeRule.onNodeWithText("CIUDAD DEL ESTE").assertExists()
        composeRule.onNodeWithText("SIN CLASIFICACIÓN DE ALERTA").assertExists()
        composeRule.onNodeWithText("Nivel y tendencia oficiales: DMH/SEN.").assertExists()
        composeRule.onNodeWithText("SIAGUAPY no publica clasificación de alerta para el Río Paraná.").assertExists()
    }

    @Test
    fun `river name falls back by id when snapshot lacks river_name`() {
        val base = sampleSnapshot(0)
        val withoutNames = base.copy(
            locations = base.locations.map { it.copy(riverName = null) },
        )
        setScreen(content(selectedId = "encarnacion", snapshotOverride = withoutNames))
        composeRule.onNodeWithText("RÍO PARANÁ").assertExists()
    }

    @Test
    fun `concepcion chart shows chronological evolution and historical references`() {
        setScreen(content(selectedId = "concepcion"))
        composeRule.onNodeWithText("EVOLUCIÓN 24 H").assertExists()
        composeRule.onNodeWithText("REFERENCIAS HISTÓRICAS").assertExists()
        composeRule.onNodeWithText("RANGO HISTÓRICO").assertDoesNotExist()
        composeRule.onNodeWithContentDescription(
            "Evolución de Concepción: AYER* 9,69 m (26/12/26), derivado de variación 24 h; " +
                "HOY 9,62 m (27/12/26). Referencias: MÁX histórico 9,70 m (25/12/26); " +
                "MÍN histórico 0,34 m (07/01/68)",
        ).assertExists()
        composeRule.onNodeWithText("AYER* · 26/12/26").assertExists()
        composeRule.onNodeWithText("HOY · 27/12/26").assertExists()
        composeRule.onNodeWithText("MÁX HISTÓRICO").assertExists()
        composeRule.onNodeWithText("9,70 m").assertExists()
        composeRule.onNodeWithText("25/12/2026").assertExists()
        composeRule.onNodeWithText("MÍN HISTÓRICO").assertExists()
        composeRule.onNodeWithText("0,34 m").assertExists()
        composeRule.onNodeWithText("07/01/1968").assertExists()
    }

    @Test
    fun `asuncion keeps paraguay river label and same-day attribution without lag`() {
        setScreen(content(selectedId = "asuncion"))
        composeRule.onNodeWithText("RÍO PARAGUAY").assertExists()
        composeRule.onNodeWithText("NIVEL: SIAGUAPY · 27/12").assertExists()
        composeRule.onNodeWithText("TENDENCIA: DMH · 27/12").assertExists()
        composeRule.onNodeWithText("DÍA DE REZAGO", substring = true).assertDoesNotExist()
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
        composeRule.onNodeWithContentDescription("Evolución de Asunción", substring = true).assertExists()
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

    @Test
    fun `emergency strip is fixed and dials 911 132 141`() {
        val dialed = mutableListOf<String>()
        setScreen(content(newsCount = 5), onDial = { dialed.add(it) })
        composeRule.onNodeWithText("911").assertIsDisplayed()
        composeRule.onNodeWithText("132").assertIsDisplayed()
        composeRule.onNodeWithText("141").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Llamar al 911, Policía Nacional").performClick()
        composeRule.onNodeWithContentDescription("Llamar al 132, Bomberos Voluntarios").performClick()
        composeRule.onNodeWithContentDescription("Llamar al 141, SEME Ambulancias").performClick()
        assertEquals(listOf("911", "132", "141"), dialed)
        // Still visible after scrolling the main content.
        composeRule.onNodeWithText("NO ES ALERTA OFICIAL", substring = true).performScrollTo()
        composeRule.onNodeWithText("911").assertIsDisplayed()
    }

    @Test
    fun `asuncion shows dmh forecast and official thresholds with relation`() {
        setScreen(content(selectedId = "asuncion"))
        composeRule.onNodeWithText("PRONÓSTICO//DMH").assertExists()
        composeRule.onNodeWithText("DMH proyecta 9,50–9,70 m").assertExists()
        composeRule.onNodeWithText("Pico estimado: 26/12–05/01 · ±0,20 m").assertExists()
        composeRule.onNodeWithText("Emitido 23/12/2026 · Pronóstico oficial de DMH.").assertExists()
        composeRule.onNodeWithText("UMBRALES OFICIALES (SIAGUAPY)").assertExists()
        composeRule.onNodeWithText("DESASTRE · BANDA ACTUAL").assertExists()
        composeRule.onNodeWithText("8,00 m").assertExists()
        composeRule.onNodeWithText("Nivel actual: 1,17 m sobre").assertExists()
        composeRule.onNodeWithText("ALERTA").assertExists()
        composeRule.onNodeWithText("Nivel actual: 4,67 m sobre").assertExists()
    }

    @Test
    fun `pilar thresholds show missing meters and concepcion forecast single value`() {
        setScreen(content(selectedId = "pilar"))
        composeRule.onNodeWithText("CRÍTICO · BANDA ACTUAL").assertExists()
        composeRule.onNodeWithText("Nivel actual: 0,37 m sobre").assertExists()
        composeRule.onNodeWithText("Nivel actual: faltan 0,13 m").assertExists()
        composeRule.onNodeWithText("DMH proyecta 9,70 m").assertExists()
    }

    @Test
    fun `encarnacion shows no threshold caveat and no dmh forecast`() {
        setScreen(content(selectedId = "encarnacion"))
        composeRule.onNodeWithText("Sin umbrales oficiales publicados para esta estación.").assertExists()
        composeRule.onNodeWithText("UMBRALES OFICIALES (SIAGUAPY)").assertDoesNotExist()
        composeRule.onNodeWithText("PRONÓSTICO//DMH").assertDoesNotExist()
    }

    @Test
    fun `forecast link opens official source`() {
        val opened = mutableListOf<String>()
        setScreen(content(selectedId = "asuncion"), onOpenExternalUrl = { opened.add(it) })
        composeRule.onNodeWithText("Ver pronóstico oficial").performScrollTo().performClick()
        assertEquals(
            listOf("https://meteorologia.gov.py/2026/12/mesa-tecnica-hidrometeorologica"),
            opened,
        )
    }

    @Test
    fun `crisis access panel opens crisis hub`() {
        var showCrisis: Boolean? = null
        setScreen(content(), onShowCrisis = { showCrisis = it })
        composeRule.onNodeWithText("ABRIR CENTRO DE CRISIS").performScrollTo().performClick()
        assertEquals(true, showCrisis)
    }

    @Test
    fun `crisis hub shows phones shelters alerts guidance routes and basin rain`() {
        val dialed = mutableListOf<String>()
        val opened = mutableListOf<String>()
        setScreen(
            content(showCrisis = true, selectedId = "asuncion"),
            onDial = { dialed.add(it) },
            onOpenExternalUrl = { opened.add(it) },
        )
        composeRule.onNodeWithText("CENTRO DE CRISIS").assertExists()
        composeRule.onNodeWithText("TELÉFONOS").assertExists()
        composeRule.onNodeWithText("Policía Nacional · Sistema 911").assertExists()
        composeRule.onNodeWithText("WhatsApp Ciudadano · COE Municipal").assertExists()
        composeRule.onNodeWithText("ALBERGUES").assertExists()
        composeRule.onNodeWithText("Contexto nacional: 230 Albergues activos informados por Cecam", substring = true).assertExists()
        composeRule.onNodeWithText("Ocupación actual y estado operativo: sin dato oficial.", substring = true).assertExists()
        composeRule.onNodeWithText("Cañadon Chaqueño").assertExists()
        composeRule.onNodeWithText("EX COPACO").assertExists()
        composeRule.onNodeWithText("ALERTAS//OFICIALES").assertExists()
        composeRule.onNodeWithText("DMH · AVISO VIGENTE").assertExists()
        composeRule.onNodeWithText("RUTAS Y SERVICIOS").assertExists()
        composeRule.onNodeWithText("Sin eventos oficiales recientes cargados. Consultá las fuentes oficiales.").assertExists()
        composeRule.onNodeWithText("LLUVIA//CUENCAS").assertExists()
        composeRule.onNodeWithText("Cuenca alta del Río Paraguay (Pantanal)").assertExists()
        // Both proxy basins have the same fixture rainfall values.
        composeRule.onAllNodesWithText("7 días: 10,5 mm · 14 días: 21 mm · 30 días: 45 mm").assertCountEquals(2)
        composeRule.onNodeWithText("QUÉ HACER").assertExists()
        composeRule.onNodeWithText("Cortá la electricidad desde la llave general solo si es seguro y sin tocar agua.", substring = true).assertExists()
        composeRule.onNodeWithText("Herví el agua 5 minutos", substring = true).assertExists()
        composeRule.onNodeWithText("leptospirosis", substring = true).assertExists()
        composeRule.onNodeWithText("cables", substring = true).assertExists()

        composeRule.onAllNodesWithText("LLAMAR")[0].performScrollTo().performClick()
        assertEquals(listOf("911"), dialed)
        composeRule.onNodeWithText("WHATSAPP").performScrollTo().performClick()
        assertEquals(listOf("911"), dialed)
        assertTrue(opened.contains("https://wa.me/595975635041"))
    }

    @Test
    fun `crisis hub selects city contact for pilar`() {
        val base = content(showCrisis = true, selectedId = "pilar")
        setScreen(base)
        composeRule.onNodeWithText("TU CIUDAD · PILAR").assertExists()
        composeRule.onNodeWithText("WhatsApp Ciudadano · COE Municipal").assertExists()
    }

    @Test
    fun `crisis hub handles expired shelter directory fail-closed`() {
        val base = content(showCrisis = true, selectedId = "asuncion")
        val expiredSnapshot = base.snapshot.copy(
            crisis = base.snapshot.crisis?.copy(
                shelters = base.snapshot.crisis?.shelters?.copy(
                    validUntil = "2026-12-27T00:00:00-03:00",
                ),
            ),
        )
        setScreen(content(showCrisis = true, selectedId = "asuncion", snapshotOverride = expiredSnapshot))
        composeRule.onNodeWithText("Listado vencido — no usar para decidir a dónde ir. Consultá la fuente oficial.").assertExists()
        composeRule.onNodeWithText("Cañadon Chaqueño").assertDoesNotExist()
    }

    @Test
    fun `crisis hub shows city reference cards for other cities`() {
        setScreen(content(showCrisis = true, selectedId = "asuncion"))
        composeRule.onNodeWithText("PILAR · Plan de Contingencia Municipal 2026 · albergues previstos").assertExists()
        composeRule.onNodeWithText("ENCARNACIÓN · Albergue Ex DIBEN habilitado").assertExists()
        composeRule.onNodeWithText("Villeta · Sin listado oficial nominal verificado".uppercase(), substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Villeta · Sin listado oficial nominal verificado", ignoreCase = true).assertExists()
    }
}
