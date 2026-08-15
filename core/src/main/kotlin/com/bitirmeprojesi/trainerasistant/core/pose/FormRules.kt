package com.bitirmeprojesi.trainerasistant.core.pose

/**
 * Push-up form hatalari — `docs/computer-vision/pushup.md` `errors` bolumunun
 * kod karsiligi.
 *
 * `ELBOW_FLARE` BILEREK YOK: spec'te `view_required: FRONT`, bizim urun kisitimiz
 * ise `required_view: SIDE`. Yan goruste iki dirsegin govdeden yanal acilmasi
 * olculemez — uzaktaki dirsek kapali. Onden gorus destegi gelene kadar bu kurali
 * yazmak, hicbir zaman tetiklenmeyecek olu kod uretirdi.
 */
enum class FormError(
    val severity: FormSeverity,
    /** Kucuk sayi once soylenir. Spec'teki `priority` alani. */
    val priority: Int,
    /**
     * Ayni uyari en erken bu kadar sonra tekrarlanir. Spec'teki `cooldown_s`.
     *
     * NEDEN HER HATA ICIN FARKLI: duzeltmesi kolay olan sik soylenebilir
     * ("biraz daha in" — kullanici bir sonraki tekrarda uygulayabilir).
     * Duzeltmesi bir aliskanlik degisimi gerektiren ise seyrek soylenmeli;
     * her tekrarda ayni seyi duymak koclugu gurultuye cevirir.
     */
    val cooldownSeconds: Float,
) {
    /** Bel icin risk: kalca cokuyor. */
    HIP_SAG(FormSeverity.SAFETY, 1, 4.0f),

    /** Yeterince asagi inilmedi. */
    INSUFFICIENT_DEPTH(FormSeverity.FORM, 2, 4.0f),

    /** Kalca yukarida: govde "V" seklinde. */
    HIP_PIKE(FormSeverity.FORM, 3, 4.0f),

    /** Tepede kollar tam acilmadi. */
    PARTIAL_LOCKOUT(FormSeverity.FORM, 4, 6.0f),

    /** Inis kontrolsuz hizli. */
    TOO_FAST(FormSeverity.FORM, 5, 8.0f),
}

/**
 * Hatanin agirligi.
 *
 * Ayrim kozmetik degil: [SAFETY] gercek yaralanma riski tasir (bel, omuz) ve
 * ADIM 18'deki geri bildirim motorunda cooldown'i bypass edecek. [FORM] yalnizca
 * verimsizlik — bastirilabilir.
 */
enum class FormSeverity { SAFETY, FORM }

/** Tespit edilen tek bir hata. */
data class FormFinding(
    val error: FormError,
    /**
     * Esigin ne kadar asildigi, 0'dan buyuk.
     *
     * Ayni hatanin siddetini ayirt etmek icin: 2 derece eksik inis ile 30 derece
     * eksik inis ayni sey degil. ADIM 18 bunu kullanarak "biraz daha in" ile
     * "cok daha asagi in" arasinda secim yapabilir.
     */
    val magnitude: Float,
)

/**
 * Form esikleri.
 *
 * `tuning_status: initial` — spec'ten alinan degerler. `push_up_correct` ve
 * `push_up_wrong` klasorlerinin ayrimi veri setinde duruyor; bu esikler o veriyle
 * dogrulanacak (`source` sutunu tam bunun icin korundu).
 */
data class FormConfig(
    /** Dip acisi, kisinin kendi dibinin bu kati kadar buyukse yetersiz inis. */
    val insufficientDepthFactor: Float = 1.15f,
    /** Tepe acisi, kisinin kendi tepesinin bu katindan kucukse eksik kilit. */
    val partialLockoutFactor: Float = 0.92f,
    /** Notr duruştan bu kadar sapma sarkma/pike sayilir (torso birimi). */
    val hipOffsetTolerance: Float = 0.12f,
    /** Eksantrik (inis) faz bundan kisaysa kontrolsuz. */
    val minEccentricSeconds: Float = 0.5f,
) {
    companion object {
        val PUSH_UP = FormConfig()
    }
}

