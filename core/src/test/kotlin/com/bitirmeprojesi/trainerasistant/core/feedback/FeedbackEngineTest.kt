package com.bitirmeprojesi.trainerasistant.core.feedback

import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.pose.FormFinding
import com.bitirmeprojesi.trainerasistant.core.pose.PushUpFeatures
import com.bitirmeprojesi.trainerasistant.core.pose.RepState
import com.bitirmeprojesi.trainerasistant.core.pose.SetupCheck
import com.bitirmeprojesi.trainerasistant.core.pose.SetupResult
import com.bitirmeprojesi.trainerasistant.core.session.SessionPhase
import com.bitirmeprojesi.trainerasistant.core.session.SessionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ADIM 18 — "ne zaman ne soylenir" kurallari.
 */
class FeedbackEngineTest {

    private val second = 1_000_000_000L

    private fun state(
        repCount: Int = 0,
        findings: List<FormError> = emptyList(),
        setupFailed: List<SetupCheck> = emptyList(),
        phase: SessionPhase = SessionPhase.COUNTING,
    ) = SessionState(
        phase = phase,
        pose = com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame.EMPTY,
        setup = SetupResult(failed = setupFailed),
        features = PushUpFeatures.EMPTY,
        calibrationProgress = null,
        calibration = null,
        phaseSignal = null,
        repState = RepState.TOP,
        repCount = repCount,
        lastRep = null,
        formFindings = findings.map { FormFinding(it, magnitude = 1f) },
        hasFormReference = true,
    )

    // ---------- tekrar basina tek cue ----------

    @Test
    fun `ayni tekrar icin ikinci kez konusulmaz`() {
        val engine = FeedbackEngine()

        val first = engine.update(state(repCount = 1), second)
        val second = engine.update(state(repCount = 1), 2 * second)

        assertEquals(Cue.RepCount(1), first)
        assertNull("ayni tekrarda ikinci cue olmamali", second)
    }

    @Test
    fun `her yeni tekrarda sayi soylenir`() {
        val engine = FeedbackEngine()

        assertEquals(Cue.RepCount(1), engine.update(state(repCount = 1), second))
        assertEquals(Cue.RepCount(2), engine.update(state(repCount = 2), 2 * second))
        assertEquals(Cue.RepCount(3), engine.update(state(repCount = 3), 3 * second))
    }

    // ---------- oncelik ----------

    @Test
    fun `form uyarisi sayi duyurusunu EZER`() {
        // Yanlis yapilan tekrarin duzeltilmeye ihtiyaci, dogru yapilanin
        // kutlanmaya ihtiyacindan fazla.
        val engine = FeedbackEngine()

        val cue = engine.update(
            state(repCount = 1, findings = listOf(FormError.INSUFFICIENT_DEPTH)),
            second,
        )

        assertEquals(Cue.Form(FormError.INSUFFICIENT_DEPTH), cue)
    }

    @Test
    fun `bulgular sirali geldigi icin ilki soylenir`() {
        // FormAnalyzer zaten oncelige gore sirali donuyor; motor ilkini aliyor.
        val engine = FeedbackEngine()

        val cue = engine.update(
            state(repCount = 1, findings = listOf(FormError.HIP_SAG, FormError.PARTIAL_LOCKOUT)),
            second,
        )

        assertEquals(Cue.Form(FormError.HIP_SAG), cue)
    }

    // ---------- cooldown ----------

    @Test
    fun `ayni form uyarisi cooldown dolmadan tekrarlanmaz`() {
        val engine = FeedbackEngine()
        val hata = listOf(FormError.INSUFFICIENT_DEPTH)   // cooldown 4 sn

        assertEquals(
            Cue.Form(FormError.INSUFFICIENT_DEPTH),
            engine.update(state(repCount = 1, findings = hata), second),
        )

        // 2 saniye sonra yeni tekrar: cooldown dolmadi, sayi soylenir.
        val cue = engine.update(state(repCount = 2, findings = hata), 3 * second)
        assertEquals(Cue.RepCount(2), cue)
    }

