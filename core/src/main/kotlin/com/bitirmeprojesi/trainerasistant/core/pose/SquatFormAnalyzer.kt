package com.bitirmeprojesi.trainerasistant.core.pose

import kotlin.math.max
import kotlin.math.min

/**
 * Squat icin form gozlemi ve degerlendirmesi.
 *
 * ★ UCUNCU ANALIZOR, UCUNCU KEZ AYNI ISKELET ★
 * `FormAnalyzer` (sinav) ve [SitUpFormAnalyzer] ile ayni akis: tekrar boyunca uc
 * degerleri biriktir, tekrar bitince degerlendir, referansi SONRA guncelle.
 * Paylasilan sey yine [RollingReference] — kisisel referans mekanizmasi gercekten
 * genel ve ucuncu egzersizde de degistirilmeden kullanildi.
 *
 * ★ NEDEN YINE AYRI SINIF ★
 * Olculen seyler farkli: sinav dirsek acisi + kalca sapmasi, mekik kalca acisi +
 * ayak bilegi, squat diz acisi + kalca/diz mesafesi + topuk + govde acisi. Tek
 * sinifta birlestirmek her olcum icin "hangi egzersizdeyiz" dallanmasi demekti.
 *
 * ★ UYGULANMAYAN IKI HATA ★
 * `squat.md` yedi hata tanimliyor; `KNEE_VALGUS` ve `ASYMMETRY` uygulanmadi
 * cunku ikisi de `view_required: FRONT` tasiyor, egzersizin kendisi ise
 * `required_view: SIDE`. Motorda hata basina gorus kapisi YOK — `FormError`'da
 * boyle bir alan bulunmuyor. Yan gorusten olculemeyen bir kurali yazmak, hicbir
 * zaman tetiklenmeyecek (ya da yanlis tetiklenecek) kod uretirdi.
 *
 * THREAD: Durum tutar, senkronize DEGILDIR. Tek thread'den cagrilmalidir.
 */
