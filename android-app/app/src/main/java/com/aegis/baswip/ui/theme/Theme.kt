package com.aegis.baswip.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BrandMaroon = Color(0xFF7A1F2E)
val BrandDark   = Color(0xFF5A1521)
val RoseBg      = Color(0xFFF6ECEC)
val RoseSoft    = Color(0xFFF2E4E5)
val RoseTint    = Color(0xFFF3DFE2)
val LineRose    = Color(0xFFE6D3D5)
val InkDark     = Color(0xFF2B1618)
val InkMuted    = Color(0xFF6E5457)
val TealCost    = Color(0xFF2F7A78)
val GoodGreen   = Color(0xFF2E7D4F)
val GoldHold    = Color(0xFFD08A2E)
val AlertRed    = Color(0xFFB3261E)

private val AegisLightColors = lightColorScheme(
    primary = BrandMaroon,
    onPrimary = Color.White,
    primaryContainer = RoseTint,
    onPrimaryContainer = BrandDark,
    secondary = TealCost,
    onSecondary = Color.White,
    background = RoseBg,
    onBackground = InkDark,
    surface = Color.White,
    onSurface = InkDark,
    surfaceVariant = RoseSoft,
    onSurfaceVariant = InkMuted,
    outline = LineRose,
    error = AlertRed
)

@Composable
fun BasWipTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AegisLightColors,
        content = content
    )
}