    @Test
    fun `cooldown dolunca ayni uyari tekrar soylenir`() {
        val engine = FeedbackEngine()
        val hata = listOf(FormError.INSUFFICIENT_DEPTH)

        engine.update(state(repCount = 1, findings = hata), second)
        val cue = engine.update(state(repCount = 2, findings = hata), 6 * second)

        assertEquals(Cue.Form(FormError.INSUFFICIENT_DEPTH), cue)
    }

    @Test
    fun `EMNIYET uyarisi cooldown BYPASS eder`() {
        // "Az once soyledim" bir sakatlanma gerekcesi degil.
        val engine = FeedbackEngine()
        val hata = listOf(FormError.HIP_SAG)

        engine.update(state(repCount = 1, findings = hata), second)
        val cue = engine.update(state(repCount = 2, findings = hata), 2 * second)

        assertEquals(Cue.Form(FormError.HIP_SAG), cue)
    }

    @Test
    fun `cooldown hata TURUNE gore ayri tutulur`() {
        val engine = FeedbackEngine()

        engine.update(state(repCount = 1, findings = listOf(FormError.INSUFFICIENT_DEPTH)), second)
        val cue = engine.update(
            state(repCount = 2, findings = listOf(FormError.PARTIAL_LOCKOUT)),
            2 * second,
        )

        assertEquals(Cue.Form(FormError.PARTIAL_LOCKOUT), cue)
    }

    // ---------- kurulum ----------

    @Test
    fun `kurulum bozuksa sesli uyari verilir`() {
        val engine = FeedbackEngine()

        val cue = engine.update(
            state(setupFailed = listOf(SetupCheck.FULL_BODY_VISIBLE)),
            second,
        )

        assertEquals(Cue.Setup(SetupCheck.FULL_BODY_VISIBLE), cue)
    }

    @Test
    fun `kurulum uyarisi surekli tekrarlanmaz`() {
        val engine = FeedbackEngine()
        val bozuk = state(setupFailed = listOf(SetupCheck.FULL_BODY_VISIBLE))

        assertTrue(engine.update(bozuk, second) is Cue.Setup)
        assertNull("5 sn dolmadan tekrarlanmamali", engine.update(bozuk, 2 * second))
        assertTrue("5 sn sonra tekrar", engine.update(bozuk, 7 * second) is Cue.Setup)
    }

    @Test
    fun `kurulum bozukken form uyarisi verilmez`() {
        // Sayim durmus durumda; onceligi kullanicinin bunu ogrenmesi almali.
        val engine = FeedbackEngine()

        val cue = engine.update(
            state(
                repCount = 3,
                findings = listOf(FormError.HIP_SAG),
                setupFailed = listOf(SetupCheck.CORRECT_DISTANCE),
            ),
            second,
        )

        assertEquals(Cue.Setup(SetupCheck.CORRECT_DISTANCE), cue)
    }

    // ---------- sessizlik ----------

    @Test
    fun `sayim disi fazlarda sessiz`() {
        val engine = FeedbackEngine()
        assertNull(engine.update(state(phase = SessionPhase.SETUP), second))
        assertNull(engine.update(state(phase = SessionPhase.CALIBRATING), 2 * second))
    }

    @Test
    fun `yeni tekrar yoksa sessiz`() {
        val engine = FeedbackEngine()
        engine.update(state(repCount = 1), second)
        assertNull(engine.update(state(repCount = 1), 5 * second))
    }

    @Test
    fun `sayi duyurusu kapatilabilir`() {
        val engine = FeedbackEngine(FeedbackConfig(announceRepCount = false))
        assertNull(engine.update(state(repCount = 1), second))
    }

    @Test
    fun `yeni sette sayac sifirlanir ama cooldown korunur`() {
        val engine = FeedbackEngine()
        val hata = listOf(FormError.INSUFFICIENT_DEPTH)

        engine.update(state(repCount = 1, findings = hata), second)
        engine.startNewSet()

        // Ayni seans, ayni kisi: 2 saniye sonra ayni uyari hala erken.
        val cue = engine.update(state(repCount = 1, findings = hata), 3 * second)
        assertEquals(Cue.RepCount(1), cue)
    }
}
