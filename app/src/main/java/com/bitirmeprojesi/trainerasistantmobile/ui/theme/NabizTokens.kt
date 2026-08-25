package com.bitirmeprojesi.trainerasistantmobile.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.R

/**
 * "Nabız" redesign tokenlari.
 *
 * Degerler TAHMIN DEGIL: `get_design_context` ile Figma'dan okundu (node 43:2
 * Kurulum·Sinav, 82:2 Kurulum·Mekik, 75:2 Antrenman — dosya
 * hOOxyUPp8G1g50ctNlftwB, sayfa "07 · Redesign — Nabiz").
 *
 * Eski `FigmaColors`'a (bkz. FigmaTokens.kt) BILEREK dokunulmadi — henuz Nabiz'a
 * tasinmamis ekranlar hala onu kullaniyor. Tum ekranlar tasindiktan sonra eski
 * dosya kaldirilabilir.
 */
object NabizColors {
    /** Ekran zemini. */
    val Background = Color(0xFF0E0F14)

    /** Kart dolgusu (Ex card, Goal strip, Templates/History entry). */
    val Card = Color(0xFF1D2029)

    /** Alt navigasyon zemini — ekran zemininden biraz daha koyu/farkli katman. */
    val NavBackground = Color(0xFF171923)

    /** Birincil vurgu — buton, aktif sekme, check-mark, ilerleme cubugu. */
    val Accent = Color(0xFFC6FF3D)

    /**
     * Ikincil vurgu (soguk siyan) — onceki Nabiz turlarinda stat ring/gauge
     * icin kullanildi. Bu foundation gorevinde dogrudan bir frame'de
     * dogrulanmadi, onceki iki tur raporundan alindi.
     */
    val Cyan = Color(0xFF3DE0FF)

    val OnDark = Color(0xFFFFFFFF)

    /** Alt baslik metni — rgba(255,255,255,0.55-0.6). */
    val Muted = Color(0x99FFFFFF)

    /** Gövde/aciklama metni — rgba(255,255,255,0.5). */
    val MutedMore = Color(0x80FFFFFF)

    /** En soluk metin (fotograf kaynak notu gibi) — #80858F. */
    val Faint = Color(0xFF80858F)

    /** Aktif ikon dolgusu (navbar) — lime @ %30. */
    val IconActive = Color(0x4DC6FF3D)

    /** Pasif ikon dolgusu (navbar) — beyaz @ %15. */
    val IconInactive = Color(0x26FFFFFF)

    /** Hata. Tasarimda yok; onceki FigmaColors.Error ile tutarli tutuldu. */
    val Error = Color(0xFFFF8A80)
}

/**
 * Barlow Condensed — baslik/rakam/etiket. Inter — govde/UI metni.
 *
 * TTF dosyalari Google Fonts'tan (fonts.gstatic.com, OFL lisansi) indirilip
 * `res/font/` altina konuldu.
 */
val NabizDisplay = FontFamily(
    Font(R.font.barlow_condensed_regular, FontWeight.Normal),
    Font(R.font.barlow_condensed_medium, FontWeight.Medium),
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
    Font(R.font.barlow_condensed_extrabold, FontWeight.ExtraBold),
    Font(R.font.barlow_condensed_black, FontWeight.Black),
)

val NabizBody = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

object NabizDimens {
    val ScreenPadding = 24.dp

    /** Kart / giris satiri kose yaricapi (Ex card 18, Goal strip/Templates 16). */
    val CardRadius = 16.dp
    val CardRadiusLarge = 18.dp

    /** Fotograf/illustrasyon kose yaricapi (Kurulum ekrani). */
    val PhotoRadius = 20.dp

    /** Birincil buton kose yaricapi. */
    val ButtonRadius = 12.dp

    val NavHeight = 72.dp
    val NavIconSize = 20.dp
}

object NabizText {
    /** "Telefonu böyle konumlandır." gibi ekran basliklari. */
    val ScreenTitleSize = 32.sp

    /** "Antrenman" gibi sekme basliklari. */
    val TabTitleSize = 28.sp

    val BodySize = 14.sp
    val CaptionSize = 12.sp
    val EyebrowSize = 13.sp
    val NavLabelSize = 10.sp
    val ButtonSize = 16.sp
}
