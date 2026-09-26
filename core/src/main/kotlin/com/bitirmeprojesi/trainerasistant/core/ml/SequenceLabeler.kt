package com.bitirmeprojesi.trainerasistant.core.ml

import com.bitirmeprojesi.trainerasistant.core.pose.BodySide
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.pose.PoseSmoother
import com.bitirmeprojesi.trainerasistant.core.pose.SideChain
import com.bitirmeprojesi.trainerasistant.core.pose.SideSelector
import com.bitirmeprojesi.trainerasistant.core.pose.normalizationBasis
import kotlin.math.roundToInt

/**
 * Kayitli bir pose sekansini KARE BAZINDA etiketler.
 *
 * NEDEN OFFLINE ETIKETLEME AYRI BIR SEY:
 * Canli akista gelecegi bilmiyoruz — kalibrasyon icin 3 tekrar beklemek zorundayiz.
 * Dosyada ise tum kareler ONCEDEN elimizde. Bu iki avantaj veriyor:
 *
 *  1. Kisinin hareket araligini dogrudan olcebiliriz (3 tekrar beklemeden). Veri
 *     setindeki klipler tek tekrarlik — canli kalibrasyon burada calismazdi.
 *  2. Yuzdelik kullanabiliriz. Min/max tek bir gurultulu kareye takilir; %5-%95
 *     dilimleri takilmaz.
 *
 * ETIKET KAYNAGI = KURAL MOTORU (weak supervision).
 * Bunun bilinen bedeli var: model ogretmenini taklit eder, onu GECEMEZ. Degeri
 * baska yerde:
 *  - kuralin `null` dondugu karelerde model feature'lara bakip yine karar verebilir
 *  - [RecordingClass.NOT_IN_EXERCISE] etiketi kuraldan degil, klasorden gelir —
 *    orada gercek yeni bilgi var
 *
 * BU SINIF EGZERSIZDEN BAGIMSIZDIR. Neyin faz sinyali oldugu, hangi kapinin
 * "pozisyonda mi" sorusunu cevapladigi ve hangi sutunlarin yazilacagi
 * [LabelingConfig]'ten gelir.
 */

/** Bir kaydin ne oldugu — klasor adindan gelir, kuraldan degil. */
enum class RecordingClass {
    /** Bu egzersiz yapiliyor. Formun DOGRU ya da YANLIS olmasi burada fark etmez:
     *  hatali formda yapilan bir tekrar da o egzersizdir ve [FrameLabel.START] /
     *  [FrameLabel.PEAK] icerir. */
    IN_EXERCISE,

    /** Bu egzersiz yapilmiyor: baska bir hareket, dinlenme, yurume... */
    NOT_IN_EXERCISE,
}

/** Kare etiketi. Isimler [PhaseClass] ile ayni role karsilik gelir. */
enum class FrameLabel {
    START,
    PEAK,
    OTHER,

    /** Iki uc arasinda kalan, belirsiz kare. Veri setine YAZILMAZ. */
    DISCARD,
}

/**
 * Bir egzersizin etiketleme kurallari.
 *
 * @param featureNames CSV'ye yazilacak sutunlar, [PoseFeatures.NAMES] katalogundan.
 *   Modelin `meta.json`'undaki liste ile AYNI olmalidir.
 * @param phaseSignalName Faz sinyalini tasiyan feature. [featureNames] icinde olmali.
 * @param minRangeDegrees Kayittaki faz sinyali araligi bunun altindaysa gercek bir
 *   tekrar yok, kayit elenir.
 * @param positionGateName "Kisi bu egzersiz pozisyonunda mi" sorusunu cevaplayan
 *   feature. [featureNames] icinde olmali.
 * @param positionGate Bu araligin DISINDA kalan kare, aci ne olursa olsun
 *   [FrameLabel.OTHER]'dir.
 * @param sideChain Taraf secimi hangi eklem zincirinin guvenine bakacak.
 */
