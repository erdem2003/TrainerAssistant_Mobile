package com.bitirmeprojesi.trainerasistant.core.pose

import com.bitirmeprojesi.trainerasistant.core.ml.hipAngleByChoice
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_ANKLE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_ANKLE

/**
 * Bir frame'den cikarilan mekik feature'lari.
 *
 * TEK DOGRULUK KAYNAGI: `docs/computer-vision/situp.md` `features` bolumu.
 *
 * Her alan bagimsizca `null` olabilir: bir feature'in dayandigi landmark'lardan biri
 * guvensizse yalnizca O feature duser, digerleri uretilmeye devam eder.
 */
data class SitUpFeatures(
    override val torsoLength: Float? = null,

    /**
     * Derece [0, 180]. Mekigin FAZ SINYALI — omuz-kalca-diz acisi.
     *
     * Olculdu (82 klip): sirtustu yatista buyuk, govde kalktikca kapanir.
     * Kayit ici aralik medyan 60°.
     */
    val hipAngle: Float? = null,

    /** Govdenin (kalca->omuz) dikeyle acisi, derece [0, 90]. 90 = tam yatay. */
    val torsoAngleVertical: Float? = null,

    /** Diz acisi — kurulum kapisi. Mekik boyunca [40, 140] araliginda kalir. */
    val kneeAngle: Float? = null,

    /**
     * Ayak bileginin normalize koordinattaki DIKEY konumu (kalca merkezli).
     *
     * `FEET_LIFT` icin ham girdi. Mutlak bir "yerde" degeri yok — kisinin boyuna ve
     * kameranin yuksekligine gore degisir; sapma kalibrasyondaki kendi notr degerinden
     * olculur. Ayni gerekce push-up'taki `neutral_hip_offset`'te de yazili.
     */
    val ankleY: Float? = null,

    /**
     * NOSE-omuz-kalca acisi — `NECK_PULL` hatasinin girdisi. `view_dependent`
     * ve `dusuk guven` (bkz. `neckFlexion` KDoc'u); bu yuzden `warning_only`.
     */
    val neckFlexion: Float? = null,

    override val side: SideChoice? = null,
) : ExerciseFeatures {

    override val phaseSignalRaw: Float? get() = hipAngle

    companion object {
        val EMPTY = SitUpFeatures()
    }
}

/**
 * Mekik feature'larini cikarir ve form yorumu yapar.
 *
 * FORM YORUMU ARTIK ACIK. Onceki halde kapaliydi ve gerekce "esikler
 * `tuning_status: initial`" diye yaziliydi — ama sinavin esikleri de oyle
 * (`pushup.md`'de 12 initial, 0 measured). Asil eksik olan analizordu; o da
 * artik yazildi ([SitUpFormAnalyzer]). Iki egzersiz ayni olgunlukta.
 *
 * GIRDI SMOOTHED OLMALIDIR: [PoseSmoother]'dan gecmis frame bekler.
 *
 * TARAF SECIMI DIZ ZINCIRINDEN:
 * Push-up dirsek zincirine (omuz-dirsek-BILEK) bakiyor. Mekikte eller ensede,
 * bilek govdenin arkasinda kapali kaliyor — dirsek zinciri kullanilsaydi taraf hic
 * secilemez, secilemeyince TUM feature'lar `null` doner ve hicbir kare islenmezdi.
 */
class SitUpFeatureExtractor(
    private val formAnalyzer: SitUpFormAnalyzer = SitUpFormAnalyzer(),
) : ExerciseAnalyzer {

    private val sideSelector = SideSelector()
    private var last: SitUpFeatures = SitUpFeatures.EMPTY

    override fun extract(frame: PoseFrame): ExerciseFeatures {
        val basis = frame.normalizationBasis() ?: run {
            last = SitUpFeatures.EMPTY
            return last
        }

        val side = sideSelector.select(
            leftConfidence = frame.kneeConfidence(BodySide.LEFT),
            rightConfidence = frame.kneeConfidence(BodySide.RIGHT),
        )

        last = SitUpFeatures(
            torsoLength = basis.torsoLength,
            hipAngle = side?.let { frame.hipAngleByChoice(it) },
            torsoAngleVertical = frame.torsoAngleVertical(basis),
            kneeAngle = side?.let { frame.kneeAngle(it) },
            ankleY = frame.ankleY(basis),
            neckFlexion = frame.neckFlexion(basis),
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
        last = SitUpFeatures.EMPTY
    }

    override val hasReference: Boolean get() = formAnalyzer.hasReference
}

/**
 * Ayak bileginin normalize koordinattaki dikey konumu.
 *
 * Iki ayak bileginin ortasi alinir; yalnizca biri guvenilirse o kullanilir
 * ([midNormalized] ile ayni kural). Yan goruste uzaktaki ayak bilegi tanim geregi
 * kismen kapali, ikisini birden sart kosmak olcumu gereksiz yere dusururdu.
 */
private fun PoseFrame.ankleY(basis: NormalizationBasis): Float? =
    midNormalized(LEFT_ANKLE, RIGHT_ANKLE, basis)?.y
