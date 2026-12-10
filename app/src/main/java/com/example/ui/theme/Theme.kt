package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

val CyanPrimary = Color(0xFF0095D9)
val CyanDark = Color(0xFF0088C7)
val CyanDeep = Color(0xFF007BB8)
val CyanLight = Color(0xFF34B4E8)
val IndigoNavy = Color(0xFF1D2362)
val NavyMid = Color(0xFF1A366E)
val NavySoft = Color(0xFF223B7A)
val BgSky = Color(0xFFE3F3FB)
val BgSkySoft = Color(0xFFDDF1FA)
val BgSkyTint = Color(0xFFCBEBFB)
val BorderSky = Color(0xFF9CD8F4)
val BorderSlate = Color(0xFFE2E8F0)
val Slate900 = Color(0xFF0F172A)
val Slate600 = Color(0xFF475569)
val Slate500 = Color(0xFF64748B)
val Slate100 = Color(0xFFF1F5F9)

val EmeraldOk = Color(0xFF059669)
val EmeraldBg = Color(0xFFD1FAE5)
val AmberWarn = Color(0xFFD97706)
val AmberBg = Color(0xFFFEF3C7)
val RoseError = Color(0xFFE11D48)
val RoseBg = Color(0xFFFFE4E6)

val PlusJakartaSansFont = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val DmSansFont = FontFamily(Font(R.font.dm_sans, FontWeight.Normal))
val JetBrainsMonoFont = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
val CaveatFont = FontFamily(Font(R.font.caveat, FontWeight.Bold))

private val AguaColorScheme = lightColorScheme(
    primary = CyanPrimary,
    onPrimary = Color.White,
    primaryContainer = BgSkyTint,
    onPrimaryContainer = IndigoNavy,
    secondary = IndigoNavy,
    onSecondary = Color.White,
    secondaryContainer = BgSkySoft,
    onSecondaryContainer = IndigoNavy,
    tertiary = CyanDark,
    onTertiary = Color.White,
    background = BgSky,
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = BgSkySoft,
    onSurfaceVariant = Slate600,
    outline = BorderSky,
    outlineVariant = BorderSlate,
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseBg,
    onErrorContainer = RoseError
)

val AguaTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        color = IndigoNavy
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        color = IndigoNavy
    ),
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        color = IndigoNavy
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = DmSansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = DmSansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = DmSansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = DmSansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = DmSansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = DmSansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

val AguaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun AguaCristalinaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AguaColorScheme,
        typography = AguaTypography,
        shapes = AguaShapes,
        content = content
    )
}
