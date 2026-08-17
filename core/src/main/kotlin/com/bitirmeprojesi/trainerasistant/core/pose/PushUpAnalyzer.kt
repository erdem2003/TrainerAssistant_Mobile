package com.bitirmeprojesi.trainerasistant.core.pose

/**
 * Push-up'in feature cikarimi + form yorumu, tek [ExerciseAnalyzer] arkasinda.
 *
 * NEDEN SARMALAYICI, NEDEN [FormAnalyzer]'IN KENDISI DEGIL:
 * [FormAnalyzer] somut [PushUpFeatures] tipiyle calisiyor ve oyle kalmali — kurallari
 * `elbowAngle` ve `hipVerticalOffset` gibi push-up'a ozel alanlara dayaniyor, bunlari
 * ortak arayuze cikarmak arayuzu "tum egzersizlerin alanlarinin birlesimi" haline
 * getirirdi. Sarmalayici somut tipi ICERIDE tutuyor: [extract] sonucu alanda saklaniyor,
 * [observe] onu okuyor, disari yalnizca [ExerciseFeatures] cikiyor. Boylece cagiran
 * tarafta tip donusumu (cast) hic olmuyor.
 */
class PushUpAnalyzer(
    formConfig: FormConfig = FormConfig.PUSH_UP,
) : ExerciseAnalyzer {

    private val extractor = PushUpFeatureExtractor()
    private val formAnalyzer = FormAnalyzer(formConfig)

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
