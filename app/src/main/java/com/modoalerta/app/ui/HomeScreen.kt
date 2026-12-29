@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.modoalerta.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.modoalerta.app.data.CrisisInfo
import com.modoalerta.app.data.LocationSnapshot
import com.modoalerta.app.data.NewsItem
import com.modoalerta.app.data.OfficialAlertsInfo
import com.modoalerta.app.data.RiverThresholds
import com.modoalerta.app.data.SnapshotOrigin
import com.modoalerta.app.data.WeatherInfo
import com.modoalerta.app.ui.components.HudBackground
import com.modoalerta.app.ui.components.HudButton
import com.modoalerta.app.ui.components.HudButtonShape
import com.modoalerta.app.ui.components.HudPanel
import com.modoalerta.app.ui.components.HudPanelShape
import com.modoalerta.app.ui.components.RiverMilestoneChart
import com.modoalerta.app.ui.components.StatusChip
import com.modoalerta.app.ui.theme.ModoAlertaColors
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.temporal.ChronoUnit

private const val STALE_SNAPSHOT_MS = 3 * 60 * 60 * 1000L

@Composable
fun HomeScreen(
    state: HomeUiState,
    onSelectLocation: (String) -> Unit,
    onRefresh: () -> Unit,
    onShowNews: (Boolean) -> Unit,
    onShowSources: (Boolean) -> Unit,
    onRetry: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    nowMillis: Long = System.currentTimeMillis(),
    onShowCrisis: (Boolean) -> Unit = {},
    onDial: (String) -> Unit = {},
    onOpenExternalUrl: (String) -> Unit = {},
) {
    val content = state as? HomeUiState.Content
    BackHandler(enabled = content != null && (content.showNews || content.showSources || content.showCrisis)) {
        if (content == null) return@BackHandler
        when {
            content.showSources -> onShowSources(false)
            content.showCrisis -> onShowCrisis(false)
            content.showNews -> onShowNews(false)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ModoAlertaColors.BgDeep),
    ) {
        HudBackground(modifier = Modifier.matchParentSize())
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                when (state) {
                    HomeUiState.Loading -> LoadingContent()
                    is HomeUiState.Error -> ErrorContent(state.message, onRetry)
                    is HomeUiState.Content -> Column(modifier = Modifier.fillMaxSize()) {
                        // Fixed emergency strip: always visible without scrolling.
                        EmergencyStrip(
                            onDial = onDial,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            when {
                                state.showCrisis -> CrisisHubScreen(
                                    state = state,
                                    nowMillis = nowMillis,
                                    onBack = { onShowCrisis(false) },
                                    onDial = onDial,
                                    onOpenUrl = onOpenExternalUrl,
                                )
                                state.showNews -> NewsScreen(
                                    items = state.snapshot.news?.items.orEmpty(),
                                    onBack = { onShowNews(false) },
                                    onOpenUrl = onOpenUrl,
                                    nowMillis = nowMillis,
                                )
                                else -> MainContent(
                                    state = state,
                                    onSelectLocation = onSelectLocation,
                                    onRefresh = onRefresh,
                                    onShowNews = onShowNews,
                                    onShowSources = onShowSources,
                                    onShowCrisis = onShowCrisis,
                                    onOpenUrl = onOpenUrl,
                                    onOpenExternalUrl = onOpenExternalUrl,
                                    nowMillis = nowMillis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (content != null && content.showSources) {
        SourcesDialog(onDismiss = { onShowSources(false) })
    }
}

@Composable
private fun MainContent(
    state: HomeUiState.Content,
    onSelectLocation: (String) -> Unit,
    onRefresh: () -> Unit,
    onShowNews: (Boolean) -> Unit,
    onShowSources: (Boolean) -> Unit,
    onShowCrisis: (Boolean) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    nowMillis: Long,
) {
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HudHeader(state = state, onShowSources = { onShowSources(true) })
            StationTabs(
                locations = state.snapshot.locations,
                selectedId = state.selectedLocationId,
                onSelect = onSelectLocation,
            )
            CrisisQuickRow(
                alerts = state.snapshot.crisis?.officialAlerts,
                onShowCrisis = { onShowCrisis(true) },
            )
            val location = state.snapshot.locations.firstOrNull { it.id == state.selectedLocationId }
                ?: state.snapshot.locations.firstOrNull()
            if (location == null) {
                HudPanel(label = "SYS//RÍO", index = "01", accent = ModoAlertaColors.Orange) {
                    Text("SIN DATO", style = MaterialTheme.typography.titleLarge, color = ModoAlertaColors.InkMuted)
                }
            } else {
                RiverHeroPanel(
                    location = location,
                    generatedAt = state.snapshot.generatedAt,
                    crisis = state.snapshot.crisis,
                    nowMillis = nowMillis,
                    onOpenExternalUrl = onOpenExternalUrl,
                )
                WeatherPanel(location.weather, nowMillis)
            }
            BasinRainPanel(
                info = state.snapshot.crisis?.basinRain,
                detailed = false,
            )
            NewsPanel(
                items = state.snapshot.news?.items.orEmpty(),
                nowMillis = nowMillis,
                onShowNews = onShowNews,
                onOpenUrl = onOpenUrl,
            )
            StatusBanner(state = state, onRefresh = onRefresh)
            SourceFooter()
        }
    }
}

@Composable
private fun HudHeader(state: HomeUiState.Content, onShowSources: () -> Unit) {
    val chipState = dataChipState(state.origin, state.ageMillis, state.isRefreshing)
    val chipColor = when (chipState) {
        DataChipState.LIVE, DataChipState.SYNC -> ModoAlertaColors.Cyan
        DataChipState.STALE -> ModoAlertaColors.Yellow
        DataChipState.CACHE -> ModoAlertaColors.InkMuted
        DataChipState.BUNDLED -> ModoAlertaColors.Orange
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MODO ALERTA",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ModoAlertaColors.Ink,
                    letterSpacing = 1.sp,
                )
                Text(
                    text = "MONITOR FLUVIAL // PY",
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                )
            }
            HudButton(
                text = "Fuentes",
                onClick = onShowSources,
                accent = ModoAlertaColors.Outline,
            )
        }
        Row(
            modifier = Modifier
                .border(1.dp, chipColor, HudButtonShape)
                .background(ModoAlertaColors.BgPanel)
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .semantics { contentDescription = "Estado de datos ${dataChipLabel(chipState)}" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(chipColor),
            )
            Text(
                text = dataChipLabel(chipState),
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.Ink,
            )
        }
    }
}

@Composable
private fun StationTabs(
    locations: List<LocationSnapshot>,
    selectedId: String,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        locations.forEach { location ->
            val selected = location.id == selectedId
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(HudButtonShape)
                    .background(if (selected) ModoAlertaColors.BgPanelRaised else ModoAlertaColors.BgPanel)
                    .border(
                        width = 1.dp,
                        color = if (selected) ModoAlertaColors.Orange else ModoAlertaColors.Outline,
                        shape = HudButtonShape,
                    )
                    .clickable { onSelect(location.id) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .semantics {
                        contentDescription = if (selected) {
                            "Ubicación ${location.name}, seleccionada"
                        } else {
                            "Ubicación ${location.name}"
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(ModoAlertaColors.Orange),
                    )
                }
                Text(
                    text = location.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) ModoAlertaColors.Ink else ModoAlertaColors.InkMuted,
                )
            }
        }
    }
}