data class LabelingConfig(
    val featureNames: List<String>,
    val phaseSignalName: String,
    val minRangeDegrees: Float,
    val positionGateName: String,
    val positionGate: ClosedFloatingPointRange<Float>,
    val sideChain: SideChain,
) {
    /** Katalog indeksleri — CSV sutun sirasi. */
    val featureIndices: IntArray = PoseFeatures.indicesOf(featureNames)

    /** Faz sinyalinin URETILEN VEKTORDEKI sutunu (katalogdaki degil). */
    val phaseSignalColumn: Int = featureNames.indexOf(phaseSignalName)

    /** Pozisyon kapisinin uretilen vektordeki sutunu. */
    val positionGateColumn: Int = featureNames.indexOf(positionGateName)

    init {
        require(phaseSignalColumn >= 0) {
            "faz sinyali '$phaseSignalName' featureNames icinde yok: $featureNames"
        }
        require(positionGateColumn >= 0) {
            "pozisyon kapisi '$positionGateName' featureNames icinde yok: $featureNames"
        }
    }

    companion object {

        /**
         * Push-up. Egitilmis modelin (2026-08-15) uretildigi ayarlar.
         *
         * Pozisyon kapisi `torso_inclination <= 45`, `SetupConfig`'teki 35'ten GENIS.
         * Bilincli: sinav kayitlarinin basinda ve sonunda kisi pozisyona giriyor ya da
         * kalkiyor. O kareler BEDAVA NEGATIF — pozitiflerle birebir ayni cekim
         * kosulunda, yani modelin "cekim tarzindan" kestirme yapmasina izin vermiyorlar.
         * Kapiyi 35'e cekmek bu karelerin bir kismini DISCARD'a atardi.
         */
        val PUSH_UP = LabelingConfig(
            featureNames = FeatureSets.PUSH_UP,
            phaseSignalName = "elbow_angle",
            minRangeDegrees = 40f,
            positionGateName = "torso_inclination",
            positionGate = 0f..45f,
            sideChain = SideChain.ELBOW,
        )

        /**
         * Mekik.
         *
         * POZISYON KAPISI DIZ ACISI, GOVDE ACISI DEGIL. Push-up'in kapisi govdenin
         * yatay kalmasini sart kosuyor; mekikte govde hareketin TANIMI GEREGI
         * dikleşiyor (tepede omuz->ayak bilegi acisi ~65°). Ayni kapi kullanilsaydi
         * her tekrarin tepe kareleri OTHER etiketlenir ve veri setinde tek bir
         * gercek mekik ornegi kalmazdi — push-up veri setini bir kez bosaltan hatanin
         * (trainer_ann/OZET.md §3) aynisi.
         *
         * ARALIK OLCULDU, TAHMIN EDILMEDI (82 klipli HMDB51 mekik seti, kare bazinda):
         *
         *   aralik      mekik karesi ICINDE   push-up karesi ICINDE
         *   [60, 120]         %62                   %10
         *   [40, 140]         %85                   %14
         *   [30, 150]         %91                   %24
         *
         * [60, 120] ilk tahmindi ve pozitif karelerin %38'ini eliyordu — veri seti
         * %66 OTHER'a boguldu. [40, 140] pozitiflerin %85'ini tutarken push-up
         * karelerinin %86'sini hala disarida birakiyor. [30, 150]'ye acmak %6 daha
         * pozitif kazandirip push-up sizmasini %10 artiriyor; takas kotu.
         *
         * Diz acisinin bu kadar genis dagilmasinin sebebi duz bacak / bukuk bacak
         * mekik varyantlari ve HMDB51'in ev cekimlerindeki diz landmark gurultusu.
         *
         * `minRangeDegrees` push-up ile AYNI (40°): olculen kayit-ici `hip_angle`
         * araligi medyan 60°, yani esik medyanin ~%67'si — push-up'ta da oran
         * boyleydi (esik 40°, tipik aralik 60-67°). 50° denendi ve kayitlarin
         * %40'ini eliyordu.
         */
        val SIT_UP = LabelingConfig(
            featureNames = FeatureSets.SIT_UP,
            phaseSignalName = "hip_angle",
            minRangeDegrees = 40f,
            positionGateName = "knee_angle",
            positionGate = 40f..140f,
            sideChain = SideChain.KNEE,
        )

        /**
         * Squat.
         *
         * ★ POZISYON KAPISI OLCULDU, TAHMIN EDILMEDI ★
         * `SquatGateMeasureTest` ile 12 kayit / 1107 pozitif kare uzerinde:
         *
         *   torso_inclination  [71, 89] -> pozitif %97, negatif %6
         *   knee_angle         [25,179] -> pozitif %97, negatif %99  (kapi OLAMAZ)
         *
         * Diz acisi kapi olarak ise yaramiyor cunku o FAZ SINYALI — hareket
         * boyunca butun araligi tariyor ve negatiflerin de cogu ayni araliktan
         * geciyor. Govde egimi ise squat boyunca DIK kaliyor; ayirt eden bu.
         *
         * Mekikte ilk tahmin [60,120]'ydi ve pozitiflerin %38'ini eliyordu;
         * bu sefer once olculdu.
         *
         * ★ `minRangeDegrees = 60` ★
         * Push-up ve mekikte 40. Squat'ta diz acisi ayakta ~175, cömelmede ~30 —
         * cok daha genis bir yay. 40 birakilsaydi hafif diz bukmeler "tekrar"
         * sayilir, yuruyus kareleri bile esigi gecebilirdi.
         */
        val SQUAT = LabelingConfig(
            featureNames = FeatureSets.SQUAT,
            phaseSignalName = "knee_angle",
            minRangeDegrees = 60f,
            positionGateName = "torso_inclination",
            positionGate = 65f..90f,
            sideChain = SideChain.KNEE,
        )

        /**
         * Bench press.
         *
         * Push-up'la BIREBIR ayni ayarlar: yatay govde, dirsek acisi faz sinyali,
         * gerekce push-up'takiyle ozdes (bkz. `LabelingConfig.PUSH_UP`).
         * `tuning_status: initial` — henuz gercek kayitla olculmedi, push-up'in
         * olculmus degerinden devralindi (geometri neredeyse ozdes oldugu icin).
         */
        val BENCH_PRESS = LabelingConfig(
            featureNames = FeatureSets.BENCH_PRESS,
            phaseSignalName = "elbow_angle",
            minRangeDegrees = 40f,
            positionGateName = "torso_inclination",
            positionGate = 0f..45f,
            sideChain = SideChain.ELBOW,
        )

        /**
         * Deadlift.
         *
         * POZISYON KAPISI DIZ ACISI: squat/mekigin AKSINE deadlift boyunca
         * bacaklar nispeten duz kalir (konvansiyonel deadlift'te hafif bukulu,
         * ama squat'in ~30 derecesine hic yaklasmiyor). `tuning_status: initial` —
         * gercek kayitla olculmedi, ilk tahmin genis tutuldu (dar kapi gecerli
         * kareleri elerdi — squat'in `SquatGateMeasureTest`'ten once yasadigi
         * hata ayni).
         */
        val DEADLIFT = LabelingConfig(
            featureNames = FeatureSets.DEADLIFT,
            phaseSignalName = "hip_angle",
            minRangeDegrees = 50f,
            positionGateName = "knee_angle",
            positionGate = 130f..180f,
            sideChain = SideChain.KNEE,
        )
    }
}

