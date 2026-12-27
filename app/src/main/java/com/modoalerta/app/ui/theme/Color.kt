package com.modoalerta.app.ui.theme

import androidx.compose.ui.graphics.Color

object ModoAlertaPalette {
    const val BgDeep: Long = 0xFF05080D
    const val BgPanel: Long = 0xFF0B121B
    const val BgPanelRaised: Long = 0xFF111D2A
    const val Outline: Long = 0xFF274257
    const val Grid: Long = 0xFF173247
    const val Ink: Long = 0xFFE9F2F4
    const val InkMuted: Long = 0xFF93A8B8
    const val Orange: Long = 0xFFFF6B1A
    const val Cyan: Long = 0xFF45E6FF
    const val Yellow: Long = 0xFFFFD43B
    const val Mint: Long = 0xFF2EE6A6
    const val OrangeCritical: Long = 0xFFFF8A1F
    const val Red: Long = 0xFFFF3B5C
    const val MutedStatus: Long = 0xFF93A8B8
}

object ModoAlertaColors {
    val BgDeep = Color(ModoAlertaPalette.BgDeep)
    val BgPanel = Color(ModoAlertaPalette.BgPanel)
    val BgPanelRaised = Color(ModoAlertaPalette.BgPanelRaised)
    val Outline = Color(ModoAlertaPalette.Outline)
    val Grid = Color(ModoAlertaPalette.Grid)
    val Ink = Color(ModoAlertaPalette.Ink)
    val InkMuted = Color(ModoAlertaPalette.InkMuted)
    val Orange = Color(ModoAlertaPalette.Orange)
    val Cyan = Color(ModoAlertaPalette.Cyan)
    val Yellow = Color(ModoAlertaPalette.Yellow)
    val Mint = Color(ModoAlertaPalette.Mint)
    val OrangeCritical = Color(ModoAlertaPalette.OrangeCritical)
    val Red = Color(ModoAlertaPalette.Red)
    val MutedStatus = Color(ModoAlertaPalette.MutedStatus)

    // Legacy 16-bit aliases kept only while the old pixel components are removed in Task 6.
    @Deprecated("Legacy 16-bit token; use BgPanelRaised")
    val BgPanelAlt = BgPanelRaised
    @Deprecated("Legacy 16-bit token; use Yellow")
    val Sun = Yellow
    @Deprecated("Legacy 16-bit token; use Cyan")
    val WaterLight = Cyan
    @Deprecated("Legacy 16-bit token; use Cyan")
    val WaterMid = Cyan
    @Deprecated("Legacy 16-bit token; use BgDeep")
    val WaterDark = BgDeep
    @Deprecated("Legacy 16-bit token; use Mint")
    val LandGreen = Mint
    @Deprecated("Legacy 16-bit token; use Yellow")
    val AlertYellow = Yellow
    @Deprecated("Legacy 16-bit token; use OrangeCritical")
    val AlertOrange = OrangeCritical
    @Deprecated("Legacy 16-bit token; use Red")
    val AlertRed = Red
    @Deprecated("Legacy 16-bit token; use BgDeep")
    val Shadow = BgDeep
}
