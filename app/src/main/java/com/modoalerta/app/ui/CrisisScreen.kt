@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.modoalerta.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.modoalerta.app.data.BasinRainInfo
import com.modoalerta.app.data.DmhAviso
import com.modoalerta.app.data.EmergencyContact
import com.modoalerta.app.data.EmergencyContactsInfo
import com.modoalerta.app.data.ForecastInfo
import com.modoalerta.app.data.GuidanceInfo
import com.modoalerta.app.data.GuidanceItem
import com.modoalerta.app.data.OfficialAlertsInfo
import com.modoalerta.app.data.RoadEvent
import com.modoalerta.app.data.RoadsServicesInfo
import com.modoalerta.app.data.ShelterItem
import com.modoalerta.app.data.ShelterReference
import com.modoalerta.app.data.SheltersInfo
import com.modoalerta.app.ui.components.HudButton
import com.modoalerta.app.ui.components.HudButtonShape
import com.modoalerta.app.ui.components.HudPanel
import com.modoalerta.app.ui.theme.ModoAlertaColors
import com.modoalerta.app.util.Dialer
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime

private enum class CrisisTab(val label: String) {
    SHELTERS("ALBERGUES"),
    GUIDE("QUÉ HACER"),
    ROUTES("RUTAS"),
    ALERTS("ALERTAS"),
    RAIN("LLUVIA"),
    CONTACTS("TELÉFONOS"),
}

@Composable
fun EmergencyStrip(
    onDial: (String) -> Unit,
    modifier: Modifier = Modifier,
    compactRoles: Boolean = LocalDensity.current.fontScale > 1.4f,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        EmergencyButton(
            code = "911",
            role = "Policía",
            description = "Llamar al 911, Policía Nacional",
            onClick = { onDial("911") },
            modifier = Modifier.weight(1f),
            compactRole = compactRoles,
        )
        EmergencyButton(
            code = "132",
            role = "Bomberos",
            description = "Llamar al 132, Bomberos Voluntarios",
            onClick = { onDial("132") },
            modifier = Modifier.weight(1f),
            compactRole = compactRoles,
        )
        EmergencyButton(
            code = "141",
            role = "Ambulancia",
            description = "Llamar al 141, SEME Ambulancias",
            onClick = { onDial("141") },
            modifier = Modifier.weight(1f),
            compactRole = compactRoles,
        )
    }
}

@Composable
private fun EmergencyButton(
    code: String,
    role: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compactRole: Boolean,
) {
    val displayRole = if (compactRole) {
        when (code) {
            "911" -> "Pol."
            "132" -> "Bomb."
            "141" -> "Amb."
            else -> role
        }
    } else {
        role
    }
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised)
            .border(1.dp, ModoAlertaColors.Orange, HudButtonShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = code,
            style = MaterialTheme.typography.titleLarge,
            color = ModoAlertaColors.Ink,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = displayRole.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun CrisisHubScreen(
    state: HomeUiState.Content,
    nowMillis: Long,
    onBack: () -> Unit,
    onDial: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val crisis = state.snapshot.crisis
    val location = state.snapshot.locations.firstOrNull { it.id == state.selectedLocationId }
        ?: state.snapshot.locations.firstOrNull()
    var tabName by rememberSaveable { mutableStateOf(CrisisTab.SHELTERS.name) }
    val selectedTab = CrisisTab.entries.firstOrNull { it.name == tabName } ?: CrisisTab.SHELTERS
    val hasActiveAlert = crisis?.officialAlerts?.dmhAviso != null

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "CENTRO DE CRISIS",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ModoAlertaColors.Ink,
                    modifier = Modifier.weight(1f),
                )
                HudButton(text = "Volver", onClick = onBack, accent = ModoAlertaColors.Outline)
            }
            CrisisTabBar(
                selected = selectedTab,
                hasActiveAlert = hasActiveAlert,
                onSelect = { tabName = it.name },
            )
        }

        val scroll = rememberScrollState()
        LaunchedEffect(selectedTab) { scroll.scrollTo(0) }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ForecastCompactRow(
                forecast = crisis?.forecast,
                locationId = location?.id,
                nowMillis = nowMillis,
                onOpenUrl = onOpenUrl,
            )
            when (selectedTab) {
                CrisisTab.SHELTERS -> SheltersTab(
                    shelters = crisis?.shelters,
                    locationId = location?.id,
                    locationName = location?.name,
                    nowMillis = nowMillis,
                    onOpenUrl = onOpenUrl,
                )
                CrisisTab.GUIDE -> GuideTab(guidance = crisis?.guidance)
                CrisisTab.ROUTES -> RoutesTab(
                    section = crisis?.roadsServices,
                    nowMillis = nowMillis,
                    onOpenUrl = onOpenUrl,
                )
                CrisisTab.ALERTS -> AlertsTab(alerts = crisis?.officialAlerts, onOpenUrl = onOpenUrl)
                CrisisTab.RAIN -> RainTab(info = crisis?.basinRain, onOpenUrl = onOpenUrl)
                CrisisTab.CONTACTS -> ContactsTab(
                    contacts = crisis?.emergencyContacts,
                    locationId = location?.id,
                    locationName = location?.name,
                    onDial = onDial,
                    onOpenUrl = onOpenUrl,
                )
            }
        }
    }
}