/** Etiketlenmis tek kare. */
data class LabeledFrame(
    val frameIndex: Int,
    val label: FrameLabel,
    val features: FloatArray,
) {
    // FloatArray referans esitligi kullandigi icin data class'in uretilenleri yaniltici olur.
    override fun equals(other: Any?): Boolean =
        other is LabeledFrame &&
            frameIndex == other.frameIndex &&
            label == other.label &&
            features.contentEquals(other.features)

    override fun hashCode(): Int =
        (frameIndex * 31 + label.hashCode()) * 31 + features.contentHashCode()
}

/** Bir kaydin islenme raporu — hangi videonun neden elendigi buradan okunur. */
data class RecordingReport(
    val name: String,
    val declaredClass: RecordingClass,
    val totalFrames: Int,
    /** Tam feature vektoru uretilebilen kare sayisi. */
    val validFrames: Int,
    /** Faz sinyalinin %95 dilimi — hareketin BASLANGIC ucu. */
    val phaseStartValue: Float?,
    /** Faz sinyalinin %5 dilimi — hareketin TEPE ucu. */
    val phasePeakValue: Float?,
    val labelCounts: Map<FrameLabel, Int>,
    val accepted: Boolean,
    val rejectReason: String?,
) {
    val validRatio: Float get() = if (totalFrames == 0) 0f else validFrames.toFloat() / totalFrames

    val phaseRange: Float?
        get() = if (phaseStartValue != null && phasePeakValue != null) {
            phaseStartValue - phasePeakValue
        } else {
            null
        }

    /** Insan gozuyle taranabilir tek satir. */
    fun summary(): String = buildString {
        append(if (accepted) "OK  " else "RED ")
        append(name.padEnd(38).take(38))
        append(" ${declaredClass.name.padEnd(16)}")
        append(" kare ${totalFrames.toString().padStart(4)}")
        append(" gecerli %${(validRatio * 100).roundToInt().toString().padStart(3)}")
        append(" rom ${phaseRange?.let { "${it.roundToInt()}°" } ?: "--"}".padEnd(10))
        append(" STA ${(labelCounts[FrameLabel.START] ?: 0).toString().padStart(4)}")
        append(" PEA ${(labelCounts[FrameLabel.PEAK] ?: 0).toString().padStart(4)}")
        append(" OTH ${(labelCounts[FrameLabel.OTHER] ?: 0).toString().padStart(4)}")
        rejectReason?.let { append("   <- $it") }
    }
}

