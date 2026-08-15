package com.bitirmeprojesi.trainerasistant.core.ml

import com.bitirmeprojesi.trainerasistant.core.session.PushUpSequence
import com.bitirmeprojesi.trainerasistant.core.session.SessionPhase
import com.bitirmeprojesi.trainerasistant.core.session.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Model yolunun testleri.
 *
 * Burada TFLite YOK. `:core` saf JVM; gercek yorumlayici `:app`'te yasiyor.
 * Test edilen sey model dosyasinin dogrulugu degil — o Python tarafinda uc
 * calistiricinin sayisal esitligiyle dogrulandi (`export_mobile.py`). Burada
 * test edilen: `:core` modelin ciktisini DOGRU YORUMLUYOR mu.
 */
class PhaseClassifierTest {

    private fun output(top: Float, bottom: Float, notPushUp: Float) =
        ClassifierOutput(floatArrayOf(top, bottom, notPushUp))

    // ---------- ClassifierOutput ----------

    @Test
    fun `en yuksek olasilikli sinif secilir`() {
        assertEquals(PhaseClass.TOP, output(0.7f, 0.2f, 0.1f).best)
        assertEquals(PhaseClass.BOTTOM, output(0.2f, 0.7f, 0.1f).best)
        assertEquals(PhaseClass.NOT_PUSHUP, output(0.2f, 0.1f, 0.7f).best)
    }

    @Test
    fun `faz sinyali tepede bire yakin dipte sifira yakin`() {
        assertEquals(1.0f, output(0.98f, 0.01f, 0.01f).phaseSignal()!!, 0.02f)
        assertEquals(0.0f, output(0.01f, 0.98f, 0.01f).phaseSignal()!!, 0.02f)
    }

    @Test
    fun `faz sinyali NOT_PUSHUP olasiligini ICERMEZ`() {
        // Kisi pozisyondan cikmaya baslarken `top` duser. Ham `top` kullanilsaydi
        // FSM bunu "inise gecti" sanardi. Oran normalize edildigi icin sinyal
        // tepede kaliyor; "sinav mi degil mi" sorusu ayri kapida cevaplaniyor.
        val cikmayaBasliyor = output(0.45f, 0.05f, 0.50f)
        assertEquals(0.9f, cikmayaBasliyor.phaseSignal(notPushUpThreshold = 0.6f)!!, 0.01f)
    }

    @Test
    fun `NOT_PUSHUP baskinsa faz sinyali null doner`() {
        // `null` = FSM'de HOLD: devam eden tekrar korunur ama ilerlemez.
        assertNull(output(0.2f, 0.1f, 0.7f).phaseSignal())
    }

    @Test
    fun `olasilik sayisi yanlissa yapi kurulmaz`() {
        // Modelin sinif sayisi degisip kodun ayni kalmasi sessiz bir hatadir.
        val hata = runCatching { ClassifierOutput(floatArrayOf(0.5f, 0.5f)) }.exceptionOrNull()
        assertTrue(hata is IllegalArgumentException)
    }

    // ---------- WorkoutSession entegrasyonu ----------

    /**
     * Dirsek acisina bakip TOP/BOTTOM diyen sahte model.
     *
     * Gercek agin taklidi degil, SOZLESMENIN taklidi: `:core`'un ciktiyi nasil
     * yorumladigini olcuyoruz.
     */
    private fun fakeClassifier(topThreshold: Float = 130f) = PhaseClassifier { features ->
        val elbow = features[PoseFeatures.ELBOW_ANGLE]
        val inclination = features[PoseFeatures.TORSO_INCLINATION]
        when {
            inclination > 45f -> output(0.05f, 0.05f, 0.90f)
            elbow > topThreshold -> output(0.95f, 0.04f, 0.01f)
            else -> output(0.04f, 0.95f, 0.01f)
        }
    }

    @Test
    fun `model varsa KALIBRASYON ATLANIR`() {
        val session = WorkoutSession(classifier = fakeClassifier())

        val state = PushUpSequence.set(count = 1).map { session.update(it, fps = 15.0) }.last()

        assertTrue("model yolunda CALIBRATING'e hic girilmemeli",
            state.phase == SessionPhase.COUNTING)
        assertTrue(state.usesClassifier)
        assertNull("model yolunda kalibrasyon uretilmez", state.calibration)
    }

    @Test
    fun `model ciktisiyla tekrar sayilir`() {
        val session = WorkoutSession(classifier = fakeClassifier())

        val state = PushUpSequence.set(count = 3).map { session.update(it, fps = 15.0) }.last()

        assertEquals(3, state.repCount)
    }

    @Test
    fun `model yoksa kural tabanli yol calismaya devam eder`() {
        // Model yuklenemezse uygulama calismali. Bu bir yedek yol, olu kod degil.
        val session = WorkoutSession()

        val state = PushUpSequence.set(count = 5).map { session.update(it, fps = 15.0) }.last()

        assertTrue(!state.usesClassifier)
        assertNotNull("kural yolunda kalibrasyon uretilmeli", state.calibration)
        assertTrue("kalibrasyon 3 tekrar yedigi icin sayim daha az", state.repCount in 1..2)
    }

    @Test
    fun `displayPhase model ciktisini yansitir`() {
        val session = WorkoutSession(classifier = fakeClassifier())

        val states = PushUpSequence.set(count = 1).map { session.update(it, fps = 15.0) }

        val gorulen = states.mapNotNull { it.displayPhase }.toSet()
        assertTrue("TOP gorulmeli", PhaseClass.TOP in gorulen)
        assertTrue("BOTTOM gorulmeli", PhaseClass.BOTTOM in gorulen)
    }
}
