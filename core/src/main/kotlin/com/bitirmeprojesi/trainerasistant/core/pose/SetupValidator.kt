package com.bitirmeprojesi.trainerasistant.core.pose

import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_ANKLE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_ELBOW
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_HIP
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_KNEE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_SHOULDER
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_WRIST
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_ANKLE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_ELBOW
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_HIP
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_KNEE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_SHOULDER
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_WRIST
import kotlin.math.sqrt

/**
 * Setup Validator — kurulum uygun degilse rep saymayi REDDEDER.
 *
 * TEK DOGRULUK KAYNAGI: `docs/computer-vision/pushup.md` `setup` bolumu.
 *
 * NEDEN VAR:
 * Bu noktaya kadar uretilen her sayi "kamera dogru yerde" varsayimina dayaniyor.
 * Varsayim tutmazsa sistem hata VERMEZ, sessizce yanlis cevap verir:
 *  - Onden cekimde `hip_vertical_offset` (SIDE feature'i) anlamsiz bir sayi uretir
 *    ve kullaniciya olmayan bir hatayi soyleriz
 *  - Cok uzakta `torso_length` kuculur; kucuk bir olcege bolmek gurultuyu buyutur
 *  - Sallanan telefonda hareketin kullanicidan mi kameradan mi geldigi ayirt edilemez
 *
 * Projenin kilitli karari: **kamera acisi bir urun kisitidir, ML problemi degildir.**
 * Her acidan calisan bir model egitmek yerine kurulumu reddediyoruz.
 *
 * THREAD: Durum tutar (drift penceresi), senkronize DEGILDIR.
 */

/** Kurulum kontrolleri. Siralama = kullaniciya gosterim ONCELIGI. */
enum class SetupCheck {
    /** Olcecek bir sey yoksa diger kontrollerin anlami yok — bu hep once gelir. */
    FULL_BODY_VISIBLE,

    /** Isik yetersizse sensor pozlamayi uzatir, FPS duser ve HER SEY bozulur. */
    ADEQUATE_LIGHT,

    /** Mesafe aciyi da etkiler: cok uzakta omuz genisligi olcumu gurultulenir. */
    CORRECT_DISTANCE,

    CORRECT_ANGLE,
    IN_POSITION,
    CAMERA_STABLE,
}

/** Kameranin vucudu hangi acidan gordugu. */
enum class ViewType { SIDE, FRONT }

/**
 * Kurulum sonucu.
 *
 * `:core` KULLANICI METNI URETMEZ — sadece hangi kontrolun dustugunu soyler.
 * Metinler `:app` tarafinda `strings.xml`'den gelir; boylece i18n Android'in kendi
 * mekanizmasiyla calisir ve saf JVM modulu kaynak dosyalarina bagimli olmaz.
 */
data class SetupResult(
    /** Dusen kontroller, [SetupCheck] oncelik sirasinda. Bos ise kurulum hazir. */
    val failed: List<SetupCheck> = emptyList(),
    val detectedView: ViewType? = null,
    val torsoLength: Float? = null,
    val shoulderWidthRatio: Float? = null,
    val torsoInclination: Float? = null,
    /** Image-normalized birim/saniye. Pencere dolmadiysa `null`. */
    val cameraDrift: Float? = null,
) {
    val isReady: Boolean get() = failed.isEmpty()

    /**
     * Kullaniciya gosterilecek TEK sorun.
     *
     * Ayni anda dort uyari vermek kullaniciyi felc eder; sirayla duzeltmesi gerekir.
     * Oncelik [SetupCheck] enum sirasidir: once olculebilirligi saglayanlar.
     */
    val primaryIssue: SetupCheck? get() = failed.firstOrNull()

    companion object {
        /** Hicbir sey olculemedi (poz yok). */
        val NOTHING_DETECTED = SetupResult(failed = listOf(SetupCheck.FULL_BODY_VISIBLE))
    }
}

/**
 * Egzersize ozel kurulum esikleri.
 *
 * Motor genel kalir: yeni egzersiz eklemek kod yazmak degil, bu nesneyi doldurmaktir.
 *
 * `tuning_status: measured` — degerler 173 kayitlik veri setinden olculdu
 * (`ReplayToolTest`). Oncesinde hepsi tahminle konmustu ve karelerin %57'sini
 * eliyorlardi; asagida her degisiklik ayri ayri gerekcelendirildi.
 */