private fun riverDisplayName(location: LocationSnapshot): String =
    location.riverName?.takeIf { it.isNotBlank() } ?: when (location.id) {
        "encarnacion", "ciudad_del_este" -> "Río Paraná"
        else -> "Río Paraguay"
    }

private fun lagSuffix(observedAt: String?, generatedAt: String?): String {
    val observed = observedAt?.let { raw -> runCatching { LocalDate.parse(raw) }.getOrNull() } ?: return ""
    val generated = generatedAt?.let { raw ->
        runCatching { OffsetDateTime.parse(raw).toLocalDate() }.getOrNull()
    } ?: return ""
    val days = ChronoUnit.DAYS.between(observed, generated).toInt()
    return when {
        days <= 0 -> ""
        days == 1 -> " · 1 DÍA DE REZAGO"
        else -> " · $days DÍAS DE REZAGO"
    }
}

@Composable
private fun RiverHeroPanel(
    location: LocationSnapshot,
    generatedAt: String?,
    crisis: CrisisInfo?,
    nowMillis: Long,
    onOpenExternalUrl: (String) -> Unit,
) {
    val river = location.river
    val level = river?.level
    val trend = river?.trend
    val warning = level?.status == "critico" || level?.status == "desastre"
    val withoutOfficialStatus = level != null && level.source != "SIAGUAPY"
    HudPanel(
        label = "SYS//RÍO",
        index = "01",
        accent = ModoAlertaColors.Orange,
        warningStripe = warning,
    ) {
        Text(
            text = riverDisplayName(location).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        Text(
            text = (river?.station ?: location.name).uppercase(),
            style = MaterialTheme.typography.titleLarge,
            color = ModoAlertaColors.Ink,
        )
        StatusChip(
            status = level?.status,
            label = if (withoutOfficialStatus) "Sin clasificación de alerta" else null,
        )
        if (river == null) {
            Text(
                text = "SIN DATO",
                style = MaterialTheme.typography.titleLarge,
                color = ModoAlertaColors.InkMuted,
            )
        } else {
            Text(
                text = formatLevel(level?.valueM),
                style = MaterialTheme.typography.displayLarge,
                color = ModoAlertaColors.Ink,
            )
            Text(
                text = "${trendArrow(trend?.changeCm)} ${formatTrend(trend?.changeCm)} / 24 H",
                style = MaterialTheme.typography.titleLarge,
                color = ModoAlertaColors.Ink,
            )
            OfficialForecastPanel(
                forecast = crisis?.forecast,
                locationId = location.id,
                nowMillis = nowMillis,
                onOpenUrl = onOpenExternalUrl,
            )
            ThresholdsBlock(
                levelM = level?.valueM,
                thresholds = river.thresholds,
                officialStation = location.id in setOf("asuncion", "concepcion", "villeta", "pilar"),
            )
            RiverMilestoneChart(river = river)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "NIVEL: ${level?.source?.uppercase() ?: "SIN DATO"} · ${formatDate(level?.observedAt)}" +
                        lagSuffix(level?.observedAt, generatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                )
                Text(
                    text = "TENDENCIA: ${trend?.source?.uppercase() ?: "SIN DATO"} · ${formatDate(trend?.observedAt)}" +
                        lagSuffix(trend?.observedAt, generatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                )
                if (withoutOfficialStatus) {
                    Text(
                        text = "Nivel y tendencia oficiales: DMH/SEN.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ModoAlertaColors.InkMuted,
                    )
                    Text(
                        text = "SIAGUAPY no publica clasificación de alerta para el ${riverDisplayName(location)}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ModoAlertaColors.InkMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThresholdsBlock(
    levelM: Double?,
    thresholds: RiverThresholds?,
    officialStation: Boolean,
) {
    if (thresholds == null) {
        Text(
            text = if (officialStation) {
                "Sin dato de umbrales oficiales (SIAGUAPY)."
            } else {
                "Sin umbrales oficiales publicados para esta estación."
            },
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        return
    }
    val rows = listOf(
        "ALERTA" to thresholds.alertaM,
        "CRÍTICO" to thresholds.criticoM,
        "DESASTRE" to thresholds.desastreM,
    )
    val currentBand = when {
        levelM == null -> null
        thresholds.desastreM != null && levelM >= thresholds.desastreM -> "DESASTRE"
        thresholds.criticoM != null && levelM >= thresholds.criticoM -> "CRÍTICO"
        thresholds.alertaM != null && levelM >= thresholds.alertaM -> "ALERTA"
        else -> "NORMAL"
    }
    val stacked = LocalDensity.current.fontScale > 1.3f
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "UMBRALES OFICIALES (SIAGUAPY)",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        if (currentBand != null) {
            Text(
                text = "BANDA ACTUAL: $currentBand",
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.Ink,
            )
        }
        if (stacked) {
            rows.forEach { (name, value) ->
                ThresholdTile(
                    name = name,
                    value = value,
                    levelM = levelM,
                    active = name == currentBand,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rows.forEach { (name, value) ->
                    ThresholdTile(
                        name = name,
                        value = value,
                        levelM = levelM,
                        active = name == currentBand,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThresholdTile(
    name: String,
    value: Double?,
    levelM: Double?,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(HudButtonShape)
            .background(if (active) ModoAlertaColors.BgPanelRaised else Color.Transparent)
            .border(
                1.dp,
                if (active) ModoAlertaColors.Orange else ModoAlertaColors.Outline.copy(alpha = 0.6f),
                HudButtonShape,
            )
            .padding(horizontal = 7.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) ModoAlertaColors.Ink else ModoAlertaColors.InkMuted,
        )
        Text(
            text = formatLevel(value),
            style = MaterialTheme.typography.titleSmall,
            color = ModoAlertaColors.Ink,
        )
        Text(
            text = thresholdRelation(levelM, value),
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
    }
}

@Composable
private fun CrisisQuickRow(
    alerts: OfficialAlertsInfo?,
    onShowCrisis: () -> Unit,
) {
    val aviso = alerts?.dmhAviso
    val summaryDescription = when {
        alerts == null -> "Sin alertas oficiales cargadas · consultá DMH y SEN/SATSEN."
        aviso != null -> listOf(
            "Aviso DMH vigente",
            formatDateFull(aviso.fecha),
            aviso.fenomeno.orEmpty(),
        ).filter { it.isNotBlank() }.joinToString(" · ")

        else -> "Sin aviso DMH vigente · consultado ${formatDateTime(alerts.fetchedAt)}"
    }
    val accessibilityDescription =
        "Abrir alerta y centro de crisis. Alertas · albergues · guía · rutas. $summaryDescription"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised.copy(alpha = 0.55f))
            .border(1.dp, ModoAlertaColors.Yellow, HudButtonShape)
            .clickable(onClick = onShowCrisis)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .semantics { contentDescription = accessibilityDescription },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(28.dp)
                .background(ModoAlertaColors.Yellow),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "ALERTA Y CENTRO DE CRISIS",
                style = MaterialTheme.typography.titleSmall,
                color = ModoAlertaColors.Ink,
            )
            Text(
                text = "Alertas · albergues · guía · rutas",
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.InkMuted,
            )
            when {
                alerts == null -> Text(
                    text = "Sin alertas oficiales cargadas · consultá DMH y SEN/SATSEN.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                    modifier = Modifier.padding(top = 4.dp),
                )

                aviso != null -> Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .size(7.dp)
                            .background(ModoAlertaColors.Yellow),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "AVISO DMH VIGENTE · ${formatDateFull(aviso.fecha)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ModoAlertaColors.Ink,
                        )
                        Text(
                            text = aviso.fenomeno.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ModoAlertaColors.Ink,
                        )
                    }
                }

                else -> Text(
                    text = "Sin aviso DMH vigente · consultado ${formatDateTime(alerts.fetchedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        Text(
            text = "ABRIR",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.Ink,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun WeatherPanel(weather: WeatherInfo?, nowMillis: Long) {
    HudPanel(label = "CLIMA//OPEN-METEO", index = "02", accent = ModoAlertaColors.Cyan) {
        if (weather == null) {
            Text(
                text = "SIN DATO",
                style = MaterialTheme.typography.titleLarge,
                color = ModoAlertaColors.InkMuted,
            )
            return@HudPanel
        }
        val stacked = LocalDensity.current.fontScale > 1.3f
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = formatTemp(weather.temperatureC),
                    style = MaterialTheme.typography.displayMedium,
                    color = ModoAlertaColors.Ink,
                )
                WeatherConditionBlock(weather)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = formatTemp(weather.temperatureC),
                    style = MaterialTheme.typography.displayMedium,
                    color = ModoAlertaColors.Ink,
                )
                WeatherConditionBlock(
                    weather = weather,
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 6.dp),
                )
            }
        }
        if (isForecastExpired(weather, nowMillis)) {
            Text(
                text = "PRONÓSTICO VENCIDO",
                style = MaterialTheme.typography.labelLarge,
                color = ModoAlertaColors.Ink,
            )
        }
        val humidity = weather.relativeHumidityPct
        val cloudCover = weather.cloudCoverPct
        val probability3h = rainProbabilityNext3h(weather, nowMillis)
        val probability24h = rainProbabilityNext24h(weather, nowMillis)
        ResponsivePair(
            stacked = stacked,
            first = { modifier ->
                BarMetric(
                    label = "HUMEDAD",
                    value = formatPercent(humidity),
                    fraction = (humidity ?: 0.0) / 100.0,
                    modifier = modifier,
                )
            },
            second = { modifier ->
                BarMetric(
                    label = "NUBOSIDAD",
                    value = formatPercent(cloudCover),
                    fraction = (cloudCover ?: 0.0) / 100.0,
                    modifier = modifier,
                )
            },
        )
        ResponsivePair(
            stacked = stacked,
            first = { modifier ->
                BarMetric(
                    label = "PROB. LLUVIA 3H",
                    value = formatPercent(probability3h),
                    fraction = (probability3h ?: 0.0) / 100.0,
                    modifier = modifier,
                )
            },
            second = { modifier ->
                BarMetric(
                    label = "PROB. LLUVIA 24H",
                    value = formatPercent(probability24h),
                    fraction = (probability24h ?: 0.0) / 100.0,
                    modifier = modifier,
                )
            },
        )
        val rain3 = rainNext3h(weather, nowMillis)
        val rain24 = rainNext24h(weather, nowMillis)
        ResponsivePair(
            stacked = stacked,
            first = { modifier ->
                BarMetric(
                    label = "LLUVIA 3 H",
                    value = formatMm(rain3),
                    fraction = (rain3 ?: 0.0) / 50.0,
                    modifier = modifier,
                )
            },
            second = { modifier ->
                BarMetric(
                    label = "LLUVIA 24 H",
                    value = formatMm(rain24),
                    fraction = (rain24 ?: 0.0) / 80.0,
                    modifier = modifier,
                )
            },
        )
        ResponsivePair(
            stacked = stacked,
            first = { modifier ->
                MetricCell(
                    label = "MÁX",
                    value = formatTemp(tempMax24h(weather, nowMillis)),
                    modifier = modifier,
                )
            },
            second = { modifier ->
                MetricCell(
                    label = "MÍN",
                    value = formatTemp(tempMin24h(weather, nowMillis)),
                    modifier = modifier,
                )
            },
        )
        ResponsivePair(
            stacked = stacked,
            first = { modifier ->
                MetricCell(
                    label = "SENSACIÓN",
                    value = formatTemp(weather.apparentTemperatureC),
                    modifier = modifier,
                )
            },
            second = { modifier ->
                MetricCell(
                    label = "VIENTO",
                    value = formatWind(weather.windSpeedKmh),
                    modifier = modifier,
                )
            },
        )
        Text(
            text = "MODELADO ${formatDateTime(weather.modeledAt)} · OPEN-METEO",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
    }
}

@Composable
private fun WeatherConditionBlock(weather: WeatherInfo, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = weatherConditionLabel(weather).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = ModoAlertaColors.InkMuted,
        )
        rainNowLabel(weather)?.let { label ->
            val raining = (weather.precipitationMm ?: 0.0) > 0.05
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(if (raining) ModoAlertaColors.Cyan else ModoAlertaColors.InkMuted),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.Ink,
                )
            }
        }
    }
}

@Composable
private fun ResponsivePair(
    stacked: Boolean,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    if (stacked) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            first(Modifier.fillMaxWidth())
            second(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            first(Modifier.weight(1f))
            second(Modifier.weight(1f))
        }
    }
}

@Composable
private fun BarMetric(
    label: String,
    value: String,
    fraction: Double,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.InkMuted,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = ModoAlertaColors.Ink,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(ModoAlertaColors.BgPanelRaised),
        ) {
            val fractionFloat = fraction.coerceIn(0.0, 1.0).toFloat()
            if (fractionFloat > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fractionFloat)
                        .height(4.dp)
                        .background(ModoAlertaColors.Cyan),
                )
            }
        }
    }
}

