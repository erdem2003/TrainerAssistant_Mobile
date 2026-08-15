package com.bitirmeprojesi.trainerasistant.core.pose

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Tekrar boyunca form gozlemi biriktirir, tekrar bitince degerlendirir.
 *
 * NEDEN DEGERLENDIRME TEKRAR SONUNDA:
 * Kare basina karar vermek yanlis alarm uretir — inisin ortasinda dirsek acisi
 * dogal olarak "yetersiz derinlik" esiginin ustundedir, cunku kisi henuz iniyor.
 * Bir tekrarin yeterince derin olup olmadigi ancak tekrar bittiginde bilinir.
 *
 * Ayni sey sarkma icin gecerli DEGIL: `HIP_SAG` bir emniyet hatasi ve tekrarin
 * ortasinda olusur. Yine de tekrar sonunda raporlaniyor cunku ADIM 18'in kurali
 * "tekrar basina en fazla bir cue" — kare basina uyarmak kullaniciyi bogardi.
 * Tekrar icindeki EN KOTU sapma saklaniyor, sonunda o degerlendiriliyor.
 *
 * NE OLCMUYOR: bu sinif esik uygulamaz, sadece gozlemi tasir ve kurali isletir.
 * Hangi geri bildirimin ne zaman SESLENDIRILECEGI ADIM 18'in isi (oncelik,
 * cooldown, tekrar basina tek cue).
 *
 * THREAD: Durum tutar, senkronize DEGILDIR. Tek thread'den cagrilmalidir.
 */
class FormAnalyzer(
    private val config: FormConfig = FormConfig.PUSH_UP,
    private val reference: RollingReference = RollingReference(),
) {

    private var minElbow = Float.MAX_VALUE
    private var maxElbow = -Float.MAX_VALUE

    /** Tekrar icindeki en buyuk POZITIF kalca sapmasi (sarkma yonu). */
    private var worstSag: Float? = null

    /** Tekrar icindeki en buyuk NEGATIF sapma (pike yonu). */
    private var worstPike: Float? = null

    /** Tepedeyken olculen kalca sapmasi — notr referansi bundan besleniyor. */
    private var topHipOffset: Float? = null

    private var sawFrames = false

    /** Kisisel referans hazir mi? Ilk tekrarda form yorumu yapilmaz. */
    val hasReference: Boolean get() = reference.hasReference

    val elbowTopReference: Float? get() = reference.elbowTop
    val elbowBottomReference: Float? get() = reference.elbowBottom

    /**
     * Her karede cagrilir.
     *
     * @param repState FSM'in o andaki durumu. Notr kalca yalnizca [RepState.TOP]'ta
     *   olculuyor: hareketin ortasinda kalca zaten dogal olarak sapiyor, oradan
     *   alinan bir "notr" degeri anlamsiz olurdu.
     */
    fun observe(features: PushUpFeatures, repState: RepState) {
        val elbow = features.elbowAngle ?: return
        sawFrames = true

        minElbow = min(minElbow, elbow)
        maxElbow = max(maxElbow, elbow)

        val hipOffset = features.hipVerticalOffset ?: return

        if (repState == RepState.TOP) {
            topHipOffset = hipOffset
            return
        }

        // Sapma yonlere gore ayri tutuluyor: bir tekrarda hem sarkip hem pike
        // yapmak mumkun (ornegin yorulunca kalca once yukari kacip sonra cokuyor).
        // Mutlak deger alsaydik ikisini ayirt edemezdik.
        val neutral = reference.neutralHipOffset ?: 0f
        val deviation = hipOffset - neutral
        if (deviation > 0f) {
            worstSag = max(worstSag ?: 0f, deviation)
        } else {
            worstPike = min(worstPike ?: 0f, deviation)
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

        // Referansa DAYANMAYAN kural: mutlak esik, ilk tekrarda da calisir.
        if (summary.eccentricSeconds > 0f && summary.eccentricSeconds < config.minEccentricSeconds) {
            findings += FormFinding(
                error = FormError.TOO_FAST,
                magnitude = config.minEccentricSeconds - summary.eccentricSeconds,
            )
        }

        if (hasReference) {
            evaluateDepth(findings)
            evaluateLockout(findings)
            evaluateHip(findings)
        }

        // Referans, DEGERLENDIRMEDEN SONRA guncelleniyor. Once guncellersek tekrar
        // kendi kendini referans alir ve her tekrar "kusursuz" gorunur.
        reference.addRep(
            topAngle = maxElbow,
            bottomAngle = minElbow,
            neutralHip = topHipOffset,
        )

        resetRep()
        return findings.sortedBy { it.error.priority }
    }

    fun reset() {
        reference.reset()
        resetRep()
    }

    // -----------------------------------------------------------------------

    private fun evaluateDepth(findings: MutableList<FormFinding>) {
        val bottomRef = reference.elbowBottom ?: return
        val limit = bottomRef * config.insufficientDepthFactor
        if (minElbow > limit) {
            findings += FormFinding(FormError.INSUFFICIENT_DEPTH, minElbow - limit)
        }
    }

    private fun evaluateLockout(findings: MutableList<FormFinding>) {
        val topRef = reference.elbowTop ?: return
        val limit = topRef * config.partialLockoutFactor
        if (maxElbow < limit) {
            findings += FormFinding(FormError.PARTIAL_LOCKOUT, limit - maxElbow)
        }
    }

    /**
     * Sarkma ve pike.
     *
     * Notr referansi yoksa kural CALISMAZ: hicbir kisinin govdesi geometrik olarak
     * tam duz degildir ve kamera acisinin kucuk sapmasi sistematik bir kayma
     * yaratir. Sifirdan olcmek, dogal duruşu hata sayardi (spec'in `neutral_hip_offset`
     * notu).
     */
    private fun evaluateHip(findings: MutableList<FormFinding>) {
        if (reference.neutralHipOffset == null) return

        worstSag?.let { sag ->
            if (sag > config.hipOffsetTolerance) {
                findings += FormFinding(FormError.HIP_SAG, sag - config.hipOffsetTolerance)
            }
        }
        worstPike?.let { pike ->
            if (abs(pike) > config.hipOffsetTolerance) {
                findings += FormFinding(FormError.HIP_PIKE, abs(pike) - config.hipOffsetTolerance)
            }
        }
    }

    private fun resetRep() {
        minElbow = Float.MAX_VALUE
        maxElbow = -Float.MAX_VALUE
        worstSag = null
        worstPike = null
        topHipOffset = null
        sawFrames = false
    }
}