data class SetupConfig(
    val requiredView: ViewType,
    /**
     * Landmark guven esigi.
     *
     * ONCE 0.6 IDI ("setup icin daha yuksek esik"). Olcum: `FULL_BODY_VISIBLE`
     * tek basina karelerin %24'unu eliyordu. Yuksek esigin gerekcesi kurulumun
     * saglam olmasiydi ama bedeli, boru hattinin geri kalaninin (0.5 esigiyle)
     * SORUNSUZ islediği kareleri reddetmekti — yani sistem, analiz edebilecegi
     * veriyi analiz etmeyi reddediyordu.
     *
     * 0.5, `PoseFrame.DEFAULT_CONFIDENCE_THRESHOLD` ile ayni. Iki farkli esik
     * tutmanin gerekcesi olcumle cürüdü.
     */
    val minConfidence: Float = 0.5f,
    /**
     * Kisi cok uzakta — normalize koordinatta olcek kucuk, gurultu buyur.
     *
     * ONCE 0.12 IDI. Veri setinde %5'lik dilim 0.097; esik bunun uzerindeydi,
     * yani gecerli cekimlerin bir kismi "cok uzak" diye eleniyordu.
     */
    val minTorsoLength: Float = 0.09f,
    /**
     * Kisi cok yakin — vucudun bir kismi kadraj disinda kalma riski.
     *
     * ONCE 0.45 IDI VE ASIL HATA BURADAYDI. Esik DIKEY DURAN bir insan
     * varsayimiyla konmustu. Push-up'in birincil gorusu YAN ve orada vucut
     * yataydir; kadraji dolduran bir sinavda torso, goruntu YUKSEKLIGININ
     * yarisini rahatca asar (normalizasyon yukseklige boluyor — ADR 0004).
     *
     * Olcum: medyan 0.355, %95 dilimi 0.490. Yani dogru cekilmis videolarin
     * ustte kalan dilimi tamamen eleniyordu. 0.55, %95'in uzerinde pay birakiyor
     * ama "kisi kadraji tasiyor" durumunu hala yakaliyor.
     */
    val maxTorsoLength: Float = 0.55f,
    /**
     * "Kisi bu egzersizin baslangic pozisyonunda mi" sorusunu hangi olcum cevaplar.
     *
     * NEDEN PARAMETRIK — MEKIK BUNU ZORUNLU KILDI:
     * Push-up'in kapisi govdenin YATAY kalmasiydi (`torso_inclination <= 35`).
     * Mekikte govde hareketin TANIMI GEREGI dikleşiyor: tepede omuz->ayak bilegi
     * acisi ~65° oluyor. Ayni kapi kullanilsaydi her tekrarin tepesinde kurulum
     * duser, `WorkoutSession` erken doner, FSM HOLD'a girer ve HICBIR MEKIK
     * SAYILMAZDI. Kapi, egzersizin hangi olcumunun sabit kaldigina gore secilmeli.
     */
    val inPositionFeature: PositionFeature = PositionFeature.TORSO_INCLINATION,
    /**
     * [inPositionFeature]'in kabul araligi. Bu araligin DISI = pozisyonda degil.
     *
     * Tek yonlu ust sinir yerine ARALIK: mekigin diz acisi hem cok kucuk
     * (bacaklar govdeye yapisik) hem cok buyuk (bacaklar duz) olabilir; ikisi de
     * gecerli mekik kurulumu degil.
     */
    val inPositionRange: ClosedFloatingPointRange<Float> = 0f..35f,
    /**
     * `FULL_BODY_VISIBLE` icin gerekli eklemler — her cift icin EN AZ BIR taraf.
     *
     * NEDEN EGZERSIZE GORE DEGISIYOR: mekikte eller ensede ya da gogüste capraz,
     * bilek govdenin arkasinda kalip kapaniyor. Push-up'in listesi (bilek dahil)
     * kullanilsaydi kurulum hicbir zaman gecmezdi.
     */
    val requiredJoints: List<Pair<LandmarkType, LandmarkType>> = DEFAULT_REQUIRED_JOINTS,
    val maxCameraDrift: Float = 0.05f,
    /**
     * Bunun altinda isik yetersiz sayilir.
     *
     * ADIM 4 bulgusu: los ortamda kamera pozlamayi uzatip KENDILIGINDEN 14 FPS'e
     * dusuyor — bu bizim kodumuzun yavasligi degil, sensor davranisi. Ama frame
     * butcemizi daraltir, o yuzden kurulum kontrolune girdi.
     */
    val minFps: Double = 12.0,
) {
    companion object {
        /**
         * Push-up ve squat'in bekledigi eklemler — bilek dahil.
         *
         * EN USTTE DURMALI: [requiredJoints] parametresinin varsayilan degeri bu.
         * Companion object yukaridan asagi baslatiliyor, yani asagida tanimlansaydi
         * [PUSH_UP] olusturulurken henuz `null` olurdu ve sinif baslatma
         * `ExceptionInInitializerError` ile patlardi. Bir kez oldu.
         */
        val DEFAULT_REQUIRED_JOINTS = listOf(
            LEFT_SHOULDER to RIGHT_SHOULDER,
            LEFT_ELBOW to RIGHT_ELBOW,
            LEFT_WRIST to RIGHT_WRIST,
            LEFT_HIP to RIGHT_HIP,
            LEFT_KNEE to RIGHT_KNEE,
            LEFT_ANKLE to RIGHT_ANKLE,
        )

        /** `pushup.md` setup bolumunun birebir karsiligi. */
        val PUSH_UP = SetupConfig(requiredView = ViewType.SIDE)

        /**
         * `situp.md` setup bolumunun birebir karsiligi.
         *
         * Diz araligi [40, 140] — 82 klipli veri setinde OLCULDU: mekik karelerinin
         * %85'i bu araligin icinde, push-up karelerinin yalnizca %14'u. Ilk tahmin
         * [60, 120]'ydi ve pozitif karelerin %38'ini disarida birakiyordu; kurulum
         * kapisi etiketleme kapisindan DAR olamaz, yoksa uygulama modelin uzerinde
         * egitildigi kareleri saymayi reddeder.
         *
         * Bilek `requiredJoints`'te YOK; gerekcesi alan yorumunda.
         */
        val SIT_UP = SetupConfig(
            requiredView = ViewType.SIDE,
            inPositionFeature = PositionFeature.KNEE_ANGLE,
            inPositionRange = 40f..140f,
            requiredJoints = listOf(
                LEFT_SHOULDER to RIGHT_SHOULDER,
                LEFT_HIP to RIGHT_HIP,
                LEFT_KNEE to RIGHT_KNEE,
                LEFT_ANKLE to RIGHT_ANKLE,
            ),
        )

        /**
         * `squat.md` setup bolumunun karsiligi.
         *
         * ★ ARALIK OLCULDU (`SquatGateMeasureTest`, 12 kayit / 1107 kare) ★
         *   torso_inclination [71, 89] -> pozitif %97, negatif %6
         *
         * ★ KAPI OLCULENDEN BILINCLI OLARAK GENIS: [65, 90] ★
         * Olculen p1 degeri 71; kapi tam oraya konsaydi karelerin %1'i disarida
         * kalirdi. Kurulum kapisi tekrar SIRASINDA da gecerli olmak zorunda —
         * duserse `WorkoutSession` erken doner, FSM HOLD'a girer ve tekrar
         * SAYILMAZ. Mekikte tam bu hata yasandi (govde tepede dikelince kapi
         * dusuyordu). Genis tutmanin bedeli birkac fazladan negatif kare;
         * dar tutmanin bedeli sayilmayan tekrar.
         *
         * Bilek `requiredJoints`'te YOK: squat'ta kollar one uzatiliyor ya da
         * gogüste capraz; bilek sik sik govdeyle ortusuyor ve zorunlu kilinsa
         * kurulum bosuna duserdi.
         */
        val SQUAT = SetupConfig(
            requiredView = ViewType.SIDE,
            inPositionFeature = PositionFeature.TORSO_INCLINATION,
            inPositionRange = 65f..90f,
            requiredJoints = listOf(
                LEFT_SHOULDER to RIGHT_SHOULDER,
                LEFT_HIP to RIGHT_HIP,
                LEFT_KNEE to RIGHT_KNEE,
                LEFT_ANKLE to RIGHT_ANKLE,
            ),
        )

        /**
         * `benchpress.md` setup bolumunun karsiligi.
         *
         * Push-up'la BIREBIR ayni kapi: yatay govde geometrisi ozdes (sirt bench'te,
         * govde yataya yakin). `tuning_status: initial` — push-up'in olculmus
         * degerlerinden devralindi, ayrica olculmedi.
         */
        val BENCH_PRESS = SetupConfig(requiredView = ViewType.SIDE)

        /**
         * `deadlift.md` setup bolumunun karsiligi.
         *
         * IN_POSITION kapisi diz acisi: squat'in aksine deadlift boyunca bacaklar
         * nispeten duz kalir. `tuning_status: initial` — genis tutuldu (dar kapinin
         * bedeli sayilmayan tekrar, squat'in ilk versiyonunun dustugu tuzak).
         */
        val DEADLIFT = SetupConfig(
            requiredView = ViewType.SIDE,
            inPositionFeature = PositionFeature.KNEE_ANGLE,
            inPositionRange = 120f..180f,
            requiredJoints = listOf(
                LEFT_SHOULDER to RIGHT_SHOULDER,
                LEFT_HIP to RIGHT_HIP,
                LEFT_KNEE to RIGHT_KNEE,
                LEFT_ANKLE to RIGHT_ANKLE,
            ),
        )

        /** Lunge (`lunge.md`): squat'ın kapısı — yan görüş, dik gövde. `tuning_status: initial`. */
        val LUNGE = SetupConfig(
            requiredView = ViewType.SIDE,
            inPositionFeature = PositionFeature.TORSO_INCLINATION,
            inPositionRange = 65f..90f,
            requiredJoints = listOf(
                LEFT_SHOULDER to RIGHT_SHOULDER,
                LEFT_HIP to RIGHT_HIP,
                LEFT_KNEE to RIGHT_KNEE,
                LEFT_ANKLE to RIGHT_ANKLE,
            ),
        )

        /**
         * Glute bridge (`glutebridge.md`): sırtüstü, yan görüş, dizler bükülü.
         * Kapı diz açısı 50-110° — ayaklar yerde kaldığı için hareket boyunca
         * yaklaşık sabit (kalça açısı ise faz sinyali, kapı olamaz: pull-up'ta
         * yaşanan hata). Spec'teki ek `torso_inclination <= 25` koşulu v1'de YOK:
         * `SetupConfig` tek feature taşıyor. `tuning_status: initial`.
         */
        val GLUTE_BRIDGE = SetupConfig(
            requiredView = ViewType.SIDE,
            inPositionFeature = PositionFeature.KNEE_ANGLE,
            inPositionRange = 50f..110f,
            requiredJoints = listOf(
                LEFT_SHOULDER to RIGHT_SHOULDER,
                LEFT_HIP to RIGHT_HIP,
                LEFT_KNEE to RIGHT_KNEE,
                LEFT_ANKLE to RIGHT_ANKLE,
            ),
        )
    }
}