data class LabelingResult(
    val frames: List<LabeledFrame>,
    val report: RecordingReport,
)

object SequenceLabeler {

    /** Bu oranin altinda takip basarisiz sayilir: vucut kadraj disinda ya da poz bulunamiyor. */
    const val MIN_VALID_RATIO = 0.60f

    /** Uclari belirleyen dilimler. Min/max yerine: tek gurultulu kare olcegi bozmasin. */
    const val START_PERCENTILE = 0.95f
    const val PEAK_PERCENTILE = 0.05f

    /** `p` bunun ustundeyse net baslangic noktasi. */
    const val START_THRESHOLD = 0.90f

    /** `p` bunun altindaysa net tepe. */
    const val PEAK_THRESHOLD = 0.30f

    /**
     * @param frames Kaydin HAM kareleri (smoothing burada yapilir).
     * @param name Rapor icin dosya adi.
     * @param config Egzersizin etiketleme kurallari.
     *
     * NOT — YON VARSAYIMI: her iki mevcut egzersizde de faz sinyali hareket
     * ilerledikce AZALIYOR (push-up: dirsek acisi 180->60, mekik: kalca acisi
     * 135->45). Bu yuzden %95 dilimi baslangic, %5 dilimi tepe kabul ediliyor.
     * Sinyali ARTAN bir egzersiz eklenirse [LabelingConfig]'e bir yon alani
     * gerekecek; simdi eklemek kullanilmayan bir dal olurdu.
     */
    fun label(
        frames: List<PoseFrame>,
        name: String,
        declaredClass: RecordingClass,
        config: LabelingConfig,
    ): LabelingResult {
        val smoother = PoseSmoother()
        val sideSelector = SideSelector()

        // 1. gecis: smoothing + feature + hangi taraf
        val extracted = frames.mapIndexed { index, raw ->
            val pose = smoother.smooth(raw)
            val basis = pose.normalizationBasis()
            val choice = sideSelector.select(
                config.sideChain.confidence(pose, BodySide.LEFT),
                config.sideChain.confidence(pose, BodySide.RIGHT),
            )
            val features = if (basis != null && choice != null) {
                PoseFeatures.extract(pose, basis, choice, config.featureIndices)
            } else {
                null
            }
            index to features
        }

        val valid = extracted.mapNotNull { (i, f) -> f?.let { i to it } }

        if (valid.size.toFloat() / frames.size.coerceAtLeast(1) < MIN_VALID_RATIO) {
            return reject(
                name, declaredClass, frames.size, valid.size,
                "takip yetersiz (%${((valid.size.toFloat() / frames.size.coerceAtLeast(1)) * 100).roundToInt()})",
            )
        }

        if (declaredClass == RecordingClass.NOT_IN_EXERCISE) {
            val rows = valid.map { (i, f) -> LabeledFrame(i, FrameLabel.OTHER, f) }
            return accept(name, declaredClass, frames.size, valid.size, null, null, rows)
        }

        // 2. gecis: kisinin KENDI araligini olc, sonra etiketle
        val signal = valid.map { it.second[config.phaseSignalColumn] }
        val startValue = percentile(signal, START_PERCENTILE)
        val peakValue = percentile(signal, PEAK_PERCENTILE)

        if (startValue - peakValue < config.minRangeDegrees) {
            return reject(
                name, declaredClass, frames.size, valid.size,
                "hareket araligi dar (${(startValue - peakValue).roundToInt()}°) — gercek tekrar yok",
                startValue, peakValue,
            )
        }

        val rows = valid.map { (index, f) ->
            val label = when {
                // Once durus: kisi pozisyonda degilse aci ne olursa olsun OTHER'dir.
                f[config.positionGateColumn] !in config.positionGate -> FrameLabel.OTHER
                else -> {
                    val p = (f[config.phaseSignalColumn] - peakValue) / (startValue - peakValue)
                    when {
                        p > START_THRESHOLD -> FrameLabel.START
                        p < PEAK_THRESHOLD -> FrameLabel.PEAK
                        else -> FrameLabel.DISCARD
                    }
                }
            }
            LabeledFrame(index, label, f)
        }

        return accept(name, declaredClass, frames.size, valid.size, startValue, peakValue, rows)
    }

