package com.modoalerta.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

val ModoAlertaShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(3.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(8.dp),
)

private val ModoAlertaColorScheme = darkColorScheme(
    primary = ModoAlertaColors.Orange,
    onPrimary = ModoAlertaColors.BgDeep,
    primaryContainer = ModoAlertaColors.BgPanelRaised,
    onPrimaryContainer = ModoAlertaColors.Ink,
    secondary = ModoAlertaColors.Cyan,
    onSecondary = ModoAlertaColors.BgDeep,
    tertiary = ModoAlertaColors.Yellow,
    onTertiary = ModoAlertaColors.BgDeep,
    background = ModoAlertaColors.BgDeep,
    onBackground = ModoAlertaColors.Ink,
    surface = ModoAlertaColors.BgPanel,
    onSurface = ModoAlertaColors.Ink,
    surfaceVariant = ModoAlertaColors.BgPanelRaised,
    onSurfaceVariant = ModoAlertaColors.InkMuted,
    outline = ModoAlertaColors.Outline,
    outlineVariant = ModoAlertaColors.Grid,
    error = ModoAlertaColors.Red,
    onError = ModoAlertaColors.BgDeep,
)

@Composable
fun ModoAlertaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ModoAlertaColorScheme,
        typography = ModoAlertaTypography,
        shapes = ModoAlertaShapes,
        content = content,
    )
}
