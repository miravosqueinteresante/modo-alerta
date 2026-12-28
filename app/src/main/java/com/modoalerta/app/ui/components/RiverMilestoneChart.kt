package com.modoalerta.app.ui.components

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.modoalerta.app.data.RiverInfo
import com.modoalerta.app.ui.chart.RiverChartData
import com.modoalerta.app.ui.chart.RiverChartPoint
import com.modoalerta.app.ui.chart.buildRiverChartData
import com.modoalerta.app.ui.formatDateFull
import com.modoalerta.app.ui.formatLevel
import com.modoalerta.app.ui.theme.ModoAlertaColors
import java.util.Locale

@Composable
fun RiverMilestoneChart(
    river: RiverInfo?,
    modifier: Modifier = Modifier,
) {
    val data = remember(river?.milestones, river?.level?.valueM, river?.level?.observedAt) {
        buildRiverChartData(
            milestones = river?.milestones.orEmpty(),
            fallbackLevelM = river?.level?.valueM,
            fallbackObservedAt = river?.level?.observedAt,
        )
    }

    if (data == null) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 110.dp)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "SIN HITOS HISTÓRICOS",
                style = MaterialTheme.typography.labelMedium,
                color = ModoAlertaColors.InkMuted,
            )
        }
        return
    }

    val station = river?.station ?: "la estación"
    val description = buildDescription(station, data)
    val context = LocalContext.current
    val animationsEnabled = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    val pulse = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "currentPulse")
        transition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "currentHalo",
        ).value
    } else {
        1f
    }

    val textMeasurer = rememberTextMeasurer()
    val fontScale = LocalDensity.current.fontScale.coerceIn(1f, 2f)
    val compactLabels = fontScale > 1.3f
    val valueStyle = MaterialTheme.typography.labelSmall.copy(
        color = ModoAlertaColors.Ink,
        fontWeight = FontWeight.Medium,
    )
    val currentValueStyle = valueStyle.copy(color = ModoAlertaColors.Orange)
    val axisStyle = MaterialTheme.typography.labelSmall.copy(color = ModoAlertaColors.InkMuted)
    val ringColor = statusColor(river?.level?.status)

    // Keep the plot area stable (122 dp) while making room for larger value labels at 200 %.
    val chartHeight = (170f + 22f * (fontScale - 1f)).dp
    val topPad = (34f + 22f * (fontScale - 1f)).dp
    val bottomPad = 14.dp
    val rightPad = (18f + 10f * (fontScale - 1f)).dp
    val hasHistory = data.historicalMin != null ||
        data.historicalMax != null ||
        data.trendPoints.any { it.record != null }
    val sectionTitle = if (data.trendPoints.size >= 2) "EVOLUCIÓN 24 H" else "NIVEL ACTUAL"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = sectionTitle,
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
                .semantics { contentDescription = description },
        ) {
            val right = rightPad.toPx()
            val top = topPad.toPx()
            val bottom = bottomPad.toPx()
            val trend = data.trendPoints

            val axisLabels = (0..3).map { lineIndex ->
                val value = data.yMax - data.rangeM * lineIndex / 3.0
                String.format(Locale.US, "%.1f", value).replace('.', ',') + " m"
            }
            val widestAxis = axisLabels.maxOf { label ->
                textMeasurer.measure(label, style = axisStyle).size.width
            }
            val left = widestAxis + 10.dp.toPx()
            val chartWidth = size.width - left - right
            val chartHeightPx = size.height - top - bottom

            fun yFor(value: Double): Float =
                top + ((data.yMax - value) / data.rangeM).toFloat() * chartHeightPx

            fun xFor(index: Int): Float = if (trend.size == 1) {
                left + chartWidth / 2f
            } else {
                left + chartWidth * index / (trend.size - 1)
            }

            for (lineIndex in 0..3) {
                val value = data.yMax - data.rangeM * lineIndex / 3.0
                val y = yFor(value)
                drawLine(
                    color = ModoAlertaColors.Grid.copy(alpha = 0.7f),
                    start = Offset(left, y),
                    end = Offset(size.width - right, y),
                    strokeWidth = 1.dp.toPx(),
                )
                val measured = textMeasurer.measure(axisLabels[lineIndex], style = axisStyle)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        x = 0f,
                        y = (y - measured.size.height / 2f).coerceIn(0f, size.height - measured.size.height),
                    ),
                )
            }

            val coordinates = trend.mapIndexed { index, point ->
                Offset(xFor(index), yFor(point.valueM))
            }

            if (coordinates.size >= 2) {
                val path = Path().apply {
                    moveTo(coordinates.first().x, coordinates.first().y)
                    coordinates.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path = path,
                    color = ModoAlertaColors.Cyan.copy(alpha = 0.22f),
                    style = Stroke(
                        width = 6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
                drawPath(
                    path = path,
                    color = ModoAlertaColors.Cyan,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }

            trend.forEachIndexed { index, point ->
                val center = coordinates[index]
                if (point.isCurrent) {
                    drawCircle(
                        color = ModoAlertaColors.Orange.copy(alpha = 0.24f),
                        radius = 14.dp.toPx() * pulse,
                        center = center,
                    )
                    drawCircle(
                        color = ringColor,
                        radius = 8.dp.toPx(),
                        center = center,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    drawCircle(
                        color = ModoAlertaColors.Orange,
                        radius = 5.dp.toPx(),
                        center = center,
                    )
                } else {
                    drawCircle(
                        color = ModoAlertaColors.BgPanel,
                        radius = 5.dp.toPx(),
                        center = center,
                    )
                    drawCircle(
                        color = ModoAlertaColors.Cyan,
                        radius = 4.dp.toPx(),
                        center = center,
                    )
                }
            }

            val valueLayouts = trend.map { point ->
                textMeasurer.measure(
                    formatLevel(point.valueM),
                    style = if (point.isCurrent) currentValueStyle else valueStyle,
                )
            }
            drawCollisionAwareLabels(
                coordinates = coordinates,
                layouts = valueLayouts,
                minX = left,
                maxX = size.width - right,
                height = size.height,
                labelGap = 4.dp.toPx(),
                verticalOffset = 10.dp.toPx(),
            )
        }

        TrendLegend(
            points = data.trendPoints,
            stacked = compactLabels || data.trendPoints.size > 2,
        )

        if (data.trendPoints.any { it.isDerived }) {
            Text(
                text = "* AYER derivado de la variación de 24 h (DMH).",
                style = MaterialTheme.typography.labelSmall,
                color = ModoAlertaColors.InkMuted,
            )
        }

        if (hasHistory) {
            HistoricalReferences(data = data, stacked = compactLabels)
        }
    }
}

@Composable
private fun TrendLegend(points: List<RiverChartPoint>, stacked: Boolean) {
    fun legendText(point: RiverChartPoint): String = "${point.label} · ${point.dateLabel}"

    if (stacked) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            points.forEach { point ->
                Text(
                    text = legendText(point),
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                )
            }
        }
    } else if (points.size == 1) {
        Text(
            text = legendText(points.first()),
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            points.forEachIndexed { index, point ->
                Text(
                    text = legendText(point),
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                    modifier = Modifier.weight(1f),
                    textAlign = if (index == 0) TextAlign.Start else TextAlign.End,
                )
            }
        }
    }
}

