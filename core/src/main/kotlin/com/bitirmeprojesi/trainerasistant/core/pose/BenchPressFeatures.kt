package com.bitirmeprojesi.trainerasistant.core.pose

import kotlin.math.max
import kotlin.math.min

/**
 * Bench press'in feature cikarimi + form yorumu, tek [ExerciseAnalyzer] arkasinda.
 *
 * NEDEN [PushUpFeatureExtractor] YENIDEN KULLANILIYOR:
 * Geometri neredeyse OZDES — sirt ustu yatis, govde yataya yakin, dirsek acisi
 * hareketi tasiyor. Ikinci bir feature cikarici yazmak ayni matematigi iki yerde
 * tutmak olurdu; `PushUpFeatures`'in kendisi zaten egzersizden bagimsiz bir
 * geometri hesaplıyor (spec'i push-up'a REFERANS VERSE de).
 *
 * FORM YORUMU KUCUK BILINCLI: `INSUFFICIENT_DEPTH` (bar gogse tam inmedi),
 * `PARTIAL_LOCKOUT` (tepede kollar tam acilmadi) ve `TOO_FAST` — ucu de MUTLAK/
 * kalibrasyona-goreli esiklerle calisan, push-up'ta zaten kanitlanmis kurallar.
 * `HIP_SAG`/`HIP_PIKE` BILEREK YOK: kalca bench'e sabit, sarkma/pike fiziksel
 * olarak anlamli degil — push-up'in `FormAnalyzer`'ini oldugu gibi almak yanlis
 * pozitif riski tasirdi.
 */
class BenchPressAnalyzer(
    formConfig: FormConfig = FormConfig.BENCH_PRESS,
) : ExerciseAnalyzer {

    private val extractor = PushUpFeatureExtractor()
    private val formAnalyzer = BenchPressFormAnalyzer(formConfig)

    private var last: PushUpFeatures = PushUpFeatures.EMPTY

    override fun extract(frame: PoseFrame): ExerciseFeatures {
        last = extractor.extract(frame)
        return last
    }

    override fun observe(repState: RepState) = formAnalyzer.observe(last, repState)

    override fun onRepEnd(summary: RepSummary): List<FormFinding> =
        formAnalyzer.onRepEnd(summary)

    override fun reset() {
        extractor.reset()
        formAnalyzer.reset()
        last = PushUpFeatures.EMPTY
    }

    override val hasReference: Boolean get() = formAnalyzer.hasReference
}

/**
 * Bench press icin form gozlemi — [FormAnalyzer]'in kucultulmus surumu.
 *
 * `HIP_SAG`/`HIP_PIKE` gozlenmiyor (gerekce [BenchPressAnalyzer] KDoc'unda);
 * geri kalani (`INSUFFICIENT_DEPTH`, `PARTIAL_LOCKOUT`, `TOO_FAST`) push-up'in
 * `FormAnalyzer`'iyla AYNI mantik, ayni [RollingReference] mekanizmasi.
 */
class BenchPressFormAnalyzer(
    private val config: FormConfig = FormConfig.BENCH_PRESS,
    private val reference: RollingReference = RollingReference(),
) {
    private var minElbow = Float.MAX_VALUE
    private var maxElbow = -Float.MAX_VALUE
    private var sawFrames = false

    val hasReference: Boolean get() = reference.hasReference

    fun observe(features: PushUpFeatures, repState: RepState) {
        val elbow = features.elbowAngle ?: return
        sawFrames = true
        minElbow = min(minElbow, elbow)
        maxElbow = max(maxElbow, elbow)
    }

    fun onRepEnd(summary: RepSummary): List<FormFinding> {
        if (!sawFrames) {
            resetRep()
            return emptyList()
        }

        val findings = mutableListOf<FormFinding>()

        if (summary.eccentricSeconds > 0f && summary.eccentricSeconds < config.minEccentricSeconds) {
            findings += FormFinding(
                error = FormError.TOO_FAST,
                magnitude = config.minEccentricSeconds - summary.eccentricSeconds,
            )
        }

        if (hasReference) {
            reference.elbowBottom?.let { bottomRef ->
                val limit = bottomRef * config.insufficientDepthFactor
                if (minElbow > limit) {
                    findings += FormFinding(FormError.INSUFFICIENT_DEPTH, minElbow - limit)
                }
            }
            reference.elbowTop?.let { topRef ->
                val limit = topRef * config.partialLockoutFactor
                if (maxElbow < limit) {
                    findings += FormFinding(FormError.PARTIAL_LOCKOUT, limit - maxElbow)
                }
            }
        }

        reference.addRep(topAngle = maxElbow, bottomAngle = minElbow, neutralHip = null)
        resetRep()
        return findings.sortedBy { it.error.priority }
    }

    fun reset() {
        reference.reset()
        resetRep()
    }

    private fun resetRep() {
        minElbow = Float.MAX_VALUE
        maxElbow = -Float.MAX_VALUE
        sawFrames = false
    }
}
