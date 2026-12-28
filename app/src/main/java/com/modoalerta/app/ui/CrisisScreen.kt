@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.modoalerta.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.modoalerta.app.data.BasinRainInfo
import com.modoalerta.app.data.CrisisInfo
import com.modoalerta.app.data.CrisisLink
import com.modoalerta.app.data.DmhAviso
import com.modoalerta.app.data.EmergencyContact
import com.modoalerta.app.data.EmergencyContactsInfo
import com.modoalerta.app.data.ForecastInfo
import com.modoalerta.app.data.GuidanceInfo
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
import java.time.Instant
import java.time.OffsetDateTime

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

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CENTRO DE CRISIS",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ModoAlertaColors.Ink,
                )
                Text(
                    text = "TELÉFONOS · ALBERGUES · QUÉ HACER",
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                )
            }
            HudButton(text = "Volver", onClick = onBack, accent = ModoAlertaColors.Outline)
        }
        Text(
            text = "Si hay riesgo de vida, llamá al 911. Modo Alerta no reemplaza a los servicios de emergencia.",
            style = MaterialTheme.typography.bodyMedium,
            color = ModoAlertaColors.Ink,
        )

        if (crisis == null) {
            HudPanel(label = "CRISIS//AYUDA", accent = ModoAlertaColors.Yellow) {
                Text(
                    text = "Sin datos de crisis cargados en este snapshot. Consultá los teléfonos de emergencia (911/132/141) y las fuentes oficiales.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ModoAlertaColors.Ink,
                )
            }
            return@Column
        }

        OfficialForecastPanel(
            forecast = crisis.forecast,
            locationId = location?.id,
            nowMillis = nowMillis,
            onOpenUrl = onOpenUrl,
        )
        ContactsSection(
            contacts = crisis.emergencyContacts,
            selectedLocationId = location?.id,
            selectedLocationName = location?.name,
            onDial = onDial,
            onOpenUrl = onOpenUrl,
        )
        OfficialAlertsSection(alerts = crisis.officialAlerts, onOpenUrl = onOpenUrl)
        SheltersSection(
            shelters = crisis.shelters,
            selectedLocationId = location?.id,
            nowMillis = nowMillis,
            onOpenUrl = onOpenUrl,
        )
        RoadsServicesSection(section = crisis.roadsServices, nowMillis = nowMillis, onOpenUrl = onOpenUrl)
        BasinRainPanel(info = crisis.basinRain, detailed = true, onOpenUrl = onOpenUrl)
        GuidanceSection(guidance = crisis.guidance)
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
                HudLink(text = "Ver pronóstico oficial", onClick = { onOpenUrl(url) })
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
            peak?.let { "Pico estimado: $it" },
            uncertainty,
        ).joinToString(" · ")
        if (detail.isNotEmpty()) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = ModoAlertaColors.Ink,
            )
        }
        Text(
            text = "Emitido ${formatDateFull(forecast.emitidoEn)} · Pronóstico oficial de DMH.",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        Text(
            text = forecast.nota ?: "Pronóstico oficial de DMH. No es una alerta ni un pronóstico propio.",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        forecast.fuenteUrl?.let { url ->
            HudLink(text = "Ver pronóstico oficial", onClick = { onOpenUrl(url) })
        }
    }
}

