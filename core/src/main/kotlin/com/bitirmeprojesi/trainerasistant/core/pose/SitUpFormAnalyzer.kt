package com.bitirmeprojesi.trainerasistant.core.pose

import kotlin.math.max
import kotlin.math.min

/**
 * Mekik icin form gozlemi ve degerlendirmesi.
 *
 * ★ NEDEN AYRI SINIF, `FormAnalyzer`'A PARAMETRE DEGIL ★
 * Iki analizorun ISKELETI ayni (tekrar boyunca uc degerleri biriktir, tekrar
 * sonunda degerlendir, referansi guncelle) ama OLCTUKLERI seyler farkli:
 * sinav dirsek acisi + kalca dikey sapmasi, mekik kalca acisi + ayak bilegi
 * konumu. Tek sinifta birlestirmek, her olcum icin "hangi egzersizdeyiz"
 * dallanmasi demekti — `PushUpFeatures`/`SitUpFeatures` ayrimini bir `when`
 * icinde yeniden kurmak.
 *
 * PAYLASILAN SEY [RollingReference]: kisisel referans mekanizmasi gercekten
 * genel ve iki taraf da onu oldugu gibi kullaniyor.
 *
 * ★ SINAVLA BIREBIR ESLESEN IKI KURAL ★
 * `INSUFFICIENT_FLEXION` ile `INSUFFICIENT_DEPTH`, `INCOMPLETE_RETURN` ile
 * `PARTIAL_LOCKOUT` ayni matematige sahip: faz sinyalinin dip/tepe ucu, kisinin
 * kendi referansinin bir kati ile karsilastiriliyor. Yalnizca hangi ucun "iyi"
 * oldugu ters — mekikte faz sinyali AZALARAK zirveye gidiyor.
 *
 * THREAD: Durum tutar, senkronize DEGILDIR. Tek thread'den cagrilmalidir.
 */
