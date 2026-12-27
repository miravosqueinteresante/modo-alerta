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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.modoalerta.app.data.RiverInfo
import com.modoalerta.app.ui.chart.RiverChartData
import com.modoalerta.app.ui.chart.RiverChartPoint
import com.modoalerta.app.ui.chart.buildRiverChartData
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
    val summary = buildSummary(data)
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
    val valueStyle = MaterialTheme.typography.labelSmall.copy(
        color = ModoAlertaColors.Ink,
        fontWeight = FontWeight.Medium,
    )
    val currentValueStyle = valueStyle.copy(color = ModoAlertaColors.Orange)
    val dateStyle = MaterialTheme.typography.labelSmall.copy(color = ModoAlertaColors.InkMuted)
    val axisStyle = MaterialTheme.typography.labelSmall.copy(color = ModoAlertaColors.InkMuted)
    val ringColor = statusColor(river?.level?.status)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .semantics { contentDescription = description },
        ) {
            val leftPad = 46.dp.toPx()
            val rightPad = 18.dp.toPx()
            val topPad = 34.dp.toPx()
            val bottomPad = 38.dp.toPx()
            val chartWidth = size.width - leftPad - rightPad
            val chartHeight = size.height - topPad - bottomPad

            fun yFor(value: Double): Float =
                topPad + ((data.yMax - value) / (data.yMax - data.yMin)).toFloat() * chartHeight

            fun xFor(index: Int): Float = if (data.points.size == 1) {
                leftPad + chartWidth / 2f
            } else {
                leftPad + chartWidth * index / (data.points.size - 1)
            }

            for (lineIndex in 0..3) {
                val value = data.yMax - (data.yMax - data.yMin) * lineIndex / 3.0
                val y = yFor(value)
                drawLine(
                    color = ModoAlertaColors.Grid.copy(alpha = 0.7f),
                    start = Offset(leftPad, y),
                    end = Offset(size.width - rightPad, y),
                    strokeWidth = 1.dp.toPx(),
                )
                val axisLabel = String.format(Locale.US, "%.1f", value).replace('.', ',') + " m"
                val measured = textMeasurer.measure(axisLabel, style = axisStyle)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(0f, y - measured.size.height / 2f),
                )
            }

            val coordinates = data.points.mapIndexed { index, point ->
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

            data.points.forEachIndexed { index, point ->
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

                val valueText = formatLevel(point.valueM)
                val valueLayout = textMeasurer.measure(
                    valueText,
                    style = if (point.isCurrent) currentValueStyle else valueStyle,
                )
                val valueTop = (center.y - 24.dp.toPx() - valueLayout.size.height).coerceAtLeast(0f)
                drawText(
                    textLayoutResult = valueLayout,
                    topLeft = Offset(center.x - valueLayout.size.width / 2f, valueTop),
                )

                val dateLayout = textMeasurer.measure(point.dateLabel, style = dateStyle)
                val dateTop = (center.y + 12.dp.toPx()).coerceAtMost(size.height - dateLayout.size.height)
                drawText(
                    textLayoutResult = dateLayout,
                    topLeft = Offset(
                        (center.x - dateLayout.size.width / 2f).coerceIn(0f, size.width - dateLayout.size.width),
                        dateTop,
                    ),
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

private fun formatChartValue(value: Double): String = formatLevel(value).removeSuffix(" m")

private fun buildDescription(station: String, data: RiverChartData): String {
    val points = data.points.joinToString("; ") { point ->
        val derived = if (point.isDerived) ", derivado de variación 24 h" else ""
        "${point.label} ${formatLevel(point.valueM)} (${point.dateLabel})$derived"
    }
    return "Perfil de altura de $station: $points"
}

private fun buildSummary(data: RiverChartData): String =
    data.points.joinToString("  ·  ") { point ->
        "${point.label} ${formatChartValue(point.valueM)} (${point.dateLabel})"
    }
