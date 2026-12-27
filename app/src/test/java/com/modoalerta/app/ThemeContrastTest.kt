package com.modoalerta.app

import com.modoalerta.app.ui.theme.ModoAlertaPalette
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {
    private fun linear(channel: Int): Double {
        val s = channel / 255.0
        return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
    }

    private fun luminance(argb: Long): Double {
        val r = ((argb shr 16) and 0xFF).toInt()
        val g = ((argb shr 8) and 0xFF).toInt()
        val b = (argb and 0xFF).toInt()
        return 0.2126 * linear(r) + 0.7152 * linear(g) + 0.0722 * linear(b)
    }

    private fun ratio(foreground: Long, background: Long): Double {
        val a = luminance(foreground)
        val b = luminance(background)
        val hi = maxOf(a, b)
        val lo = minOf(a, b)
        return (hi + 0.05) / (lo + 0.05)
    }

    private val backgrounds = mapOf(
        "bgDeep" to ModoAlertaPalette.BgDeep,
        "bgPanel" to ModoAlertaPalette.BgPanel,
        "bgPanelAlt" to ModoAlertaPalette.BgPanelAlt,
    )

    private val textTokens = mapOf(
        "ink" to ModoAlertaPalette.Ink,
        "inkMuted" to ModoAlertaPalette.InkMuted,
    )

    private val statusTokens = mapOf(
        "mint" to ModoAlertaPalette.Mint,
        "alertYellow" to ModoAlertaPalette.AlertYellow,
        "alertOrange" to ModoAlertaPalette.AlertOrange,
        "alertRed" to ModoAlertaPalette.AlertRed,
    )

    @Test
    fun `text tokens meet 4_5 on all backgrounds`() {
        for ((bgName, bg) in backgrounds) {
            for ((fgName, fg) in textTokens) {
                val contrast = ratio(fg, bg)
                assertTrue("$fgName on $bgName = $contrast", contrast >= 4.5)
            }
        }
    }

    @Test
    fun `status tokens meet 3_0 on all backgrounds for non text`() {
        for ((bgName, bg) in backgrounds) {
            for ((fgName, fg) in statusTokens) {
                val contrast = ratio(fg, bg)
                assertTrue("$fgName on $bgName = $contrast", contrast >= 3.0)
            }
        }
    }

    @Test
    fun `palette keeps 16 distinct tokens`() {
        val all = listOf(
            ModoAlertaPalette.BgDeep,
            ModoAlertaPalette.BgPanel,
            ModoAlertaPalette.BgPanelAlt,
            ModoAlertaPalette.Ink,
            ModoAlertaPalette.InkMuted,
            ModoAlertaPalette.Sun,
            ModoAlertaPalette.Coral,
            ModoAlertaPalette.Mint,
            ModoAlertaPalette.WaterLight,
            ModoAlertaPalette.WaterMid,
            ModoAlertaPalette.WaterDark,
            ModoAlertaPalette.LandGreen,
            ModoAlertaPalette.AlertYellow,
            ModoAlertaPalette.AlertOrange,
            ModoAlertaPalette.AlertRed,
            ModoAlertaPalette.Shadow,
        )
        assertTrue(all.size == 16 && all.toSet().size == 16)
    }
}
