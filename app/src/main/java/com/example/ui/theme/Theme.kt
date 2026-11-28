package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

val SpaceGroteskFontFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium)
)

data class UltronPalette(
    val bgTopGlow: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val panel: Color,
    val panel2: Color,
    val line: Color,
    val cyan: Color,
    val orange: Color,
    val orangeDeep: Color,
    val text: Color,
    val muted: Color,
    val green: Color,
    val greenBg: Color,
    val greenLine: Color,
    val error: Color,
    val userBubble: Color,
    val userBubbleLine: Color,
    val aiBubble: Color,
    val aiBubbleLine: Color
)

val DarkFuturisticPalette = UltronPalette(
    bgTopGlow = Color(0xFF17294B),
    bgMid = Color(0xFF080D1C),
    bgBottom = Color(0xFF050812),
    panel = Color(0xED0D1527),
    panel2 = Color(0xFF0C1426),
    line = Color(0xFF233452),
    cyan = Color(0xFF31D9FF),
    orange = Color(0xFFFF8A35),
    orangeDeep = Color(0xFFD96B25),
    text = Color(0xFFEEF5FF),
    muted = Color(0xFF8DA2C1),
    green = Color(0xFF54E2A0),
    greenBg = Color(0xFF0C211F),
    greenLine = Color(0xFF285E56),
    error = Color(0xFFFF9A9A),
    userBubble = Color(0xFF10465D),
    userBubbleLine = Color(0xFF1A8EB0),
    aiBubble = Color(0xFF151F35),
    aiBubbleLine = Color(0xFF2A3D5D)
)

val MidnightBluePalette = UltronPalette(
    bgTopGlow = Color(0xFF1D3A6E),
    bgMid = Color(0xFF0A1429),
    bgBottom = Color(0xFF060B18),
    panel = Color(0xED101B36),
    panel2 = Color(0xFF0D1830),
    line = Color(0xFF2B426B),
    cyan = Color(0xFF4CE0FF),
    orange = Color(0xFFFF9B4E),
    orangeDeep = Color(0xFFE07428),
    text = Color(0xFFF2F7FF),
    muted = Color(0xFF97B0D1),
    green = Color(0xFF5DE8AA),
    greenBg = Color(0xFF0D2624),
    greenLine = Color(0xFF2B6B62),
    error = Color(0xFFFFA3A3),
    userBubble = Color(0xFF12526D),
    userBubbleLine = Color(0xFF23A1C7),
    aiBubble = Color(0xFF172544),
    aiBubbleLine = Color(0xFF314973)
)

val LocalUltronPalette = staticCompositionLocalOf { DarkFuturisticPalette }

val UltronTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = 4.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 1.sp
    ),
    titleMedium = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 1.2.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

val UltronShapes = Shapes(
    small = RoundedCornerShape(11.dp),
    medium = RoundedCornerShape(15.dp),
    large = RoundedCornerShape(18.dp)
)

@Composable
fun GmbUltronTheme(
    appTheme: String = "dark",
    content: @Composable () -> Unit
) {
    val palette = if (appTheme == "midnight") MidnightBluePalette else DarkFuturisticPalette
    val colorScheme = darkColorScheme(
        primary = palette.cyan,
        onPrimary = Color(0xFF00121B),
        secondary = palette.orange,
        onSecondary = Color(0xFF1A0C03),
        tertiary = palette.green,
        onTertiary = Color(0xFF021A12),
        background = palette.bgBottom,
        onBackground = palette.text,
        surface = palette.panel,
        onSurface = palette.text,
        surfaceVariant = palette.panel2,
        onSurfaceVariant = palette.muted,
        outline = palette.line,
        error = palette.error
    )

    CompositionLocalProvider(LocalUltronPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = UltronTypography,
            shapes = UltronShapes,
            content = content
        )
    }
}
