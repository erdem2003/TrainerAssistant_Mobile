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
    /**
     * [FormFinding.magnitude] bu degeri asarsa uyari SEVERE sayilir (bkz.
     * [com.bitirmeprojesi.trainerasistant.core.feedback.CorrectionSeverity]).
     *
     * BIRIM HATAYA GORE DEGISIR: `magnitude` esigin asilma miktari, esigin
     * kendi birimiyle olculur — cogu derece, `TOO_FAST` saniye, kalca/topuk
     * sapmalari govde-uzunlugu-normalize oran. `tuning_status: initial` —
     * diger form esikleri gibi henuz gercek kullanici verisiyle dogrulanmadi;
     * secilen deger genelde ilgili toleransin KENDISI KADAR FAZLADAN asim
     * ("izin verilenin bir kati daha" = ciddi).
     */
    val severeMagnitudeThreshold: Float,
) {
    /** Bel icin risk: kalca cokuyor. Tolerans 0.12 (govde birimi); bir kati daha. */
    HIP_SAG(FormSeverity.SAFETY, 1, 4.0f, 0.12f),

    /** Yeterince asagi inilmedi. Derece cinsinden; ~15 derece "cok daha asagi in" sinirini isaretliyor. */
    INSUFFICIENT_DEPTH(FormSeverity.FORM, 2, 4.0f, 15f),

    /** Kalca yukarida: govde "V" seklinde. Tolerans 0.12 (govde birimi); bir kati daha. */
    HIP_PIKE(FormSeverity.FORM, 3, 4.0f, 0.12f),

    /** Tepede kollar tam acilmadi. Derece cinsinden. */
    PARTIAL_LOCKOUT(FormSeverity.FORM, 4, 6.0f, 15f),

    /**
     * Inis kontrolsuz hizli. Sinav ve mekik PAYLASIYOR.
     *
     * Saniye cinsinden: taban tolerans ~0.45-0.5 sn, yarisi kadar fazladan
     * kisalik (0.25 sn) "cok hizli" sayiliyor.
     */
    TOO_FAST(FormSeverity.FORM, 5, 8.0f, 0.25f),

    // --- Mekik (situp.md) ---------------------------------------------------
    //
    // AYRI DEGERLER, sinavinkiler yeniden kullanilmadi: "yetersiz inis" ile
    // "yetersiz govde kalkisi" ayni sey degil ve kullaniciya soylenen cumle de
    // farkli. Ortak enum degeri, iki egzersizin metinlerini birbirine baglardi.

    /** Govde yeterince kalkmadi — kalca acisi yeterince kapanmadi. Derece cinsinden. */
    INSUFFICIENT_FLEXION(FormSeverity.FORM, 2, 4.0f, 15f),

    /** Omuzlar yere donmedi; tekrar yarim kaldi. Derece cinsinden. */
    INCOMPLETE_RETURN(FormSeverity.FORM, 4, 6.0f, 15f),

    /**
     * Ayaklar yerden kalkti.
     *
     * Momentum gostergesi: karin yerine savrulma kullaniliyor. Yaralanma riski
     * dogurmadigi icin FORM, ama tekrarin degerini dusuruyor. Tolerans 0.08
     * (govde birimi); bir kati daha.
     */
    FEET_LIFT(FormSeverity.FORM, 3, 6.0f, 0.08f),

    // --- Squat (squat.md) ---------------------------------------------------
    //
    // `INSUFFICIENT_DEPTH` ve `TOO_FAST` PAYLASILIYOR, yeni deger acilmadi:
    // squat da push-up gibi ASAGI dogru bir hareket ve "Biraz daha asagi in"
    // cumlesi ikisinde de birebir dogru. Mekikte ayri deger acilmisti cunku
    // orada hareket YUKARI ve ayni cumle anlamsiz olurdu.

    /**
     * Govde asiri one egiliyor.
     *
     * `severity: safety` — bel icin gercek yaralanma riski, verimsizlik degil.
     * Bu yuzden geri bildirim motorunda cooldown'i bypass edecek. Taban
     * tolerans zaten genis (45 derece); severe icin fazladan 20 derece.
     */
    EXCESSIVE_FORWARD_LEAN(FormSeverity.SAFETY, 1, 4.0f, 20f),

    /**
     * Topuklar yerden kalkiyor.
     *
     * DUSUK ONCELIK VE UZUN COOLDOWN: topuk landmark'inin guveni dusuk
     * (`squat.md` bu yuzden genis esik veriyor). Yanlis pozitif olasiligi
     * yuksek bir uyariyi sik tekrarlamak koclugu gurultuye cevirir. Tolerans
     * 0.06 (govde birimi); bir kati daha.
     */
    HEEL_LIFT(FormSeverity.FORM, 4, 8.0f, 0.06f),

    /** Tepede tam ayaga kalkilmadi. Derece cinsinden. */
    INCOMPLETE_EXTENSION(FormSeverity.FORM, 4, 6.0f, 15f),

    /**
     * Eller ensedeyken basi asagi/one cekmek — boyun icin risk.
     *
     * `severity: safety` AMA spec'te ayrica `warning_only: true` (situp.md):
     * girdisi `neck_flexion` NOSE tabanli ve yan goruste dusuk guvenli —
     * kisinin nereye baktigina hassas. Dusuk guvenli olcum uyari uretir, tekrari
     * GECERSIZ KILMAZ; motor zaten form bulgularini sayima hic baglamiyor,
     * bu ayrim icin ozel kod gerekmedi. Derece cinsinden; deger `tuning_status:
     * initial`, henuz gercek veriyle olculmedi (diger tum esikler gibi).
     */
    NECK_PULL(FormSeverity.SAFETY, 1, 6.0f, 15f),
}