@Composable
private fun MetricCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = ModoAlertaColors.Ink,
        )
    }
}

@Composable
private fun NewsPanel(
    items: List<NewsItem>,
    nowMillis: Long,
    onShowNews: (Boolean) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    HudPanel(label = "CRISIS//FEED", index = "03", accent = ModoAlertaColors.Yellow) {
        Text(
            text = "TITULARES DE LA CRISIS",
            style = MaterialTheme.typography.titleLarge,
            color = ModoAlertaColors.Ink,
        )
        if (items.isEmpty()) {
            Text(
                text = "SIN TITULARES",
                style = MaterialTheme.typography.labelMedium,
                color = ModoAlertaColors.InkMuted,
            )
        } else {
            items.take(3).forEach { item ->
                NewsItemRow(item = item, nowMillis = nowMillis, onOpenUrl = onOpenUrl)
            }
            if (items.size > 3) {
                HudButton(
                    text = "Abrir feed",
                    onClick = { onShowNews(true) },
                    accent = ModoAlertaColors.Yellow,
                )
            }
        }
    }
}

@Composable
private fun StatusBanner(
    state: HomeUiState.Content,
    onRefresh: () -> Unit,
) {
    val ageText = formatAge(state.ageMillis)
    val freshRemote = state.origin == SnapshotOrigin.REMOTE &&
        state.ageMillis != null && state.ageMillis <= STALE_SNAPSHOT_MS
    val bannerText = when (state.origin) {
        SnapshotOrigin.REMOTE -> if (state.ageMillis != null && state.ageMillis > STALE_SNAPSHOT_MS) {
            "Datos desactualizados · $ageText"
        } else if (ageText == "recién") {
            "Actualizado recién"
        } else {
            "Actualizado $ageText"
        }
        SnapshotOrigin.CACHE -> "Datos guardados · $ageText"
        SnapshotOrigin.BUNDLED -> "Datos de respaldo · generado el ${formatDateTime(state.snapshot.generatedAt)}"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanel.copy(alpha = 0.92f))
            .border(1.dp, ModoAlertaColors.Outline, HudButtonShape)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(28.dp)
                .background(if (freshRemote) ModoAlertaColors.Cyan else ModoAlertaColors.Yellow),
        )
        Text(
            text = bannerText,
            style = MaterialTheme.typography.bodySmall,
            color = ModoAlertaColors.Ink,
            modifier = Modifier.weight(1f),
        )
        HudButton(
            text = "Actualizar",
            onClick = onRefresh,
            accent = ModoAlertaColors.Outline,
        )
    }
}