    /** Nearest-rank yuzdelik — `FrameStats` ile ayni yontem, tutarlilik icin. */
    internal fun percentile(values: List<Float>, p: Float): Float {
        if (values.isEmpty()) return 0f
        val sorted = values.sorted()
        val rank = kotlin.math.ceil(p * sorted.size).toInt()
        return sorted[(rank - 1).coerceIn(0, sorted.size - 1)]
    }

    private fun accept(
        name: String,
        declaredClass: RecordingClass,
        total: Int,
        valid: Int,
        startValue: Float?,
        peakValue: Float?,
        rows: List<LabeledFrame>,
    ): LabelingResult {
        val kept = rows.filter { it.label != FrameLabel.DISCARD }
        return LabelingResult(
            frames = kept,
            report = RecordingReport(
                name = name,
                declaredClass = declaredClass,
                totalFrames = total,
                validFrames = valid,
                phaseStartValue = startValue,
                phasePeakValue = peakValue,
                labelCounts = rows.groupingBy { it.label }.eachCount(),
                accepted = true,
                rejectReason = null,
            ),
        )
    }

    private fun reject(
        name: String,
        declaredClass: RecordingClass,
        total: Int,
        valid: Int,
        reason: String,
        startValue: Float? = null,
        peakValue: Float? = null,
    ) = LabelingResult(
        frames = emptyList(),
        report = RecordingReport(
            name = name,
            declaredClass = declaredClass,
            totalFrames = total,
            validFrames = valid,
            phaseStartValue = startValue,
            phasePeakValue = peakValue,
            labelCounts = emptyMap(),
            accepted = false,
            rejectReason = reason,
        ),
    )
}
