package com.modoalerta.app

import com.modoalerta.app.ui.theme.ModoAlertaPalette
import org.junit.Assert.assertEquals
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
        "bgPanelRaised" to ModoAlertaPalette.BgPanelRaised,
    )

    private val textTokens = mapOf(
        "ink" to ModoAlertaPalette.Ink,
        "inkMuted" to ModoAlertaPalette.InkMuted,
    )

    private val signalTokens = mapOf(
        "orange" to ModoAlertaPalette.Orange,
        "cyan" to ModoAlertaPalette.Cyan,
        "yellow" to ModoAlertaPalette.Yellow,
        "mint" to ModoAlertaPalette.Mint,
        "orangeCritical" to ModoAlertaPalette.OrangeCritical,
        "red" to ModoAlertaPalette.Red,
        "mutedStatus" to ModoAlertaPalette.MutedStatus,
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
    fun `signal tokens meet 4_5 on all backgrounds`() {
        for ((bgName, bg) in backgrounds) {
            for ((fgName, fg) in signalTokens) {
                val contrast = ratio(fg, bg)
                assertTrue("$fgName on $bgName = $contrast", contrast >= 4.5)
            }
        }
    }

    @Test
    fun `palette keeps fourteen tokens with muted status aliasing ink muted`() {
        val all = listOf(
            ModoAlertaPalette.BgDeep,
            ModoAlertaPalette.BgPanel,
            ModoAlertaPalette.BgPanelRaised,
            ModoAlertaPalette.Outline,
            ModoAlertaPalette.Grid,
            ModoAlertaPalette.Ink,
            ModoAlertaPalette.InkMuted,
            ModoAlertaPalette.Orange,
            ModoAlertaPalette.Cyan,
            ModoAlertaPalette.Yellow,
            ModoAlertaPalette.Mint,
            ModoAlertaPalette.OrangeCritical,
            ModoAlertaPalette.Red,
            ModoAlertaPalette.MutedStatus,
        )
        assertTrue(all.size == 14)
        assertEquals(13, all.toSet().size)
        assertEquals(ModoAlertaPalette.InkMuted, ModoAlertaPalette.MutedStatus)
    }
}