class SetupValidator(private val config: SetupConfig = SetupConfig.PUSH_UP) {

    /** (timestampNanos, drift) ciftleri — [DRIFT_WINDOW_NANOS] kadarlik pencere. */
    private val driftWindow = ArrayDeque<Pair<Long, Float>>()
    private var previousMidHipX: Float? = null
    private var previousMidHipY: Float? = null
    private var previousTimestampNanos = 0L

    /**
     * @param fps Olculen kamera FPS'i ([com.bitirmeprojesi.trainerasistant.core.perf.FrameStats]).
     *   Isik kontrolu icin — poz verisinden cikarilamaz.
     * @param enforceStability [SetupCheck.CAMERA_STABLE] degerlendirilsin mi?
     *
     *   BU BIR KURULUM-ZAMANI KONTROLUDUR. `camera_drift` sahnedeki hareketi olcer ve
     *   telefonun sallanmasi ile kullanicinin hareketini AYIRT EDEMEZ. Kurulum
     *   asamasinda kullanicinin sabit durmasi beklendigi icin bu ayrim gerekmez.
     *
     *   Ama sayim basladiktan sonra kullanicinin hareket etmesi ZATEN BEKLENEN
     *   davranistir: sinav yaparken kalca gercekten iniyor-cikiyor ve olculen hiz
     *   (~0.12 birim/sn) esigi (0.05) fazlasiyla asiyor. O asamada kontrol acik
     *   kalirsa her tekrarda kurulum bozulmus sayilir ve sayim durur.
     *
     *   Telefonun sonradan devrilmesi bu kontrol olmadan da yakalanir:
     *   [SetupCheck.IN_POSITION] ve [SetupCheck.CORRECT_ANGLE] devrede kalir.
     *
     *   `cameraDrift` degeri her durumda RAPORLANIR — yalnizca kapi kapanir.
     */
    fun validate(
        frame: PoseFrame,
        fps: Double,
        enforceStability: Boolean = true,
    ): SetupResult {
        val basis = frame.normalizationBasis()
        if (basis == null) {
            // Capa yoksa hicbir olcum yapilamaz. Drift gecmisi de gecersiz:
            // kisi geri geldiginde eski konumdan hiz hesaplamak sahte bir sicrama uretir.
            resetDrift()
            return SetupResult.NOTHING_DETECTED
        }

        val drift = updateDrift(basis, frame.timestampNanos)
        val widthRatio = frame.shoulderWidthRatio(basis)
        val inclination = frame.torsoInclination(basis)
        val view = widthRatio?.let(::detectView)

        val failed = buildList {
            if (!frame.isFullBodyVisible(config.minConfidence, config.requiredJoints)) {
                add(SetupCheck.FULL_BODY_VISIBLE)
            }

            if (fps > 0.0 && fps < config.minFps) add(SetupCheck.ADEQUATE_LIGHT)

            if (basis.torsoLength !in config.minTorsoLength..config.maxTorsoLength) {
                add(SetupCheck.CORRECT_DISTANCE)
            }

            // Belirsiz bant da BASARISIZ sayilir: emin olmadigimiz bir goruse gore
            // olcum yapmak, yanlis goruse gore olcum yapmakla ayni sonucu verir.
            if (view != config.requiredView) add(SetupCheck.CORRECT_ANGLE)

            val positionValue = config.inPositionFeature.measure(frame, basis)
            if (positionValue == null || positionValue !in config.inPositionRange) {
                add(SetupCheck.IN_POSITION)
            }

            if (enforceStability && drift != null && drift > config.maxCameraDrift) {
                add(SetupCheck.CAMERA_STABLE)
            }
        }

        return SetupResult(
            failed = failed,
            detectedView = view,
            torsoLength = basis.torsoLength,
            shoulderWidthRatio = widthRatio,
            torsoInclination = inclination,
            cameraDrift = drift,
        )
    }