/**
 * Hatanin ILGILENDIGI eklemler — tekrar oynatilirken vurgulanacak noktalar.
 *
 * ★ NEDEN `:core`'DA, ARAYUZDE DEGIL ★
 * Bu bir renk secimi degil, kuralin GIRDISI. `HIP_SAG` kalca sapmasini olcuyor,
 * dolayisiyla vurgulanacak yer kalca. Bir kural girdi degistirirse (ornegin
 * derinlik olcumu dirsekten omuza tasinsa) vurgunun da tasinmasi gerekir; liste
 * arayuzde dursaydi bu baglanti kopar ve kullaniciya yanlis eklem gosterilirdi.
 *
 * Cift tarafli donuyor: hangi tarafin secildigi kareye gore degisiyor
 * ([SideSelector]) ve oynatma sirasinda o secimi yeniden kosturmak, ayni
 * matematigi ikinci kez yazmak olurdu. Iki tarafi da vurgulamak dogru ve ucuz.
 */
val FormError.focusLandmarks: Set<LandmarkType>
    get() = when (this) {
        // Govde hattinin ortasi — sarkma ve pike orada gorunuyor.
        FormError.HIP_SAG, FormError.HIP_PIKE -> setOf(
            LandmarkType.LEFT_HIP, LandmarkType.RIGHT_HIP,
            LandmarkType.LEFT_SHOULDER, LandmarkType.RIGHT_SHOULDER,
        )

        // Sinavda dirsek acisi, squat'ta diz acisi olculuyor; ikisi de ayni
        // enum degerini paylasiyor (bkz. FormError.INSUFFICIENT_DEPTH notu).
        // Ikisini birden vurgulamak, yanlis olani vurgulamaktan iyi.
        FormError.INSUFFICIENT_DEPTH -> setOf(
            LandmarkType.LEFT_ELBOW, LandmarkType.RIGHT_ELBOW,
            LandmarkType.LEFT_KNEE, LandmarkType.RIGHT_KNEE,
        )

        FormError.PARTIAL_LOCKOUT -> setOf(
            LandmarkType.LEFT_ELBOW, LandmarkType.RIGHT_ELBOW,
        )

        // Hiz hatasinin bir eklemi YOK: olculen sey sure, konum degil.
        // Bos kume donuyor ve arayuz hicbir noktayi vurgulamiyor — uydurma bir
        // eklem gostermek kullaniciyi yanlis yere baktirirdi.
        FormError.TOO_FAST -> emptySet()

        // Mekik: govde kalkisi kalca acisiyla olculuyor.
        FormError.INSUFFICIENT_FLEXION, FormError.INCOMPLETE_RETURN -> setOf(
            LandmarkType.LEFT_HIP, LandmarkType.RIGHT_HIP,
            LandmarkType.LEFT_SHOULDER, LandmarkType.RIGHT_SHOULDER,
        )

        FormError.FEET_LIFT -> setOf(
            LandmarkType.LEFT_ANKLE, LandmarkType.RIGHT_ANKLE,
        )

        // Squat: govde egimi omuz-kalca hattindan.
        FormError.EXCESSIVE_FORWARD_LEAN -> setOf(
            LandmarkType.LEFT_SHOULDER, LandmarkType.RIGHT_SHOULDER,
            LandmarkType.LEFT_HIP, LandmarkType.RIGHT_HIP,
        )

        FormError.HEEL_LIFT -> setOf(
            LandmarkType.LEFT_HEEL, LandmarkType.RIGHT_HEEL,
        )

        FormError.INCOMPLETE_EXTENSION -> setOf(
            LandmarkType.LEFT_KNEE, LandmarkType.RIGHT_KNEE,
        )

        // Boyun cekme: NOSE-omuz iliskisi olculuyor.
        FormError.NECK_PULL -> setOf(
            LandmarkType.NOSE,
            LandmarkType.LEFT_SHOULDER, LandmarkType.RIGHT_SHOULDER,
        )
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

    /**
     * Konsantrik (kalkis) faz bundan kisaysa kontrolsuz — MEKIK icin.
     *
     * Sinavda olculen faz INIS (eksantrik), mekikte KALKIS (konsantrik):
     * sinavda kontrol kaybi asagi dusmekle, mekikte yukari savrulmakla olur.
     * Ikisi ayni alanla ifade edilseydi hangi fazin olculdugu belirsizlesirdi.
     */
    val minConcentricSeconds: Float = 0.45f,

    /**
     * Ayak bileginin notr konumundan bu kadar yukari sapmasi FEET_LIFT sayilir
     * (torso birimi, normalize koordinat).
     */
    val feetLiftTolerance: Float = 0.08f,

    // --- Squat (squat.md) ---------------------------------------------------

    /**
     * Kisinin kendi dibinden bu kadar YUKARIDA kalmak yetersiz derinlik
     * (torso birimi). `cal_ref: hip_above_knee_bottom, offset: +0.15`.
     *
     * Push-up'takinden farkli olarak CARPAN degil OFFSET: `hip_above_knee` bir
     * aci degil bir MESAFE ve isaret degistirebiliyor (kalca dizin altina
     * inince negatif). Negatif bir sayiyi 1.15 ile carpmak onu daha da
     * kucultur — yani "daha derin" sayardi. Toplama bu tuzagi tasimiyor.
     */
    val insufficientDepthOffset: Float = 0.15f,

    /** Notr govde acisindan bu kadar fazla one egilme, derece. */
    val forwardLeanTolerance: Float = 45f,

    /**
     * Topugun notr konumundan bu kadar yukselmesi kalkma sayilir (torso birimi).
     *
     * MUTLAK ESIK (spec: 0.06) ve GENIS: topuk landmark'inin guveni dusuk.
     * Dar bir esik, olcum gurultusunu hata diye raporlardi.
     */
    val heelLiftTolerance: Float = 0.06f,

    /** Ayakta diz acisi, kisinin kendi tepesinin bu katindan kucukse eksik acilma. */
    val incompleteExtensionFactor: Float = 0.93f,
) {
    companion object {
        val PUSH_UP = FormConfig()

        /**
         * Mekik esikleri (`situp.md`).
         *
         * `insufficientDepthFactor` ve `partialLockoutFactor` VARSAYILANLA AYNI
         * (1.15 / 0.92) — spec'te mekik icin de tam bu degerler yaziyor. Tesaduf
         * degil: ikisi de "kisinin kendi araliginin %15'i kadar eksik" demek ve
         * ayni oransal mantiktan turuyor.
         *
         * ★ TUNING DURUMU ★
         * Bu degerler `tuning_status: initial` — gercek veriyle dogrulanmadi.
         * Sinavinkiler de oyle (`pushup.md`'de 12 initial, 0 measured), yani
         * mekik burada sinavdan geri degil. Ikisi de ayni yontemle olculecek.
         */
        val SIT_UP = FormConfig()

        /**
         * Squat esikleri (`squat.md`).
         *
         * `tuning_status: initial` — sinav ve mekikteki gibi, gercek veriyle
         * dogrulanmadi. Ucunun de ayni olgunlukta olmasi bilincli: uc egzersiz
         * icin de ayni yontemle (bilincli iyi/bozuk form kaydi) olculecek.
         */
        val SQUAT = FormConfig()

        /** Bench press esikleri. Push-up'la AYNI (gerekce `BenchPressAnalyzer` KDoc'unda). */
        val BENCH_PRESS = FormConfig()

        /**
         * Deadlift esikleri.
         *
         * v1 KAPSAMI KUCUK, BILINCLI: yalnizca `TOO_FAST` degerlendiriliyor —
         * gerekce `DeadliftFeatureExtractor` KDoc'unda. `minEccentricSeconds` squat
         * gibi 0.6 (push-up'in 0.5'inden yuksek): agir bir kaldirma, hizli inis
         * push-up'takinden daha net bir kontrolsuzluk isareti (`deadlift.md`).
         */
        val DEADLIFT = FormConfig(minEccentricSeconds = 0.6f)

        /** Lunge: iniş en az 0.5 sn (`lunge.md` TOO_FAST). `tuning_status: initial`. */
        val LUNGE = FormConfig(minEccentricSeconds = 0.5f)

        /** Glute bridge: kalçayı kontrollü indir, en az 0.5 sn (`glutebridge.md` TOO_FAST). */
        val GLUTE_BRIDGE = FormConfig(minEccentricSeconds = 0.5f)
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
