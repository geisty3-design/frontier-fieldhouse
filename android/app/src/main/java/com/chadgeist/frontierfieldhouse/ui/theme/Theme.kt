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

// Android 18 Deep Forest & Warm Gold Expressive Tonal Palette
val Pine950 = Color(0xFF071711)
val Pine900 = Color(0xFF0E261C)
val Pine800 = Color(0xFF163A2B)
val Pine700 = Color(0xFF1F503B)

val Gold500 = Color(0xFFD99B26)
val Gold400 = Color(0xFFF3BE58)
val Gold100 = Color(0xFFFEF3D6)

// Legacy aliases kept for seamless color reference
val PineBackground = Color(0xFF09130F)
val PineSurface = Color(0xFF102019)
val PineElevated = Color(0xFF172C23)
val PineBorder = Color(0xFF244235)
val AmberGold = Gold500
val AmberBright = Gold400
val SageAccent = Color(0xFF76D39E)
val IvoryText = Color(0xFFEDF5F0)
val MutedSageText = Color(0xFF98B0A3)

private val PineDarkColors = darkColorScheme(
    primary = Gold400,
    onPrimary = Pine950,
    primaryContainer = Pine700,
    onPrimaryContainer = Color(0xFFD7F2E4),
    secondary = Color(0xFF76D39E),
    onSecondary = Pine950,
    secondaryContainer = Color(0xFF1D392C),
    onSecondaryContainer = Color(0xFFD4F7E3),
    background = Color(0xFF09130F),
    onBackground = Color(0xFFEDF5F0),
    surface = Color(0xFF09130F),
    onSurface = Color(0xFFEDF5F0),
    surfaceVariant = Color(0xFF1D3329),
    onSurfaceVariant = Color(0xFF98B0A3),
    surfaceContainerLowest = Color(0xFF050B09),
    surfaceContainerLow = Color(0xFF101F19),
    surfaceContainer = Color(0xFF162A21),
    surfaceContainerHigh = Color(0xFF1D362B),
    surfaceContainerHighest = Color(0xFF254436),
    outline = Color(0xFF29473A),
    outlineVariant = Color(0xFF29473A).copy(alpha = 0.55f),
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
    background = Color(0xFF0C0907),
    onBackground = Color(0xFFF7E8D8),
    surface = Color(0xFF0C0907),
    onSurface = Color(0xFFF7E8D8),
    surfaceVariant = Color(0xFF271D16),
    onSurfaceVariant = Color(0xFFBFA58E),
    surfaceContainerLowest = Color(0xFF070504),
    surfaceContainerLow = Color(0xFF16110D),
    surfaceContainer = Color(0xFF1F1712),
    surfaceContainerHigh = Color(0xFF291F18),
    surfaceContainerHighest = Color(0xFF34271E),
    outline = Color(0xFF463325),
    outlineVariant = Color(0xFF463325).copy(alpha = 0.55f),
)

// Crisp Outdoor Daylight Trail scheme
private val DaylightTrailColors = lightColorScheme(
    primary = Pine800,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7F2E4),
    onPrimaryContainer = Pine950,
    secondary = Color(0xFFB47E1B),
    onSecondary = Color.White,
    secondaryContainer = Gold100,
    onSecondaryContainer = Pine950,
    background = Color(0xFFF2F6F3),
    onBackground = Color(0xFF101D17),
    surface = Color(0xFFF2F6F3),
    onSurface = Color(0xFF101D17),
    surfaceVariant = Color(0xFFDDE7DF),
    onSurfaceVariant = Color(0xFF485E53),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFE8EFEA),
    surfaceContainerHigh = Color(0xFFDDE7E0),
    surfaceContainerHighest = Color(0xFFD0DED4),
    outline = Color(0xFFC2D2C8),
    outlineVariant = Color(0xFFC2D2C8).copy(alpha = 0.55f),
)

private val FieldhouseTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.7).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 25.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.4).sp,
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
        fontWeight = FontWeight.Bold,
        fontSize = 15.5.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.5.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.25.sp,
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
