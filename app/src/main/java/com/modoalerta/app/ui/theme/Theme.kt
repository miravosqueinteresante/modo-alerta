package com.modoalerta.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ModoAlertaColorScheme = darkColorScheme(
    primary = ModoAlertaColors.Sun,
    onPrimary = ModoAlertaColors.BgDeep,
    secondary = ModoAlertaColors.WaterLight,
    onSecondary = ModoAlertaColors.BgDeep,
    background = ModoAlertaColors.BgDeep,
    onBackground = ModoAlertaColors.Ink,
    surface = ModoAlertaColors.BgPanel,
    onSurface = ModoAlertaColors.Ink,
    surfaceVariant = ModoAlertaColors.BgPanelAlt,
    onSurfaceVariant = ModoAlertaColors.InkMuted,
    error = ModoAlertaColors.AlertRed,
    onError = ModoAlertaColors.BgDeep,
    outline = ModoAlertaColors.InkMuted,
)

@Composable
fun ModoAlertaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ModoAlertaColorScheme,
        typography = ModoAlertaTypography,
        content = content,
    )
}
