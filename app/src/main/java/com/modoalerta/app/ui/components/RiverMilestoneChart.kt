package com.modoalerta.app.ui.components

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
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
import com.modoalerta.app.ui.chart.MilestoneKind
import com.modoalerta.app.ui.chart.RiverChartData
import com.modoalerta.app.ui.chart.RiverChartOverview
import com.modoalerta.app.ui.chart.RiverChartPoint
import com.modoalerta.app.ui.chart.buildRiverChartData
import com.modoalerta.app.ui.formatLevel
import com.modoalerta.app.ui.theme.ModoAlertaColors
import java.util.Locale
import kotlin.math.roundToInt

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
    val summary = buildSummary(data, multiline = fontScale > 1.4f)
    val valueStyle = MaterialTheme.typography.labelSmall.copy(
        color = ModoAlertaColors.Ink,
        fontWeight = FontWeight.Medium,
    )
    val currentValueStyle = valueStyle.copy(color = ModoAlertaColors.Orange)
    val dateStyle = MaterialTheme.typography.labelSmall.copy(color = ModoAlertaColors.InkMuted)
    val axisStyle = MaterialTheme.typography.labelSmall.copy(color = ModoAlertaColors.InkMuted)
    val ringColor = statusColor(river?.level?.status)

    // Keep the plot area stable (138 dp) while making room for larger labels at 200 % font scale.
    // At large scales the dates move to the multiline summary, so less bottom padding is needed.
    val chartHeight = (210f + (if (compactLabels) 68f else 102f) * (fontScale - 1f)).dp
    val rightPad = (18f + 10f * (fontScale - 1f)).dp
    val topPad = (34f + 56f * (fontScale - 1f)).dp
    val bottomPad = (38f + (if (compactLabels) 12f else 46f) * (fontScale - 1f)).dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val overview = data.overview
        if (overview != null) {
            HistoricalRangeRail(overview = overview, station = station, stackedLabels = compactLabels)
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
                .semantics { contentDescription = description },
        ) {
            val right = rightPad.toPx()
            val top = topPad.toPx()
            val bottom = bottomPad.toPx()
            val detail = data.detailPoints

            val axisLabels = (0..3).map { lineIndex ->
                val value = data.yMax - data.rangeM * lineIndex / 3.0
                String.format(Locale.US, "%.1f", value).replace('.', ',') + " m"
            }
            // Reserve exactly the space needed by the widest Y-axis tick so plot labels never collide with it.
            val widestAxis = axisLabels.maxOf { label ->
                textMeasurer.measure(label, style = axisStyle).size.width
            }
            val left = widestAxis + 10.dp.toPx()
            val chartWidth = size.width - left - right
            val chartHeightPx = size.height - top - bottom

            fun yFor(value: Double): Float =
                top + ((data.yMax - value) / data.rangeM).toFloat() * chartHeightPx

            fun xFor(index: Int): Float = if (detail.size == 1) {
                left + chartWidth / 2f
            } else {
                left + chartWidth * index / (detail.size - 1)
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

            val coordinates = detail.mapIndexed { index, point ->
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

            detail.forEachIndexed { index, point ->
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

            val labelGap = 4.dp.toPx()
            val valueLayouts = detail.map { point ->
                textMeasurer.measure(
                    formatLevel(point.valueM),
                    style = if (point.isCurrent) currentValueStyle else valueStyle,
                )
            }
            drawCollisionAwareLabels(
                coordinates = coordinates,
                layouts = valueLayouts,
                above = true,
                minX = left,
                maxX = size.width - right,
                height = size.height,
                labelGap = labelGap,
                verticalOffset = 12.dp.toPx(),
            )
            if (!compactLabels) {
                val dateLayouts = detail.map { point -> textMeasurer.measure(point.dateLabel, style = dateStyle) }
                drawCollisionAwareLabels(
                    coordinates = coordinates,
                    layouts = dateLayouts,
                    above = false,
                    minX = left,
                    maxX = size.width - right,
                    height = size.height,
                    labelGap = labelGap,
                    verticalOffset = 10.dp.toPx(),
                )
            }
        }

        Text(
            text = summary,
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun HistoricalRangeRail(
    overview: RiverChartOverview,
    station: String,
    stackedLabels: Boolean,
) {
    val fractionPct = (overview.currentFraction * 100.0).roundToInt().coerceIn(0, 100)
    val description =
        "Rango histórico de $station: ${rangePointLabel(overview.minPoint)}; " +
            "${rangePointLabel(overview.maxPoint)}; HOY al $fractionPct % del rango"
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "RANGO HISTÓRICO",
            style = MaterialTheme.typography.labelSmall,
            color = ModoAlertaColors.InkMuted,
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .semantics { contentDescription = description },
        ) {
            val pad = 8.dp.toPx()
            val y = size.height / 2f
            val start = Offset(pad, y)
            val end = Offset(size.width - pad, y)
            drawLine(
                color = ModoAlertaColors.Outline,
                start = start,
                end = end,
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = ModoAlertaColors.Cyan.copy(alpha = 0.55f),
                start = start,
                end = end,
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(color = ModoAlertaColors.Cyan, radius = 3.dp.toPx(), center = start)
            drawCircle(color = ModoAlertaColors.Cyan, radius = 3.dp.toPx(), center = end)
            val marker = Offset(
                x = start.x + (end.x - start.x) * overview.currentFraction.toFloat(),
                y = y,
            )
            drawCircle(
                color = ModoAlertaColors.Orange.copy(alpha = 0.30f),
                radius = 8.dp.toPx(),
                center = marker,
            )
            drawCircle(color = ModoAlertaColors.BgPanel, radius = 5.dp.toPx(), center = marker)
            drawCircle(color = ModoAlertaColors.Orange, radius = 4.5.dp.toPx(), center = marker)
        }
        if (stackedLabels) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = rangePointLabel(overview.minPoint),
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                )
                Text(
                    text = rangePointLabel(overview.maxPoint),
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = rangePointLabel(overview.minPoint),
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = rangePointLabel(overview.maxPoint),
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

private fun DrawScope.drawCollisionAwareLabels(
    coordinates: List<Offset>,
    layouts: List<TextLayoutResult>,
    above: Boolean,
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
        val rawTop = if (above) {
            center.y - verticalOffset - layout.size.height - rowOffset
        } else {
            center.y + verticalOffset + rowOffset
        }
        val top = rawTop.coerceIn(0f, (height - layout.size.height).coerceAtLeast(0f))
        // Subtle plate keeps labels readable when the line passes behind them.
        val platePad = 1.5.dp.toPx()
        drawRect(
            color = ModoAlertaColors.BgPanel.copy(alpha = 0.86f),
            topLeft = Offset(xLeft - platePad, top - platePad),
            size = androidx.compose.ui.geometry.Size(
                width = layout.size.width + platePad * 2f,
                height = layout.size.height + platePad * 2f,
            ),
        )
        drawText(textLayoutResult = layout, topLeft = Offset(xLeft, top))
    }
}

private fun formatChartValue(value: Double): String = formatLevel(value).removeSuffix(" m")

private fun rangePointLabel(point: RiverChartPoint): String {
    val shortLabel = when {
        point.kind == MilestoneKind.ACTUAL && point.record == "max_equal" -> "HOY = MÁX"
        point.kind == MilestoneKind.ACTUAL && point.record == "new_max" -> "HOY = NUEVO MÁX"
        else -> point.label
    }
    return "$shortLabel ${formatChartValue(point.valueM)} (${point.dateLabel})"
}

private fun buildDescription(station: String, data: RiverChartData): String {
    val points = data.points.joinToString("; ") { point ->
        val derived = if (point.isDerived) ", derivado de variación 24 h" else ""
        "${point.label} ${formatLevel(point.valueM)} (${point.dateLabel})$derived"
    }
    return "Perfil de altura de $station: $points"
}

private fun buildSummary(data: RiverChartData, multiline: Boolean = false): String =
    data.points.joinToString(if (multiline) "\n" else "  ·  ") { point ->
        "${point.label} ${formatChartValue(point.valueM)} (${point.dateLabel})"
    }
