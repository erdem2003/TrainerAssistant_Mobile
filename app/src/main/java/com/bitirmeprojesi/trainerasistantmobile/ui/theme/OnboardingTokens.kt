package com.bitirmeprojesi.trainerasistantmobile.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Onboarding ekranlarinin tokenlari — Figma node 3:1436 / 3:1518 / 3:1599.
 *
 * ★ BU EKRANLAR ACIK TEMA, kimlik ekranlari KOYU ★
 * Welcome/Login/Register/OTP zemini #262135; Step1-3 zemini #FDFDFD. Tasarim
 * boyle cizilmis ve "Figma ekranlarinin aynisi olsun" dendigi icin oldugu gibi
 * uygulaniyor. Akista OTP (koyu) → Step1 (beyaz) gecisi olacak; muhtemelen fark
 * edilmemis bir tutarsizlik. Koyu temaya cevrilmek istenirse buradaki dort renk
 * degistirilir, ekranlara dokunmak gerekmez.
 *
 * ORTAK OLAN: `#262135` iki tarafta da var — kimlik ekranlarinda ZEMIN,
 * onboarding'de VURGU. Ayni degisken oldugu icin `FigmaColors.Background`
 * yeniden kullaniliyor.
 */
object OnboardingColors {
    /** Ekran zemini. */
    val Background = Color(0xFFFDFDFD)

    /** Baslik, secili pill, "Next" butonu. Figma degiskeni: primary. */
    val Primary = Color(0xFF262135)

    /** Kart zemini — Welcome'daki gradyanin sicak ucuyla ayni aile. */
    val Card = Color(0xFFF6F3BA)

    /**
     * Notr kart zemini — cinsiyet secim kartlari (fotografli).
     *
     * [Card] (sari) DEGIL: o renk vurgu tasiyor ve bir SECIM kartinda kullanilinca
     * "bu secili" izlenimi verirdi. Fotografli kartta secim bilgisini kenarlik ve
     * radyo dugmesi tasiyor; zemin geride kalmali. Ayrica fotografin sol kenarina
     * uygulanan yumusak gecis bu renge karisiyor — sari bir gecis fotografi
     * tonluyordu.
     */
    val CardNeutral = Color(0xFFF2F2F2)

    /** Figma degiskeni: stokes. Secilmemis pill kenarligi ve metni. */
    val Stroke = Color(0xFFD9D9D9)

    /**
     * Aciklama metni.
     *
     * `Stroke` (#D9D9D9) DEGIL: o renk tasarimda secilmemis pill ETIKETI icin
     * kullaniliyor ve orada solgun olmasi kasitli. Ayni rengi #FDFDFD zeminde
     * paragraf metnine vermek, metni okunmaz yapardi — kontrast orani 1.2:1
     * civarinda kalir, WCAG asgari 4.5:1 istiyor.
     */
    val Muted = Color(0xFF6B6B76)

    /** Ilerleme gostergesinde tamamlanmamis segment. */
    val ProgressInactive = Color(0xFFD1D1D1)

    /**
     * Yas adimindaki secili rakam kutusu (Figma step3, node 1:511).
     *
     * Bu turuncu tasarimin BASKA HICBIR YERINDE gecmiyor; o ekran ayri
     * cizilmis. Tek kullanimlik oldugu icin genel bir "accent" adi yerine ne ise
     * o adla duruyor.
     */
    val AgeSelection = Color(0xFFF97316)

    /** Yas tekerleginde secili olana komsu rakamlar. */
    val WheelNear = Color(0xFF8F8F8F)

    /** Tekerlegin en disindaki, sonmekte olan rakamlar. */
    val WheelFar = Color(0x80B3ADAD)

    /** Step4'teki aciklama metni. */
    val Subtitle = Color(0xFF9B9B9B)

    val OnPrimary = Color(0xFFFFFFFF)

    /** Cetveldeki yan sayilar — rgba(0,0,0,0.31). */
    val ScaleLabel = Color(0x4F000000)

    /** Cetvel cizgileri. */
    val Tick = Color(0xFF000000)

    val Error = Color(0xFFB3261E)
}

object OnboardingDimens {
    /**
     * Ilerleme segmenti: 38x5, r=51, aralik 8 (107 → 153 → 199 → 245).
     *
     * Step1/Step2 tasarimlarinda UC segment (52x5, aralik 9), step3 ve Step4'te
     * DORT segment (38x5, aralik 8) var — tasarimin kendi icinde tutarsiz.
     * Dort segmentli olcu alindi cunku akista gercekten dortten fazla adim var;
     * uc segment gostermek kullaniciya yanlis bir ilerleme bilgisi verirdi.
     */
    val ProgressSegmentWidth = 38.dp
    val ProgressSegmentHeight = 5.dp
    val ProgressGap = 8.dp

    /** Birim secici: dis 210x54, ic secili pill 106x47. */
    val ToggleWidth = 210.dp
    val ToggleHeight = 54.dp
    val ToggleThumbHeight = 47.dp
    val ToggleRadius = 27.5.dp

    /** Sari kart: 351x282, r=44. */
    val CardWidth = 351.dp
    val CardHeight = 282.dp
    val CardRadius = 44.dp

    /**
     * Cetvelde bir birim = 13dp.
     *
     * Tasarimdan olculdu: "60" etiketi ml 91, "80" etiketi ml 222 →
     * 131dp / 10 birim = 13.1dp. Cizgiler de 13dp araliklarla duruyor.
     */
    val RulerUnitWidth = 13.dp
    val TickMinorHeight = 17.dp
    val TickMajorHeight = 25.dp
    val TickIndicatorHeight = 48.dp

    /** Alt butonlar: "Next" 248x78 r=24, geri 78x78. */
    val NextButtonWidth = 248.dp
    val ButtonHeight = 78.dp
    val NextButtonRadius = 24.dp
    val BackButtonSize = 78.dp
}

object OnboardingText {
    /** Baslik 24sp SemiBold, satir yuksekligi 1.212. */
    val TitleSize = 24.sp
    val TitleLineHeight = 29.sp
    val ToggleSize = 16.sp

    /** Karttaki buyuk sayi. */
    val ValueSize = 81.sp
    val ValueUnitSize = 14.sp
    val ScaleLabelSize = 20.sp

    val ButtonSize = 24.sp
    val BodySize = 14.sp

    /** Step4 aciklama metni (node 1:486). */
    val SubtitleSize = 15.sp

    /** Step4 secenek karti metni (node 1:497-1:500). */
    val OptionSize = 12.sp

    /** step3 basligi — Quicksand Bold (node 1:506). */
    val AgeTitleSize = 30.sp

    /**
     * Yas tekerleginin uc kademesi (node 1:508-1:514).
     * Merkezden uzaklastikca kuculuyor: 95 → 55 → 43.
     */
    val WheelCenterSize = 95.sp
    val WheelNearSize = 55.sp
    val WheelFarSize = 43.sp
}