@Composable
private fun ForecastCompactRow(
    forecast: ForecastInfo?,
    locationId: String?,
    nowMillis: Long,
    onOpenUrl: (String) -> Unit,
) {
    if (forecast == null) return
    val station = forecast.estaciones.firstOrNull { it.locationId == locationId }
    val expired = isOfficialForecastExpired(forecast, nowMillis)
    val url = forecast.fuenteUrl
    val compact = LocalDensity.current.fontScale > 1.4f
    when {
        station != null && !expired && url != null -> {
            val detail = forecastCompactDetail(forecast, station)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(HudButtonShape)
                    .background(ModoAlertaColors.BgPanelRaised.copy(alpha = 0.55f))
                    .border(1.dp, ModoAlertaColors.Outline, HudButtonShape)
                    .clickable { onOpenUrl(url) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .semantics { contentDescription = "Ver pronóstico oficial de DMH" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DMH · ${formatMeterRange(station.minM, station.maxM)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = ModoAlertaColors.Ink,
                    )
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = ModoAlertaColors.InkMuted,
                        maxLines = if (compact) 3 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "VER",
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.Ink,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        expired && url != null -> {
            CompactLinkRow(
                label = "Sin pronóstico DMH vigente · consultá DMH",
                url = url,
                onOpenUrl = onOpenUrl,
                trailing = "VER",
            )
        }
    }
}

private fun forecastCompactDetail(forecast: ForecastInfo, station: com.modoalerta.app.data.ForecastStation): String {
    val peak = formatPeakWindow(station.picoDesde, station.picoHasta)
    val uncertainty = formatUncertainty(station.incertidumbreM)
    val emitted = forecast.emitidoEn?.let { formatDate(it) }
    return listOfNotNull(
        peak?.let { "Pico $it" },
        uncertainty,
        emitted?.let { "emitido $it" },
    ).joinToString(" · ")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CrisisTabBar(
    selected: CrisisTab,
    hasActiveAlert: Boolean,
    onSelect: (CrisisTab) -> Unit,
) {
    val scrollable = LocalDensity.current.fontScale > 1.4f
    if (scrollable) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CrisisTab.entries.forEach { item ->
                CrisisTabChip(
                    item = item,
                    active = item == selected,
                    alertDot = item == CrisisTab.ALERTS && hasActiveAlert,
                    onClick = { onSelect(item) },
                )
            }
        }
    } else {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CrisisTab.entries.forEach { item ->
                CrisisTabChip(
                    item = item,
                    active = item == selected,
                    alertDot = item == CrisisTab.ALERTS && hasActiveAlert,
                    onClick = { onSelect(item) },
                )
            }
        }
    }
}

@Composable
private fun CrisisTabChip(
    item: CrisisTab,
    active: Boolean,
    alertDot: Boolean,
    onClick: () -> Unit,
) {
    val description = buildString {
        append("Sección ${item.label}")
        if (active) append(", seleccionada")
        if (alertDot) append(", aviso vigente")
    }
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(HudButtonShape)
            .background(if (active) ModoAlertaColors.BgPanelRaised else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (active) ModoAlertaColors.Orange else ModoAlertaColors.Outline,
                shape = HudButtonShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (active) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(ModoAlertaColors.Orange),
            )
        }
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) ModoAlertaColors.Ink else ModoAlertaColors.InkMuted,
            maxLines = 1,
            softWrap = false,
        )
        if (alertDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(ModoAlertaColors.Yellow)
                    .semantics { contentDescription = "Aviso vigente" },
            )
        }
    }
}

