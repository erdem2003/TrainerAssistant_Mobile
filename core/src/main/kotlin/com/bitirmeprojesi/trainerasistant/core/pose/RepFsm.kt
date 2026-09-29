package com.bitirmeprojesi.trainerasistant.core.pose

import kotlin.math.max
import kotlin.math.min

/**
 * Rep state machine — tekrar sayan deterministik makine.
 *
 * TEK DOGRULUK KAYNAGI: `.claude/skills/exercise-spec/SKILL.md` Bolum 3,
 * esikler `docs/computer-vision/pushup.md` -> `rep_fsm`.
 *
 * NEDEN ML DEGIL (kilitli karar):
 * Bir model "%87 ihtimalle tekrar" der; oysa sayac ya artar ya artmaz, arasi yoktur.
 * Ustelik kullanici yanlis sayildigini ANINDA fark eder ve guvenini kaybeder.
 * Deterministik makine hatali oldugunda NEDEN hatali oldugunu gosterebiliriz.
 *
 * MOTOR GENEL, ESIKLER SPEC'TEN:
 * Bu sinifta hicbir egzersize ozel kod yoktur. Squat eklendiginde (ADIM 21) yalnizca
 * farkli bir [RepFsmConfig] ve farkli bir `raw_signal` verilir.
 *
 * THREAD: Durum tutar, senkronize DEGILDIR. Tek thread'den cagrilmalidir.
 */

/** Hareketin hangi asamasinda olundugu. */
enum class RepState { TOP, DESCENDING, BOTTOM, ASCENDING }

/**
 * Bir tekrarin nasil sonuclandigi.
 *
 * [COUNTED] disindakiler de kaydedilir, ATILMAZ: "yarim tekrar" bilgisi hem
 * kullaniciya geri bildirim hem analytics icin degerlidir.
 */
enum class RepOutcome {
    COUNTED,

    /** `min_duration_s` — savrularak yapildi, kontrol yok. */
    TOO_FAST,

    /** `min_rom` — yeterince asagi inilmedi (ya da inmeden geri cikildi). */
    INSUFFICIENT_ROM,

    /** `signal_gap_ms` — landmark guveni koptu, olcum guvenilmez. */
    SIGNAL_LOST,

    /** `max_duration_s` — kullanici muhtemelen yari yolda birakti. */
    TIMED_OUT,
}

/**
 * Tamamlanan (ya da iptal edilen) bir tekrarin ozeti.
 *
 * feature-spec.md Bolum 3.5'teki rep-level aggregate'lerin ADIM 15'te uretilebilen
 * alt kumesi. Hata kosullari (ADIM 17) ve ileride ML girdisi bunlardan beslenecek.
 */
data class RepSummary(
    val outcome: RepOutcome,
    val durationSeconds: Float,
    /** DESCENDING + BOTTOM suresi. */
    val eccentricSeconds: Float,
    /** ASCENDING suresi. */
    val concentricSeconds: Float,
    /** Rep ici `max(p) - min(p)`. */
    val rom: Float,
    val phaseSignalMin: Float,
    val phaseSignalMax: Float,
    /**
     * Rep boyunca faz sinyali uretilebilen frame orani [0, 1].
     *
     * feature-spec.md: bu oran %80'in altindaysa rep-level aggregate'ler ML'e
     * verilmez. Sayim karari ayri bir kapiya (`signal_gap_ms`) bagli.
     */
    val validFrameRatio: Float,
) {
    val isCounted: Boolean get() = outcome == RepOutcome.COUNTED
}

/**
 * Egzersize ozel FSM esikleri. Motor genel kalir, burasi degisir.
 *
 * Tum degerler `tuning_status: initial` — gercek kullanici verisiyle dogrulanmadi.
 */
