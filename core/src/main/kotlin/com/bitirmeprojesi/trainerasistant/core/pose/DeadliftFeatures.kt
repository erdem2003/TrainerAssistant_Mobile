package com.bitirmeprojesi.trainerasistant.core.pose

import com.bitirmeprojesi.trainerasistant.core.ml.hipAngleByChoice

/**
 * Bir frame'den cikarilan deadlift feature'lari.
 *
 * TEK DOGRULUK KAYNAGI: `docs/computer-vision/deadlift.md` `features` bolumu.
 */
data class DeadliftFeatures(
    override val torsoLength: Float? = null,

    /**
     * Derece [0, 180]. Deadlift'in FAZ SINYALI — kalca-diz-omuz degil, omuz-kalca-diz
     * (bkz. `hipAngleByChoice`). Ayakta ~170, egilmede ~70-90.
     */
    val hipAngle: Float? = null,

    /**
     * Diz acisi. Squat'in AKSINE deadlift boyunca nispeten SABIT — kurulum kapisinin
     * girdisi bu yuzden bu (torso_inclination degil, squat'takinin tersine).
     */
    val kneeAngle: Float? = null,

    /** Govdenin dikeyle acisi — one egilme derecesi. */
    val torsoAngleVertical: Float? = null,

    override val side: SideChoice? = null,
) : ExerciseFeatures {

    override val phaseSignalRaw: Float? get() = hipAngle

    companion object {
        val EMPTY = DeadliftFeatures()
    }
}

/**
 * Deadlift feature'larini cikarir.
 *
 * FORM YORUMU KUCUK BILINCLI: yalnizca `TOO_FAST`. Deadlift'in gercek form
 * riskleri (bel yuvarlanmasi, bar govdeden uzaklasmasi) `docs/computer-vision/
 * deadlift.md` `ml_candidates`/`open_questions` altinda duruyor — gercek kayitla
 * olculmeden eklenmedi (squat modelinin dustugu tuzaga tekrar dusmemek icin).
 *
 * TARAF SECIMI DIZ ZINCIRINDEN (squat/mekikle ayni): deadlift'te kollar sadece
 * bari tutuyor, dirsek zinciri hareketi tasimiyor.
 */
class DeadliftFeatureExtractor(
    private val formAnalyzer: DeadliftFormAnalyzer = DeadliftFormAnalyzer(),
) : ExerciseAnalyzer {

    private val sideSelector = SideSelector()
    private var last: DeadliftFeatures = DeadliftFeatures.EMPTY

    override fun extract(frame: PoseFrame): ExerciseFeatures {
        val basis = frame.normalizationBasis() ?: run {
            last = DeadliftFeatures.EMPTY
            return last
        }

        val side = sideSelector.select(
            leftConfidence = frame.kneeConfidence(BodySide.LEFT),
            rightConfidence = frame.kneeConfidence(BodySide.RIGHT),
        )

        last = DeadliftFeatures(
            torsoLength = basis.torsoLength,
            hipAngle = side?.let { frame.hipAngleByChoice(it) },
            kneeAngle = side?.let { frame.kneeAngle(it) },
            torsoAngleVertical = frame.torsoAngleVertical(basis),
            side = side,
        )
        return last
    }

    override fun observe(repState: RepState) = formAnalyzer.observe(repState)

    override fun onRepEnd(summary: RepSummary): List<FormFinding> =
        formAnalyzer.onRepEnd(summary)

    override fun reset() {
        sideSelector.reset()
        formAnalyzer.reset()
        last = DeadliftFeatures.EMPTY
    }

    override val hasReference: Boolean get() = formAnalyzer.hasReference
}

/**
 * Deadlift icin form gozlemi — v1'de tek kural: [FormError.TOO_FAST].
 * Gerekce [DeadliftFeatureExtractor] KDoc'unda.
 */
class DeadliftFormAnalyzer(private val config: FormConfig = FormConfig.DEADLIFT) {

    val hasReference: Boolean get() = false

    fun observe(repState: RepState) = Unit

    fun onRepEnd(summary: RepSummary): List<FormFinding> {
        if (summary.eccentricSeconds <= 0f || summary.eccentricSeconds >= config.minEccentricSeconds) {
            return emptyList()
        }
        return listOf(
            FormFinding(
                error = FormError.TOO_FAST,
                magnitude = config.minEccentricSeconds - summary.eccentricSeconds,
            ),
        )
    }

    fun reset() = Unit
}