    fun reset() {
        resetDrift()
    }

    private fun resetDrift() {
        driftWindow.clear()
        previousMidHipX = null
        previousMidHipY = null
        previousTimestampNanos = 0L
    }

    /**
     * `camera_drift` — mid_hip'in image-normalized koordinattaki hizi, birim/saniye.
     *
     * DURUSTLUK NOTU: Bu olcum telefonun sallanmasi ile kullanicinin hareketini AYIRT
     * EDEMEZ; tek kamerayla ayirt edilemez de. Pratikte "sahne durulmus mu" demektir —
     * kurulum asamasinda istedigimiz sey zaten budur.
     *
     * @return Pencere yeterince dolmadiysa `null` (kanit yokken suclamayiz).
     */
    private fun updateDrift(basis: NormalizationBasis, timestampNanos: Long): Float? {
        val previousX = previousMidHipX
        val previousY = previousMidHipY
        val elapsedNanos = timestampNanos - previousTimestampNanos

        previousMidHipX = basis.midHipXImage
        previousMidHipY = basis.midHipYImage
        previousTimestampNanos = timestampNanos

        if (previousX == null || previousY == null || elapsedNanos <= 0L) return null
        if (elapsedNanos > MAX_GAP_NANOS) {
            driftWindow.clear()
            return null
        }

        val dx = (basis.midHipXImage - previousX).toDouble()
        val dy = (basis.midHipYImage - previousY).toDouble()
        val dtSeconds = elapsedNanos / NANOS_PER_SECOND
        val instantDrift = (sqrt(dx * dx + dy * dy) / dtSeconds).toFloat()

        driftWindow.addLast(timestampNanos to instantDrift)
        while (driftWindow.isNotEmpty() &&
            timestampNanos - driftWindow.first().first > DRIFT_WINDOW_NANOS
        ) {
            driftWindow.removeFirst()
        }

        // Pencere kisa oldugu surece karar vermiyoruz. Tek bir sicrama ("kisi pozisyona
        // giriyor") yuzunden "telefon salaniyor" demek yanlis yonlendirme olurdu.
        val spanNanos = timestampNanos - driftWindow.first().first
        if (spanNanos < MIN_WINDOW_NANOS) return null

        // ORTALAMA, maksimum degil: tek bir gurultulu frame kurulumu reddetmemeli.
        return driftWindow.sumOf { it.second.toDouble() }.toFloat() / driftWindow.size
    }