data class RepFsmConfig(
    /** TOP'tan cikis: p bunun ALTINA inerse inis basladi. */
    val enterDescend: Float = 0.85f,
    /** TOP'a donus: p bunun USTUNE cikarsa tepeye ulasildi. */
    val exitTop: Float = 0.90f,
    /** BOTTOM'a giris. */
    val enterBottom: Float = 0.30f,
    /** BOTTOM'dan cikis. */
    val exitBottom: Float = 0.40f,

    val minDurationSeconds: Float = 0.4f,
    val maxDurationSeconds: Float = 10.0f,
    val minRom: Float = 0.55f,
    val signalGapMs: Long = 200L,
) {
    init {
        // HISTEREZIS ZORUNLU. Esikler esitlenirse kullanici tam esikte titrediginde
        // sayac saniyede birkac kez artar — rep sayan uygulamalarin en yaygin hatasi.
        require(exitTop > enterDescend) {
            "exitTop ($exitTop) enterDescend'den ($enterDescend) buyuk olmali; " +
                "esit olurlarsa histerezis kaybolur"
        }
        require(exitBottom > enterBottom) {
            "exitBottom ($exitBottom) enterBottom'dan ($enterBottom) buyuk olmali; " +
                "esit olurlarsa histerezis kaybolur"
        }
    }

    companion object {
        /** `pushup.md` -> `rep_fsm` bolumunun birebir karsiligi. */
        val PUSH_UP = RepFsmConfig()

        /**
         * `situp.md` -> `rep_fsm` bolumunun birebir karsiligi.
         *
         * Histerezis esikleri push-up ile AYNI: bunlar normalize `p` uzerinde
         * calisiyor ve `p` zaten kisiye/egzersize gore olceklendi, dolayisiyla
         * egzersizden bagimsizlar.
         *
         * Fark yalnizca sure alt sinirinda: mekikte kollarla savrulup momentumla
         * "sayilan" ama kas calistirmayan tekrarlar yaygin. 0.5 sn alt siniri
         * bunlarin bir kismini PARTIAL_REP olarak eler.
         */
        val SIT_UP = RepFsmConfig(minDurationSeconds = 0.5f)

        /**
         * `squat.md` -> `rep_fsm` bolumunun BIREBIR karsiligi.
         *
         * ★ ONCEDEN SPEC ILE KOD FARKLIYDI, DUZELTILDI ★
         * Bu deger daha once yalnizca `minDurationSeconds = 0.6f` set edip
         * geri kalan 4 esigi (enterBottom, exitBottom, maxDurationSeconds,
         * minRom) sessizce push-up varsayilanindan devraliyordu. `squat.md`
         * ise BESININ DE farkli olmasi gerektigini, gerekceli sekilde
         * tanimliyor — spec ile kod arasindaki bu sapma fark edilmeden
         * durmustu.
         *
         * `enter_bottom` push-up'tan (0.30) YUKSEK (0.35): squat.md'nin
         * gerekcesi — kalibrasyon sirasinda kullanici genelde maksimumdan
         * daha derine iner (isinmis olur), bu da `p_min_cal`'i asagi ceker ve
         * normal setlerde alt esige ulasmayi zorlastirir.
         *
         * `min_duration_s` push-up'tan (0.4) YUKSEK (0.5): hareketin YAYI genis
         * (diz acisi ~175'ten ~30'a iniyor), bu yayi cok hizli tamamlamak
         * kontrollu bir tekrar degil dusme demektir.
         *
         * `tuning_status: initial` — spec'ten alindi, henuz gercek kullanici
         * verisiyle olculmedi (bkz. `SquatGateMeasureTest` deseni; o kurulum
         * kapisini olcuyor, bu esikler normalize `p` uzerinde oldugu icin
         * ayni yontemle olculmesi ayrica kalibrasyon simulasyonu gerektirir).
         */
        val SQUAT = RepFsmConfig(
            enterBottom = 0.35f,
            exitBottom = 0.45f,
            minDurationSeconds = 0.5f,
            maxDurationSeconds = 12.0f,
            minRom = 0.50f,
        )

        /**
         * Bench press.
         *
         * Push-up'la AYNI histerezis (ayni faz sinyali, elbow_angle). Yalnizca
         * `minDurationSeconds` push-up'tan (0.4) yuksek (0.5): barbell direncli bir
         * hareket, savurarak yapmak zaten fiziksel olarak zor ama kontrollu bir
         * tekrarin push-up kadar kisa surmesi beklenmiyor. `tuning_status: initial`.
         */
        val BENCH_PRESS = RepFsmConfig(minDurationSeconds = 0.5f)

        /**
         * Deadlift.
         *
         * `minDurationSeconds` squat gibi 0.6: agir bir kaldirma, hizli tamamlanmasi
         * kontrolsuzluk isareti. `minRom` biraz dusuk (0.45): deadlift'te hip_angle
         * araligi kisilere gore (bacak/govde oranina bagli) squat'inkinden daha dar
         * olabilir; dar tutmak gecerli tekrarlari elerdi. `tuning_status: initial`.
         */
        val DEADLIFT = RepFsmConfig(
            minDurationSeconds = 0.6f,
            maxDurationSeconds = 12.0f,
            minRom = 0.45f,
        )

        /**
         * Lunge (`lunge.md` rep_fsm). Squat'la aynı histerezis: faz sinyali yine
         * diz açısı ama yay daha dar (~175°→~90°). `minDurationSeconds` 0.6: adım +
         * iniş + kalkış; daha hızlısı sıçrama. `tuning_status: initial`.
         */
        val LUNGE = RepFsmConfig(
            enterBottom = 0.35f,
            exitBottom = 0.45f,
            minDurationSeconds = 0.6f,
            maxDurationSeconds = 12.0f,
            minRom = 0.50f,
        )

        /**
         * Glute bridge (`glutebridge.md` rep_fsm). Histerezis varsayılan (0.85/0.90/
         * 0.30/0.40). `maxDurationSeconds` 12: tepede 2-3 sn bekletme yaygın.
         * `tuning_status: initial`.
         */
        val GLUTE_BRIDGE = RepFsmConfig(
            minDurationSeconds = 0.6f,
            maxDurationSeconds = 12.0f,
            minRom = 0.55f,
        )
    }
}

