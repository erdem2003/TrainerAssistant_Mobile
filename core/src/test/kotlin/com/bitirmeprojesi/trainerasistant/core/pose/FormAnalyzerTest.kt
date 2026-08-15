package com.bitirmeprojesi.trainerasistant.core.pose

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ADIM 17 — `pushup.md` `errors` bolumunun testleri.
 */
class FormAnalyzerTest {

    private fun features(elbow: Float? = 90f, hip: Float? = 0f) =
        PushUpFeatures(elbowAngle = elbow, hipVerticalOffset = hip)

    private fun summary(
        eccentric: Float = 1.0f,
        counted: Boolean = true,
    ) = RepSummary(
        outcome = if (counted) RepOutcome.COUNTED else RepOutcome.INSUFFICIENT_ROM,
        durationSeconds = 2.0f,
        eccentricSeconds = eccentric,
        concentricSeconds = 1.0f,
        rom = 1.0f,
        phaseSignalMin = 0.0f,
        phaseSignalMax = 1.0f,
        validFrameRatio = 1.0f,
    )

    /**
     * Referans olusturmak icin bir "normal" tekrar oynatir.
     * Tepe 175, dip 70, notr kalca 0.
     */
    private fun FormAnalyzer.playNormalRep(top: Float = 175f, bottom: Float = 70f, hip: Float = 0f) {
        observe(features(top, hip), RepState.TOP)
        observe(features(bottom, hip), RepState.BOTTOM)
        onRepEnd(summary())
    }

    // ---------- referans ----------

    @Test
    fun `ilk tekrarda referans YOKTUR, form yorumu yapilmaz`() {
        val analyzer = FormAnalyzer()
        assertFalse(analyzer.hasReference)

        analyzer.observe(features(175f), RepState.TOP)
        analyzer.observe(features(150f), RepState.BOTTOM)   // cok sig bir tekrar
        val findings = analyzer.onRepEnd(summary())

        // Kisinin kendi dibi bilinmeden "yeterince inmedin" denemez.
        assertTrue("ilk tekrarda derinlik yorumu olmamali", findings.none {
            it.error == FormError.INSUFFICIENT_DEPTH
        })
        assertTrue("ilk tekrardan sonra referans olusmali", analyzer.hasReference)
    }

    @Test
    fun `referans MEDYAN kullanir, tek bozuk tekrar kaydirmaz`() {
        val analyzer = FormAnalyzer()
        analyzer.playNormalRep(bottom = 70f)
        analyzer.playNormalRep(bottom = 72f)
        analyzer.playNormalRep(bottom = 150f)   // bozuk: yarim inis

        // Ortalama olsaydi (70+72+150)/3 = 97.3 cikardi.
        assertEquals(72f, analyzer.elbowBottomReference!!, 0.01f)
    }

    @Test
    fun `referans DEGERLENDIRMEDEN SONRA guncellenir`() {
        val analyzer = FormAnalyzer()
        analyzer.playNormalRep(bottom = 70f)

        // Sig tekrar: kendi kendini referans alsaydi hatasiz gorunurdu.
        analyzer.observe(features(175f), RepState.TOP)
        analyzer.observe(features(120f), RepState.BOTTOM)
        val findings = analyzer.onRepEnd(summary())

        assertTrue("70*1.15=80.5 esigini asiyor", findings.any {
            it.error == FormError.INSUFFICIENT_DEPTH
        })
    }

    // ---------- INSUFFICIENT_DEPTH ----------

    @Test
    fun `yeterince inilmezse INSUFFICIENT_DEPTH`() {
        val analyzer = FormAnalyzer()
        analyzer.playNormalRep(bottom = 70f)

        analyzer.observe(features(175f), RepState.TOP)
        analyzer.observe(features(95f), RepState.BOTTOM)    // 70 * 1.15 = 80.5 < 95
        val findings = analyzer.onRepEnd(summary())

        val depth = findings.single { it.error == FormError.INSUFFICIENT_DEPTH }
        assertEquals(95f - 80.5f, depth.magnitude, 0.1f)
    }

    @Test
    fun `yeterince inilirse hata YOK`() {
        val analyzer = FormAnalyzer()
        analyzer.playNormalRep(bottom = 70f)

        analyzer.observe(features(175f), RepState.TOP)
        analyzer.observe(features(75f), RepState.BOTTOM)    // esigin altinda
        assertTrue(analyzer.onRepEnd(summary()).isEmpty())
    }

    // ---------- PARTIAL_LOCKOUT ----------

    @Test
    fun `tepede kollar acilmazsa PARTIAL_LOCKOUT`() {
        val analyzer = FormAnalyzer()
        analyzer.playNormalRep(top = 175f)

        analyzer.observe(features(150f), RepState.TOP)      // 175 * 0.92 = 161 > 150
        analyzer.observe(features(70f), RepState.BOTTOM)
        val findings = analyzer.onRepEnd(summary())

        assertTrue(findings.any { it.error == FormError.PARTIAL_LOCKOUT })
    }