@Composable
private fun ContactsSection(
    contacts: EmergencyContactsInfo?,
    selectedLocationId: String?,
    selectedLocationName: String?,
    onDial: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    HudPanel(label = "TELÉFONOS", index = "05", accent = ModoAlertaColors.Orange) {
        if (contacts == null || contacts.items.isEmpty()) {
            Text(
                text = "Sin teléfonos cargados. Usá los botones fijos 911 / 132 / 141.",
                style = MaterialTheme.typography.bodyMedium,
                color = ModoAlertaColors.Ink,
            )
            return@HudPanel
        }
        val national = contacts.items.filter { it.scope == "national" }
        val city = contacts.items.filter { it.scope == "city" && it.cityId == selectedLocationId }
        val others = contacts.items.filter { it.scope == "city" && it.cityId != selectedLocationId }

        Text(
            text = "NACIONALES",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        national.forEach { ContactCard(it, onDial, onOpenUrl) }

        Text(
            text = "TU CIUDAD${selectedLocationName?.let { " · ${it.uppercase()}" }.orEmpty()}",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        if (city.isEmpty()) {
            Text(
                text = "Sin teléfono municipal de emergencia verificado para esta ciudad. Si hay riesgo de vida, llamá al 911.",
                style = MaterialTheme.typography.bodySmall,
                color = ModoAlertaColors.InkMuted,
            )
        } else {
            city.forEach { ContactCard(it, onDial, onOpenUrl) }
        }

        if (others.isNotEmpty()) {
            Text(
                text = "OTROS CONTACTOS MUNICIPALES",
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.InkMuted,
            )
            others.forEach { ContactCard(it, onDial, onOpenUrl) }
        }
        Text(
            text = contacts.sourceNote ?: "Verificación documental en fuentes oficiales; no se realizaron llamadas de prueba.",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
    }
}

@Composable
private fun ContactCard(
    contact: EmergencyContact,
    onDial: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised.copy(alpha = 0.55f))
            .border(1.dp, ModoAlertaColors.Outline, HudButtonShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = contact.label,
            style = MaterialTheme.typography.titleSmall,
            color = ModoAlertaColors.Ink,
        )
        Text(
            text = contact.number,
            style = MaterialTheme.typography.titleLarge,
            color = ModoAlertaColors.Ink,
        )
        contact.note?.takeIf { it.isNotBlank() }?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = ModoAlertaColors.InkMuted,
            )
        }
        val confidence = if (contact.confidence == "partial") "Parcial" else "Verificado"
        val cost = if (contact.cost == "free") "Gratuito" else "Costo no verificado"
        Text(
            text = "$confidence ${formatDateFull(contact.verifiedAt)} · $cost",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
            contact.sourceUrl?.let { url ->
                HudLink(text = "Fuente", onClick = { onOpenUrl(url) })
            }
        }
    }
}

@Composable
private fun OfficialAlertsSection(alerts: OfficialAlertsInfo?, onOpenUrl: (String) -> Unit) {
    HudPanel(label = "ALERTAS//OFICIALES", index = "06", accent = ModoAlertaColors.Yellow) {
        if (alerts == null) {
            Text(
                text = "Sin alertas oficiales cargadas. Consultá DMH y SEN/SATSEN.",
                style = MaterialTheme.typography.bodyMedium,
                color = ModoAlertaColors.Ink,
            )
            return@HudPanel
        }
        val aviso = alerts.dmhAviso
        if (aviso != null) {
            DmhAvisoCard(aviso, onOpenUrl)
        } else {
            Text(
                text = "Sin aviso meteorológico DMH vigente al momento de la consulta" +
                    (alerts.fetchedAt?.let { " (${formatDateTime(it)})" }.orEmpty()) +
                    ". Consultá el aviso oficial antes de decidir.",
                style = MaterialTheme.typography.bodyMedium,
                color = ModoAlertaColors.Ink,
            )
        }
        Text(
            text = "SEN/SATSEN no publica un feed abierto de alertas: se abre la app o el enlace oficial.",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        alerts.links.forEach { link ->
            LinkCard(link, onOpenUrl, actionText = "Abrir")
        }
    }
}

@Composable
private fun DmhAvisoCard(aviso: DmhAviso, onOpenUrl: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised.copy(alpha = 0.55f))
            .border(1.dp, ModoAlertaColors.Yellow, HudButtonShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "DMH · AVISO VIGENTE",
            style = MaterialTheme.typography.labelMedium,
            color = ModoAlertaColors.Ink,
        )
        Text(
            text = aviso.fenomeno.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = ModoAlertaColors.Ink,
        )
        Text(
            text = "Emitido ${formatDateFull(aviso.fecha)} ${aviso.hora.orEmpty()}".trim(),
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        Text(
            text = "Zona: ${aviso.zona.orEmpty()}",
            style = MaterialTheme.typography.bodySmall,
            color = ModoAlertaColors.InkMuted,
        )
        Text(
            text = "Departamentos: ${aviso.departamentos.orEmpty()}",
            style = MaterialTheme.typography.bodySmall,
            color = ModoAlertaColors.InkMuted,
        )
        aviso.fuenteUrl?.let { url ->
            HudLink(text = "Ver aviso oficial", onClick = { onOpenUrl(url) })
        }
    }
}