class SquatFormAnalyzer(
    private val config: FormConfig = FormConfig.SQUAT,
    private val reference: RollingReference = RollingReference(),
) {

    private var minKneeAngle = Float.MAX_VALUE
    private var maxKneeAngle = -Float.MAX_VALUE

    /** Tekrar icindeki EN DERIN nokta — `hip_above_knee`'nin minimumu. */
    private var deepestHipAboveKnee: Float? = null

    /** Tekrar icindeki en buyuk one egilme (derece). */
    private var worstLean: Float? = null

    /** Tekrar icindeki en buyuk topuk YUKSELMESI. */
    private var worstHeelLift: Float? = null

    /** Ayakta olculen govde acisi — notr referansi. */
    private var standingTorsoAngle: Float? = null

    /** Ayakta olculen topuk konumu — notr referansi. */
    private var standingHeelY: Float? = null

    private var sawFrames = false

    val hasReference: Boolean get() = reference.hasReference

    /**
     * Her karede cagrilir.
     *
     * @param repState Notr degerler yalnizca [RepState.TOP]'ta olculuyor.
     *   Squat'ta TOP = AYAKTA DURUS (faz sinyalinin tepesi, diz acisi en buyuk).
     *   Hareketin ortasinda govde zaten dogal olarak one egiliyor ve topuk
     *   yukleniyor; oradan alinan bir "notr" degeri anlamsiz olurdu.
     */
    fun observe(features: SquatFeatures, repState: RepState) {
        val knee = features.kneeAngle ?: return
        sawFrames = true

        minKneeAngle = min(minKneeAngle, knee)
        maxKneeAngle = max(maxKneeAngle, knee)

        if (repState == RepState.TOP) {
            features.torsoAngleVertical?.let { standingTorsoAngle = it }
            features.heelY?.let { standingHeelY = it }
            return
        }

        // En derin nokta: `hip_above_knee` ne kadar KUCUKSE o kadar derin
        // (pozitif = kalca dizin ustunde).
        features.hipAboveKnee?.let { value ->
            deepestHipAboveKnee = min(deepestHipAboveKnee ?: Float.MAX_VALUE, value)
        }

        // One egilme: notr govde acisindan SAPMA. Sifirdan olcmek herkesi
        // "one egiliyor" sayardi — squat'ta govde dogal olarak biraz egilir.
        val neutralTorso = standingTorsoAngle
        if (neutralTorso != null) {
            features.torsoAngleVertical?.let { angle ->
                val lean = angle - neutralTorso
                if (lean > 0f) worstLean = max(worstLean ?: 0f, lean)
            }
        }

        // Topuk kalkmasi: normalize koordinatta eksen ASAGI dogru buyudugu icin
        // "kalkma" = notr degerden KUCUK olmak.
        val neutralHeel = standingHeelY
        if (neutralHeel != null) {
            features.heelY?.let { y ->
                val lift = neutralHeel - y
                if (lift > 0f) worstHeelLift = max(worstHeelLift ?: 0f, lift)
            }
        }
    }

    /**
     * Tekrar bitti: referansi guncelle ve hatalari dondur.
     *
     * @return Onceliğe gore sirali bulgular. Ilk tekrarda ([hasReference] false)
     *   yalnizca referans gerektirmeyen kurallar calisir.
     */
    fun onRepEnd(summary: RepSummary): List<FormFinding> {
        if (!sawFrames) {
            resetRep()
            return emptyList()
        }

        val findings = mutableListOf<FormFinding>()

        // --- Referansa DAYANMAYAN kurallar: ilk tekrarda da calisir ---

        if (summary.eccentricSeconds > 0f &&
            summary.eccentricSeconds < config.minEccentricSeconds
        ) {
            findings += FormFinding(
                error = FormError.TOO_FAST,
                magnitude = config.minEccentricSeconds - summary.eccentricSeconds,
            )
        }

        // Topuk esigi MUTLAK (spec: 0.06) ama notr referansi yine de gerekli —
        // sapma ondan olculuyor. Notr yoksa kural calismaz.
        worstHeelLift?.let { lift ->
            if (lift > config.heelLiftTolerance) {
                findings += FormFinding(FormError.HEEL_LIFT, lift - config.heelLiftTolerance)
            }
        }

        // One egilme de notr govde acisina gore; esik mutlak (45 derece sapma).
        worstLean?.let { lean ->
            if (lean > config.forwardLeanTolerance) {
                findings += FormFinding(
                    FormError.EXCESSIVE_FORWARD_LEAN,
                    lean - config.forwardLeanTolerance,
                )
            }
        }

        if (hasReference) {
            evaluateDepth(findings)
            evaluateExtension(findings)
        }

        // Referans DEGERLENDIRMEDEN SONRA guncelleniyor. Once guncellersek tekrar
        // kendi kendini referans alir ve her tekrar "kusursuz" gorunur.
        reference.addRep(
            topAngle = maxKneeAngle,
            bottomAngle = minKneeAngle,
            neutralHip = deepestHipAboveKnee,
        )

        resetRep()
        return findings.sortedBy { it.error.priority }
    }

    fun reset() {
        reference.reset()
        resetRep()
    }

    // -----------------------------------------------------------------------

    /**
     * Yeterince inildi mi.
     *
     * ★ CARPAN DEGIL TOPLAMA ★
     * Push-up ve mekikte esik `referans * faktor` seklindeydi cunku olculen sey
     * bir ACI ve her zaman pozitif. Burada olculen sey bir MESAFE ve isaret
     * degistiriyor: kalca dizin altina inince `hip_above_knee` negatif oluyor.
     * Negatif bir referansi 1.15 ile carpmak onu daha da KUCULTUR — yani "daha
     * derin" sayardi ve kural tersine calisirdi. Spec de bu yuzden `offset`
     * veriyor, `factor` degil.
     */
    private fun evaluateDepth(findings: MutableList<FormFinding>) {
        val bottomRef = reference.neutralHipOffset ?: return
        val deepest = deepestHipAboveKnee ?: return
        val limit = bottomRef + config.insufficientDepthOffset
        if (deepest > limit) {
            findings += FormFinding(FormError.INSUFFICIENT_DEPTH, deepest - limit)
        }
    }

    /** Tepede tam ayaga kalkildi mi — diz acisi kendi tepesine dondu mu. */
    private fun evaluateExtension(findings: MutableList<FormFinding>) {
        val topRef = reference.elbowTop ?: return
        val limit = topRef * config.incompleteExtensionFactor
        if (maxKneeAngle < limit) {
            findings += FormFinding(FormError.INCOMPLETE_EXTENSION, limit - maxKneeAngle)
        }
    }

    private fun resetRep() {
        minKneeAngle = Float.MAX_VALUE
        maxKneeAngle = -Float.MAX_VALUE
        deepestHipAboveKnee = null
        worstLean = null
        worstHeelLift = null
        standingTorsoAngle = null
        standingHeelY = null
        sawFrames = false
    }
}
