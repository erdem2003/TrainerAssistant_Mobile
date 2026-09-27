package com.bitirmeprojesi.trainerasistantmobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.R

/**
 * "Hacim" tasarım sistemi — Figma dosyası `ouVHr8rDmCNGLtT4dplqX8`, sayfa `02 — Foundations`.
 *
 * Değerler Figma değişkenlerinden birebir alındı; Figma'daki ANDROID code syntax'ı bu
 * adlara ayarlı (`HacimTheme.colors.bgCanvas` vb.). Figma'da bir değer değişirse bu dosya
 * aynı turda güncellenir (design-system skill §9).
 *
 * Eski `NabizColors` / `FigmaColors` BİLEREK duruyor: ekranlar gruplar hâlinde taşınıyor,
 * aynı ekranda iki sistem karıştırılmaz.
 */
object HacimPalette {
    val Lavender50 = Color(0xFFF6F5FA)
    val Lavender100 = Color(0xFFECEAF3)
    val Lavender200 = Color(0xFFDCD9E6)
    val Lavender400 = Color(0xFFA7A2BA)
    val Lavender600 = Color(0xFF6E6A80)
    val Lavender800 = Color(0xFF2A2740)
    val Lavender900 = Color(0xFF15131F)
    val Lavender950 = Color(0xFF0E0C18)
    val Cobalt50 = Color(0xFFEEF0FF)
    val Cobalt100 = Color(0xFFDDE2FF)
    val Cobalt300 = Color(0xFF8C9BFF)
    val Cobalt500 = Color(0xFF2F45FF)
    val Cobalt600 = Color(0xFF2233E0)
    val Cobalt800 = Color(0xFF1A26B8)
    val Coral100 = Color(0xFFFFE3DB)
    val Coral300 = Color(0xFFFFA48E)
    val Coral500 = Color(0xFFFF6B4A)
    val Coral700 = Color(0xFFC8401F)
    val Green100 = Color(0xFFDDF5E6)
    val Green500 = Color(0xFF1F9D55)
    val Amber100 = Color(0xFFFFF1D6)
    val Amber500 = Color(0xFFE59A0B)
    val Red100 = Color(0xFFFFE0E0)
    val Red500 = Color(0xFFE0353A)
    val White = Color(0xFFFFFFFF)
    val Black = Color(0xFF000000)
}

@Immutable
data class HacimColors(
    val bgCanvas: Color, val bgSurface: Color, val bgSurfaceMuted: Color,
    val bgBrand: Color, val bgBrandSubtle: Color, val bgReward: Color, val bgRewardSubtle: Color,
    val bgInverse: Color, val bgOverlay: Color,
    val bgSuccessSubtle: Color, val bgWarningSubtle: Color, val bgErrorSubtle: Color,
    val textPrimary: Color, val textSecondary: Color, val textDisabled: Color,
    val textOnBrand: Color, val textBrand: Color, val textReward: Color, val textInverse: Color,
    val textSuccess: Color, val textWarning: Color, val textError: Color,
    val iconPrimary: Color, val iconSecondary: Color, val iconBrand: Color,
    val borderDefault: Color, val borderStrong: Color, val borderBrand: Color,
    val borderReward: Color, val borderError: Color,
    /** Yalnız oturum modu (kamera açık). */
    val sessionBg: Color, val sessionText: Color, val sessionCue: Color, val sessionTrack: Color,
)

private val P = HacimPalette

val HacimLightColors = HacimColors(
    bgCanvas = P.Lavender100, bgSurface = P.White, bgSurfaceMuted = P.Lavender50,
    bgBrand = P.Cobalt500, bgBrandSubtle = P.Cobalt100, bgReward = P.Coral500, bgRewardSubtle = P.Coral100,
    bgInverse = P.Lavender900, bgOverlay = P.Lavender900,
    bgSuccessSubtle = P.Green100, bgWarningSubtle = P.Amber100, bgErrorSubtle = P.Red100,
    textPrimary = P.Lavender900, textSecondary = P.Lavender600, textDisabled = P.Lavender400,
    textOnBrand = P.White, textBrand = P.Cobalt500, textReward = P.Coral500, textInverse = P.White,
    textSuccess = P.Green500, textWarning = P.Amber500, textError = P.Red500,
    iconPrimary = P.Lavender900, iconSecondary = P.Lavender600, iconBrand = P.Cobalt500,
    borderDefault = P.Lavender200, borderStrong = P.Lavender600, borderBrand = P.Cobalt500,
    borderReward = P.Coral500, borderError = P.Red500,
    sessionBg = P.Lavender950, sessionText = P.White, sessionCue = P.Coral500, sessionTrack = P.White,
)

