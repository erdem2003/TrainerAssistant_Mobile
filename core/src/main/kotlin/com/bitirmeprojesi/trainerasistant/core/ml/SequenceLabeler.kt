package com.bitirmeprojesi.trainerasistant.core.ml

import com.bitirmeprojesi.trainerasistant.core.pose.BodySide
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.pose.PoseSmoother
import com.bitirmeprojesi.trainerasistant.core.pose.SideSelector
import com.bitirmeprojesi.trainerasistant.core.pose.elbowConfidence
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
 *  - kuralin `null` dondugu karelerde model 7 feature'a bakip yine karar verebilir
 *  - `NOT_PUSH_UP` etiketi kuraldan degil, klasorden gelir — orada gercek yeni bilgi var
 */

/** Bir kaydin ne oldugu — klasor adindan gelir, kuraldan degil. */
enum class RecordingClass {
    /** Sinav yapiliyor. Formun DOGRU ya da YANLIS olmasi burada fark etmez:
     *  hatali formda yapilan sinav da sinavdir ve `TOP`/`BOTTOM` iceriri. */
    PUSH_UP,

    /** Sinav yapilmiyor: plank, oturma, yurume, squat... */
    NOT_PUSH_UP,
}

/** Kare etiketi. */
enum class FrameLabel {
    TOP,
    BOTTOM,
    NOT_PUSHUP,

    /** Iki uc arasinda kalan, belirsiz kare. Veri setine YAZILMAZ. */
    DISCARD,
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
    /** Dirsek acisi %95 dilimi (yalnizca [RecordingClass.PUSH_UP]). */
    val elbowTop: Float?,
    /** Dirsek acisi %5 dilimi. */
    val elbowBottom: Float?,
    val labelCounts: Map<FrameLabel, Int>,
    val accepted: Boolean,
    val rejectReason: String?,
) {
    val validRatio: Float get() = if (totalFrames == 0) 0f else validFrames.toFloat() / totalFrames
    val elbowRange: Float? get() = if (elbowTop != null && elbowBottom != null) elbowTop - elbowBottom else null

    /** Insan gozuyle taranabilir tek satir. */
    fun summary(): String = buildString {
        append(if (accepted) "OK  " else "RED ")
        append(name.padEnd(38).take(38))
        append(" ${declaredClass.name.padEnd(12)}")
        append(" kare ${totalFrames.toString().padStart(4)}")
        append(" gecerli %${(validRatio * 100).roundToInt().toString().padStart(3)}")
        append(" rom ${elbowRange?.let { "${it.roundToInt()}°" } ?: "--"}".padEnd(10))
        append(" TOP ${(labelCounts[FrameLabel.TOP] ?: 0).toString().padStart(4)}")
        append(" BOT ${(labelCounts[FrameLabel.BOTTOM] ?: 0).toString().padStart(4)}")
        append(" NEG ${(labelCounts[FrameLabel.NOT_PUSHUP] ?: 0).toString().padStart(4)}")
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

    /** Sinav kaydinda bu araliktan dar bir hareket varsa gercek bir tekrar yok. */
    const val MIN_ELBOW_RANGE_DEGREES = 40f

    /** Uclari belirleyen dilimler. Min/max yerine: tek gurultulu kare olcegi bozmasin. */
    const val TOP_PERCENTILE = 0.95f
    const val BOTTOM_PERCENTILE = 0.05f

    /** `p` bunun ustundeyse net tepe. */
    const val TOP_THRESHOLD = 0.90f

    /** `p` bunun altindaysa net dip. */
    const val BOTTOM_THRESHOLD = 0.30f

    /**
     * Govde bu aciyi asiyorsa kisi sinav pozisyonunda DEGILDIR.
     *
     * Sinav kayitlarinin basinda ve sonunda kisi pozisyona giriyor ya da kalkiyor.
     * O kareler BEDAVA NEGATIF: pozitiflerle birebir ayni cekim kosulunda, yani
     * modelin "cekim tarzindan" kestirme yapmasina izin vermiyorlar.
     */
    const val NOT_IN_POSITION_INCLINATION = 45f

    /**
     * @param frames Kaydin HAM kareleri (smoothing burada yapilir).
     * @param name Rapor icin dosya adi.
     */
    fun label(
        frames: List<PoseFrame>,
        name: String,
        declaredClass: RecordingClass,
    ): LabelingResult {
        val smoother = PoseSmoother()
        val sideSelector = SideSelector()

        // 1. gecis: smoothing + feature + hangi taraf
        val extracted = frames.mapIndexed { index, raw ->
            val pose = smoother.smooth(raw)
            val basis = pose.normalizationBasis()
            val choice = sideSelector.select(
                pose.elbowConfidence(BodySide.LEFT),
                pose.elbowConfidence(BodySide.RIGHT),
            )
            val features = if (basis != null && choice != null) {
                PoseFeatures.extract(pose, basis, choice)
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

        if (declaredClass == RecordingClass.NOT_PUSH_UP) {
            val rows = valid.map { (i, f) -> LabeledFrame(i, FrameLabel.NOT_PUSHUP, f) }
            return accept(name, declaredClass, frames.size, valid.size, null, null, rows)
        }

        // 2. gecis: kisinin KENDI araligini olc, sonra etiketle
        val angles = valid.map { it.second[PoseFeatures.ELBOW_ANGLE] }
        val top = percentile(angles, TOP_PERCENTILE)
        val bottom = percentile(angles, BOTTOM_PERCENTILE)

        if (top - bottom < MIN_ELBOW_RANGE_DEGREES) {
            return reject(
                name, declaredClass, frames.size, valid.size,
                "hareket araligi dar (${(top - bottom).roundToInt()}°) — gercek tekrar yok",
                top, bottom,
            )
        }

        val rows = valid.map { (index, f) ->
            val label = when {
                // Once duruş: kisi pozisyonda degilse aci ne olursa olsun negatiftir.
                f[PoseFeatures.TORSO_INCLINATION] > NOT_IN_POSITION_INCLINATION -> FrameLabel.NOT_PUSHUP
                else -> {
                    val p = (f[PoseFeatures.ELBOW_ANGLE] - bottom) / (top - bottom)
                    when {
                        p > TOP_THRESHOLD -> FrameLabel.TOP
                        p < BOTTOM_THRESHOLD -> FrameLabel.BOTTOM
                        else -> FrameLabel.DISCARD
                    }
                }
            }
            LabeledFrame(index, label, f)
        }

        return accept(name, declaredClass, frames.size, valid.size, top, bottom, rows)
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
        top: Float?,
        bottom: Float?,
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
                elbowTop = top,
                elbowBottom = bottom,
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
        top: Float? = null,
        bottom: Float? = null,
    ) = LabelingResult(
        frames = emptyList(),
        report = RecordingReport(
            name = name,
            declaredClass = declaredClass,
            totalFrames = total,
            validFrames = valid,
            elbowTop = top,
            elbowBottom = bottom,
            labelCounts = emptyMap(),
            accepted = false,
            rejectReason = reason,
        ),
    )
}
