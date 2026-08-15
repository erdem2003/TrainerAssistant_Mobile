package com.bitirmeprojesi.trainerasistant.core.pose

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * `pushup.md` -> `calibration` bolumu.
 *
 * Kalibrasyon feature'lardan beslenir, poz frame'lerinden degil — o yuzden testler
 * dogrudan [PushUpFeatures] uretiyor. Feature matematiginin dogrulugu
 * [PushUpFeaturesTest]'te ayrica test ediliyor.
 */
class CalibrationTest {

    private val eps = 1e-3f
    private val frameNanos = 66_700_000L

    private var clock = 0L

    private fun collector() = CalibrationCollector()

    private fun features(elbow: Float?, hipOffset: Float? = null) = PushUpFeatures(
        torsoLength = 0.20f,
        elbowAngle = elbow,
        hipVerticalOffset = hipOffset,
        side = SideChoice.BOTH,
    )

    /** Tek bir tekrar: [top] -> [bottom] -> [top]. */
    private fun CalibrationCollector.doRep(
        top: Float,
        bottom: Float,
        hipOffset: Float? = null,
    ): CalibrationProgress {
        var last: CalibrationProgress = collect(features(top, hipOffset), clock)
        clock += frameNanos
        // Inis
        var angle = top
        while (angle > bottom) {
            angle = (angle - 15f).coerceAtLeast(bottom)
            last = collect(features(angle, hipOffset), clock)
            clock += frameNanos
        }
        // Cikis
        while (angle < top) {
            angle = (angle + 15f).coerceAtMost(top)
            last = collect(features(angle, hipOffset), clock)
            clock += frameNanos
        }
        return last
    }

    // ---------- Temel akis ----------

    @Test
    fun `uc tekrar tamamlanmadan kalibrasyon uretilmez`() {
        val c = collector()

        assertNull(c.doRep(170f, 70f).calibration)
        assertNull(c.doRep(170f, 70f).calibration)

        val third = c.doRep(170f, 70f)
        assertNotNull("ucuncu tekrarda tamamlanmali", third.calibration)
    }

    @Test
    fun `ilerleme tamamlanan tekrar sayisini bildirir`() {
        val c = collector()

        assertEquals(0, CalibrationProgress(0, 3).completedReps)
        assertEquals(1, c.doRep(170f, 70f).completedReps)
        assertEquals(2, c.doRep(170f, 70f).completedReps)
        assertEquals(3, c.doRep(170f, 70f).completedReps)
        assertEquals(3, c.doRep(170f, 70f).targetReps)
    }

    // ---------- Medyan ----------

    @Test
    fun `ORTALAMA degil MEDYAN kullanilir`() {
        // Ucuncu tekrar bozuk: kullanici yarim indi (bottom 140).
        // Ortalama alsaydik bottom = (70+72+140)/3 = 94 cikardi ve kalibrasyon
        // bozulurdu. Medyan 72 verir; tek kotu tekrar sonucu etkilemez.
        val c = collector()
        c.doRep(170f, 70f)
        c.doRep(172f, 72f)
        val result = c.doRep(171f, 140f).calibration!!

        assertEquals("bozuk tekrar alt degeri kaydirmamali", 72f, result.elbowAngleBottom, eps)

        // Ust degerler [170, 172, 172] -> medyan 172.
        // Ucuncu tekrarin tepesi 171 degil 172: bir tekrarin "top" degeri, ONCEKI
        // tekrar bittikten sonra ulasilan EN DUZ kol acisidir. Kullanici 2. tekrarin
        // cikisinda 172'ye ulasip 3. tekrara 171'den basladiginda kaydedilen deger
        // 172 olur — kilitlenme acisi odur. Bu kasitli davranis.
        assertEquals(172f, result.elbowAngleTop, eps)
    }

    @Test
    fun `cift sayida tekrarda ortadaki ikinin ortalamasi alinir`() {
        // Python statistics.median ile ayni davranis (parity).
        val c = CalibrationCollector(targetReps = 4)
        c.doRep(160f, 60f)
        c.doRep(170f, 70f)
        c.doRep(180f, 80f)
        val result = c.doRep(190f, 90f).calibration!!

        assertEquals(175f, result.elbowAngleTop, eps)
        assertEquals(75f, result.elbowAngleBottom, eps)
    }

    // ---------- neutral_hip_offset ----------

    @Test
    fun `notr govde sapmasi TOP fazindan olculur`() {
        // Cihaz olcumunde duzgun bir plankta hipOff surekli -0.18 cikiyordu.
        // Sifiri referans alsaydik kullaniciya durmadan "kalcan yukarida" derdik.
        val c = collector()
        repeat(3) { c.doRep(170f, 70f, hipOffset = -0.18f) }

        assertEquals(-0.18f, c.doRep(170f, 70f).calibration!!.neutralHipOffset!!, eps)
    }

    @Test
    fun `hic guvenilir hipOffset yoksa notr deger null`() {
        val c = collector()
        repeat(3) { c.doRep(170f, 70f, hipOffset = null) }

        assertNull(c.doRep(170f, 70f).calibration!!.neutralHipOffset)
    }

