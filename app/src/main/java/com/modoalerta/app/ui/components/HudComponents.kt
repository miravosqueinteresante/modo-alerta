package com.modoalerta.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.modoalerta.app.ui.statusLabel
import com.modoalerta.app.ui.theme.ModoAlertaColors

class ChamferShape(
    private val cut: Dp = 12.dp,
    private val cutTopStart: Boolean = false,
    private val cutTopEnd: Boolean = true,
    private val cutBottomEnd: Boolean = false,
    private val cutBottomStart: Boolean = true,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val c = with(density) { cut.toPx() }.coerceAtMost(minOf(size.width, size.height) * 0.35f)
        val path = Path().apply {
            moveTo(if (cutTopStart) c else 0f, 0f)
            lineTo(if (cutTopEnd) size.width - c else size.width, 0f)
            if (cutTopEnd) lineTo(size.width, c)
            lineTo(size.width, if (cutBottomEnd) size.height - c else size.height)
            if (cutBottomEnd) lineTo(size.width - c, size.height)
            lineTo(if (cutBottomStart) c else 0f, size.height)
            if (cutBottomStart) lineTo(0f, size.height - c)
            lineTo(0f, if (cutTopStart) c else 0f)
            if (cutTopStart) lineTo(c, 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

val HudPanelShape: Shape = ChamferShape()
val HudButtonShape: Shape = ChamferShape(
    cut = 6.dp,
    cutTopStart = true,
    cutTopEnd = false,
    cutBottomEnd = true,
    cutBottomStart = false,
)

fun statusColor(status: String?): Color = when (status) {
    "normal" -> ModoAlertaColors.Mint
    "alerta" -> ModoAlertaColors.Yellow
    "critico" -> ModoAlertaColors.OrangeCritical
    "desastre" -> ModoAlertaColors.Red
    else -> ModoAlertaColors.MutedStatus
}

@Composable
fun HudPanel(
    label: String,
    modifier: Modifier = Modifier,
    index: String? = null,
    accent: Color = ModoAlertaColors.Orange,
    warningStripe: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(HudPanelShape)
            .background(ModoAlertaColors.BgPanel.copy(alpha = 0.96f))
            .border(1.dp, ModoAlertaColors.Outline, HudPanelShape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(accent),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                modifier = Modifier.weight(1f),
            )
            if (warningStripe) {
                Spacer(Modifier.width(8.dp))
                HazardStripe(color = accent)
            }
            if (index != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = index,
                    style = MaterialTheme.typography.labelSmall,
                    color = ModoAlertaColors.InkMuted,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(ModoAlertaColors.Outline.copy(alpha = 0.7f)),
        )
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
private fun HazardStripe(color: Color) {
    Canvas(modifier = Modifier.width(46.dp).height(8.dp)) {
        drawRect(ModoAlertaColors.BgDeep)
        val step = 8.dp.toPx()
        var x = -size.height
        while (x < size.width) {
            drawLine(
                color = color,
                start = Offset(x, size.height),
                end = Offset(x + size.height, 0f),
                strokeWidth = 3.dp.toPx(),
            )
            x += step
        }
    }
}

@Composable
fun HudButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = ModoAlertaColors.Orange,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = HudButtonShape,
        border = BorderStroke(1.dp, if (enabled) accent else ModoAlertaColors.Outline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ModoAlertaColors.BgPanelRaised,
            contentColor = ModoAlertaColors.Ink,
            disabledContainerColor = ModoAlertaColors.BgPanel,
            disabledContentColor = ModoAlertaColors.InkMuted,
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(text = text.uppercase(), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun StatusChip(status: String?, modifier: Modifier = Modifier, label: String? = null) {
    val color = statusColor(status)
    val resolvedLabel = label?.takeIf { it.isNotBlank() } ?: statusLabel(status)
    Row(
        modifier = modifier
            .border(1.dp, color, HudButtonShape)
            .background(ModoAlertaColors.BgPanelRaised)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(color)
                .semantics { contentDescription = "Indicador de estado $resolvedLabel" },
        )
        Text(
            text = resolvedLabel.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = ModoAlertaColors.Ink,
        )
    }
}

@Composable
fun HudBackground(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ModoAlertaColors.BgDeep,
                        Color(0xFF071019),
                        ModoAlertaColors.BgDeep,
                    ),
                ),
            ),
    ) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(ModoAlertaColors.Orange.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.12f),
                radius = size.width * 0.95f,
            ),
            size = size,
        )
        val gridStep = 36.dp.toPx()
        var x = 0f
        while (x <= size.width) {
            drawLine(
                color = ModoAlertaColors.Grid.copy(alpha = 0.24f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f,
            )
            x += gridStep
        }
        var y = 0f
        while (y <= size.height) {
            drawLine(
                color = ModoAlertaColors.Grid.copy(alpha = 0.18f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
            )
            y += gridStep
        }
        val scanStep = 4.dp.toPx()
        y = 0f
        while (y <= size.height) {
            drawLine(
                color = Color.White.copy(alpha = 0.022f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
            )
            y += scanStep
        }
    }
}
