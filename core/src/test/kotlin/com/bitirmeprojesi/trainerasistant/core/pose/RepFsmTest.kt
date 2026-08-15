package com.bitirmeprojesi.trainerasistant.core.pose

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `exercise-spec` Bolum 3 + `pushup.md` -> `rep_fsm`.
 *
 * Sentetik faz sinyaliyle test ediliyor: gercek poz verisi gerekmiyor, cunku FSM
 * yalnizca `p in [0,1]` goruyor. Bu, motorun egzersizden bagimsiz oldugunun da
 * dolayli kaniti.
 */
class RepFsmTest {

    private val eps = 1e-3f
    private val frameNanos = 66_700_000L      // ~15 FPS

    private var clock = 0L

    private fun fsm() = RepFsm()

    /** Tek bir p ornegi besler. */
    private fun RepFsm.feed(p: Float?): RepSummary? {
        val result = update(p, clock)
        clock += frameNanos
        return result
    }

    /** p'yi [from] -> [to] arasinda [steps] adimda tarar. */
    private fun RepFsm.ramp(from: Float, to: Float, steps: Int = 8): RepSummary? {
        var last: RepSummary? = null
        repeat(steps) { i ->
            val p = from + (to - from) * (i + 1) / steps
            feed(p)?.let { last = it }
        }
        return last
    }

    /** Tam bir tekrar: tepede basla, dibe in, tepeye don. */
    private fun RepFsm.fullRep(bottom: Float = 0.1f): RepSummary? {
        feed(1.0f)
        ramp(1.0f, bottom)
        return ramp(bottom, 1.0f)
    }

    // ---------- Temel sayim ----------

    @Test
    fun `tam tekrar sayilir`() {
        val f = fsm()
        val summary = f.fullRep()

        assertNotNull(summary)
        assertEquals(RepOutcome.COUNTED, summary!!.outcome)
        assertTrue(summary.isCounted)
        assertEquals(1, f.repCount)
        assertEquals(RepState.TOP, f.state)
    }

    @Test
    fun `ardisik tekrarlar dogru sayilir`() {
        val f = fsm()
        repeat(5) { f.fullRep() }

        assertEquals(5, f.repCount)
    }

    @Test
    fun `baslangic durumu TOP`() {
        assertEquals(RepState.TOP, fsm().state)
        assertEquals(0, fsm().repCount)
    }

    @Test
    fun `durumlar sirasiyla gezilir`() {
        val f = fsm()
        // Adimlar arasi 200 ms: toplam sure min_duration (0.4 sn) esigini gecsin,
        // yoksa gecisler dogru olsa da tekrar TOO_FAST olarak elenir.
        val step = 200_000_000L

        f.feed(1.0f); clock += step
        assertEquals(RepState.TOP, f.state)

        f.feed(0.80f); clock += step
        assertEquals(RepState.DESCENDING, f.state)

        f.feed(0.20f); clock += step
        assertEquals(RepState.BOTTOM, f.state)

        f.feed(0.50f); clock += step
        assertEquals(RepState.ASCENDING, f.state)

        f.feed(0.95f)
        assertEquals(RepState.TOP, f.state)
        assertEquals(1, f.repCount)
    }

    // ---------- HISTEREZIS: cift sayim yok ----------

    @Test
    fun `ust esikte titreme CIFT SAYIM uretmez`() {
        // ADIM 15'in en kritik testi. Tek esik kullanilsaydi kullanici 0.90
        // civarinda titrerken sayac saniyede birkac kez artardi.
        val f = fsm()
        f.fullRep()
        assertEquals(1, f.repCount)

        repeat(20) {
            f.feed(0.88f)
            f.feed(0.92f)
        }

        assertEquals("titreme yeni tekrar uretmemeli", 1, f.repCount)
        assertEquals(RepState.TOP, f.state)
    }

    @Test
    fun `TOP cikis esiginde titreme yeni tekrar baslatmaz`() {
        // 0.86-0.89 bandi: enter_descend (0.85) ile exit_top (0.90) ARASI.
        // Bu bant bilincli olarak "olu bolge" — hicbir gecis tetiklemez.
        val f = fsm()
        repeat(20) {
            f.feed(0.86f)
            f.feed(0.89f)
        }

        assertEquals(RepState.TOP, f.state)
        assertEquals(0, f.repCount)
    }

    @Test
    fun `alt esikte titreme tek tekrar uretir`() {
        val f = fsm()
        f.feed(1.0f)
        f.ramp(1.0f, 0.25f)

        // Dipte 0.32-0.38 arasi titriyor: enter_bottom (0.30) ile exit_bottom (0.40) arasi
        repeat(20) {
            f.feed(0.32f)
            f.feed(0.38f)
        }
        val summary = f.ramp(0.38f, 1.0f)

        assertEquals(RepOutcome.COUNTED, summary!!.outcome)
        assertEquals(1, f.repCount)
    }

