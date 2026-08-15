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
 * Tum degerler `tuning_status: initial` — gercek kullanici verisiyle dogrulanmadi.
 */
data class SetupConfig(
    val requiredView: ViewType,
    /** Setup icin daha yuksek esik kullanilir (pose-math Bolum 2: SETUP_THRESHOLD). */
    val minConfidence: Float = 0.6f,
    val minTorsoLength: Float = 0.12f,
    val maxTorsoLength: Float = 0.45f,
    val maxTorsoInclination: Float = 35f,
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
        /** `pushup.md` setup bolumunun birebir karsiligi. */
        val PUSH_UP = SetupConfig(requiredView = ViewType.SIDE)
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
            if (!frame.isFullBodyVisible(config.minConfidence)) add(SetupCheck.FULL_BODY_VISIBLE)

            if (fps > 0.0 && fps < config.minFps) add(SetupCheck.ADEQUATE_LIGHT)

            if (basis.torsoLength !in config.minTorsoLength..config.maxTorsoLength) {
                add(SetupCheck.CORRECT_DISTANCE)
            }

            // Belirsiz bant da BASARISIZ sayilir: emin olmadigimiz bir goruse gore
            // olcum yapmak, yanlis goruse gore olcum yapmakla ayni sonucu verir.
            if (view != config.requiredView) add(SetupCheck.CORRECT_ANGLE)

            if (inclination == null || inclination >= config.maxTorsoInclination) {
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
 * sart kosmak yan gorusu imkansiz kilardi: push-up ve squat'in birincil gorusu yan,
 * ve yanda uzaktaki uzuv zaten kismen kapali.
 */
fun PoseFrame.isFullBodyVisible(minConfidence: Float): Boolean {
    val joints = listOf(
        LEFT_SHOULDER to RIGHT_SHOULDER,
        LEFT_ELBOW to RIGHT_ELBOW,
        LEFT_WRIST to RIGHT_WRIST,
        LEFT_HIP to RIGHT_HIP,
        LEFT_KNEE to RIGHT_KNEE,
        LEFT_ANKLE to RIGHT_ANKLE,
    )
    return joints.all { (left, right) ->
        isReliable(left, minConfidence) || isReliable(right, minConfidence)
    }
}