@Composable
private fun SheltersSection(
    shelters: SheltersInfo?,
    selectedLocationId: String?,
    nowMillis: Long,
    onOpenUrl: (String) -> Unit,
) {
    HudPanel(label = "ALBERGUES", index = "07", accent = ModoAlertaColors.Cyan) {
        if (shelters == null) {
            Text(
                text = "Sin directorio de refugios cargado. Consultá el portal municipal o al COE.",
                style = MaterialTheme.typography.bodyMedium,
                color = ModoAlertaColors.Ink,
            )
            return@HudPanel
        }
        shelters.nationalContext?.let { ctx ->
            val count = ctx.count?.let { formatCount(it) }
            if (count != null) {
                Text(
                    text = "Contexto nacional: $count ${ctx.label ?: "albergues activos"} (${ctx.source ?: "fuente"}, ${formatDateFull(ctx.date)}). ${ctx.note ?: "Cifra agregada; no es un directorio."}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ModoAlertaColors.InkMuted,
                )
            }
        }
        val asuncion = shelters.asuncion
        val expired = isShelterDirectoryExpired(shelters, nowMillis)
        if (asuncion != null) {
            Text(
                text = "ASUNCIÓN · ${asuncion.items.size} refugios en la matriz oficial",
                style = MaterialTheme.typography.titleSmall,
                color = ModoAlertaColors.Ink,
            )
            Text(
                text = "${asuncion.sourceName ?: "Portal Municipal de Emergencia"} · Datos al ${formatDateFull(asuncion.sourceCutoff ?: shelters.sourceCutoff)} · Verificado ${formatDateFull(shelters.verifiedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.InkMuted,
            )
            Text(
                text = "Ocupación actual y estado operativo: sin dato oficial. Capacidad prevista no es ocupación. Confirmá con el COE/municipalidad antes de trasladarte.",
                style = MaterialTheme.typography.bodySmall,
                color = ModoAlertaColors.Ink,
            )
            if (expired) {
                Text(
                    text = "Listado vencido — no usar para decidir a dónde ir. Consultá la fuente oficial.",
                    style = MaterialTheme.typography.labelLarge,
                    color = ModoAlertaColors.Ink,
                )
            } else if (asuncion.items.isNotEmpty()) {
                var showAll by remember(asuncion.items.size) { mutableStateOf(false) }
                val visible = if (showAll) asuncion.items else asuncion.items.take(8)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    visible.forEach { item -> ShelterRow(item, onOpenUrl) }
                }
                if (asuncion.items.size > 8) {
                    HudButton(
                        text = if (showAll) "Ver menos" else "Ver los ${asuncion.items.size} refugios",
                        onClick = { showAll = !showAll },
                        accent = ModoAlertaColors.Cyan,
                    )
                }
            }
            asuncion.sourceUrl?.let { url ->
                HudLink(text = "Abrir matriz oficial de refugios", onClick = { onOpenUrl(url) })
            }
        }
        if (shelters.references.isNotEmpty()) {
            Text(
                text = "REFERENCIAS POR CIUDAD",
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.InkMuted,
            )
            val ordered = shelters.references.sortedBy { if (it.cityId == selectedLocationId) 0 else 1 }
            ordered.forEach { reference -> ShelterReferenceCard(reference, onOpenUrl) }
        }
    }
}

@Composable
private fun ShelterRow(item: ShelterItem, onOpenUrl: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised.copy(alpha = 0.45f))
            .border(1.dp, ModoAlertaColors.Outline.copy(alpha = 0.65f), HudButtonShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = item.nombre,
            style = MaterialTheme.typography.titleSmall,
            color = ModoAlertaColors.Ink,
        )
        val zone = listOfNotNull(item.grupo, item.zona).distinct().joinToString(" · ")
        Text(
            text = if (zone.isBlank()) "Zona: sin dato" else "Zona: $zone",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        val capacity = item.capacidadFamilias?.let { "${formatCount(it)} familias" } ?: "sin dato"
        val families = item.familiasReportadas?.let {
            "${formatCount(it)}${item.familiasFecha?.let { date -> " (${formatDate(date)})" }.orEmpty()}"
        } ?: "sin dato"
        Text(
            text = "Capacidad prevista: $capacity · Familias reportadas: $families · Ocupación actual: sin dato oficial",
            style = MaterialTheme.typography.bodySmall,
            color = ModoAlertaColors.InkMuted,
        )
        item.mapsUrl?.let { url ->
            HudLink(text = "Abrir ubicación en Maps (requiere conexión)", onClick = { onOpenUrl(url) })
        }
    }
}

@Composable
private fun ShelterReferenceCard(reference: ShelterReference, onOpenUrl: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised.copy(alpha = 0.45f))
            .border(1.dp, ModoAlertaColors.Outline, HudButtonShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = "${reference.cityName.orEmpty().uppercase()} · ${reference.title.orEmpty()}",
            style = MaterialTheme.typography.titleSmall,
            color = ModoAlertaColors.Ink,
        )
        Text(
            text = reference.description.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = ModoAlertaColors.InkMuted,
        )
        Text(
            text = listOfNotNull(
                reference.sourceName,
                reference.date?.let { formatDateFull(it) } ?: reference.date,
                reference.nota,
            ).joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        reference.sourceUrl?.let { url ->
            HudLink(text = "Ver fuente oficial", onClick = { onOpenUrl(url) })
        }
    }
}