    // ---------- Gecerlilik kapilari ----------

    @Test
    fun `yeterince inilmezse INSUFFICIENT_ROM`() {
        // 1.0 -> 0.5 -> 1.0: ROM 0.5, min_rom 0.55'in altinda.
        val f = fsm()
        f.feed(1.0f)
        f.ramp(1.0f, 0.50f)
        val summary = f.ramp(0.50f, 1.0f)

        assertEquals(RepOutcome.INSUFFICIENT_ROM, summary!!.outcome)
        assertEquals("sayilmamali", 0, f.repCount)
    }

    @Test
    fun `dibe inmeden geri cikilirsa INSUFFICIENT_ROM`() {
        // DESCENDING'den dogrudan tepeye donus — BOTTOM'a hic ugranmadi.
        val f = fsm()
        f.feed(1.0f)
        f.feed(0.70f)
        val summary = f.feed(0.95f)

        assertEquals(RepOutcome.INSUFFICIENT_ROM, summary!!.outcome)
        assertEquals(0, f.repCount)
        assertEquals(RepState.TOP, f.state)
    }

    @Test
    fun `cok hizli tekrar TOO_FAST`() {
        // Tam derinlige inildi (ROM kapisi gecildi) ama dort frame'de: ~0.27 sn,
        // min_duration 0.4'un altinda. ROM saglam olmasaydi INSUFFICIENT_ROM
        // bildirilirdi — kapi sirasi bunu boyle istiyor.
        val f = fsm()
        f.feed(1.0f)
        f.feed(0.10f)     // inise gec
        f.feed(0.10f)     // BOTTOM
        f.feed(0.50f)     // ASCENDING
        val summary = f.feed(0.95f)

        assertEquals(RepOutcome.TOO_FAST, summary!!.outcome)
        assertEquals(0.9f, summary.rom, eps)
        assertEquals(0, f.repCount)
    }

    @Test
    fun `cok uzun tekrar TIMED_OUT`() {
        val f = fsm()
        f.feed(1.0f)
        f.feed(0.20f)

        // 11 saniye dipte bekle
        clock += 11_000_000_000L
        val summary = f.feed(0.20f)

        assertEquals(RepOutcome.TIMED_OUT, summary!!.outcome)
        assertEquals(0, f.repCount)
        assertEquals(RepState.TOP, f.state)
    }

    @Test
    fun `sinyal kesintisi 200 ms'yi asarsa SIGNAL_LOST`() {
        val f = fsm()
        f.feed(1.0f)
        f.ramp(1.0f, 0.10f)

        // 5 frame null = ~333 ms > 200 ms
        repeat(5) { f.feed(null) }

        val summary = f.ramp(0.10f, 1.0f)

        assertEquals(RepOutcome.SIGNAL_LOST, summary!!.outcome)
        assertEquals("guvenilmez olcum sayilmamali", 0, f.repCount)
    }

    @Test
    fun `kisa sinyal kesintisi tekrari gecersiz kilmaz`() {
        // 2 frame = ~133 ms, esigin altinda.
        val f = fsm()
        f.feed(1.0f)
        f.ramp(1.0f, 0.10f)
        repeat(2) { f.feed(null) }
        val summary = f.ramp(0.10f, 1.0f)

        assertEquals(RepOutcome.COUNTED, summary!!.outcome)
        assertEquals(1, f.repCount)
    }

    @Test
    fun `kapilar oncelik sirasinda degerlendirilir`() {
        // Hem sinyal kesintisi hem yetersiz ROM var. Once sinyal kaybi bildirilmeli:
        // olcum guvenilmezse ROM degeri de guvenilmez, "yeterince inmedin" demek
        // yanlis teshis olurdu.
        val f = fsm()
        f.feed(1.0f)
        f.ramp(1.0f, 0.50f)
        repeat(5) { f.feed(null) }
        val summary = f.ramp(0.50f, 1.0f)

        assertEquals(RepOutcome.SIGNAL_LOST, summary!!.outcome)
    }

    // ---------- HOLD ----------

    @Test
    fun `null sinyal durumu DEGISTIRMEZ`() {
        // pose-math Bolum 2: faz sinyali null olursa FSM HOLD'a gecer.
        val f = fsm()
        f.feed(1.0f)
        // Bir frame = BIR gecis. Bu kare TOP -> DESCENDING yapar; BOTTOM kontrolu
        // sonraki kareye kalir. Hizli harekette durum ATLANMAZ, bir kare gecikir.
        f.feed(0.20f)
        assertEquals(RepState.DESCENDING, f.state)

        f.feed(0.20f)
        assertEquals(RepState.BOTTOM, f.state)

        f.feed(null)
        assertEquals("HOLD: durum korunmali", RepState.BOTTOM, f.state)
    }

