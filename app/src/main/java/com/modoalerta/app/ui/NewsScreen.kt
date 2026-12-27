package com.modoalerta.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.modoalerta.app.data.NewsItem
import com.modoalerta.app.ui.components.HudButton
import com.modoalerta.app.ui.theme.ModoAlertaColors
import com.modoalerta.app.util.NewsUrl

@Composable
fun NewsScreen(
    items: List<NewsItem>,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    nowMillis: Long,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CRISIS//FEED",
                    style = MaterialTheme.typography.labelMedium,
                    color = ModoAlertaColors.Yellow,
                )
                Text(
                    text = "TITULARES DE LA CRISIS",
                    style = MaterialTheme.typography.titleLarge,
                    color = ModoAlertaColors.Ink,
                )
            }
            HudButton(
                text = "Volver",
                onClick = onBack,
                accent = ModoAlertaColors.Outline,
            )
        }
        if (items.isEmpty()) {
            Text(
                text = "SIN TITULARES",
                style = MaterialTheme.typography.labelMedium,
                color = ModoAlertaColors.InkMuted,
            )
        } else {
            items.forEach { item ->
                NewsItemRow(item = item, nowMillis = nowMillis, onOpenUrl = onOpenUrl)
            }
        }
        Text(
            text = "SIN RESUMEN GENERADO POR IA. TITULARES Y EXTRACTOS DE MEDIOS LOCALES CON LINK A LA NOTA ORIGINAL.",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
    }
}

@Composable
fun NewsItemRow(
    item: NewsItem,
    nowMillis: Long,
    onOpenUrl: (String) -> Unit,
) {
    val safeUrl = item.url?.takeIf(NewsUrl::isSafeNewsUrl)
    val baseModifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .padding(vertical = 6.dp)
    val clickModifier = if (safeUrl != null) {
        Modifier.clickable { onOpenUrl(safeUrl) }
    } else {
        Modifier
    }
    Column(
        modifier = baseModifier.then(clickModifier),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyLarge,
            color = ModoAlertaColors.Ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .background(ModoAlertaColors.Yellow),
            )
            Text(
                text = "${item.source?.uppercase() ?: "SIN DATO"} · ${formatRelativeTime(item.publishedAt, nowMillis).uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.InkMuted,
            )
        }
    }
}
