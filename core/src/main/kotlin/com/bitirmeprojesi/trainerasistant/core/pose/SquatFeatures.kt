package com.bitirmeprojesi.trainerasistant.core.pose

import com.bitirmeprojesi.trainerasistant.core.ml.hipAngleByChoice

/**
 * Bir frame'den cikarilan squat feature'lari.
 *
 * TEK DOGRULUK KAYNAGI: `docs/computer-vision/squat.md` `features` bolumu.
 *
 * Her alan bagimsizca `null` olabilir: bir feature'in dayandigi landmark'lardan
 * biri guvensizse yalnizca O feature duser, digerleri uretilmeye devam eder.
 */
data class SquatFeatures(
    override val torsoLength: Float? = null,

    /**
     * Derece [0, 180]. Squat'in FAZ SINYALI — kalca-diz-ayak bilegi acisi.
     *
     * Olculdu (12 kayit, 1107 kare): ayakta %95 dilimi 176°, cömelmede %5 dilimi
     * 28°. Yani yay push-up'in dirsek araligindan da mekigin kalca araligindan da
     * genis.
     */
    val kneeAngle: Float? = null,

    /**
     * Govdenin (omuz->ayak bilegi) YATAYLA acisi, derece [0, 90].
     *
     * Squat'ta kurulum kapisi bu: hareket boyunca govde DIK kaliyor (~84°).
     * Push-up'ta ayni olcum yatay govdeyi (~0°) temsil ediyordu; ayni feature,
     * ters uc.
     */
    val torsoInclination: Float? = null,

    /** Kalca acisi (omuz-kalca-diz). Derinlik hakkinda ikincil bilgi. */
    val hipAngle: Float? = null,

    /** Govdenin (kalca->omuz) dikeyle acisi. One egilmeyi olcer. */
    val torsoAngleVertical: Float? = null,

    /**
     * Kalcanin dize gore DIKEY konumu (torso birimi), `hip_above_knee`.
     *
     * Goruntu koordinatinda eksen asagi dogru BUYUYOR, bu yuzden deger
     * `knee.y - hip.y` olarak hesaplaniyor: POZITIF = kalca dizin USTUNDE
     * (yeterince inilmemis), NEGATIF = kalca dizin altinda (paralel ve asagisi).
     *
     * `INSUFFICIENT_DEPTH` icin ham girdi. Mutlak bir "yeterli derinlik" degeri
     * YOK — kalca hareketliligi kisiden kisiye degisiyor; esik kisinin kendi
     * dibine gore olculuyor.
     */
    val hipAboveKnee: Float? = null,

    /**
     * Topugun normalize koordinattaki DIKEY konumu.
     *
     * `HEEL_LIFT` icin ham girdi. Ayak bilegi degil TOPUK kullaniliyor: topuk
     * kalkinca ayak bilegi de yukselir ama topuk daha erken ve daha belirgin
     * hareket eder. Landmark guveni dusuk oldugu icin spec genis esik veriyor.
     */
    val heelY: Float? = null,

    override val side: SideChoice? = null,
) : ExerciseFeatures {

    override val phaseSignalRaw: Float? get() = kneeAngle

    companion object {
        val EMPTY = SquatFeatures()
    }
}

/**
 * Squat feature'larini cikarir.
 *
 * FORM YORUMU HENUZ YOK ve bu bilincli: `squat.md`'deki yedi hatadan ikisi
 * (`KNEE_VALGUS`, `ASYMMETRY`) `view_required: FRONT` tasiyor ama egzersizin
 * kendisi `required_view: SIDE`. Motor bugun hata basina gorus kapisi
 * TANIMIYOR — `FormError`'da boyle bir alan yok. Kalan bes hata SIDE'dan
 * olculebilir; onlar ayri bir turda eklenecek.
 *
 * GIRDI SMOOTHED OLMALIDIR: [PoseSmoother]'dan gecmis frame bekler.
 *
 * TARAF SECIMI DIZ ZINCIRINDEN (mekikle ayni): squat'ta kollar one uzatiliyor
 * ya da gogüste capraz; dirsek zinciri guvenilir bir taraf sinyali vermiyor.
 */
class SquatFeatureExtractor(
    private val formAnalyzer: SquatFormAnalyzer = SquatFormAnalyzer(),
) : ExerciseAnalyzer {

    private val sideSelector = SideSelector()
    private var last: SquatFeatures = SquatFeatures.EMPTY

    override fun extract(frame: PoseFrame): ExerciseFeatures {
        val basis = frame.normalizationBasis() ?: run {
            last = SquatFeatures.EMPTY
            return last
        }

        val side = sideSelector.select(
            leftConfidence = frame.kneeConfidence(BodySide.LEFT),
            rightConfidence = frame.kneeConfidence(BodySide.RIGHT),
        )

        last = SquatFeatures(
            torsoLength = basis.torsoLength,
            kneeAngle = side?.let { frame.kneeAngle(it) },
            torsoInclination = frame.torsoInclination(basis),
            hipAngle = side?.let { frame.hipAngleByChoice(it) },
            torsoAngleVertical = frame.torsoAngleVertical(basis),
            hipAboveKnee = frame.hipAboveKnee(basis),
            heelY = frame.heelY(basis),
            side = side,
        )
        return last
    }

    override fun observe(repState: RepState) = formAnalyzer.observe(last, repState)

    override fun onRepEnd(summary: RepSummary): List<FormFinding> =
        formAnalyzer.onRepEnd(summary)

    override fun reset() {
        sideSelector.reset()
        formAnalyzer.reset()
        last = SquatFeatures.EMPTY
    }

    override val hasReference: Boolean get() = formAnalyzer.hasReference
}

/**
 * Kalcanin dize gore dikey konumu, torso birimi.
 *
 * POZITIF = kalca dizin USTUNDE. Goruntu koordinatinda y asagi dogru buyudugu
 * icin fark `diz.y - kalca.y` seklinde aliniyor.
 *
 * Iki taraf ortalaniyor ([midNormalized] kurali): yan goruste uzaktaki bacak
 * tanim geregi kismen kapali, ikisini birden sart kosmak olcumu gereksiz yere
 * dusururdu.
 */
private fun PoseFrame.hipAboveKnee(basis: NormalizationBasis): Float? {
    val hip = midNormalized(LandmarkType.LEFT_HIP, LandmarkType.RIGHT_HIP, basis) ?: return null
    val knee = midNormalized(LandmarkType.LEFT_KNEE, LandmarkType.RIGHT_KNEE, basis) ?: return null
    return knee.y - hip.y
}

/** Topugun normalize dikey konumu. Iki topuk ortalanir. */
private fun PoseFrame.heelY(basis: NormalizationBasis): Float? =
    midNormalized(LandmarkType.LEFT_HEEL, LandmarkType.RIGHT_HEEL, basis)?.y