    @Test
    fun `uzun HOLD sirasinda da zaman asimi isler`() {
        // Sinyal kesikken kullanici kadrajdan cikmis olabilir; makine sonsuza kadar
        // devam eden bir tekrarda takili kalmamali.
        val f = fsm()
        f.feed(1.0f)
        f.feed(0.20f)

        clock += 11_000_000_000L
        val summary = f.feed(null)

        assertEquals(RepOutcome.TIMED_OUT, summary!!.outcome)
        assertEquals(RepState.TOP, f.state)
    }

    @Test
    fun `TOP'ta null sinyal olay uretmez`() {
        val f = fsm()

        assertNull(f.feed(null))
        assertEquals(RepState.TOP, f.state)
    }

    // ---------- Ozet degerleri ----------

    @Test
    fun `ozet sure ve ROM degerlerini tasir`() {
        val f = fsm()
        f.feed(1.0f)
        f.ramp(1.0f, 0.0f, steps = 10)
        val summary = f.ramp(0.0f, 1.0f, steps = 10)!!

        assertEquals(1.0f, summary.phaseSignalMax, eps)
        assertEquals(0.0f, summary.phaseSignalMin, eps)
        assertEquals(1.0f, summary.rom, eps)
        // Rep p=0.8'de basladi (1.0 esigin ustunde, 0.9 da oyle) ve son karede bitti:
        // 18 frame araligi x 66.7 ms
        assertEquals(1.20f, summary.durationSeconds, 0.02f)
        assertEquals("hicbir frame kaybolmadi", 1.0f, summary.validFrameRatio, eps)
    }

    @Test
    fun `eccentric ve concentric sureler ayrilir`() {
        val f = fsm()
        f.feed(1.0f)
        f.ramp(1.0f, 0.0f, steps = 10)     // inis
        val summary = f.ramp(0.0f, 1.0f, steps = 5)!!   // cikis, yarisi kadar frame

        assertTrue(
            "inis cikistan uzun olmali: ${summary.eccentricSeconds} vs ${summary.concentricSeconds}",
            summary.eccentricSeconds > summary.concentricSeconds
        )
        assertEquals(
            summary.durationSeconds,
            summary.eccentricSeconds + summary.concentricSeconds,
            eps
        )
    }

    @Test
    fun `gecerli frame orani bildirilir`() {
        val f = fsm()
        f.feed(1.0f)
        f.ramp(1.0f, 0.10f, steps = 8)
        repeat(2) { f.feed(null) }
        val summary = f.ramp(0.10f, 1.0f, steps = 8)!!

        // Iki frame kayboldu: oran 1'in altinda ama ML esigi olan %80'in ustunde.
        // Kesin sayi rep'in tam olarak hangi karede basladigina bagli, o yuzden
        // araliga bakiyoruz — kirilgan bir esitlik testi yerine anlamli bir kapi.
        assertTrue("kayip olmali: ${summary.validFrameRatio}", summary.validFrameRatio < 1.0f)
        assertTrue("cogunluk gecerli olmali", summary.validFrameRatio > 0.8f)
    }

    // ---------- Konfigurasyon ----------

    @Test(expected = IllegalArgumentException::class)
    fun `ust esikler esitse histerezis kaybolur ve reddedilir`() {
        RepFsmConfig(enterDescend = 0.90f, exitTop = 0.90f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `alt esikler esitse reddedilir`() {
        RepFsmConfig(enterBottom = 0.30f, exitBottom = 0.30f)
    }

    @Test
    fun `motor genel - farkli esiklerle ayni kod calisir`() {
        // "Yeni egzersiz eklemek kod yazmak degil" iddiasinin testi.
        // Daha gevsek esiklerle sig bir tekrar artik sayilmali.
        val loose = RepFsmConfig(minRom = 0.30f)
        val f = RepFsm(loose)

        f.feed(1.0f)
        f.ramp(1.0f, 0.50f)
        val summary = f.ramp(0.50f, 1.0f)!!

        assertEquals(RepOutcome.COUNTED, summary.outcome)
        assertEquals(1, f.repCount)
    }

    // ---------- reset ----------

    @Test
    fun `reset sayaci ve durumu sifirlar`() {
        val f = fsm()
        f.fullRep()
        f.feed(1.0f)
        f.feed(0.20f)

        f.reset()

        assertEquals(0, f.repCount)
        assertEquals(RepState.TOP, f.state)
    }
}