    // ---------- HIP_SAG / HIP_PIKE ----------

    @Test
    fun `kalca sarkarsa HIP_SAG`() {
        val analyzer = FormAnalyzer()
        analyzer.playNormalRep(hip = 0f)

        analyzer.observe(features(175f, 0f), RepState.TOP)
        analyzer.observe(features(70f, 0.20f), RepState.DESCENDING)   // notr 0 + 0.12 = 0.12
        val findings = analyzer.onRepEnd(summary())

        val sag = findings.single { it.error == FormError.HIP_SAG }
        assertEquals(0.08f, sag.magnitude, 0.001f)
    }

    @Test
    fun `kalca yukari kacarsa HIP_PIKE`() {
        val analyzer = FormAnalyzer()
        analyzer.playNormalRep(hip = 0f)

        analyzer.observe(features(175f, 0f), RepState.TOP)
        analyzer.observe(features(70f, -0.20f), RepState.DESCENDING)
        val findings = analyzer.onRepEnd(summary())

        assertTrue(findings.any { it.error == FormError.HIP_PIKE })
    }

    @Test
    fun `sapma KISININ NOTR duruşundan olculur, sifirdan degil`() {
        val analyzer = FormAnalyzer()
        // Bu kisinin dogal duruşu zaten 0.15 sapik (kamera acisi + anatomi).
        analyzer.playNormalRep(hip = 0.15f)

        analyzer.observe(features(175f, 0.15f), RepState.TOP)
        analyzer.observe(features(70f, 0.20f), RepState.DESCENDING)   // notr'den +0.05
        val findings = analyzer.onRepEnd(summary())

        // Sifirdan olculseydi 0.20 > 0.12 diye HIP_SAG verirdi — yanlis alarm.
        assertTrue("kisinin kendi notru referans alinmali", findings.none {
            it.error == FormError.HIP_SAG
        })
    }

    @Test
    fun `notr referans yoksa kalca kurallari CALISMAZ`() {
        val analyzer = FormAnalyzer()
        // Tepede hicbir kare gorulmedi -> notr olculemedi.
        analyzer.observe(features(175f, null), RepState.TOP)
        analyzer.observe(features(70f, 0.9f), RepState.DESCENDING)
        analyzer.onRepEnd(summary())

        analyzer.observe(features(175f, null), RepState.TOP)
        analyzer.observe(features(70f, 0.9f), RepState.DESCENDING)
        val findings = analyzer.onRepEnd(summary())

        assertTrue(findings.none { it.error == FormError.HIP_SAG })
    }

    // ---------- TOO_FAST ----------

    @Test
    fun `hizli inis referans OLMADAN da yakalanir`() {
        // Mutlak esik: kisisel referansa dayanmiyor, ilk tekrarda da calisir.
        val analyzer = FormAnalyzer()

        analyzer.observe(features(175f), RepState.TOP)
        analyzer.observe(features(70f), RepState.BOTTOM)
        val findings = analyzer.onRepEnd(summary(eccentric = 0.3f))

        assertTrue(findings.any { it.error == FormError.TOO_FAST })
    }

    // ---------- oncelik ----------

    @Test
    fun `bulgular oncelige gore sirali doner, EMNIYET once`() {
        val analyzer = FormAnalyzer()
        analyzer.playNormalRep(top = 175f, bottom = 70f, hip = 0f)

        // Ayni anda hem sarkma hem yetersiz derinlik hem eksik kilit.
        analyzer.observe(features(150f, 0f), RepState.TOP)
        analyzer.observe(features(120f, 0.30f), RepState.DESCENDING)
        val findings = analyzer.onRepEnd(summary(eccentric = 0.2f))

        assertEquals(FormError.HIP_SAG, findings.first().error)
        assertEquals(FormSeverity.SAFETY, findings.first().error.severity)
        assertEquals(
            findings.map { it.error.priority },
            findings.map { it.error.priority }.sorted(),
        )
    }

    @Test
    fun `dirsek acisi olculemeyen kare gozlemi bozmaz`() {
        val analyzer = FormAnalyzer()
        analyzer.playNormalRep(bottom = 70f)

        analyzer.observe(features(elbow = null), RepState.TOP)
        analyzer.observe(features(175f), RepState.TOP)
        analyzer.observe(features(75f), RepState.BOTTOM)

        assertTrue(analyzer.onRepEnd(summary()).isEmpty())
    }

    @Test
    fun `hic kare gorulmeden tekrar biterse bulgu yok`() {
        val analyzer = FormAnalyzer()
        assertTrue(analyzer.onRepEnd(summary()).isEmpty())
        assertNull(analyzer.elbowTopReference)
    }
}