/**
 * Kisinin kendi hareket araliginin YUVARLANAN referansi.
 *
 * NEDEN BLOKE EDEN KALIBRASYON YERINE BU:
 * Spec'teki esikler `cal_ref: elbow_angle_top/bottom`'a dayaniyor ve bu degerler
 * eskiden [CalibrationCollector] tarafindan, kullaniciyi 3 kontrollu tekrar
 * bekleterek uretiliyordu. Model yoluna gecince kalibrasyon kalkti — sinif
 * landirici kisiden bagimsiz calisiyor ve bekletmenin gerekcesi kalmadi.
 *
 * Ama form kurallarinin hala kisisel bir referansa ihtiyaci var: "yeterince indi
 * mi" sorusu ancak kisinin KENDI dibine gore anlamlidir.
 *
 * Cozum: tamamlanan tekrarlardan referansi birikterek olustur. Ilk tekrar sayilir
 * ama yorumlanmaz ([hasReference] false); ikinciden itibaren kisinin kendi medyani
 * devreye girer. Bekleme yok, ve referans set ilerledikce IYILESIR — sabit bir
 * kalibrasyonun yapamayacagi sey.
 *
 * MEDYAN, ORTALAMA DEGIL: tek bir bozuk tekrar (kayan landmark, yarim inis)
 * ortalamayi kalici olarak kaydirir. Ayni gerekce [CalibrationCollector]'da da var.
 */
class RollingReference(private val window: Int = DEFAULT_WINDOW) {

    private val tops = ArrayDeque<Float>()
    private val bottoms = ArrayDeque<Float>()
    private val neutralHips = ArrayDeque<Float>()

    /** En az bir tamamlanmis tekrar goruldu mu? */
    val hasReference: Boolean get() = tops.isNotEmpty() && bottoms.isNotEmpty()

    val elbowTop: Float? get() = tops.medianOrNull()
    val elbowBottom: Float? get() = bottoms.medianOrNull()

    /** Kisinin tepedeki dogal kalca konumu. Yoksa `null` — sarkma yorumu yapilamaz. */
    val neutralHipOffset: Float? get() = neutralHips.medianOrNull()

    /**
     * Tamamlanmis bir tekrarin gozlemlerini ekler.
     *
     * @param topAngle Tekrar icindeki EN BUYUK dirsek acisi.
     * @param bottomAngle Tekrar icindeki EN KUCUK dirsek acisi.
     * @param neutralHip Tepede olculen kalca sapmasi; olculemediyse `null`.
     */
    fun addRep(topAngle: Float, bottomAngle: Float, neutralHip: Float?) {
        tops.addRolling(topAngle)
        bottoms.addRolling(bottomAngle)
        neutralHip?.let { neutralHips.addRolling(it) }
    }

    fun reset() {
        tops.clear()
        bottoms.clear()
        neutralHips.clear()
    }

    private fun ArrayDeque<Float>.addRolling(value: Float) {
        addLast(value)
        while (size > window) removeFirst()
    }

    /** Cift sayida elemanda ortadaki ikisinin ortalamasi — Python parity. */
    private fun ArrayDeque<Float>.medianOrNull(): Float? {
        if (isEmpty()) return null
        val sorted = sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) {
            sorted[middle]
        } else {
            (sorted[middle - 1] + sorted[middle]) / 2f
        }
    }

    companion object {
        /**
         * Kac tekrar geriye bakilir.
         *
         * Kisa tutuluyor: kullanici set ilerledikce yoruluyor ve hareket araligi
         * gercekten daraliyor. Butun sete bakan bir referans, yorgunluk kaynakli
         * dogal daralmayi "hata" diye raporlardi.
         */
        const val DEFAULT_WINDOW = 5
    }
}
