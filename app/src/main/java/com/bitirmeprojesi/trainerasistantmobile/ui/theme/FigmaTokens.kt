package com.bitirmeprojesi.trainerasistantmobile.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.R

/**
 * Figma tasarimindan cikarilan tokenlar.
 *
 * Degerler TAHMIN DEGIL: `get_design_context` ile dosyadan okundu
 * (node 3:1316 Login, 3:1341 Register, 3:1406 OTP). Figma degiskenleri
 * `Dark #1E232C`, `White #FFFFFF`, `stokes #D9D9D9` olarak tanimli; geri kalan
 * renkler tasarimda ham hex olarak duruyor ve burada isimlendirildi.
 *
 * Tek yerde toplanmasinin sebebi: ayni degerler dort ekranda tekrar ediyor.
 * Dagitilirsa biri degisince digerleri sessizce eski kalir.
 */
object FigmaColors {
    /** Ekran zemini. */
    val Background = Color(0xFF262135)

    /** Input dolgusu ve OTP kutusu. */
    val Surface = Color(0xFF494358)

    /** Figma degiskeni: Dark. Buton metni ve kenarlik. */
    val Dark = Color(0xFF1E232C)

    /** Figma degiskeni: stokes. Geri butonu kenarligi. */
    val Stroke = Color(0xFFD9D9D9)

    /** Vurgulu link metni ("Register Now", "Resend"). */
    val Accent = Color(0xFFF5F3BC)

    val OnDark = Color(0xFFFFFFFF)

    /** Placeholder — tasarimda rgba(255,255,255,0.42). */
    val Placeholder = Color(0x6BFFFFFF)

    /** Aciklama metni — rgba(255,255,255,0.64). */
    val Muted = Color(0xA3FFFFFF)

    /** Hata. Tasarimda yok; Material'in hata rengiyle uyumlu bir ton secildi. */
    val Error = Color(0xFFFF8A80)
}

/**
 * Tasarimda uc font ailesi var. Montserrat Alternates baslik ve butonlarda,
 * Urbanist alt metinlerde ve OTP rakamlarinda kullaniliyor.
 *
 * TTF dosyalari Google Fonts'tan indirilip `res/font/` altina konuldu — Figma
 * MCP font dosyasi vermiyor, yalnizca adini soyluyor.
 */
val MontserratAlternates = FontFamily(
    Font(R.font.montserrat_alternates_regular, FontWeight.Normal),
    Font(R.font.montserrat_alternates_medium, FontWeight.Medium),
    Font(R.font.montserrat_alternates_semibold, FontWeight.SemiBold),
    Font(R.font.montserrat_alternates_bold, FontWeight.Bold),
)

val Urbanist = FontFamily(
    Font(R.font.urbanist_regular, FontWeight.Normal),
    Font(R.font.urbanist_medium, FontWeight.Medium),
    Font(R.font.urbanist_semibold, FontWeight.SemiBold),
    Font(R.font.urbanist_bold, FontWeight.Bold),
)

/**
 * Yalnizca yas adiminda (Figma step3) kullaniliyor.
 *
 * O ekran digerlerinden SONRA ve ayri cizilmis; basligi Quicksand, rakamlari
 * Kurale. Diger ekranlarda Montserrat Alternates var. Tasarimin kendi icindeki
 * bu tutarsizlik oldugu gibi birakildi — "Figma ekranlarinin aynisi olsun"
 * kurali, tasarimi duzeltmek degil uygulamak demek.
 */
val Quicksand = FontFamily(Font(R.font.quicksand_bold, FontWeight.Bold))

/** Yas tekerlegindeki rakamlar — Figma step3, node 1:508-1:514. */
val Kurale = FontFamily(Font(R.font.kurale_regular, FontWeight.Normal))

/** Tasarimdan olculen sabitler. */
object FigmaDimens {
    /** Ekran kenar boslugu (Figma: left 22-24). */
    val ScreenPadding = 22.dp

    /** Input ve buton yuksekligi. */
    val FieldHeight = 56.dp

    /** Input/buton kose yaricapi — tasarimda 27.5, yani tam yuvarlak (56/2). */
    val FieldRadius = 27.5.dp

    /** Geri butonu. */
    val BackButtonSize = 44.dp
    val BackButtonRadius = 13.dp

    /** Daire icindeki fitness ikonu (tasarimda 46x46.7). */
    val LogoSize = 47.dp

    /**
     * OTP kutusu.
     *
     * Tasarimda 4 kutu var: genislik 70, aralik 17 → 4*70 + 3*17 = 331, yani
     * input alanlariyla ayni genislik. Sunucu 6 haneli kod urettigi icin ayni
     * 331dp'ye 6 kutu sigdiriliyor: 6*46 + 5*10 = 326. Yukseklik, yaricap ve
     * renkler degismedi.
     */
    val OtpBoxWidth = 46.dp
    val OtpBoxHeight = 60.dp
    val OtpBoxRadius = 8.dp
    val OtpGap = 10.dp
}

object FigmaText {
    val TitleSize = 30.sp
    val TitleTracking = (-0.3).sp
    val TitleLineHeight = 39.sp        // 30 * 1.3
    val PlaceholderSize = 13.sp
    val ButtonSize = 15.sp
    val FooterSize = 15.sp
    val LinkSize = 12.sp
    val BodySize = 13.sp
    val BodyLineHeight = 19.5.sp       // 13 * 1.5
    val OtpDigitSize = 22.sp
}
