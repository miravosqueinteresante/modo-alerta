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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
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
        fontScale: Float = 1f,
    ) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = fontScale),
            ) {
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
        // Status chip and the active threshold tile both read DESASTRE.
        composeRule.onAllNodesWithText("DESASTRE").assertCountEquals(2)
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
        composeRule.onNodeWithText("Pico 26/12–05/01 · ±0,20 m · Emitido 23/12/2026").assertExists()
        composeRule.onNodeWithText("Pronóstico oficial de DMH. No es una alerta ni pronóstico propio.").assertExists()
        composeRule.onNodeWithText("UMBRALES OFICIALES (SIAGUAPY)").assertExists()
        composeRule.onNodeWithText("BANDA ACTUAL: DESASTRE").assertExists()
        composeRule.onNodeWithText("8,00 m").assertExists()
        composeRule.onNodeWithText("1,17 m sobre").assertExists()
        composeRule.onNodeWithText("ALERTA").assertExists()
        composeRule.onNodeWithText("4,67 m sobre").assertExists()
    }

    @Test
    fun `pilar thresholds show missing meters and concepcion forecast single value`() {
        setScreen(content(selectedId = "pilar"))
        composeRule.onNodeWithText("BANDA ACTUAL: CRÍTICO").assertExists()
        composeRule.onNodeWithText("0,37 m sobre").assertExists()
        composeRule.onNodeWithText("faltan 0,13 m").assertExists()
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
    fun `crisis quick row shows alert summary and opens crisis hub`() {
        var showCrisis: Boolean? = null
        setScreen(content(), onShowCrisis = { showCrisis = it })
        composeRule.onNodeWithText("ALERTA Y CENTRO DE CRISIS").assertIsDisplayed()
        composeRule.onNodeWithText("Alertas · albergues · guía · rutas").assertExists()
        composeRule.onNodeWithText("AVISO DMH VIGENTE · 27/12/2026").assertExists()
        composeRule.onNodeWithText("Lluvias con tormentas").assertExists()
        composeRule.onNodeWithContentDescription(
            "Aviso DMH vigente · 27/12/2026 · Lluvias con tormentas",
            substring = true,
        ).assertExists()
        composeRule.onNodeWithContentDescription("Abrir alerta y centro de crisis", substring = true)
            .assertIsDisplayed()
            .performClick()
        assertEquals(true, showCrisis)
    }

    @Test
    fun `home quick row shows explicit no dmh aviso state`() {
        val base = content()
        val noAviso = base.snapshot.copy(
            crisis = base.snapshot.crisis?.copy(
                officialAlerts = base.snapshot.crisis?.officialAlerts?.copy(dmhAviso = null),
            ),
        )
        setScreen(content(snapshotOverride = noAviso))
        composeRule.onNodeWithText("Sin aviso DMH vigente · consultado 27/12 17:30").assertExists()
        composeRule.onNodeWithContentDescription(
            "Sin aviso DMH vigente · consultado 27/12 17:30",
            substring = true,
        ).assertExists()
    }

    @Test
    fun `home quick row shows explicit no alerts data state`() {
        val base = content()
        val noAlerts = base.snapshot.copy(
            crisis = base.snapshot.crisis?.copy(officialAlerts = null),
        )
        setScreen(content(snapshotOverride = noAlerts))
        composeRule.onNodeWithText("Sin alertas oficiales cargadas · consultá DMH y SEN/SATSEN.")
            .assertExists()
        composeRule.onNodeWithContentDescription(
            "Sin alertas oficiales cargadas · consultá DMH y SEN/SATSEN.",
            substring = true,
        ).assertExists()
    }

    @Test
    fun `home alert summary stays available at 200 percent font scale`() {
        val base = content()
        val noAviso = base.snapshot.copy(
            crisis = base.snapshot.crisis?.copy(
                officialAlerts = base.snapshot.crisis?.officialAlerts?.copy(dmhAviso = null),
            ),
        )
        setScreen(content(snapshotOverride = noAviso), fontScale = 2f)
        composeRule.onNodeWithText("Sin aviso DMH vigente · consultado 27/12 17:30").assertExists()
        composeRule.onNodeWithContentDescription(
            "Sin aviso DMH vigente · consultado 27/12 17:30",
            substring = true,
        ).assertExists()
    }

    @Test
    fun `crisis hub starts on alerts with tabs forecast and fixed emergency strip`() {
        setScreen(content(showCrisis = true, selectedId = "asuncion"))
        composeRule.onNodeWithText("CENTRO DE CRISIS").assertExists()
        composeRule.onNodeWithText("911").assertIsDisplayed()
        composeRule.onNodeWithText("DMH · 9,50–9,70 m").assertExists()
        composeRule.onNodeWithText("Pico 26/12–05/01 · ±0,20 m · emitido 23/12").assertExists()
        composeRule.onNodeWithContentDescription("Sección ALERTAS, seleccionada, aviso vigente").assertExists()
        composeRule.onNodeWithContentDescription("Sección ALBERGUES").assertExists()
        composeRule.onNodeWithContentDescription("Sección QUÉ HACER").assertExists()
        composeRule.onNodeWithContentDescription("Sección RUTAS").assertExists()
        composeRule.onNodeWithContentDescription("Sección LLUVIA").assertExists()
        composeRule.onNodeWithContentDescription("Sección TELÉFONOS").assertExists()
        composeRule.onNodeWithText("AVISO DMH VIGENTE").assertExists()
        composeRule.onNodeWithText("Lluvias con tormentas").assertExists()
        composeRule.onNodeWithText("Ver aviso oficial de DMH").assertExists()

        composeRule.onNodeWithContentDescription("Sección ALBERGUES").performClick()
        composeRule.onNodeWithContentDescription("Sección ALBERGUES, seleccionada").assertExists()
        composeRule.onNodeWithText("refugios en la matriz oficial").assertExists()
        composeRule.onNodeWithText("Corte y verificación: 28/12/2026").assertExists()
        composeRule.onNodeWithText("Sin dato oficial de ocupación. Confirmá con el COE antes de ir.").assertExists()
        composeRule.onNodeWithText("Cañadon Chaqueño").assertExists()
        composeRule.onNodeWithText("EX COPACO").assertExists()
        composeRule.onNodeWithText("230 albergues en el país", substring = true).assertExists()
    }

    @Test
    fun `shelter search filters ignoring accents and can be cleared`() {
        setScreen(content(showCrisis = true, selectedId = "asuncion"))
        composeRule.onNodeWithContentDescription("Sección ALBERGUES").performClick()
        composeRule.onNodeWithContentDescription("Buscar refugio o zona").performTextInput("canadon")
        composeRule.onNodeWithText("1 resultado").assertExists()
        composeRule.onNodeWithText("Cañadon Chaqueño").assertExists()
        composeRule.onNodeWithText("EX COPACO").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Limpiar búsqueda").performClick()
        composeRule.onNodeWithText("EX COPACO").assertExists()
        composeRule.onNodeWithText("Autocine").assertExists()
    }

    @Test
    fun `contacts tab dials verified number and opens whatsapp for pilar`() {
        val dialed = mutableListOf<String>()
        val opened = mutableListOf<String>()
        setScreen(
            content(showCrisis = true, selectedId = "asuncion"),
            onDial = { dialed.add(it) },
            onOpenExternalUrl = { opened.add(it) },
        )
        composeRule.onNodeWithContentDescription("Sección TELÉFONOS").performClick()
        composeRule.onNodeWithText("TU CIUDAD · ASUNCIÓN").assertExists()
        composeRule.onNodeWithText("Asunción · DGGRRD (gestión de riesgo)").assertExists()
        composeRule.onAllNodesWithText("LLAMAR")[0].performClick()
        assertEquals(listOf("0213269566"), dialed)
        composeRule.onAllNodesWithText("SEN · Contacto institucional (no despacho 24 h)").assertCountEquals(2)
        composeRule.onNodeWithText("Ver otros municipios (5)", ignoreCase = true).assertExists()
    }

    @Test
    fun `contacts tab selects city contact and whatsapp for pilar`() {
        val opened = mutableListOf<String>()
        setScreen(
            content(showCrisis = true, selectedId = "pilar"),
            onOpenExternalUrl = { opened.add(it) },
        )
        composeRule.onNodeWithContentDescription("Sección TELÉFONOS").performClick()
        composeRule.onNodeWithText("TU CIUDAD · PILAR").assertExists()
        composeRule.onNodeWithText("WhatsApp Ciudadano · COE Municipal").assertExists()
        composeRule.onNodeWithText("WHATSAPP").performClick()
        assertTrue(opened.contains("https://wa.me/595975635041"))
    }

    @Test
    fun `alerts tab shows active dmh aviso and official links`() {
        setScreen(content(showCrisis = true, selectedId = "asuncion"))
        composeRule.onNodeWithContentDescription("Sección ALERTAS, seleccionada, aviso vigente").assertExists()
        composeRule.onNodeWithText("AVISO DMH VIGENTE").assertExists()
        composeRule.onNodeWithText("Lluvias con tormentas").assertExists()
        composeRule.onNodeWithText("Ver aviso oficial de DMH").assertExists()
        composeRule.onNodeWithText("DMH · Boletín meteorológico especial").assertExists()
        composeRule.onNodeWithText("SEN · Lluvias y ríos").assertExists()
        composeRule.onNodeWithText("SEN · SATSEN (app oficial de alertas tempranas)").assertExists()
    }

    @Test
    fun `alerts tab fails open to links when no dmh aviso is present`() {
        val base = content(showCrisis = true, selectedId = "asuncion")
        val noAviso = base.snapshot.copy(
            crisis = base.snapshot.crisis?.copy(
                officialAlerts = base.snapshot.crisis?.officialAlerts?.copy(dmhAviso = null),
            ),
        )
        setScreen(content(showCrisis = true, selectedId = "asuncion", snapshotOverride = noAviso))
        composeRule.onNodeWithContentDescription("Sección ALERTAS, seleccionada").assertExists()
        composeRule.onNodeWithText("Sin aviso DMH vigente").assertExists()
        composeRule.onNodeWithText("DMH · Avisos meteorológicos vigentes").assertExists()
    }

    @Test
    fun `routes tab lists official links and never invents events`() {
        val opened = mutableListOf<String>()
        setScreen(content(showCrisis = true, selectedId = "asuncion"), onOpenExternalUrl = { opened.add(it) })
        composeRule.onNodeWithContentDescription("Sección RUTAS").performClick()
        composeRule.onNodeWithText("MOPC · Estado de las Rutas").assertExists()
        composeRule.onNodeWithText("Sin eventos oficiales recientes cargados.").assertExists()
        composeRule.onNodeWithContentDescription("Abrir MOPC · Estado de las Rutas").performScrollTo().performClick()
        assertTrue(opened.isNotEmpty())
    }

    @Test
    fun `rain tab shows modeled basin averages with disclaimer`() {
        setScreen(content(showCrisis = true, selectedId = "asuncion"))
        composeRule.onNodeWithContentDescription("Sección LLUVIA").performClick()
        composeRule.onNodeWithText("Open-Meteo · modelado 27/12 17:00").assertExists()
        composeRule.onNodeWithText("Promedio de 2 puntos proxy · no es observación oficial ni alerta").assertExists()
        composeRule.onNodeWithText("Cuenca alta del Río Paraguay (Pantanal)").assertExists()
        composeRule.onNodeWithText("Cuenca alta del Río Paraná (Brasil/Itaipú)").assertExists()
        composeRule.onAllNodesWithText("7 DÍAS").assertCountEquals(2)
        composeRule.onAllNodesWithText("14 DÍAS").assertCountEquals(2)
        composeRule.onAllNodesWithText("30 DÍAS").assertCountEquals(2)
        // Both proxy basins have the same fixture rainfall values.
        composeRule.onAllNodesWithText("10,5 mm").assertCountEquals(2)
        composeRule.onAllNodesWithText("21 mm").assertCountEquals(2)
        composeRule.onAllNodesWithText("45 mm").assertCountEquals(2)
    }

    @Test
    fun `guide tab starts on durante with collapsible actions`() {
        setScreen(content(showCrisis = true, selectedId = "asuncion"))
        composeRule.onNodeWithContentDescription("Sección QUÉ HACER").performClick()
        composeRule.onNodeWithContentDescription("Etapa DURANTE, seleccionada").assertExists()
        composeRule.onNodeWithText("Cables caídos").assertExists()
        composeRule.onNodeWithText("No toques cables, postes ni estructuras metálicas caídas.").assertExists()
        composeRule.onNodeWithText("Luz, agua y gas").assertExists()
        composeRule.onNodeWithText("no uses ascensores", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Luz, agua y gas").performScrollTo().performClick()
        composeRule.onNodeWithText("Cortá la electricidad desde la llave general solo si es seguro y sin tocar agua.", substring = true).assertExists()
        composeRule.onNodeWithText("no uses ascensores", substring = true).assertExists()
        composeRule.onNodeWithContentDescription("Etapa DESPUÉS").performScrollTo().performClick()
        composeRule.onNodeWithText("Agua segura").performScrollTo().performClick()
        composeRule.onNodeWithText("Herví el agua 5 minutos", substring = true).assertExists()
        composeRule.onNodeWithText("Botas y guantes (leptospirosis)").performScrollTo().performClick()
        composeRule.onNodeWithText("No camines descalzo", substring = true).assertExists()
        composeRule.onNodeWithText("Dengue").performScrollTo().performClick()
        composeRule.onNodeWithText("aspirina", substring = true).assertExists()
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
        composeRule.onNodeWithContentDescription("Sección ALBERGUES").performClick()
        composeRule.onNodeWithText("Listado vencido — no usar para decidir a dónde ir. Consultá la fuente oficial.").assertExists()
        composeRule.onNodeWithText("Cañadon Chaqueño").assertDoesNotExist()
    }

    @Test
    fun `crisis hub shows selected city reference and expandable other cities`() {
        setScreen(content(showCrisis = true, selectedId = "pilar"))
        composeRule.onNodeWithContentDescription("Sección ALBERGUES").performClick()
        composeRule.onNodeWithText("TU CIUDAD · PILAR").assertExists()
        composeRule.onNodeWithText("PILAR · Plan de Contingencia Municipal 2026 · albergues previstos").assertExists()
        composeRule.onNodeWithText("ENCARNACIÓN · Albergue Ex DIBEN habilitado").assertDoesNotExist()
        composeRule.onNodeWithText("Otras ciudades (4)", ignoreCase = true).performScrollTo().performClick()
        composeRule.onNodeWithText("ENCARNACIÓN · Albergue Ex DIBEN habilitado").assertExists()
        composeRule.onNodeWithText("Villeta · Sin listado oficial nominal verificado", ignoreCase = true).assertExists()
    }

    @Test
    fun `crisis hub tolerates snapshot without crisis section`() {
        val base = content(showCrisis = true, selectedId = "asuncion")
        setScreen(content(showCrisis = true, selectedId = "asuncion", snapshotOverride = base.snapshot.copy(crisis = null)))
        composeRule.onNodeWithContentDescription("Sección ALERTAS, seleccionada").assertExists()
        composeRule.onNodeWithText("Sin alertas oficiales cargadas. Consultá DMH y SEN/SATSEN.").assertExists()
        composeRule.onNodeWithContentDescription("Sección ALBERGUES").performClick()
        composeRule.onNodeWithContentDescription("Sección ALBERGUES, seleccionada").assertExists()
        composeRule.onNodeWithText("Sin directorio de refugios cargado. Consultá al COE o a la municipalidad.").assertExists()
    }
}