val HacimDarkColors = HacimColors(
    bgCanvas = P.Lavender950, bgSurface = P.Lavender800, bgSurfaceMuted = P.Lavender900,
    bgBrand = P.Cobalt300, bgBrandSubtle = P.Cobalt800, bgReward = P.Coral500, bgRewardSubtle = P.Coral700,
    bgInverse = P.Lavender100, bgOverlay = P.Black,
    bgSuccessSubtle = P.Green500, bgWarningSubtle = P.Amber500, bgErrorSubtle = P.Red500,
    textPrimary = P.Lavender50, textSecondary = P.Lavender400, textDisabled = P.Lavender600,
    textOnBrand = P.Lavender950, textBrand = P.Cobalt300, textReward = P.Coral300, textInverse = P.Lavender900,
    textSuccess = P.Green100, textWarning = P.Amber100, textError = P.Red100,
    iconPrimary = P.Lavender50, iconSecondary = P.Lavender400, iconBrand = P.Cobalt300,
    borderDefault = P.Lavender800, borderStrong = P.Lavender400, borderBrand = P.Cobalt300,
    borderReward = P.Coral500, borderError = P.Red500,
    sessionBg = P.Lavender950, sessionText = P.White, sessionCue = P.Coral500, sessionTrack = P.White,
)

object HacimSpacing {
    val x2s = 2.dp; val xs = 4.dp; val sm = 8.dp; val md = 12.dp; val lg = 16.dp
    val xl = 20.dp; val x2xl = 24.dp; val x3xl = 32.dp; val x4xl = 40.dp; val x5xl = 48.dp

    /** Ekran kenar boşluğu. */
    val screen = 20.dp
}

object HacimRadius {
    val sm = 10.dp; val md = 14.dp; val lg = 18.dp; val xl = 24.dp
    val x2xl = 28.dp; val x3xl = 32.dp; val full = 999.dp
}

/*
 * Fontlar statik örnekler (her ağırlık ayrı dosya). Google Fonts'un değişken
 * fontlarından fontTools ile üretildi: değişken fontun `FontVariation` ağırlığı
 * cihazda uygulanmıyor, başlıklar Regular çiziliyordu (emülatör karşılaştırması).
 */

/** Başlık ve rakam. */
val HacimDisplay = FontFamily(
    Font(R.font.unbounded_400, FontWeight.Normal), Font(R.font.unbounded_500, FontWeight.Medium),
    Font(R.font.unbounded_600, FontWeight.SemiBold), Font(R.font.unbounded_700, FontWeight.Bold),
    Font(R.font.unbounded_900, FontWeight.Black),
)

/** Gövde ve arayüz. */
val HacimBody = FontFamily(
    Font(R.font.dm_sans_400, FontWeight.Normal), Font(R.font.dm_sans_500, FontWeight.Medium), Font(R.font.dm_sans_700, FontWeight.Bold),
)

/** Figma text stilleri — ad ve değerler `02 — Foundations` ile aynı. */
object HacimType {
    val displayCounter = TextStyle(fontFamily = HacimDisplay, fontWeight = FontWeight.Black, fontSize = 150.sp, lineHeight = 150.sp, letterSpacing = (-0.02).em)
    val displayL = TextStyle(fontFamily = HacimDisplay, fontWeight = FontWeight.Black, fontSize = 56.sp, lineHeight = 60.sp, letterSpacing = (-0.01).em)
    val h1 = TextStyle(fontFamily = HacimDisplay, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.005).em)
    val h2 = TextStyle(fontFamily = HacimDisplay, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp)
    val h3 = TextStyle(fontFamily = HacimDisplay, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp)
    val numericM = TextStyle(fontFamily = HacimDisplay, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 24.sp)
    val buttonL = TextStyle(fontFamily = HacimDisplay, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp)
    val bodyL = TextStyle(fontFamily = HacimBody, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp)
    val bodyM = TextStyle(fontFamily = HacimBody, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp)
    val bodyMStrong = TextStyle(fontFamily = HacimBody, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp)
    val caption = TextStyle(fontFamily = HacimBody, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
    val label = TextStyle(fontFamily = HacimBody, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.04.em)
}

val LocalHacimColors = staticCompositionLocalOf { HacimLightColors }

object HacimTheme {
    val colors: HacimColors
        @Composable get() = LocalHacimColors.current
}

@Composable
fun HacimTheme(darkTheme: Boolean = appIsDark(), content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalHacimColors provides if (darkTheme) HacimDarkColors else HacimLightColors,
        content = content,
    )
}
