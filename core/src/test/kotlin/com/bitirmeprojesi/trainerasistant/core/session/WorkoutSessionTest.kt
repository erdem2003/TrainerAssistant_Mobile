package com.bitirmeprojesi.trainerasistant.core.session

import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.pose.SetupCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Uctan uca oturum akisi: SETUP -> CALIBRATING -> COUNTING.
 *
 * Sentetik ama GERCEKCI bir sekans kullaniliyor ([PushUpSequence]): iskelet setup
 * kontrollerinin hepsini geciyor, yani akis gercekten yasaniyor — kisayol yok.
 */
class WorkoutSessionTest {

    private val fps = 25.0

    private fun session() = WorkoutSession()

    private fun WorkoutSession.run(frames: List<PoseFrame>): SessionState {
        var last: SessionState? = null
        frames.forEach { last = update(it, fps) }
        return requireNotNull(last) { "En az bir frame gerekli" }
    }

    /** Kalibrasyon icin 3 tekrar + [extra] tekrar sayim icin. */
    private fun fullSet(extra: Int) = PushUpSequence.set(count = 3 + extra)

    // ---------- Akis ----------

    @Test
    fun `kurulum hazir olur olmaz kalibrasyona gecilir`() {
        val state = session().run(listOf(PushUpSequence.frame(175f, 0L)))

        assertEquals(SessionPhase.CALIBRATING, state.phase)
        assertTrue(state.setup.isReady)
    }

    @Test
    fun `kurulum bozukken kalibrasyona gecilmez`() {
        // Onden gorus: shoulder_width_ratio yuksek -> CORRECT_ANGLE duser.
        val frames = (0..20).map {
            PushUpSequence.frame(175f, it * PushUpSequence.FRAME_NANOS, shoulderGap = 0.20f)
        }
        val state = session().run(frames)

        assertEquals(SessionPhase.SETUP, state.phase)
        assertTrue(SetupCheck.CORRECT_ANGLE in state.setup.failed)
        assertNull(state.calibration)
    }

    @Test
    fun `uc tekrar sonunda kalibrasyon tamamlanir ve sayima gecilir`() {
        val state = session().run(PushUpSequence.set(count = 3))

        assertEquals(SessionPhase.COUNTING, state.phase)
        assertNotNull(state.calibration)
    }

    @Test
    fun `kalibrasyon kisisel araligi olcer`() {
        val state = session().run(PushUpSequence.set(count = 3, top = 175f, bottom = 70f))
        val cal = state.calibration!!

        // Smoothing uclari bir miktar yumusatir; genis tolerans bilincli.
        assertEquals(175f, cal.elbowAngleTop, 8f)
        assertEquals(70f, cal.elbowAngleBottom, 8f)
        assertTrue("ROM makul olmali: ${cal.rangeOfMotion}", cal.rangeOfMotion > 90f)
    }

    // ---------- Sayim ----------

    @Test
    fun `kalibrasyondan sonraki tekrarlar sayilir`() {
        val state = session().run(fullSet(extra = 5))

        assertEquals(SessionPhase.COUNTING, state.phase)
        assertEquals(5, state.repCount)
    }

    @Test
    fun `kalibrasyon tekrarlari SAYILMAZ`() {
        // Ilk uc tekrar olcum icindi; sayaca girmemeli.
        val state = session().run(PushUpSequence.set(count = 3))

        assertEquals(0, state.repCount)
    }

    @Test
    fun `uzun set dogru sayilir`() {
        // Dogrulama kriteri: gercek sette rep sayimi >= %98.
        // Sentetik veride sapma sifir olmali.
        val state = session().run(fullSet(extra = 12))

        assertEquals(12, state.repCount)
    }

    @Test
    fun `sig tekrarlar sayilmaz`() {
        val session = session()
        session.run(PushUpSequence.set(count = 3))            // kalibrasyon: tam derinlik

        // Ayni kisi artik yarim iniyor: 175 -> 130 (kisisel ROM'un ~%43'u)
        val shallow = PushUpSequence.set(count = 4, top = 175f, bottom = 130f, startNanos = 100_000_000_000L)
        val state = session.run(shallow)

        assertEquals("min_rom kapisi tutmali", 0, state.repCount)
        assertNotNull("yine de kaydedilmeli", state.lastRep)
        assertTrue(!state.lastRep!!.isCounted)
    }

    @Test
    fun `kurulum sayim sirasinda bozulursa tekrar ilerlemez`() {
        val session = session()
        session.run(fullSet(extra = 1))
        val before = session.run(PushUpSequence.set(1, startNanos = 200_000_000_000L)).repCount

        // Telefon devrildi: onden gorus.
        val broken = (0..40).map {
            PushUpSequence.frame(
                175f,
                300_000_000_000L + it * PushUpSequence.FRAME_NANOS,
                shoulderGap = 0.20f,
            )
        }
        val state = session.run(broken)

        assertEquals("bozuk kurulumda sayim artmamali", before, state.repCount)
        assertTrue(state.setup.failed.isNotEmpty())
    }

    @Test
    fun `sayim sirasinda vucut hareket etse de tekrarlar sayilir`() {
        // REGRESYON: camera_drift sahnedeki hareketi olcuyor ve sinav yaparken kalca
        // GERCEKTEN iniyor-cikiyor. Stabilite kapisi sayim asamasinda da acik kalirsa
        // her tekrarda kurulum bozulmus sayilir ve sayac hic ilerlemez.
        val session = session()
        session.run(PushUpSequence.set(count = 3))       // kalibrasyon: sahne sabit

        // Sayim asamasi: vucut kare basina 0.004 birim kayiyor
        // -> drift ~0.06/sn, esik 0.05. Kapi acik olsaydi sayim dururdu.
        val moving = PushUpSequence.set(count = 3, startNanos = 200_000_000_000L)
            .mapIndexed { i, f ->
                f.copy(landmarks = f.landmarks.mapValues { (_, l) ->
                    l.copy(x = l.x + i * 0.004f)
                })
            }
        val state = session.run(moving)

        assertEquals(3, state.repCount)
        assertTrue("drift olculmeye devam etmeli", state.setup.cameraDrift != null)
    }

    // ---------- Faz sinyali ----------

    @Test
    fun `faz sinyali kalibrasyondan once uretilmez`() {
        val state = session().run(listOf(PushUpSequence.frame(175f, 0L)))

        assertNull(state.phaseSignal)
    }

    @Test
    fun `faz sinyali tepede 1'e yakin`() {
        val session = session()
        session.run(fullSet(extra = 1))
        val state = session.run(
            listOf(PushUpSequence.frame(175f, 500_000_000_000L))
        )

        assertNotNull(state.phaseSignal)
        assertTrue("tepede yuksek olmali: ${state.phaseSignal}", state.phaseSignal!! > 0.85f)
    }

    // ---------- reset / yeni set ----------

    @Test
    fun `yeni set sayaci sifirlar ama kalibrasyonu korur`() {
        val session = session()
        session.run(fullSet(extra = 3))

        session.startNewSet()
        val state = session.run(PushUpSequence.set(2, startNanos = 400_000_000_000L))

        assertNotNull("kalibrasyon korunmali", state.calibration)
        assertEquals("sayac sifirlanmali", 2, state.repCount)
    }

    @Test
    fun `reset kalibrasyonu da siler`() {
        val session = session()
        session.run(fullSet(extra = 2))

        session.reset()
        val state = session.run(listOf(PushUpSequence.frame(175f, 600_000_000_000L)))

        assertNull(state.calibration)
        assertEquals(0, state.repCount)
    }
}
