package com.modoalerta.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.modoalerta.app.ui.theme.ModoAlertaColors
import com.modoalerta.app.util.SceneKind
import com.modoalerta.app.util.sceneKindFor
import com.modoalerta.app.util.waterOffsetFor

@Composable
fun PixelScene(
    condition: String?,
    status: String?,
    trendCm: Double?,
    modifier: Modifier = Modifier,
) {
    val kind = sceneKindFor(condition)
    val offset = waterOffsetFor(trendCm, status)
    val weatherLabel = when (kind) {
        SceneKind.SUNNY -> "soleado"
        SceneKind.CLOUDY -> "nublado"
        SceneKind.RAIN -> "lluvia"
        SceneKind.STORM -> "tormenta"
    }
    val riverLabel = when (status) {
        "desastre" -> "río desbordado"
        "critico" -> "río en nivel crítico"
        "alerta" -> "río en alerta"
        "normal" -> "río normal"
        else -> "río"
    }
    val description = "Escena pixel: Capi con baliza junto al $riverLabel, clima $weatherLabel"

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .background(ModoAlertaColors.BgDeep)
            .semantics { contentDescription = description },
    ) {
        val cw = size.width / 64f
        val ch = size.height / 32f

        fun block(x: Int, y: Int, width: Int, height: Int, color: Color) {
            drawRect(
                color = color,
                topLeft = Offset(x * cw, y * ch),
                size = Size(width * cw, height * ch),
            )
        }

        when (kind) {
            SceneKind.SUNNY -> {
                block(47, 5, 9, 3, ModoAlertaColors.Sun)
                block(49, 3, 5, 7, ModoAlertaColors.Sun)
                block(10, 8, 12, 3, ModoAlertaColors.InkMuted)
                block(12, 6, 8, 2, ModoAlertaColors.InkMuted)
            }
            SceneKind.CLOUDY -> {
                block(40, 5, 10, 3, ModoAlertaColors.Ink)
                block(42, 3, 6, 2, ModoAlertaColors.Ink)
                block(12, 8, 14, 3, ModoAlertaColors.InkMuted)
            }
            SceneKind.RAIN -> {
                block(40, 4, 12, 4, ModoAlertaColors.InkMuted)
                block(42, 2, 8, 2, ModoAlertaColors.InkMuted)
                block(10, 7, 14, 3, ModoAlertaColors.WaterLight)
                for (x in listOf(12, 20, 28, 36, 44, 52)) {
                    block(x, 11 + (x % 3), 1, 2, ModoAlertaColors.WaterLight)
                }
            }
            SceneKind.STORM -> {
                block(38, 3, 16, 4, ModoAlertaColors.WaterDark)
                block(41, 1, 10, 2, ModoAlertaColors.WaterDark)
                block(44, 8, 2, 3, ModoAlertaColors.AlertYellow)
                block(42, 10, 3, 2, ModoAlertaColors.AlertYellow)
                block(41, 12, 2, 2, ModoAlertaColors.AlertYellow)
                for (x in listOf(10, 18, 26, 34)) {
                    block(x, 10, 1, 2, ModoAlertaColors.WaterLight)
                }
            }
        }

        val waterTop = (32 - 11 - offset).coerceIn(10, 29)
        block(0, (waterTop - 4).coerceAtLeast(0), 64, 4, ModoAlertaColors.WaterDark)
        block(0, waterTop, 64, 32 - waterTop, ModoAlertaColors.WaterMid)
        block(0, waterTop, 64, 1, ModoAlertaColors.WaterLight)
        block(0, waterTop + 3, 64, 1, ModoAlertaColors.WaterDark)
        block(0, waterTop + 6, 64, 2, ModoAlertaColors.WaterDark)
        for (x in listOf(4, 16, 30, 46, 56)) {
            block(x, waterTop + 2, 4, 1, ModoAlertaColors.WaterLight)
        }

        val shoreTop = (waterTop - 4).coerceAtLeast(5)
        block(44, shoreTop, 14, 4, ModoAlertaColors.LandGreen)
        block(46, shoreTop - 3, 7, 3, ModoAlertaColors.Sun)
        block(52, shoreTop - 5, 3, 3, ModoAlertaColors.Sun)
        block(52, shoreTop - 6, 1, 1, ModoAlertaColors.Sun)
        block(54, shoreTop - 6, 1, 1, ModoAlertaColors.Sun)
        block(53, shoreTop - 4, 1, 1, ModoAlertaColors.BgDeep)
        block(48, shoreTop - 6, 1, 3, ModoAlertaColors.InkMuted)
        block(47, shoreTop - 7, 3, 2, ModoAlertaColors.AlertYellow)
        block(0, 31, 64, 1, ModoAlertaColors.Shadow)
    }
}
