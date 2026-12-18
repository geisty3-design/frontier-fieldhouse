package com.chadgeist.frontierfieldhouse.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PineBackground = Color(0xFF0F1F18)
val PineSurface = Color(0xFF162921)
val PineElevated = Color(0xFF1E372C)
val PineBorder = Color(0xFF2A473A)
val AmberGold = Color(0xFFD97706)
val AmberBright = Color(0xFFF59E0B)
val SageAccent = Color(0xFF84A98C)
val IvoryText = Color(0xFFF3F6F1)
val MutedSageText = Color(0xFF9CB3A5)

private val FieldhouseDarkColors = darkColorScheme(
    primary = AmberGold,
    onPrimary = PineBackground,
    primaryContainer = Color(0xFF3A280C),
    onPrimaryContainer = Color(0xFFFEF3C7),
    secondary = SageAccent,
    onSecondary = PineBackground,
    secondaryContainer = Color(0xFF234235),
    onSecondaryContainer = Color(0xFFE6F4EA),
    background = PineBackground,
    onBackground = IvoryText,
    surface = PineSurface,
    onSurface = IvoryText,
    surfaceVariant = PineElevated,
    onSurfaceVariant = MutedSageText,
    outline = PineBorder
)

@Composable
fun FrontierFieldhouseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FieldhouseDarkColors,
        content = content
    )
}
