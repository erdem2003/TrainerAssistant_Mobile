package com.bitirmeprojesi.trainerasistant.core.pose

/**
 * Kisisel kalibrasyon — esikleri kullanicinin kendi hareket araligina baglar.
 *
 * TEK DOGRULUK KAYNAGI: `docs/computer-vision/pushup.md` -> `calibration`
 *
 * NEDEN VAR:
 * Faz sinyalinin tanimi kisiseldir:
 *
 *     p = clamp((elbow_angle - p_min_cal) / (p_max_cal - p_min_cal), 0, 1)
 *
 * Sabit esik yazsaydik: omzu siki, en fazla 100 dereceye inebilen birinin HICBIR
 * tekrari sayilmazdi; rahat 60 dereceye inen birinin sig tekrarlari da gecerdi.
 * Kalibrasyonla ikisinin de "sonuna kadar indim" hali p = 0 uretir.
 *
 * THREAD: [CalibrationCollector] durum tutar, senkronize DEGILDIR.
 */

/**
 * Bir kullanicinin olculmus kisisel degerleri.
 *
 * Butun goreli esikler (`cal_ref`) bu nesneden okunur; spec'te mutlak sayi yazilmaz.
 */
data class PersonalCalibration(
    /** Kol tam acikken ulasilan aci (derece), rep basi degerlerinin medyani. */
    val elbowAngleTop: Float,
    /** En derin noktadaki aci (derece), rep ici minimumlarin medyani. */
    val elbowAngleBottom: Float,
    /**
     * Kisinin NOTR govde sapmasi (torso birimi), TOP fazinin medyani.
     *
     * NEDEN OLCULUYOR: hic kimsenin govdesi geometrik olarak tam duz degildir ve
     * kameranin kucuk aci sapmasi sistematik bir kayma yaratir. Cihaz olcumunde
     * duzgun bir plankta hipOff surekli -0.14 ... -0.20 cikti; sifiri referans
     * alsaydik kullaniciya durmadan "kalcan yukarida" derdik.
     *
     * Sapma sifirdan degil, bu degerden olculur.
     *
     * `null` = kalibrasyon boyunca hic guvenilir olcum alinamadi (ornegin yan gorus
     * degil). O durumda hata kurallari sifiri referans alir ve bunu bilerek yapar.
     */
    val neutralHipOffset: Float?,
    /** Kac tekrardan turetildi. Telemetri ve yeniden kalibrasyon karari icin. */
    val repCount: Int,
) {
    /** Kisisel hareket araligi (derece). Buyudukce olcum guvenilirligi artar. */
    val rangeOfMotion: Float get() = elbowAngleTop - elbowAngleBottom

    /**
     * Ham [elbowAngle] degerini faz sinyaline cevirir.
     *
     *     p = 1.0  ->  hareketin UST noktasi (kol duz)
     *     p = 0.0  ->  kisinin KENDI en derin noktasi
     *
     * ADIM 15'teki rep state machine'i suren tek boyutlu sinyal budur.
     */
    fun phaseSignal(elbowAngle: Float): Float =
        ((elbowAngle - elbowAngleBottom) / rangeOfMotion).coerceIn(0f, 1f)

    companion object {
        /**
         * Bu araligin altinda kalibrasyon gecersiz sayilir.
         *
         * Kullanici muhtemelen push-up yapmadi (yerinde durdu, kamera kaydi) ya da
         * olcum bozuldu. Kucuk bir araliga bolmek faz sinyalini gurultuye cevirir:
         * 5 derecelik bir ROM'da 1 derecelik titreme p'yi 0.2 oynatir.
         */
        const val MIN_VALID_ROM_DEGREES = 40f
    }
}

/** Kalibrasyonun anlik durumu — ekranda ilerleme gostermek icin. */
data class CalibrationProgress(
    val completedReps: Int,
    val targetReps: Int,
    /** Hedefe ulasildiysa ve sonuc gecerliyse dolu; aksi halde `null`. */
    val calibration: PersonalCalibration? = null,
) {
    val isComplete: Boolean get() = calibration != null
}

/**
 * Kalibrasyon tekrarlarini toplar ve medyanlari hesaplar.
 *
 * TAVUK-YUMURTA PROBLEMI:
 * "Rep basi" ve "rep ici minimum" demek icin rep tespiti gerekir, ama ADIM 15'teki
 * rep FSM'i kalibrasyona muhtactir. Bu yuzden kalibrasyon FSM'i KULLANMAZ; ham
 * `elbow_angle` uzerinde MUTLAK derece ile calisan basit bir salinim dedektoru
 * kullanir. Spec buna izin veriyor: "180 derece gibi fiziksel sinirlar sabit
 * yazilabilir". Bu esik yalnizca onyukleme icindir, hata tespitinde kullanilmaz.
 *
 * KURULUM SARTI: cagiran taraf yalnizca [SetupValidator] `READY` verdigi surece
 * beslemelidir. Bozuk bir kurulumda kalibre etmek, hatayi kalici hale getirir.
 */