private data class ReferenceCard(
    val label: String,
    val point: RiverChartPoint,
    val highlighted: Boolean,
)

@Composable
private fun HistoricalReferences(data: RiverChartData, stacked: Boolean) {
    val actual = data.trendPoints.firstOrNull { it.isCurrent }
    val recordLabel = when (actual?.record) {
        "max_equal" -> "HOY = MÁX HISTÓRICO"
        "new_max" -> "HOY = NUEVO MÁX"
        else -> null
    }
    val maxCard = when {
        recordLabel != null && actual != null -> ReferenceCard(recordLabel, actual, highlighted = true)
        data.historicalMax != null -> ReferenceCard("MÁX HISTÓRICO", data.historicalMax, highlighted = false)
        else -> null
    }
    val minCard = data.historicalMin?.let { ReferenceCard("MÍN HISTÓRICO", it, highlighted = false) }
    if (minCard == null && maxCard == null) return

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "REFERENCIAS HISTÓRICAS",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        if (stacked || minCard == null || maxCard == null) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                minCard?.let { HistoricalReferenceCard(it, Modifier.fillMaxWidth()) }
                maxCard?.let { HistoricalReferenceCard(it, Modifier.fillMaxWidth()) }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HistoricalReferenceCard(minCard, Modifier.weight(1f))
                HistoricalReferenceCard(maxCard, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HistoricalReferenceCard(card: ReferenceCard, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised.copy(alpha = 0.55f))
            .border(
                width = 1.dp,
                color = if (card.highlighted) ModoAlertaColors.Orange else ModoAlertaColors.Outline,
                shape = HudButtonShape,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = card.label,
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        Text(
            text = formatLevel(card.point.valueM),
            style = MaterialTheme.typography.titleMedium,
            color = ModoAlertaColors.Ink,
        )
        Text(
            text = formatDateFull(card.point.observedAt),
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
    }
}

private fun DrawScope.drawCollisionAwareLabels(
    coordinates: List<Offset>,
    layouts: List<TextLayoutResult>,
    minX: Float,
    maxX: Float,
    height: Float,
    labelGap: Float,
    verticalOffset: Float,
) {
    val rowRight = floatArrayOf(Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY)
    coordinates.forEachIndexed { index, center ->
        val layout = layouts[index]
        // Keep labels inside the plot area so they never overlap the Y-axis ticks.
        val maxLeft = (maxX - layout.size.width).coerceAtLeast(minX)
        val xLeft = (center.x - layout.size.width / 2f).coerceIn(minX, maxLeft)
        val row = when {
            xLeft >= rowRight[0] + labelGap -> 0
            xLeft >= rowRight[1] + labelGap -> 1
            else -> 0
        }
        rowRight[row] = xLeft + layout.size.width
        val rowOffset = row * (layout.size.height + labelGap)
        val rawTop = center.y - verticalOffset - layout.size.height - rowOffset
        val top = rawTop.coerceIn(0f, (height - layout.size.height).coerceAtLeast(0f))
        val platePad = 1.5.dp.toPx()
        drawRect(
            color = ModoAlertaColors.BgPanel.copy(alpha = 0.86f),
            topLeft = Offset(xLeft - platePad, top - platePad),
            size = Size(
                width = layout.size.width + platePad * 2f,
                height = layout.size.height + platePad * 2f,
            ),
        )
        drawText(textLayoutResult = layout, topLeft = Offset(xLeft, top))
    }
}

private fun buildDescription(station: String, data: RiverChartData): String {
    val trend = data.trendPoints.joinToString("; ") { point ->
        val derived = if (point.isDerived) ", derivado de variación 24 h" else ""
        "${point.label} ${formatLevel(point.valueM)} (${point.dateLabel})$derived"
    }
    val references = buildList {
        data.historicalMax?.let { add("MÁX histórico ${formatLevel(it.valueM)} (${it.dateLabel})") }
        data.historicalMin?.let { add("MÍN histórico ${formatLevel(it.valueM)} (${it.dateLabel})") }
    }
    val base = "Evolución de $station: $trend"
    return if (references.isEmpty()) base else "$base. Referencias: ${references.joinToString("; ")}"
}