    private fun detectView(ratio: Float): ViewType? = when {
        ratio > FRONT_VIEW_MIN_RATIO -> ViewType.FRONT
        ratio < SIDE_VIEW_MAX_RATIO -> ViewType.SIDE
        else -> null   // belirsiz bant
    }

    private companion object {
        const val NANOS_PER_SECOND = 1_000_000_000.0

        /** `pushup.md`: drift 2 saniyelik pencerede degerlendirilir. */
        const val DRIFT_WINDOW_NANOS = 2_000_000_000L

        /** Bu kadar veri birikmeden stabilite hakkinda karar verilmez. */
        const val MIN_WINDOW_NANOS = 1_000_000_000L

        /** Bundan uzun kesintide pencere gecersiz. */
        const val MAX_GAP_NANOS = 500_000_000L

        /** feature-spec.md: goruse gore omuz genisligi bantlari. */
        const val FRONT_VIEW_MIN_RATIO = 0.60f
        const val SIDE_VIEW_MAX_RATIO = 0.35f
    }
}

// ---------------------------------------------------------------------------
//  Setup feature'lari
// ---------------------------------------------------------------------------

/**
 * `shoulder_width_ratio` — omuz genisliginin torso'ya orani.
 *
 * GORUS TESPITININ ANA ARACI: on goruste omuzlar tam acik, yan goruste ust uste biner
 * (foreshortening) ve oran sifira yaklasir.
 *
 * Koordinat zaten torso biriminde oldugu icin feature-spec'teki `/ torso_length`
 * burada TEKRARLANMAZ.
 */