@Composable
private fun RoadsServicesSection(
    section: RoadsServicesInfo?,
    nowMillis: Long,
    onOpenUrl: (String) -> Unit,
) {
    HudPanel(label = "RUTAS Y SERVICIOS", index = "08", accent = ModoAlertaColors.Yellow) {
        if (section == null) {
            Text(
                text = "Sin enlaces cargados. Consultá MOPC, ANDE y ESSAP.",
                style = MaterialTheme.typography.bodyMedium,
                color = ModoAlertaColors.Ink,
            )
            return@HudPanel
        }
        Text(
            text = "Solo mostramos información oficial fechada. Nunca asumas que una ruta está habilitada ni que no hay cortes por falta de datos.",
            style = MaterialTheme.typography.bodySmall,
            color = ModoAlertaColors.Ink,
        )
        section.links.forEach { link ->
            LinkCard(link, onOpenUrl, actionText = "Abrir fuente oficial")
        }
        val activeEvents = section.events.filter { event -> !isEventExpired(event, nowMillis) }
        if (activeEvents.isEmpty()) {
            Text(
                text = "Sin eventos oficiales recientes cargados. Consultá las fuentes oficiales.",
                style = MaterialTheme.typography.bodySmall,
                color = ModoAlertaColors.InkMuted,
            )
        } else {
            activeEvents.forEach { event -> RoadEventCard(event) }
        }
        val expiredCount = section.events.size - activeEvents.size
        if (expiredCount > 0) {
            Text(
                text = "Hay $expiredCount evento(s) vencido(s) que no se muestran como vigentes. Consultá la fuente oficial.",
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.InkMuted,
            )
        }
    }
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
            .padding(horizontal = 10.dp, vertical = 8.dp),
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
            text = info.label ?: "Lluvia modelada en cuencas aguas arriba (no es observación oficial ni alerta)",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        Text(
            text = "Modelado ${formatDateTime(info.modeledAt)} · Open-Meteo",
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
            Text(
                text = "Promedio de ${basin.points.size} puntos proxy · lluvia modelada, no medición oficial",
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.InkMuted,
            )
        }
        if (detailed && info.officialLinks.isNotEmpty()) {
            info.officialLinks.forEach { link ->
                HudLink(text = link.label, onClick = { onOpenUrl(link.url) })
            }
        }
    }
}

@Composable
private fun GuidanceSection(guidance: GuidanceInfo?) {
    HudPanel(label = "QUÉ HACER", index = "09", accent = ModoAlertaColors.Yellow) {
        if (guidance == null) {
            Text(
                text = "Sin guía cargada. Seguí las instrucciones oficiales de SEN, DMH y MSPBS.",
                style = MaterialTheme.typography.bodyMedium,
                color = ModoAlertaColors.Ink,
            )
            return@HudPanel
        }
        val sections = listOf(
            "ANTES" to guidance.sections?.antes.orEmpty(),
            "DURANTE" to guidance.sections?.durante.orEmpty(),
            "DESPUÉS" to guidance.sections?.despues.orEmpty(),
        )
        sections.forEach { (title, items) ->
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = ModoAlertaColors.Ink,
            )
            items.forEach { item ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = ModoAlertaColors.Ink,
                    )
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ModoAlertaColors.InkMuted,
                    )
                }
            }
        }
        Text(
            text = guidance.attribution.orEmpty(),
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        Text(
            text = guidance.disclaimer.orEmpty(),
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.Ink,
        )
    }
}

@Composable
private fun LinkCard(link: CrisisLink, onOpenUrl: (String) -> Unit, actionText: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised.copy(alpha = 0.45f))
            .border(1.dp, ModoAlertaColors.Outline, HudButtonShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = link.label,
            style = MaterialTheme.typography.titleSmall,
            color = ModoAlertaColors.Ink,
        )
        link.note?.takeIf { it.isNotBlank() }?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = ModoAlertaColors.InkMuted,
            )
        }
        HudLink(text = actionText, onClick = { onOpenUrl(link.url) })
    }
}

@Composable
private fun HudLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = ModoAlertaColors.Ink,
        textDecoration = TextDecoration.Underline,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    )
}