    // ---------- Gecerlilik kapisi ----------

    @Test
    fun `hareket araligi cok kucukse kalibrasyon gecersiz`() {
        // ROM = 170 - 135 = 35 derece, MIN_VALID_ROM_DEGREES (40) altinda.
        // Kullanici muhtemelen push-up yapmadi. Kucuk bir araliga bolmek faz
        // sinyalini gurultuye cevirirdi.
        val c = collector()
        repeat(3) { c.doRep(170f, 135f) }

        assertNull(c.doRep(170f, 135f).calibration)
    }

    @Test
    fun `yeterli aralikta kalibrasyon uretilir`() {
        val c = collector()
        repeat(3) { c.doRep(175f, 65f) }

        val result = c.doRep(175f, 65f).calibration!!
        assertEquals(110f, result.rangeOfMotion, eps)
        assertEquals(4, result.repCount)
    }

    // ---------- Sinyal kesintisi ----------

    @Test
    fun `sinyal kesilirse devam eden tekrar atilir`() {
        val c = collector()
        // Inise basla ama tamamlama
        c.collect(features(170f), clock); clock += frameNanos
        c.collect(features(120f), clock); clock += frameNanos

        // 600 ms kesinti
        clock += 600_000_000L
        c.collect(features(170f), clock); clock += frameNanos

        // Yarim gozlem tekrar olarak sayilmamali: sonraki tam tekrar 1. olmali
        assertEquals(1, c.doRep(170f, 70f).completedReps)
    }

    @Test
    fun `tek frame dusmesi devam eden tekrari bozmaz`() {
        // 15 FPS'te bir frame 66 ms; bu normal bir dusme, kesinti degil.
        val c = collector()
        c.collect(features(170f), clock); clock += frameNanos
        c.collect(features(120f), clock); clock += frameNanos
        c.collect(features(null), clock); clock += frameNanos   // tek frame dustu
        c.collect(features(70f), clock); clock += frameNanos
        c.collect(features(120f), clock); clock += frameNanos

        assertEquals("tekrar tamamlanmis olmali", 1, c.collect(features(170f), clock).completedReps)
    }

    @Test
    fun `elbow_angle null gelen frame'ler yok sayilir`() {
        val c = collector()
        c.collect(features(null), clock); clock += frameNanos

        assertEquals(1, c.doRep(170f, 70f).completedReps)
    }

    // ---------- Faz sinyali ----------

    @Test
    fun `faz sinyali ust noktada 1, alt noktada 0`() {
        val cal = PersonalCalibration(
            elbowAngleTop = 170f,
            elbowAngleBottom = 70f,
            neutralHipOffset = 0f,
            repCount = 3,
        )

        assertEquals(1.0f, cal.phaseSignal(170f), eps)
        assertEquals(0.0f, cal.phaseSignal(70f), eps)
        assertEquals(0.5f, cal.phaseSignal(120f), eps)
    }

    @Test
    fun `faz sinyali araligin disina tasmaz`() {
        val cal = PersonalCalibration(170f, 70f, 0f, 3)

        assertEquals(1.0f, cal.phaseSignal(179f), eps)
        assertEquals(0.0f, cal.phaseSignal(40f), eps)
    }

    @Test
    fun `KISISEL - esnek olmayan ve esnek kullanici ayni p degerini uretir`() {
        // Kalibrasyonun butun varlik sebebi. Sabit esik yazsaydik siki omuzlu
        // kullanicinin HICBIR tekrari sayilmazdi.
        val stiff = PersonalCalibration(175f, 105f, null, 3)     // sadece 105'e inebiliyor
        val flexible = PersonalCalibration(178f, 55f, null, 3)   // 55'e iniyor

        // Ikisi de "sonuna kadar indim" dediginde p = 0
        assertEquals(0f, stiff.phaseSignal(105f), eps)
        assertEquals(0f, flexible.phaseSignal(55f), eps)

        // Ikisi de tam yukarida iken p = 1
        assertEquals(1f, stiff.phaseSignal(175f), eps)
        assertEquals(1f, flexible.phaseSignal(178f), eps)
    }

    // ---------- reset ----------

    @Test
    fun `reset toplanan her seyi temizler`() {
        val c = collector()
        repeat(3) { c.doRep(170f, 70f) }
        assertNotNull(c.doRep(170f, 70f).calibration)

        c.reset()
        val afterReset = c.doRep(170f, 70f)

        assertEquals(1, afterReset.completedReps)
        assertNull(afterReset.calibration)
        assertFalse(afterReset.isComplete)
    }

    // ---------- Medyan yardimcisi ----------

    @Test
    fun `medyan tek ve cift eleman sayisinda dogru`() {
        assertEquals(2f, listOf(3f, 1f, 2f).median(), eps)
        assertEquals(2.5f, listOf(4f, 1f, 2f, 3f).median(), eps)
        assertEquals(7f, listOf(7f).median(), eps)
    }
}