@Composable
private fun SheltersTab(
    shelters: SheltersInfo?,
    locationId: String?,
    locationName: String?,
    nowMillis: Long,
    onOpenUrl: (String) -> Unit,
) {
    val compact = LocalDensity.current.fontScale > 1.4f
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (shelters == null) {
            EmptyTabText("Sin directorio de refugios cargado. Consultá al COE o a la municipalidad.")
            return@Column
        }
        val expired = isShelterDirectoryExpired(shelters, nowMillis)
        if (locationId != null && locationId != "asuncion") {
            SectionLabel("TU CIUDAD · ${locationName?.uppercase().orEmpty()}")
            val ref = shelters.references.firstOrNull { it.cityId == locationId }
            if (ref != null) {
                ShelterRefCard(ref, onOpenUrl, prominent = true)
            } else {
                Text(
                    text = "Sin listado oficial verificado para esta ciudad. Consultá al COE o a la municipalidad.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ModoAlertaColors.InkMuted,
                )
            }
        }
        val asuncion = shelters.asuncion
        if (asuncion != null) {
            val count = formatCount(asuncion.items.size)
            SectionLabel("ASUNCIÓN")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = count,
                    style = MaterialTheme.typography.headlineMedium,
                    color = ModoAlertaColors.Ink,
                    fontWeight = FontWeight.Bold,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "refugios en la matriz oficial",
                        style = MaterialTheme.typography.labelMedium,
                        color = ModoAlertaColors.Ink,
                    )
                    Text(
                        text = shelterDateLine(
                            asuncion.sourceCutoff ?: shelters.sourceCutoff,
                            shelters.verifiedAt,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = ModoAlertaColors.InkMuted,
                    )
                }
            }
            if (expired) {
                Text(
                    text = "Listado vencido — no usar para decidir a dónde ir. Consultá la fuente oficial.",
                    style = MaterialTheme.typography.labelLarge,
                    color = ModoAlertaColors.Ink,
                )
            } else {
                Text(
                    text = "Sin dato oficial de ocupación. Confirmá con el COE antes de ir.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.Ink,
                )
                if (asuncion.items.isNotEmpty()) {
                    var query by remember { mutableStateOf("") }
                    var searchActive by remember { mutableStateOf(false) }
                    val searchBlockRequester = remember { BringIntoViewRequester() }
                    LaunchedEffect(searchActive, query) {
                        if (searchActive || query.isNotBlank()) {
                            searchBlockRequester.bringIntoView()
                        }
                    }
                    val filtered = remember(query, asuncion.items) {
                        filterShelters(asuncion.items, query)
                    }
                    var showAll by remember(query, asuncion.items.size) { mutableStateOf(false) }
                    val limit = if (compact) 5 else 6
                    val visible = if (showAll) filtered else filtered.take(limit)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(searchBlockRequester),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SearchBox(
                            query = query,
                            onQueryChange = { query = it },
                            onFocusChanged = { searchActive = it },
                        )
                        if (query.isNotBlank()) {
                            val resultsLabel = if (filtered.size == 1) "1 resultado" else "${filtered.size} resultados"
                            Text(
                                text = resultsLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = ModoAlertaColors.InkMuted,
                            )
                        }
                        if (filtered.isEmpty()) {
                            Text(
                                text = "Sin resultados. Probá con otro nombre o zona.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ModoAlertaColors.InkMuted,
                            )
                        }
                        visible.forEach { item -> ShelterRow(item, onOpenUrl) }
                        if (filtered.size > limit) {
                            HudButton(
                                text = if (showAll) "Ver menos" else "Ver todos (${filtered.size})",
                                onClick = { showAll = !showAll },
                                accent = ModoAlertaColors.Cyan,
                            )
                        }
                    }
                }
            }
            asuncion.sourceUrl?.let { sourceUrl ->
                CompactLinkRow(
                    label = "Abrir matriz oficial",
                    url = sourceUrl,
                    onOpenUrl = onOpenUrl,
                    trailing = "ABRIR",
                )
            }
        }
        val otherRefs = shelters.references.filter { it.cityId != locationId }
        if (otherRefs.isNotEmpty()) {
            var showRefs by remember(locationId) { mutableStateOf(false) }
            HudButton(
                text = if (showRefs) "Ocultar otras ciudades" else "Otras ciudades (${otherRefs.size})",
                onClick = { showRefs = !showRefs },
                accent = ModoAlertaColors.Outline,
            )
            if (showRefs) {
                otherRefs.forEach { reference -> ShelterRefCard(reference, onOpenUrl) }
            }
        }
        shelters.nationalContext?.let { ctx ->
            ctx.count?.let { count ->
                Text(
                    text = "${formatCount(count)} albergues en el país · ${ctx.source.orEmpty()} (${formatDate(ctx.date)}) · contexto, no directorio",
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                )
            }
        }
    }
}

