package com.bitirmeprojesi.trainerasistant.core.pose

/**
 * Lunge (öne hamle) feature'ları.
 *
 * TEK DOĞRULUK KAYNAĞI: `docs/computer-vision/lunge.md`.
 *
 * FAZ SİNYALİ İKİ DİZİN MİNİMUMU (`lunge.md` phase_signal): ayakta ~175°, altta
 * ~90°. Bacaklar sırayla öne gidiyor; yan kamerada yakın bacak bir tekrarda önde,
 * birinde arkada. İki diz de dipte ~90°'ye yaklaştığı için minimum hangi bacağın
 * önde olduğundan bağımsız. Güvensiz diz (`inFrameLikelihood < 0.5`) `null` gelir
 * ve dışarıda kalır; ikisi de güvensizse sinyal `null` (CLAUDE.md §2).
 *
 * ★ KURULUM KAPISI SPEC'TEN BİLİNÇLİ SAPIYOR ★ `lunge.md` IN_POSITION'ı diz
 * açısına bağlıyor; ama diz açısı faz sinyalinin kendisi, tekrarın dibinde
 * 150°'nin altına iner ve kapıyı kapatır — pull-up'ı geri aldıran hatanın aynısı.
 * Squat'taki gibi gövde eğimi (dik gövde, hareket boyunca sabit) kullanılıyor.
 */
data class LungeFeatures(
    override val torsoLength: Float? = null,

    /** Derece [0, 180]. Faz sinyali. */
    val kneeAngle: Float? = null,

    /** Gövdenin yatayla açısı [0, 90] — kurulum kapısı (dik gövde, squat gibi). */
    val torsoInclination: Float? = null,

    /** Gövdenin dikeyle açısı — öne eğilme (ileride `EXCESSIVE_FORWARD_LEAN`). */
    val torsoAngleVertical: Float? = null,

    override val side: SideChoice? = null,
) : ExerciseFeatures {

    override val phaseSignalRaw: Float? get() = kneeAngle

    companion object {
        val EMPTY = LungeFeatures()
    }
}

/**
 * Lunge feature çıkarıcı.
 *
 * FORM YORUMU v1'DE YALNIZ `TOO_FAST` (deadlift'in izlediği yol): öne eğilme ve
 * diz-ayak ucu hizası gerçek kayıtla ölçülmeden eşik yazılmadı. Squat'ın
 * analizcisi BİLİNÇLİ OLARAK kullanılmadı: `HEEL_LIFT` lunge'da arka ayakta
 * DOĞAL (topuk zaten kalkık), squat kuralı her tekrarda yanlış uyarırdı.
 */
class LungeFeatureExtractor(
    private val formAnalyzer: TempoOnlyFormAnalyzer = TempoOnlyFormAnalyzer(FormConfig.LUNGE),
) : ExerciseAnalyzer {

    private val sideSelector = SideSelector()
    private var last: LungeFeatures = LungeFeatures.EMPTY

    override fun extract(frame: PoseFrame): ExerciseFeatures {
        val basis = frame.normalizationBasis() ?: run {
            last = LungeFeatures.EMPTY
            return last
        }
        val side = sideSelector.select(
            leftConfidence = frame.kneeConfidence(BodySide.LEFT),
            rightConfidence = frame.kneeConfidence(BodySide.RIGHT),
        )
        val knees = listOfNotNull(frame.kneeAngle(BodySide.LEFT), frame.kneeAngle(BodySide.RIGHT))
        last = LungeFeatures(
            torsoLength = basis.torsoLength,
            kneeAngle = knees.minOrNull(),
            torsoInclination = frame.torsoInclination(basis),
            torsoAngleVertical = frame.torsoAngleVertical(basis),
            side = side,
        )
        return last
    }

    override fun observe(repState: RepState) = Unit

    override fun onRepEnd(summary: RepSummary): List<FormFinding> = formAnalyzer.onRepEnd(summary)

    override fun reset() {
        sideSelector.reset()
        last = LungeFeatures.EMPTY
    }

    override val hasReference: Boolean get() = false
}

/**
 * Yalnız tempo kuralı ([FormError.TOO_FAST]) — kalibre edilmiş form kuralları
 * gelmeden önce yeni egzersizlerin ortak v1 analizcisi.
 */
class TempoOnlyFormAnalyzer(private val config: FormConfig) {
    fun onRepEnd(summary: RepSummary): List<FormFinding> {
        if (summary.eccentricSeconds <= 0f || summary.eccentricSeconds >= config.minEccentricSeconds) {
            return emptyList()
        }
        return listOf(FormFinding(error = FormError.TOO_FAST, magnitude = config.minEccentricSeconds - summary.eccentricSeconds))
    }
}
