@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.modoalerta.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.modoalerta.app.data.LocationSnapshot
import com.modoalerta.app.data.NewsItem
import com.modoalerta.app.data.SnapshotOrigin
import com.modoalerta.app.data.WeatherInfo
import com.modoalerta.app.ui.theme.ModoAlertaColors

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
) {
    val content = state as? HomeUiState.Content
    BackHandler(enabled = content != null && (content.showNews || content.showSources)) {
        if (content == null) return@BackHandler
        when {
            content.showSources -> onShowSources(false)
            content.showNews -> onShowNews(false)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ModoAlertaColors.BgDeep,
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
                is HomeUiState.Content -> if (state.showNews) {
                    NewsListContent(
                        state = state,
                        onShowNews = onShowNews,
                        onOpenUrl = onOpenUrl,
                        nowMillis = nowMillis,
                    )
                } else {
                    MainContent(
                        state = state,
                        onSelectLocation = onSelectLocation,
                        onRefresh = onRefresh,
                        onShowNews = onShowNews,
                        onShowSources = onShowSources,
                        onOpenUrl = onOpenUrl,
                        nowMillis = nowMillis,
                    )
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
    onOpenUrl: (String) -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Header(onShowSources = { onShowSources(true) })
            StationSelector(
                locations = state.snapshot.locations,
                selectedId = state.selectedLocationId,
                onSelect = onSelectLocation,
            )
            PixelScenePlaceholder()
            val location = state.snapshot.locations.firstOrNull { it.id == state.selectedLocationId }
                ?: state.snapshot.locations.firstOrNull()
            if (location == null) {
                SectionCard(title = "RÍO") {
                    Text("Sin dato", color = ModoAlertaColors.Ink)
                }
            } else {
                RiverCard(location)
                WeatherCard(location.weather, nowMillis)
            }
            NewsCard(
                items = state.snapshot.news?.items.orEmpty(),
                nowMillis = nowMillis,
                onShowNews = onShowNews,
                onOpenUrl = onOpenUrl,
            )
            StatusBanner(state = state, nowMillis = nowMillis, onRefresh = onRefresh)
            SourceFooter()
        }
    }
}

@Composable
private fun Header(onShowSources: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "MODO ALERTA",
            style = MaterialTheme.typography.headlineMedium,
            color = ModoAlertaColors.Ink,
        )
        OutlinedButton(
            onClick = onShowSources,
            modifier = Modifier.heightIn(min = 48.dp),
            border = BorderStroke(2.dp, ModoAlertaColors.WaterLight),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ModoAlertaColors.Ink),
        ) {
            Text("Fuentes", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun StationSelector(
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
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .border(
                        width = 2.dp,
                        color = if (selected) ModoAlertaColors.Sun else ModoAlertaColors.InkMuted,
                    )
                    .background(if (selected) ModoAlertaColors.BgPanelAlt else ModoAlertaColors.BgPanel)
                    .clickable { onSelect(location.id) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .semantics {
                        contentDescription = if (selected) {
                            "Ubicación ${location.name}, seleccionada"
                        } else {
                            "Ubicación ${location.name}"
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = location.name,
                    color = ModoAlertaColors.Ink,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun PixelScenePlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .border(2.dp, ModoAlertaColors.WaterLight)
            .background(ModoAlertaColors.WaterDark)
            .semantics { contentDescription = "Escena pixel del río con Capi" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Escena pixel · Capi",
            color = ModoAlertaColors.Ink,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ModoAlertaColors.BgPanel)
            .border(2.dp, ModoAlertaColors.InkMuted)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = ModoAlertaColors.InkMuted,
        )
        content()
    }
}

@Composable
private fun RiverCard(location: LocationSnapshot) {
    val river = location.river
    val level = river?.level
    val trend = river?.trend
    SectionCard(title = "RÍO · ${river?.station ?: location.name}") {
        if (river == null) {
            Text("Sin dato", color = ModoAlertaColors.Ink)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatLevel(level?.valueM),
                    style = MaterialTheme.typography.displayLarge,
                    color = ModoAlertaColors.Ink,
                )
                Spacer(Modifier.width(12.dp))
                StatusChip(level?.status)
            }
            Text(
                text = "${trendArrow(trend?.changeCm)} ${formatTrend(trend?.changeCm)}",
                style = MaterialTheme.typography.titleLarge,
                color = ModoAlertaColors.Ink,
            )
            Text(
                text = "Nivel/estado: ${level?.source ?: "Sin dato"} · ${formatDate(level?.observedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.InkMuted,
            )
            Text(
                text = "Tendencia: ${trend?.source ?: "Sin dato"} · ${formatTrend(trend?.changeCm)} · ${formatDate(trend?.observedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.InkMuted,
            )
            if (level != null && level.source != "SIAGUAPY") {
                Text(
                    text = "Estado oficial de 4 niveles no publicado para esta estación",
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                )
            }
        }
    }
}

@Composable
private fun WeatherCard(weather: WeatherInfo?, nowMillis: Long) {
    SectionCard(title = "CLIMA") {
        if (weather == null) {
            Text("Sin dato", color = ModoAlertaColors.Ink)
            return@SectionCard
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatTemp(weather.temperatureC),
                style = MaterialTheme.typography.headlineMedium,
                color = ModoAlertaColors.Ink,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = conditionLabel(weather.condition),
                style = MaterialTheme.typography.bodyLarge,
                color = ModoAlertaColors.InkMuted,
            )
        }
        if (isForecastExpired(weather, nowMillis)) {
            Text(
                text = "Pronóstico vencido",
                style = MaterialTheme.typography.labelLarge,
                color = ModoAlertaColors.Ink,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = "Lluvia 3 h: ${formatMm(rainNext3h(weather, nowMillis))} · 24 h: ${formatMm(rainNext24h(weather, nowMillis))}",
            style = MaterialTheme.typography.bodyMedium,
            color = ModoAlertaColors.Ink,
        )
        Text(
            text = "Máx: ${formatTemp(tempMax24h(weather, nowMillis))} · Mín: ${formatTemp(tempMin24h(weather, nowMillis))}",
            style = MaterialTheme.typography.bodyMedium,
            color = ModoAlertaColors.Ink,
        )
        Text(
            text = "Open-Meteo · ${formatDateTime(weather.modeledAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
    }
}

@Composable
private fun StatusChip(status: String?) {
    val color = when (status) {
        "normal" -> ModoAlertaColors.Mint
        "alerta" -> ModoAlertaColors.AlertYellow
        "critico" -> ModoAlertaColors.AlertOrange
        "desastre" -> ModoAlertaColors.AlertRed
        else -> ModoAlertaColors.InkMuted
    }
    Row(
        modifier = Modifier
            .border(2.dp, color)
            .background(ModoAlertaColors.BgPanel)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color)
                .semantics { contentDescription = "Indicador de estado ${statusLabel(status)}" },
        )
        Text(
            text = statusLabel(status),
            style = MaterialTheme.typography.labelLarge,
            color = ModoAlertaColors.Ink,
        )
    }
}