private fun shelterDateLine(cutoff: String?, verified: String?): String = when {
    cutoff == null && verified == null -> "Sin fecha de corte"
    cutoff == verified -> "Corte y verificación: ${formatDateFull(cutoff)}"
    else -> "Corte ${formatDateFull(cutoff)} · Verificado ${formatDateFull(verified)}"
}

private fun normalizeSearch(raw: String): String {
    val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{M}+"), "").lowercase().trim()
}

private fun filterShelters(items: List<ShelterItem>, query: String): List<ShelterItem> {
    val needle = normalizeSearch(query)
    if (needle.isEmpty()) return items
    return items.filter { item ->
        listOfNotNull(item.nombre, item.grupo, item.zona)
            .any { normalizeSearch(it).contains(needle) }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun SearchBox(
    query: String,
    onQueryChange: (String) -> Unit,
    onFocusChanged: (Boolean) -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised.copy(alpha = 0.55f))
            .border(1.dp, ModoAlertaColors.Outline, HudButtonShape)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = ModoAlertaColors.Ink),
            cursorBrush = SolidColor(ModoAlertaColors.Cyan),
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp)
                .onFocusChanged { onFocusChanged(it.isFocused) }
                .semantics { contentDescription = "Buscar refugio o zona" },
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Buscar refugio o zona…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ModoAlertaColors.InkMuted,
                        )
                    }
                    innerTextField()
                }
            },
        )
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(HudButtonShape)
                    .clickable { onQueryChange("") }
                    .semantics { contentDescription = "Limpiar búsqueda" },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "X",
                    style = MaterialTheme.typography.labelMedium,
                    color = ModoAlertaColors.Ink,
                )
            }
        }
    }
}

