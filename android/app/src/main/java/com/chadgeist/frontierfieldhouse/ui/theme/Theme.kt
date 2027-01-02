package com.chadgeist.frontierfieldhouse.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// AllTrails-Inspired Organic Woodland & Daylight Trail Palette
val Pine950 = Color(0xFF071910)
val Pine900 = Color(0xFF102419)
val Pine800 = Color(0xFF1B4330)
val Pine700 = Color(0xFF265940)

val Gold500 = Color(0xFFD99B26)
val Gold400 = Color(0xFFE8B959)
val Gold100 = Color(0xFFFEF3D6)

// Legacy aliases kept for seamless color reference
val PineBackground = Color(0xFF101914)
val PineSurface = Color(0xFF18251E)
val PineElevated = Color(0xFF203128)
val PineBorder = Color(0xFF2B4236)
val AmberGold = Gold500
val AmberBright = Gold400
val SageAccent = Color(0xFF52C48C)
val IvoryText = Color(0xFFF2F6F3)
val MutedSageText = Color(0xFFA2B6AB)

private val PineDarkColors = darkColorScheme(
    primary = Color(0xFF52C48C),
    onPrimary = Color(0xFF061B10),
    primaryContainer = Color(0xFF1E4633),
    onPrimaryContainer = Color(0xFFD9F7E6),
    secondary = Gold400,
    onSecondary = Color(0xFF1B1304),
    secondaryContainer = Color(0xFF22362B),
    onSecondaryContainer = Color(0xFFDDF5E7),
    background = Color(0xFF101914),
    onBackground = Color(0xFFF2F6F3),
    surface = Color(0xFF101914),
    onSurface = Color(0xFFF2F6F3),
    surfaceVariant = Color(0xFF203128),
    onSurfaceVariant = Color(0xFFA3B7AC),
    surfaceContainerLowest = Color(0xFF0B120E),
    surfaceContainerLow = Color(0xFF18251E),
    surfaceContainer = Color(0xFF1E2E26),
    surfaceContainerHigh = Color(0xFF263A2F),
    surfaceContainerHighest = Color(0xFF2F473A),
    outline = Color(0xFF314A3D),
    outlineVariant = Color(0xFF314A3D).copy(alpha = 0.50f),
)

// Zero-blue-light warm Campfire / Tent Night-Vision scheme
private val CampfireNightColors = darkColorScheme(
    primary = Color(0xFFF09A3E),
    onPrimary = Color(0xFF160D06),
    primaryContainer = Color(0xFF3E2614),
    onPrimaryContainer = Color(0xFFFCE4C8),
    secondary = Color(0xFFE3AA71),
    onSecondary = Color(0xFF160D06),
    secondaryContainer = Color(0xFF2F2014),
    onSecondaryContainer = Color(0xFFFAE2C4),
    background = Color(0xFF0E0A08),
    onBackground = Color(0xFFF7E8D8),
    surface = Color(0xFF0E0A08),
    onSurface = Color(0xFFF7E8D8),
    surfaceVariant = Color(0xFF271D16),
    onSurfaceVariant = Color(0xFFBFA58E),
    surfaceContainerLowest = Color(0xFF070504),
    surfaceContainerLow = Color(0xFF17120E),
    surfaceContainer = Color(0xFF201813),
    surfaceContainerHigh = Color(0xFF2A2019),
    surfaceContainerHighest = Color(0xFF35281F),
    outline = Color(0xFF463325),
    outlineVariant = Color(0xFF463325).copy(alpha = 0.50f),
)

// Crisp AllTrails Daylight Trail scheme
private val DaylightTrailColors = lightColorScheme(
    primary = Color(0xFF1E4D36),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9F2E3),
    onPrimaryContainer = Color(0xFF0A2116),
    secondary = Color(0xFF2D6A4F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5EFE8),
    onSecondaryContainer = Color(0xFF122B1E),
    background = Color(0xFFF5F6F2),
    onBackground = Color(0xFF13221A),
    surface = Color(0xFFF5F6F2),
    onSurface = Color(0xFF13221A),
    surfaceVariant = Color(0xFFE5ECE6),
    onSurfaceVariant = Color(0xFF53675C),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEEF2EE),
    surfaceContainerHigh = Color(0xFFE4EBE5),
    surfaceContainerHighest = Color(0xFFD8E2DA),
    outline = Color(0xFFC8D5CB),
    outlineVariant = Color(0xFFC8D5CB).copy(alpha = 0.55f),
)

private val FieldhouseTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.3).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 23.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
    ),
)

private val FieldhouseShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun FrontierFieldhouseTheme(
    themeMode: String = "pine",
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val isLight = themeMode == "daylight"
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isLight) dynamicLightColorScheme(context) else dynamicDarkColorScheme(context)
        }
        themeMode == "campfire" -> CampfireNightColors
        isLight -> DaylightTrailColors
        else -> PineDarkColors
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = FieldhouseTypography,
        shapes = FieldhouseShapes,
        content = content,
    )
}