@Composable
private fun NewsCard(
    items: List<NewsItem>,
    nowMillis: Long,
    onShowNews: (Boolean) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    SectionCard(title = "TITULARES DE LA CRISIS") {
        if (items.isEmpty()) {
            Text(
                text = "Sin noticias por ahora",
                style = MaterialTheme.typography.bodyMedium,
                color = ModoAlertaColors.Ink,
            )
        } else {
            items.take(3).forEach { item ->
                NewsRow(item = item, nowMillis = nowMillis, onOpenUrl = onOpenUrl)
            }
            if (items.size > 3) {
                OutlinedButton(
                    onClick = { onShowNews(true) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    border = BorderStroke(2.dp, ModoAlertaColors.Sun),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ModoAlertaColors.Ink),
                ) {
                    Text("Ver más", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun NewsRow(
    item: NewsItem,
    nowMillis: Long,
    onOpenUrl: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = item.url != null) { item.url?.let(onOpenUrl) }
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyLarge,
            color = ModoAlertaColors.Ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${item.source ?: "Sin dato"} · ${formatRelativeTime(item.publishedAt, nowMillis)}",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
    }
}

@Composable
private fun NewsListContent(
    state: HomeUiState.Content,
    onShowNews: (Boolean) -> Unit,
    onOpenUrl: (String) -> Unit,
    nowMillis: Long,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "TITULARES DE LA CRISIS",
                style = MaterialTheme.typography.titleLarge,
                color = ModoAlertaColors.Ink,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = { onShowNews(false) },
                modifier = Modifier.heightIn(min = 48.dp),
                border = BorderStroke(2.dp, ModoAlertaColors.WaterLight),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ModoAlertaColors.Ink),
            ) {
                Text("Volver", style = MaterialTheme.typography.labelLarge)
            }
        }
        val items = state.snapshot.news?.items.orEmpty()
        if (items.isEmpty()) {
            Text(
                text = "Sin noticias por ahora",
                style = MaterialTheme.typography.bodyLarge,
                color = ModoAlertaColors.Ink,
            )
        } else {
            items.forEach { item ->
                NewsRow(item = item, nowMillis = nowMillis, onOpenUrl = onOpenUrl)
            }
        }
        Text(
            text = "Sin resumen generado por IA. Titulares y extractos de medios locales con link a la nota original.",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
    }
}

@Composable
private fun StatusBanner(
    state: HomeUiState.Content,
    nowMillis: Long,
    onRefresh: () -> Unit,
) {
    val ageText = formatAge(state.ageMillis)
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
            .background(ModoAlertaColors.BgPanel)
            .border(2.dp, ModoAlertaColors.Sun)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = bannerText,
            style = MaterialTheme.typography.bodyMedium,
            color = ModoAlertaColors.Ink,
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(
            onClick = onRefresh,
            modifier = Modifier.heightIn(min = 48.dp),
            border = BorderStroke(2.dp, ModoAlertaColors.WaterLight),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ModoAlertaColors.Ink),
        ) {
            Text("Actualizar", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun SourceFooter() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Fuentes: SIAGUAPY · DMH · SEN · Open-Meteo · medios",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        Text(
            text = "No es alerta oficial · DMH/SEN",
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
        title = {
            Text(
                text = "Fuentes y avisos",
                color = ModoAlertaColors.Ink,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Río: SIAGUAPY (MADES), DMH/DINAC y SEN. Clima: Open-Meteo (CC BY 4.0, uso no comercial). Medios: ABC Color, La Nación, NPY y La Tribuna.",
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
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text("Cerrar", color = ModoAlertaColors.Ink)
            }
        },
    )
}

@Composable
private fun LoadingContent() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .semantics { contentDescription = "Cargando datos" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Cargando…",
            style = MaterialTheme.typography.labelLarge,
            color = ModoAlertaColors.Ink,
        )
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
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = ModoAlertaColors.Ink,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onRetry,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ModoAlertaColors.Sun,
                    contentColor = ModoAlertaColors.BgDeep,
                ),
            ) {
                Text("Reintentar", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