@Composable
private fun ShelterRow(item: ShelterItem, onOpenUrl: (String) -> Unit) {
    val mapsUrl = item.mapsUrl
    val compact = LocalDensity.current.fontScale > 1.4f
    val rowModifier = if (mapsUrl != null) {
        Modifier
            .clickable { onOpenUrl(mapsUrl) }
            .semantics { contentDescription = "Abrir ubicación en Maps de ${item.nombre}" }
    } else {
        Modifier
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised.copy(alpha = 0.4f))
            .border(1.dp, ModoAlertaColors.Outline.copy(alpha = 0.7f), HudButtonShape)
            .then(rowModifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = item.nombre,
                style = MaterialTheme.typography.titleSmall,
                color = ModoAlertaColors.Ink,
                maxLines = if (compact) 3 else 2,
                overflow = TextOverflow.Ellipsis,
            )
            val zone = item.zona?.takeIf { it.isNotBlank() }
                ?: item.grupo?.takeIf { it.isNotBlank() }
                ?: "Zona sin dato"
            Text(
                text = zone,
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.InkMuted,
                maxLines = if (compact) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = buildList {
                item.capacidadFamilias?.let { add("Cap. ${formatCount(it)}") }
                item.familiasReportadas?.let { families ->
                    val date = item.familiasFecha?.let { " (${formatDate(it)})" }.orEmpty()
                    add("Fam. ${formatCount(families)}$date")
                }
            }.joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                    maxLines = if (compact) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (mapsUrl != null) {
            Text(
                text = "MAPA",
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.Ink,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun ShelterRefCard(reference: ShelterReference, onOpenUrl: (String) -> Unit, prominent: Boolean = false) {
    val url = reference.sourceUrl
    val clickModifier = if (url != null) {
        Modifier
            .clickable { onOpenUrl(url) }
            .semantics { contentDescription = "Abrir fuente de ${reference.cityName}: ${reference.title}" }
    } else {
        Modifier
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised.copy(alpha = if (prominent) 0.62f else 0.4f))
            .border(1.dp, if (prominent) ModoAlertaColors.Orange else ModoAlertaColors.Outline, HudButtonShape)
            .then(clickModifier)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = listOfNotNull(reference.cityName?.uppercase(), reference.title).joinToString(" · "),
                style = MaterialTheme.typography.titleSmall,
                color = ModoAlertaColors.Ink,
                modifier = Modifier.weight(1f),
            )
            if (url != null) {
                Text(
                    text = "VER",
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.Ink,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Text(
            text = reference.description.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = ModoAlertaColors.InkMuted,
            maxLines = if (prominent) 4 else 3,
            overflow = TextOverflow.Ellipsis,
        )
        val meta = listOfNotNull(
            reference.sourceName,
            reference.date?.let(::formatSourceDate),
            reference.nota,
        ).joinToString(" · ")
        if (meta.isNotBlank()) {
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.InkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GuideTab(guidance: GuidanceInfo?) {
    var stage by rememberSaveable { mutableStateOf("durante") }
    var expandedTitle by rememberSaveable(stage) { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (guidance == null) {
            EmptyTabText("Sin guía cargada. Seguí las instrucciones oficiales de SEN, DMH y MSPBS.")
            return@Column
        }
        val stages = listOf("antes" to "ANTES", "durante" to "DURANTE", "despues" to "DESPUÉS")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            stages.forEach { (key, label) ->
                val active = stage == key
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(HudButtonShape)
                        .background(if (active) ModoAlertaColors.BgPanelRaised else Color.Transparent)
                        .border(1.dp, if (active) ModoAlertaColors.Orange else ModoAlertaColors.Outline, HudButtonShape)
                        .clickable { stage = key }
                        .padding(horizontal = 2.dp, vertical = 8.dp)
                        .semantics {
                            contentDescription = if (active) "Etapa $label, seleccionada" else "Etapa $label"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) ModoAlertaColors.Ink else ModoAlertaColors.InkMuted,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        val items = when (stage) {
            "antes" -> guidance.sections?.antes.orEmpty()
            "despues" -> guidance.sections?.despues.orEmpty()
            else -> guidance.sections?.durante.orEmpty()
        }
        items.forEachIndexed { index, item ->
            GuidanceRow(
                index = index,
                item = item,
                expanded = expandedTitle == item.title,
                onToggle = {
                    expandedTitle = if (expandedTitle == item.title) null else item.title
                },
            )
        }
        guidance.attribution?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = ModoAlertaColors.InkMuted)
        }
        guidance.disclaimer?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = ModoAlertaColors.Ink)
        }
    }
}

@Composable
private fun GuidanceRow(
    index: Int,
    item: GuidanceItem,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val summary = firstSentence(item.text)
    val hasMore = summary != item.text.trim()
    val clickModifier = if (hasMore) {
        Modifier
            .clickable(onClick = onToggle)
            .semantics {
                stateDescription = if (expanded) "Detalle visible" else "Detalle oculto"
            }
    } else {
        Modifier
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised.copy(alpha = if (expanded) 0.62f else 0.4f))
            .border(
                1.dp,
                if (expanded) ModoAlertaColors.Orange else ModoAlertaColors.Outline,
                HudButtonShape,
            )
            .then(clickModifier)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = (index + 1).toString().padStart(2, '0'),
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
            modifier = Modifier.padding(top = 2.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = ModoAlertaColors.Ink,
            )
            Text(
                text = if (expanded) item.text else summary,
                style = MaterialTheme.typography.bodySmall,
                color = if (expanded) ModoAlertaColors.Ink else ModoAlertaColors.InkMuted,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (hasMore) {
                Text(
                    text = if (expanded) "OCULTAR" else "VER MÁS",
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.Ink,
                )
            }
        }
    }
}

private fun firstSentence(text: String): String {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return trimmed
    val cut = trimmed.indexOf(". ")
    return if (cut > 0) trimmed.substring(0, cut + 1) else trimmed
}

@Composable
private fun RoutesTab(section: RoadsServicesInfo?, nowMillis: Long, onOpenUrl: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (section == null) {
            EmptyTabText("Sin enlaces cargados. Consultá MOPC, ANDE y ESSAP.")
            return@Column
        }
        Text(
            text = "Enlaces oficiales. Si no hay dato reciente, abrí la fuente; no asumas que no hay cortes.",
            style = MaterialTheme.typography.bodySmall,
            color = ModoAlertaColors.InkMuted,
        )
        section.links.forEach { link ->
            CompactLinkRow(
                label = link.label,
                subtitle = link.note,
                url = link.url,
                onOpenUrl = onOpenUrl,
            )
        }
        val activeEvents = section.events.filter { event -> !isEventExpired(event, nowMillis) }
        if (activeEvents.isEmpty()) {
            Text(
                text = "Sin eventos oficiales recientes cargados.",
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.InkMuted,
            )
        } else {
            activeEvents.forEach { event -> RoadEventCard(event) }
        }
        val expiredCount = section.events.size - activeEvents.size
        if (expiredCount > 0) {
            Text(
                text = "$expiredCount evento(s) vencido(s) oculto(s). Consultá la fuente oficial.",
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.InkMuted,
            )
        }
    }
}

@Composable
private fun AlertsTab(alerts: OfficialAlertsInfo?, onOpenUrl: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (alerts == null) {
            EmptyTabText("Sin alertas oficiales cargadas. Consultá DMH y SEN/SATSEN.")
            return@Column
        }
        val aviso = alerts.dmhAviso
        if (aviso != null) {
            DmhAvisoCard(aviso)
            aviso.fuenteUrl?.let { url ->
                CompactLinkRow(
                    label = "Ver aviso oficial de DMH",
                    url = url,
                    onOpenUrl = onOpenUrl,
                    trailing = "ABRIR",
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(HudButtonShape)
                    .background(ModoAlertaColors.BgPanelRaised.copy(alpha = 0.45f))
                    .border(1.dp, ModoAlertaColors.Outline, HudButtonShape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Sin aviso DMH vigente",
                    style = MaterialTheme.typography.titleSmall,
                    color = ModoAlertaColors.Ink,
                )
                Text(
                    text = "Consultado ${formatDateTime(alerts.fetchedAt)} · verificá igual el aviso oficial.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                )
            }
        }
        alerts.links
            .filterNot { aviso != null && it.id == "dmh_avisos" }
            .forEach { link ->
                CompactLinkRow(
                    label = link.label,
                    url = link.url,
                    onOpenUrl = onOpenUrl,
                    trailing = "ABRIR",
                )
            }
        Text(
            text = "SEN no publica feed de alertas; SATSEN es la app oficial.",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
    }
}

@Composable
private fun DmhAvisoCard(aviso: DmhAviso) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised.copy(alpha = 0.55f))
            .border(1.dp, ModoAlertaColors.Yellow, HudButtonShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = "AVISO DMH VIGENTE",
            style = MaterialTheme.typography.labelMedium,
            color = ModoAlertaColors.Ink,
        )
        Text(
            text = aviso.fenomeno.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = ModoAlertaColors.Ink,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "Emitido ${formatDateFull(aviso.fecha)} ${aviso.hora.orEmpty()} · ${aviso.zona.orEmpty()}".trim(),
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = aviso.departamentos.orEmpty(),
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RainTab(info: BasinRainInfo?, onOpenUrl: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (info == null || info.basins.isEmpty()) {
            EmptyTabText("Sin dato de lluvia en cuencas. Consultá DMH e Itaipú.")
            return@Column
        }
        Text(
            text = "Open-Meteo · modelado ${formatDateTime(info.modeledAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        Text(
            text = "Promedio de ${info.basins.firstOrNull()?.points?.size ?: 0} puntos proxy · no es observación oficial ni alerta",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        info.basins.forEach { basin ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(HudButtonShape)
                    .background(ModoAlertaColors.BgPanelRaised.copy(alpha = 0.45f))
                    .border(1.dp, ModoAlertaColors.Outline, HudButtonShape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = basin.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = ModoAlertaColors.Ink,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MetricTriple("7 DÍAS", formatMm(basinAverageLastDays(basin, 7)), Modifier.weight(1f))
                    MetricTriple("14 DÍAS", formatMm(basinAverageLastDays(basin, 14)), Modifier.weight(1f))
                    MetricTriple("30 DÍAS", formatMm(basinAverageLastDays(basin, 30)), Modifier.weight(1f))
                }
            }
        }
        info.officialLinks.forEach { link ->
            CompactLinkRow(
                label = link.label,
                url = link.url,
                onOpenUrl = onOpenUrl,
                trailing = "ABRIR",
            )
        }
    }
}

@Composable
private fun MetricTriple(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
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
private fun ContactsTab(
    contacts: EmergencyContactsInfo?,
    locationId: String?,
    locationName: String?,
    onDial: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (contacts == null || contacts.items.isEmpty()) {
            EmptyTabText("Sin teléfonos cargados. Usá los botones fijos 911 / 132 / 141.")
            return@Column
        }
        val primaryIds = setOf("911", "132", "141")
        val city = contacts.items.filter { it.scope == "city" && it.cityId == locationId }
        val nationalOther = contacts.items.filter { it.scope == "national" && it.id !in primaryIds }
        val others = contacts.items.filter { it.scope == "city" && it.cityId != locationId }

        SectionLabel("TU CIUDAD${locationName?.let { " · ${it.uppercase()}" }.orEmpty()}")
        if (city.isEmpty()) {
            Text(
                text = "Sin teléfono municipal de emergencia verificado. Riesgo de vida: 911.",
                style = MaterialTheme.typography.bodySmall,
                color = ModoAlertaColors.InkMuted,
            )
        } else {
            city.forEach { contact -> ContactCardCompact(contact, onDial, onOpenUrl) }
        }
        if (nationalOther.isNotEmpty()) {
            SectionLabel("INSTITUCIONALES")
            nationalOther.forEach { contact -> ContactCardCompact(contact, onDial, onOpenUrl) }
        }
        if (others.isNotEmpty()) {
            var showOthers by remember(locationId) { mutableStateOf(false) }
            HudButton(
                text = if (showOthers) "Ocultar otros municipios" else "Ver otros municipios (${others.size})",
                onClick = { showOthers = !showOthers },
                accent = ModoAlertaColors.Outline,
            )
            if (showOthers) {
                others.forEach { contact -> ContactCardCompact(contact, onDial, onOpenUrl) }
            }
        }
        contacts.sourceNote?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = ModoAlertaColors.InkMuted)
        }
    }
}

@Composable
private fun ContactCardCompact(
    contact: EmergencyContact,
    onDial: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val compact = LocalDensity.current.fontScale > 1.4f
    val action: @Composable () -> Unit = {
        if (contact.kind == "whatsapp") {
            val url = Dialer.whatsAppUrl(contact.dial)
            if (url != null) {
                HudButton(
                    text = "WhatsApp",
                    onClick = { onOpenUrl(url) },
                    accent = ModoAlertaColors.Orange,
                )
            }
        } else {
            HudButton(
                text = "Llamar",
                onClick = { onDial(contact.dial) },
                accent = ModoAlertaColors.Orange,
            )
        }
    }
    val sourceLink: @Composable () -> Unit = {
        contact.sourceUrl?.let { url ->
            CompactTextLink(
                text = "Fuente",
                onClick = { onOpenUrl(url) },
                description = "Abrir fuente de ${contact.label}",
            )
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised.copy(alpha = 0.4f))
            .border(1.dp, ModoAlertaColors.Outline, HudButtonShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = contact.label,
            style = MaterialTheme.typography.titleSmall,
            color = ModoAlertaColors.Ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (compact) {
            Text(
                text = contact.number,
                style = MaterialTheme.typography.titleLarge,
                color = ModoAlertaColors.Ink,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                action()
                sourceLink()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = contact.number,
                    style = MaterialTheme.typography.titleLarge,
                    color = ModoAlertaColors.Ink,
                    modifier = Modifier.weight(1f),
                )
                action()
                sourceLink()
            }
        }
        contact.note?.takeIf { it.isNotBlank() }?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = ModoAlertaColors.InkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val confidence = if (contact.confidence == "partial") "Parcial" else "Verificado"
        val cost = if (contact.cost == "free") "Gratuito" else "Costo no verificado"
        Text(
            text = "$confidence ${formatDateFull(contact.verifiedAt)} · $cost",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
    }
}

@Composable
fun OfficialForecastPanel(
    forecast: ForecastInfo?,
    locationId: String?,
    nowMillis: Long,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (forecast == null) return
    if (isOfficialForecastExpired(forecast, nowMillis)) {
        HudPanel(label = "PRONÓSTICO//DMH", accent = ModoAlertaColors.Cyan, modifier = modifier) {
            Text(
                text = "Sin pronóstico oficial vigente — consultá DMH.",
                style = MaterialTheme.typography.bodyMedium,
                color = ModoAlertaColors.Ink,
            )
            forecast.fuenteUrl?.let { url ->
                CompactTextLink(
                    text = "Ver pronóstico oficial",
                    onClick = { onOpenUrl(url) },
                    description = "Abrir pronóstico oficial de DMH",
                )
            }
        }
        return
    }
    val station = forecast.estaciones.firstOrNull { it.locationId == locationId } ?: return
    HudPanel(label = "PRONÓSTICO//DMH", accent = ModoAlertaColors.Cyan, modifier = modifier) {
        Text(
            text = "DMH proyecta ${formatMeterRange(station.minM, station.maxM)}",
            style = MaterialTheme.typography.titleMedium,
            color = ModoAlertaColors.Ink,
        )
        val peak = formatPeakWindow(station.picoDesde, station.picoHasta)
        val uncertainty = formatUncertainty(station.incertidumbreM)
        val detail = listOfNotNull(
            peak?.let { "Pico $it" },
            uncertainty,
            "Emitido ${formatDateFull(forecast.emitidoEn)}",
        ).joinToString(" · ")
        Text(
            text = detail,
            style = MaterialTheme.typography.bodyMedium,
            color = ModoAlertaColors.Ink,
        )
        Text(
            text = "Pronóstico oficial de DMH. No es una alerta ni pronóstico propio.",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        forecast.fuenteUrl?.let { url ->
            CompactTextLink(
                text = "Ver pronóstico oficial",
                onClick = { onOpenUrl(url) },
                description = "Abrir pronóstico oficial de DMH",
            )
        }
    }
}

@Composable
fun BasinRainPanel(
    info: BasinRainInfo?,
    modifier: Modifier = Modifier,
    detailed: Boolean = false,
    onOpenUrl: (String) -> Unit = {},
) {
    HudPanel(label = "LLUVIA//CUENCAS", accent = ModoAlertaColors.Cyan, modifier = modifier) {
        if (info == null || info.basins.isEmpty()) {
            Text(
                text = "Sin dato de lluvia en cuencas. Consultá DMH e Itaipú.",
                style = MaterialTheme.typography.bodyMedium,
                color = ModoAlertaColors.Ink,
            )
            return@HudPanel
        }
        Text(
            text = "Modelado ${formatDateTime(info.modeledAt)} · Open-Meteo · no es observación oficial ni alerta",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        info.basins.forEach { basin ->
            val d7 = basinAverageLastDays(basin, 7)
            val d14 = basinAverageLastDays(basin, 14)
            val d30 = basinAverageLastDays(basin, 30)
            Text(
                text = basin.name,
                style = MaterialTheme.typography.titleSmall,
                color = ModoAlertaColors.Ink,
            )
            Text(
                text = "7 días: ${formatMm(d7)} · 14 días: ${formatMm(d14)} · 30 días: ${formatMm(d30)}",
                style = MaterialTheme.typography.bodyMedium,
                color = ModoAlertaColors.Ink,
            )
            if (detailed) {
                Text(
                    text = "Promedio de ${basin.points.size} puntos proxy",
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                )
            }
        }
        if (detailed && info.officialLinks.isNotEmpty()) {
            info.officialLinks.forEach { link ->
                CompactLinkRow(
                    label = link.label,
                    url = link.url,
                    onOpenUrl = onOpenUrl,
                    trailing = "ABRIR",
                )
            }
        }
    }
}

@Composable
private fun CompactLinkRow(
    label: String,
    url: String,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: String = "ABRIR",
) {
    val compact = LocalDensity.current.fontScale > 1.4f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised.copy(alpha = 0.4f))
            .border(1.dp, ModoAlertaColors.Outline, HudButtonShape)
            .clickable { onOpenUrl(url) }
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .semantics { contentDescription = "Abrir $label" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = ModoAlertaColors.Ink,
            )
            subtitle?.takeIf { it.isNotBlank() }?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                    maxLines = if (compact) 4 else 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = trailing,
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.Ink,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun CompactTextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    val described = if (description != null) {
        modifier.semantics { contentDescription = description }
    } else {
        modifier
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = ModoAlertaColors.Ink,
        textDecoration = TextDecoration.Underline,
        modifier = described
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = ModoAlertaColors.InkMuted,
    )
}

@Composable
private fun EmptyTabText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = ModoAlertaColors.Ink,
    )
}

private fun isEventExpired(event: RoadEvent, nowMillis: Long): Boolean {
    val validUntil = event.vigenciaHasta?.let { runCatching { OffsetDateTime.parse(it) }.getOrNull() } ?: return true
    return Instant.ofEpochMilli(nowMillis).isAfter(validUntil.toInstant())
}

@Composable
private fun RoadEventCard(event: RoadEvent) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised.copy(alpha = 0.45f))
            .border(1.dp, ModoAlertaColors.Outline, HudButtonShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = "${event.estado.orEmpty().uppercase()} · ${event.ubicacion.orEmpty()}",
            style = MaterialTheme.typography.titleSmall,
            color = ModoAlertaColors.Ink,
        )
        Text(
            text = event.descripcion.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = ModoAlertaColors.InkMuted,
        )
        Text(
            text = "${event.fuenteNombre.orEmpty()} · ${event.fechaReporteFuente.orEmpty()} · vigente hasta ${formatDateTime(event.vigenciaHasta)}",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
    }
}

private fun formatSourceDate(raw: String): String =
    runCatching { LocalDate.parse(raw) }.getOrNull()?.let { formatDateFull(it.toString()) } ?: raw