fun PoseFrame.shoulderWidthRatio(basis: NormalizationBasis): Float? {
    val left = normalized(LEFT_SHOULDER, basis) ?: return null
    val right = normalized(RIGHT_SHOULDER, basis) ?: return null
    return distance(left, right)
}

/**
 * `FULL_BODY_VISIBLE` — gerekli eklemlerin hepsi yeterli guvenle gorunuyor mu?
 *
 * Her eklem icin **en az bir taraf** yeterliyse gecerli sayilir. Iki tarafi birden
 * sart kosmak yan gorusu imkansiz kilardi: push-up, squat ve mekigin birincil gorusu
 * yan, ve yanda uzaktaki uzuv zaten kismen kapali.
 *
 * @param joints Hangi eklemlerin gerekli oldugu EGZERSIZE gore degisir
 *   ([SetupConfig.requiredJoints]). Mekikte bilek listede yok — eller ensede oldugu
 *   icin bilek kapali ve sart kosulsaydi kurulum hicbir zaman gecmezdi.
 */
fun PoseFrame.isFullBodyVisible(
    minConfidence: Float,
    joints: List<Pair<LandmarkType, LandmarkType>> = SetupConfig.DEFAULT_REQUIRED_JOINTS,
): Boolean = joints.all { (left, right) ->
    isReliable(left, minConfidence) || isReliable(right, minConfidence)
}

/**
 * Kurulum kapisinda "pozisyonda mi" sorusunu cevaplayan olcum.
 *
 * Iki secenek de HAREKET BOYUNCA SABIT KALAN bir olcum: push-up'ta govde yatay kalir,
 * mekikte dizler bukulu kalir. Faz sinyalinin kendisi buraya konamaz — o zaten
 * hareket boyunca degisiyor ve kapi her tekrarda kapanirdi.
 */
enum class PositionFeature {
    /** Govdenin (omuz->ayak bilegi) yatayla acisi. Push-up, squat. */
    TORSO_INCLINATION,

    /** Diz acisi (kalca-diz-ayak bilegi). Mekik. */
    KNEE_ANGLE;

    fun measure(frame: PoseFrame, basis: NormalizationBasis): Float? = when (this) {
        TORSO_INCLINATION -> frame.torsoInclination(basis)
        // Taraf secici yok: kurulum asamasinda iki taraf da degerlendirilir,
        // biri kapaliysa digeri kullanilir (SideChoice.BOTH davranisi).
        KNEE_ANGLE -> frame.kneeAngle(SideChoice.BOTH)
    }
}