@Composable
private fun SourceFooter() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "FUENTES: SIAGUAPY · DMH · SEN · OPEN-METEO · MEDIOS",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        Text(
            text = "NO ES ALERTA OFICIAL · DMH/SEN",
            style = MaterialTheme.typography.labelLarge,
            color = ModoAlertaColors.Ink,
        )
    }
}

@Composable
private fun SourcesDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ModoAlertaColors.BgPanel,
        shape = HudPanelShape,
        title = {
            Text(
                text = "FUENTES Y AVISOS",
                color = ModoAlertaColors.Ink,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Río: SIAGUAPY (MADES), DMH/DINAC y SEN. Clima: Open-Meteo (CC BY 4.0, uso no comercial). Medios: ABC Color, La Nación, NPY, La Tribuna y HOY.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ModoAlertaColors.InkMuted,
                )
                Text(
                    text = "Titulares: solo título, extracto corto y link; sin resumen generado por IA.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ModoAlertaColors.InkMuted,
                )
                Text(
                    text = "No es una alerta oficial. Para avisos oficiales consultá DMH y SEN.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ModoAlertaColors.Ink,
                )
                Text(
                    text = "DMH: https://www.meteorologia.gov.py · SEN: https://sen.gov.py",
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                )
            }
        },
        confirmButton = {
            HudButton(
                text = "Cerrar",
                onClick = onDismiss,
                accent = ModoAlertaColors.Outline,
            )
        },
    )
}

@Composable
private fun LoadingContent() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .semantics { contentDescription = "Inicializando snapshot" },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "INICIALIZANDO SNAPSHOT…",
                style = MaterialTheme.typography.labelMedium,
                color = ModoAlertaColors.Ink,
            )
            Box(
                modifier = Modifier
                    .width(80.dp)
                    .height(2.dp)
                    .background(ModoAlertaColors.Cyan),
            )
        }
    }
}

@Composable
private fun ErrorContent(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "SIN ENLACE",
                style = MaterialTheme.typography.headlineSmall,
                color = ModoAlertaColors.Ink,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = ModoAlertaColors.InkMuted,
                textAlign = TextAlign.Center,
            )
            HudButton(
                text = "Reintentar",
                onClick = onRetry,
                accent = ModoAlertaColors.Orange,
            )
        }
    }
}