class CalibrationCollector(
    private val targetReps: Int = DEFAULT_TARGET_REPS,
) {
    private enum class Phase { WAITING_TOP, DESCENDING }

    private var phase = Phase.WAITING_TOP
    private var currentMax = Float.NaN
    private var currentMin = Float.NaN
    private var pendingTop = Float.NaN
    /** Sinyalin son GECERLI oldugu an; kesinti suresi buradan olculur. */
    private var lastValidNanos = 0L

    private val topAngles = mutableListOf<Float>()
    private val bottomAngles = mutableListOf<Float>()
    private val topHipOffsets = mutableListOf<Float>()

    /**
     * @param features Bu frame'in feature'lari (smoothed zincirden gelmis olmali).
     * @param timestampNanos Kameranin sensor zaman damgasi.
     */
    fun collect(features: ExerciseFeatures, timestampNanos: Long): CalibrationProgress {
        // Faz sinyali egzersize gore degisir (push-up: dirsek, mekik: kalca acisi);
        // kalibrasyonun matematigi degismez — min/max normalize hepsinde ayni.
        val angle = features.phaseSignalRaw

        // Sinyal kesintisi SURE ile olculur, frame sayisiyla degil. Tek bir frame'in
        // dusmesi (15 FPS'te 66 ms) normaldir; uzayan kesinti ise devam eden tekrari
        // gecersiz kilar — o sure boyunca kullanicinin ne yaptigini bilmiyoruz ve
        // yarim gozlemden "en derin nokta" cikarmak yanlis olur.
        val gapExceeded = lastValidNanos != 0L &&
            timestampNanos - lastValidNanos > MAX_GAP_NANOS
        if (gapExceeded) discardInProgressRep()

        val value = angle ?: return progress()
        lastValidNanos = timestampNanos

        when (phase) {
            Phase.WAITING_TOP -> {
                if (currentMax.isNaN() || value > currentMax) currentMax = value

                // TOP fazindayken notr govde duruşunu ornekliyoruz. Bu olcum
                // push-up'a ozel (`hip_vertical_offset`); baska egzersizlerde
                // atlaniyor ve `neutralHipOffset` `null` kaliyor.
                (features as? PushUpFeatures)?.hipVerticalOffset?.let(topHipOffsets::add)

                if (value <= currentMax - MIN_SWING_DEGREES) {
                    pendingTop = currentMax
                    currentMin = value
                    phase = Phase.DESCENDING
                }
            }

            Phase.DESCENDING -> {
                if (value < currentMin) currentMin = value

                if (value >= currentMin + MIN_SWING_DEGREES) {
                    // Tekrar tamamlandi: indi ve geri cikti.
                    topAngles += pendingTop
                    bottomAngles += currentMin
                    currentMax = value
                    phase = Phase.WAITING_TOP
                }
            }
        }

        return progress()
    }

    /** Yeni bir kalibrasyon oturumu baslatir. */
    fun reset() {
        phase = Phase.WAITING_TOP
        currentMax = Float.NaN
        currentMin = Float.NaN
        pendingTop = Float.NaN
        lastValidNanos = 0L
        topAngles.clear()
        bottomAngles.clear()
        topHipOffsets.clear()
    }

    private fun discardInProgressRep() {
        phase = Phase.WAITING_TOP
        currentMax = Float.NaN
        currentMin = Float.NaN
        pendingTop = Float.NaN
    }

    private fun progress(): CalibrationProgress = CalibrationProgress(
        completedReps = topAngles.size,
        targetReps = targetReps,
        calibration = buildCalibration(),
    )

    /**
     * MEDYAN kullaniliyor, ortalama degil: uc tekrardan biri kotu ciktiginda
     * (kullanici kaydirdi, yarim indi) ortalama kalibrasyonu bozar, medyan bozmaz.
     */
    private fun buildCalibration(): PersonalCalibration? {
        if (topAngles.size < targetReps) return null

        val top = topAngles.median()
        val bottom = bottomAngles.median()
        if (top - bottom < PersonalCalibration.MIN_VALID_ROM_DEGREES) return null

        return PersonalCalibration(
            elbowAngleTop = top,
            elbowAngleBottom = bottom,
            neutralHipOffset = if (topHipOffsets.isEmpty()) null else topHipOffsets.median(),
            repCount = topAngles.size,
        )
    }

    companion object {
        /** `pushup.md`: "3 kontrollu sinav". */
        const val DEFAULT_TARGET_REPS = 3

        /**
         * Bir inis/cikis olarak sayilmasi icin gereken en az aci degisimi (derece).
         *
         * MUTLAK esik — ve bu bilincli: kalibrasyon henuz kisisel bir referansa sahip
         * degil, onyukleme yapiyor. Push-up'ta ROM tipik olarak 80-120 derece; 30
         * derece hem gercek bir tekrari kacirmayacak kadar kucuk hem de titremeyi
         * tekrar sanmayacak kadar buyuk.
         */
        const val MIN_SWING_DEGREES = 30f

        /** `signal_gap_ms` mantigi: bundan uzun kesintide devam eden tekrar gecersiz. */
        const val MAX_GAP_MS = 500L
        private const val MAX_GAP_NANOS = MAX_GAP_MS * 1_000_000L
    }
}

/**
 * Medyan. Cift sayida elemanda ortadaki ikinin ortalamasi alinir —
 * Python `statistics.median` ile ayni davranis (parity).
 */
internal fun List<Float>.median(): Float {
    require(isNotEmpty()) { "Bos listenin medyani yok" }
    val sorted = sorted()
    val middle = sorted.size / 2
    return if (sorted.size % 2 == 1) {
        sorted[middle]
    } else {
        (sorted[middle - 1] + sorted[middle]) / 2f
    }
}
