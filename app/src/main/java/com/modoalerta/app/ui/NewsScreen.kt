package com.modoalerta.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.modoalerta.app.data.NewsItem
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
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "TITULARES DE LA CRISIS",
                style = MaterialTheme.typography.titleLarge,
                color = ModoAlertaColors.Ink,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.heightIn(min = 48.dp),
                border = BorderStroke(2.dp, ModoAlertaColors.WaterLight),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ModoAlertaColors.Ink),
            ) {
                Text("Volver", style = MaterialTheme.typography.labelLarge)
            }
        }
        if (items.isEmpty()) {
            Text(
                text = "Sin noticias por ahora",
                style = MaterialTheme.typography.bodyLarge,
                color = ModoAlertaColors.Ink,
            )
        } else {
            items.forEach { item ->
                NewsItemRow(item = item, nowMillis = nowMillis, onOpenUrl = onOpenUrl)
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
fun NewsItemRow(
    item: NewsItem,
    nowMillis: Long,
    onOpenUrl: (String) -> Unit,
) {
    val safeUrl = item.url?.takeIf(NewsUrl::isSafeNewsUrl)
    val baseModifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .padding(vertical = 4.dp)
    val clickModifier = if (safeUrl != null) {
        Modifier.clickable { onOpenUrl(safeUrl) }
    } else {
        Modifier
    }
    Column(
        modifier = baseModifier.then(clickModifier),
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
