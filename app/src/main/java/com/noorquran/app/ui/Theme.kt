package com.noorquran.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Emerald = Color(0xFF0A3A2B)
val EmeraldLight = Color(0xFF14624A)
val Gold = Color(0xFFC9A227)
val GoldSoft = Color(0xFFE3C766)
val Ivory = Color(0xFFF7F2E4)
val IvoryCard = Color(0xFFFFFFFF)
val Ink = Color(0xFF1C2420)
val NightBg = Color(0xFF0B1712)
val NightCard = Color(0xFF12241B)

private val LightColors = lightColorScheme(
    primary = Emerald,
    onPrimary = Ivory,
    primaryContainer = Color(0xFF14624A),
    onPrimaryContainer = Ivory,
    secondary = Gold,
    onSecondary = Ink,
    secondaryContainer = Color(0xFFE3C766),
    onSecondaryContainer = Color(0xFF5C4A08),
    background = Ivory,
    onBackground = Ink,
    surface = IvoryCard,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF0E8D2),
    onSurfaceVariant = Color(0xFF3E4A42),
    outline = Color(0xFF8FA598),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFAF1DC),
    surfaceContainerHigh = Color(0xFFF3E8CC),
    surfaceContainerHighest = Color(0xFFEBDCB4),
    surfaceDim = Color(0xFFF0E6CC),
    surfaceBright = Color(0xFFFFFFFF)
)

private val DarkColors = darkColorScheme(
    primary = GoldSoft,
    onPrimary = Emerald,
    primaryContainer = Color(0xFF174433),
    onPrimaryContainer = Ivory,
    secondary = Gold,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF3A3212),
    onSecondaryContainer = GoldSoft,
    background = NightBg,
    onBackground = Ivory,
    surface = NightCard,
    onSurface = Ivory,
    surfaceVariant = Color(0xFF1B3327),
    onSurfaceVariant = Color(0xFFC9DCD0),
    outline = Color(0xFF4A7260),
    surfaceContainerLowest = Color(0xFF08120D),
    surfaceContainerLow = Color(0xFF10211A),
    surfaceContainer = Color(0xFF142A20),
    surfaceContainerHigh = Color(0xFF1A3528),
    surfaceContainerHighest = Color(0xFF214233),
    surfaceDim = Color(0xFF0B1712),
    surfaceBright = Color(0xFF1E3A2C)
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = AmiriQuranFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = AmiriQuranFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp
    ),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 22.sp)
)

@Composable
fun NoorQuranTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