class RepFsm(private val config: RepFsmConfig = RepFsmConfig.PUSH_UP) {

    var state: RepState = RepState.TOP
        private set

    /** Yalnizca [RepOutcome.COUNTED] olanlar. */
    var repCount: Int = 0
        private set

    // --- TOP fazinda gozlenen en yuksek p: bu rep'in kilitlenme degeri ---
    private var topPhaseSignal = 0f

    // --- Devam eden tekrarin birikimleri ---
    private var repStartNanos = 0L
    private var ascendStartNanos = 0L
    private var lastTimestampNanos = 0L
    private var minPhaseSignal = 1f
    private var maxPhaseSignal = 0f
    private var gapNanos = 0L
    private var validFrames = 0
    private var totalFrames = 0

    /**
     * @param phaseSignal `p in [0,1]`, [PersonalCalibration.phaseSignal] ciktisi.
     *   `null` = feature uretilemedi. O durumda makine **HOLD**'a gecer: durum
     *   DEGISMEZ, yalnizca kesinti suresi birikir (pose-math Bolum 2).
     * @param timestampNanos Kameranin sensor zaman damgasi.
     * @return Tekrar sonuclandiysa ozeti, aksi halde `null`.
     */
    fun update(phaseSignal: Float?, timestampNanos: Long): RepSummary? {
        val deltaNanos = if (lastTimestampNanos == 0L) {
            0L
        } else {
            (timestampNanos - lastTimestampNanos).coerceAtLeast(0L)
        }
        lastTimestampNanos = timestampNanos

        val inRep = state != RepState.TOP

        if (phaseSignal == null) {
            if (!inRep) return null
            // HOLD: state degismez, sadece kesinti birikir.
            gapNanos += deltaNanos
            totalFrames++
            return checkTimeout(timestampNanos)
        }

        if (inRep) {
            totalFrames++
            validFrames++
            minPhaseSignal = min(minPhaseSignal, phaseSignal)
            maxPhaseSignal = max(maxPhaseSignal, phaseSignal)
        }

        when (state) {
            RepState.TOP -> {
                topPhaseSignal = max(topPhaseSignal, phaseSignal)
                if (phaseSignal < config.enterDescend) startRep(phaseSignal, timestampNanos)
            }

            RepState.DESCENDING -> when {
                phaseSignal < config.enterBottom -> state = RepState.BOTTOM
                // Dibe inmeden geri cikildi. Sonucu yine de KAPILAR belirler:
                // sinyal kesildiyse "yeterince inmedin" demek yanlis teshis olur,
                // cunku kesinti boyunca ne kadar indigini bilmiyoruz.
                phaseSignal > config.exitTop ->
                    return finish(evaluateGates(timestampNanos), timestampNanos)
                else -> Unit
            }

            RepState.BOTTOM -> if (phaseSignal > config.exitBottom) {
                state = RepState.ASCENDING
                ascendStartNanos = timestampNanos
            }

            RepState.ASCENDING -> when {
                // Tekrar daldi: dibe geri dondu, ayni tekrar devam ediyor.
                phaseSignal < config.enterBottom -> state = RepState.BOTTOM
                phaseSignal > config.exitTop -> return finish(evaluateGates(timestampNanos), timestampNanos)
                else -> Unit
            }
        }

        return checkTimeout(timestampNanos)
    }