class SitUpFormAnalyzer(
    private val config: FormConfig = FormConfig.SIT_UP,
    private val reference: RollingReference = RollingReference(),
) {

    private var minHipAngle = Float.MAX_VALUE
    private var maxHipAngle = -Float.MAX_VALUE

    /** Tekrar icindeki en buyuk YUKARI ayak bilegi sapmasi. */
    private var worstFeetLift: Float? = null

    /** Baslangic pozisyonunda olculen ayak bilegi konumu — notr referansi. */
    private var restAnkleY: Float? = null

    private var sawFrames = false

    val hasReference: Boolean get() = reference.hasReference

    /**
     * Her karede cagrilir.
     *
     * @param repState Notr ayak bilegi yalnizca [RepState.TOP]'ta olculuyor.
     *   Mekikte TOP = SIRTUSTU YATIS (faz sinyalinin tepesi, kalca acisi en
     *   buyuk). Hareketin ortasinda ayak bilegi zaten dogal olarak oynuyor;
     *   oradan alinan bir "notr" degeri anlamsiz olurdu.
     */
    fun observe(features: SitUpFeatures, repState: RepState) {
        val hipAngle = features.hipAngle ?: return
        sawFrames = true

        minHipAngle = min(minHipAngle, hipAngle)
        maxHipAngle = max(maxHipAngle, hipAngle)

        val ankleY = features.ankleY ?: return

        if (repState == RepState.TOP) {
            restAnkleY = ankleY
            return
        }

        // ★ YALNIZCA YUKARI SAPMA OLCULUYOR ★
        // Ayak bileginin asagi gitmesi diye bir hata yok — zemin var. Tek yonlu
        // olcum, sinavdaki sarkma/pike ayriminin aksine.
        //
        // Normalize koordinatta EKSEN YUKARI DOGRU AZALIYOR (goruntu koordinati),
        // bu yuzden "kalkma" = notr degerden KUCUK olmak.
        val neutral = reference.neutralHipOffset ?: return
        val lift = neutral - ankleY
        if (lift > 0f) {
            worstFeetLift = max(worstFeetLift ?: 0f, lift)
        }
    }

    /**
     * Tekrar bitti: referansi guncelle ve hatalari dondur.
     *
     * ★ `NECK_PULL` UYGULANMADI ★
     * `situp.md` besinci bir hata tanimliyor (eller ensede boynu cekme) ama
     * girdisi olan `wrist_ear_distance` ML Kit'te OLCULEMIYOR: mekikte eller
     * ensede ve bilek govdenin arkasinda kaliyor, `inFrameLikelihood` neredeyse
     * her karede 0.5'in altinda. Projenin kurali geregi (CLAUDE.md §2) o feature
     * `null` donerdi ve kural hicbir zaman tetiklenmezdi. Hicbir zaman
     * calismayacak bir kuralı yazmak, calisiyormus izlenimi verirdi.
     */
    fun onRepEnd(summary: RepSummary): List<FormFinding> {
        if (!sawFrames) {
            resetRep()
            return emptyList()
        }

        val findings = mutableListOf<FormFinding>()

        // Referansa DAYANMAYAN kural: mutlak esik, ilk tekrarda da calisir.
        //
        // KONSANTRIK olculuyor, sinavdaki gibi eksantrik degil: mekikte kontrol
        // kaybi govdeyi YUKARI savurmakla oluyor.
        if (summary.concentricSeconds > 0f &&
            summary.concentricSeconds < config.minConcentricSeconds
        ) {
            findings += FormFinding(
                error = FormError.TOO_FAST,
                magnitude = config.minConcentricSeconds - summary.concentricSeconds,
            )
        }

        if (hasReference) {
            evaluateFlexion(findings)
            evaluateReturn(findings)
            evaluateFeet(findings)
        }

        // Referans DEGERLENDIRMEDEN SONRA guncelleniyor. Once guncellersek tekrar
        // kendi kendini referans alir ve her tekrar "kusursuz" gorunur.
        reference.addRep(
            topAngle = maxHipAngle,
            bottomAngle = minHipAngle,
            neutralHip = restAnkleY,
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
     * Govde yeterince kalkti mi.
     *
     * Kisinin kendi dibi (`hip_angle` minimumu) referans. Bu degerin
     * [FormConfig.insufficientDepthFactor] katindan BUYUK kalmak, yeterince
     * kapanmamak demek.
     */
    private fun evaluateFlexion(findings: MutableList<FormFinding>) {
        val bottomRef = reference.elbowBottom ?: return
        val limit = bottomRef * config.insufficientDepthFactor
        if (minHipAngle > limit) {
            findings += FormFinding(FormError.INSUFFICIENT_FLEXION, minHipAngle - limit)
        }
    }

    /** Omuzlar yere dondu mu — kalca acisi kendi tepesine geri cikti mi. */
    private fun evaluateReturn(findings: MutableList<FormFinding>) {
        val topRef = reference.elbowTop ?: return
        val limit = topRef * config.partialLockoutFactor
        if (maxHipAngle < limit) {
            findings += FormFinding(FormError.INCOMPLETE_RETURN, limit - maxHipAngle)
        }
    }

    /**
     * Ayaklar yerden kalkti mi.
     *
     * Notr referansi yoksa kural CALISMAZ: "yerde" diye mutlak bir deger yok,
     * kisinin boyuna ve kameranin yuksekligine gore degisiyor. Sifirdan olcmek
     * herkesin ayagini kalkmis sayardi.
     */
    private fun evaluateFeet(findings: MutableList<FormFinding>) {
        if (reference.neutralHipOffset == null) return

        worstFeetLift?.let { lift ->
            if (lift > config.feetLiftTolerance) {
                findings += FormFinding(
                    FormError.FEET_LIFT,
                    lift - config.feetLiftTolerance,
                )
            }
        }
    }

    private fun resetRep() {
        minHipAngle = Float.MAX_VALUE
        maxHipAngle = -Float.MAX_VALUE
        worstFeetLift = null
        restAnkleY = null
        sawFrames = false
    }
}
