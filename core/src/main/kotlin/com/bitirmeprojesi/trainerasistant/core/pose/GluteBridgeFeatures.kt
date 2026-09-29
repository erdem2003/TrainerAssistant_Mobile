package com.bitirmeprojesi.trainerasistant.core.pose

import com.bitirmeprojesi.trainerasistant.core.ml.hipAngleByChoice

/**
 * Glute bridge (kalça köprüsü) feature'ları.
 *
 * TEK DOĞRULUK KAYNAĞI: `docs/computer-vision/glutebridge.md`.
 *
 * ★ FAZ SİNYALİ TERS ÇEVRİLMİŞ KALÇA AÇISI ★ Motorun sözleşmesi: p=1 hareketin
 * BAŞLANGICI, tekrar sinyalin DÜŞMESİYLE başlar (`exercise-spec` §2). Köprüde
 * başlangıç kalça YERDEyken (omuz-kalça-diz ~120°), tepe kalça yukarıdayken
 * (~175°) — ham açı tekrar boyunca ARTIYOR. Bu yüzden sinyal kalça BÜKÜLMESİ:
 * `180 − kalça açısı` (yerde ~60, tepede ~5). Motor değişmeden aynı FSM çalışır.
 */
data class GluteBridgeFeatures(
    override val torsoLength: Float? = null,

    /** Omuz-kalça-diz açısı, derece. Tepede ~175 (kalça tam açık). */
    val hipAngle: Float? = null,

    /** Diz açısı — kurulum kapısı: ayaklar yerde, dizler bükülü (hareket boyunca sabit). */
    val kneeAngle: Float? = null,

    override val side: SideChoice? = null,
) : ExerciseFeatures {

    override val phaseSignalRaw: Float? get() = hipAngle?.let { 180f - it }

    companion object {
        val EMPTY = GluteBridgeFeatures()
    }
}

/**
 * Glute bridge feature çıkarıcı. FORM YORUMU v1: yalnız `TOO_FAST` (inişi
 * kontrollü yap). "Tepede kalçayı tam açmama" (`INCOMPLETE_EXTENSION`) aday —
 * kişisel tepe açısı gerçek kayıtla ölçülünce eklenecek.
 *
 * TARAF SEÇİMİ DİZ ZİNCİRİNDEN: sırtüstü yatarken kollar yerde, dirsek zinciri
 * hareketi taşımıyor.
 */
class GluteBridgeFeatureExtractor(
    private val formAnalyzer: TempoOnlyFormAnalyzer = TempoOnlyFormAnalyzer(FormConfig.GLUTE_BRIDGE),
) : ExerciseAnalyzer {

    private val sideSelector = SideSelector()
    private var last: GluteBridgeFeatures = GluteBridgeFeatures.EMPTY

    override fun extract(frame: PoseFrame): ExerciseFeatures {
        val basis = frame.normalizationBasis() ?: run {
            last = GluteBridgeFeatures.EMPTY
            return last
        }
        val side = sideSelector.select(
            leftConfidence = frame.kneeConfidence(BodySide.LEFT),
            rightConfidence = frame.kneeConfidence(BodySide.RIGHT),
        )
        last = GluteBridgeFeatures(
            torsoLength = basis.torsoLength,
            hipAngle = side?.let { frame.hipAngleByChoice(it) },
            kneeAngle = side?.let { frame.kneeAngle(it) },
            side = side,
        )
        return last
    }

    override fun observe(repState: RepState) = Unit

    override fun onRepEnd(summary: RepSummary): List<FormFinding> = formAnalyzer.onRepEnd(summary)

    override fun reset() {
        sideSelector.reset()
        last = GluteBridgeFeatures.EMPTY
    }

    override val hasReference: Boolean get() = false
}