    fun reset() {
        state = RepState.TOP
        repCount = 0
        topPhaseSignal = 0f
        lastTimestampNanos = 0L
        clearRepAccumulators()
    }

    // -----------------------------------------------------------------------

    private fun startRep(phaseSignal: Float, timestampNanos: Long) {
        state = RepState.DESCENDING
        repStartNanos = timestampNanos
        ascendStartNanos = 0L
        // ROM tepe degerinden olculur: kullanici zaten TOP'taydi, inis oradan basladi.
        maxPhaseSignal = max(topPhaseSignal, phaseSignal)
        minPhaseSignal = phaseSignal
        gapNanos = 0L
        validFrames = 1
        totalFrames = 1
    }

    private fun checkTimeout(timestampNanos: Long): RepSummary? {
        if (state == RepState.TOP) return null
        val elapsed = (timestampNanos - repStartNanos) / NANOS_PER_SECOND
        if (elapsed > config.maxDurationSeconds) {
            return finish(RepOutcome.TIMED_OUT, timestampNanos)
        }
        return null
    }

    /**
     * Kapilar ONCELIK SIRASINDA degerlendirilir.
     *
     * 1. Sinyal kaybi — olcum guvenilmezse sure ve ROM degerleri de guvenilmez;
     *    onlara bakip "cok hizli" demek yanlis teshis olurdu.
     * 2. ROM — derinlik, tempodan daha temel bir sorun. Ikisi birden bozuksa
     *    kullaniciya once "daha asagi in" demek gerekir; hizlanmasini soyleyip
     *    yarim tekrari onaylamak yanlis yonlendirme olur.
     * 3. Sure.
     */
    private fun evaluateGates(timestampNanos: Long): RepOutcome {
        if (gapNanos / NANOS_PER_MS > config.signalGapMs) return RepOutcome.SIGNAL_LOST

        if (maxPhaseSignal - minPhaseSignal < config.minRom) return RepOutcome.INSUFFICIENT_ROM

        val duration = (timestampNanos - repStartNanos) / NANOS_PER_SECOND
        if (duration < config.minDurationSeconds) return RepOutcome.TOO_FAST

        return RepOutcome.COUNTED
    }

    private fun finish(outcome: RepOutcome, timestampNanos: Long): RepSummary {
        val durationSeconds = (timestampNanos - repStartNanos) / NANOS_PER_SECOND
        val eccentricSeconds = if (ascendStartNanos == 0L) {
            durationSeconds
        } else {
            (ascendStartNanos - repStartNanos) / NANOS_PER_SECOND
        }

        val summary = RepSummary(
            outcome = outcome,
            durationSeconds = durationSeconds,
            eccentricSeconds = eccentricSeconds,
            concentricSeconds = durationSeconds - eccentricSeconds,
            rom = maxPhaseSignal - minPhaseSignal,
            phaseSignalMin = minPhaseSignal,
            phaseSignalMax = maxPhaseSignal,
            validFrameRatio = if (totalFrames == 0) 0f else validFrames.toFloat() / totalFrames,
        )

        if (outcome == RepOutcome.COUNTED) repCount++

        state = RepState.TOP
        topPhaseSignal = 0f
        clearRepAccumulators()

        return summary
    }

    private fun clearRepAccumulators() {
        repStartNanos = 0L
        ascendStartNanos = 0L
        minPhaseSignal = 1f
        maxPhaseSignal = 0f
        gapNanos = 0L
        validFrames = 0
        totalFrames = 0
    }

    private companion object {
        const val NANOS_PER_SECOND = 1_000_000_000f
        const val NANOS_PER_MS = 1_000_000f
    }
}
