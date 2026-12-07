package com.reduto.pmerj.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

object Noir {
    val Background = Color(0xFF080809)
    val Surface = Color(0xFF141416)
    val Elevated = Color(0xFF1C1C1F)
    val Border = Color(0xFF29292D)
    val Primary = Color(0xFFF4F4F5)
    val Secondary = Color(0xFFA1A1AA)
    val Muted = Color(0xFF71717A)
    val Success = Color(0xFF34D399)
    val Warning = Color(0xFFFBBF24)
    val Danger = Color(0xFFF87171)
    val Blue = Color(0xFF60A5FA)
}

private val NoirColors = darkColorScheme(
    primary = Noir.Primary,
    onPrimary = Noir.Background,
    secondary = Noir.Secondary,
    background = Noir.Background,
    onBackground = Noir.Primary,
    surface = Noir.Surface,
    onSurface = Noir.Primary,
    surfaceVariant = Noir.Elevated,
    onSurfaceVariant = Noir.Secondary,
    outline = Noir.Border,
    error = Noir.Danger
)

private val NoirShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NoirTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NoirColors,
        shapes = NoirShapes,
        content = content
    )
}
