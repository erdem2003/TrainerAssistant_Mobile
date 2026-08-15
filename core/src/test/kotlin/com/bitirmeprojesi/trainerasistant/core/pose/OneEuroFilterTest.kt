package com.bitirmeprojesi.trainerasistant.core.pose

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * test-vectors.md Bolum 5 — E1-E5.
 */
class OneEuroFilterTest {

    /** 15 FPS'lik tipik frame araligi. */
    private val dt = 0.0667f

    private fun filter() = OneEuroFilter()

    /** Bir dizi orneği verilen dt'lerle suzer, tum ciktilari dondurur. */
    private fun run(values: List<Float>, dts: List<Float>): List<Float> {
        val f = filter()
        return values.mapIndexed { i, v -> f.filter(v, dts[i]) }
    }

    // ---------- E1 ----------

    @Test
    fun `E1 - ilk ornek aynen gecer`() {
        // Gecmis yok: filtrelenecek bir sey de yok. Burada bir varsayilan uretmek
        // (ornegin 0'dan baslamak) ilk frame'de sahte bir sicrama yaratirdi.
        assertEquals(1.0f, filter().filter(1.0f, dt), 1e-6f)
    }

    @Test
    fun `hic ornek gormeden lastOutput null`() {
        assertNull(filter().lastOutput)
    }

    // ---------- E2 ----------

    @Test
    fun `E2 - sabit girdide sapma olmaz`() {
        val f = filter()
        repeat(10) { f.filter(1.0f, dt) }

        assertEquals(1.0f, f.filter(1.0f, dt), 1e-6f)
    }

    // ---------- E3 ----------

    @Test
    fun `E3 - basamak girdide monoton artis, overshoot yok`() {
        val f = filter()
        f.filter(0.0f, dt)

        var previous = 0.0f
        repeat(20) {
            val out = f.filter(1.0f, dt)

            assertTrue("cikti monoton artmali: $previous -> $out", out > previous)
            assertTrue("overshoot yok: $out", out <= 1.0f + 1e-6f)
            previous = out
        }
        // 20 frame (~1.3 sn) sonunda hedefe yaklasmis olmali
        assertTrue("hedefe yakinsamali, kaldi: $previous", previous > 0.95f)
    }

    // ---------- E4 ----------

    @Test
    fun `E4 - reset sonrasi ayni girdi birebir ayni ciktiyi verir`() {
        // KRITIK: durum siziyorsa ayni girdi farkli cikti verir. Kotlin-Python parity
        // farklarinin en sinsi kaynagi budur.
        val values = listOf(0.0f, 0.3f, 0.7f, 0.65f, 0.9f)
        val f = filter()

        val first = values.map { f.filter(it, dt) }
        f.reset()
        val second = values.map { f.filter(it, dt) }

        assertEquals(first, second)
    }

    @Test
    fun `reset sonrasi lastOutput tekrar null`() {
        val f = filter()
        f.filter(1.0f, dt)
        f.reset()

        assertNull(f.lastOutput)
    }

    // ---------- E5 ----------

    @Test
    fun `E5 - degisken dt farkli cikti uretir`() {
        // Bu bir "gecmesi gereken" test degil, KANIT testi: ciktilar ayni cikarsa
        // implementasyon dt'yi kullanmiyor, sabit FPS varsayiyordur.
        val values = listOf(0.0f, 0.2f, 0.4f, 0.6f)

        val fixed = run(values, listOf(dt, dt, dt, dt))
        val variable = run(values, listOf(dt, dt, 0.133f, dt))

        assertNotEquals(fixed.last(), variable.last())
        assertTrue(
            "fark anlamli olmali: ${fixed.last()} vs ${variable.last()}",
            abs(fixed.last() - variable.last()) > 1e-4f
        )
    }

    // ---------- Davranis ----------

    @Test
    fun `hizli harekette filtre hafifler, yavasta agirlasir`() {
        // One-Euro'nun tum varlik sebebi. Ayni basamak, iki farkli hiz gecmisi:
        // hizli hareket eden sinyalde cikti girdiye daha cok yaklasmali.
        val slow = filter()
        slow.filter(0.0f, dt)
        repeat(5) { slow.filter(0.0f, dt) }        // durgun gecmis
        val slowOut = slow.filter(1.0f, dt)

        val fast = filter()
        var v = 0.0f
        fast.filter(v, dt)
        repeat(5) { v += 1.0f; fast.filter(v, dt) } // hizli gecmis
        val fastOut = fast.filter(v + 1.0f, dt)

        // Hizli olan hedefine oransal olarak daha yakin kapanir.
        val slowGap = abs(1.0f - slowOut) / 1.0f
        val fastGap = abs((v + 1.0f) - fastOut) / 1.0f

        assertTrue(
            "hizli harekette daha az filtrelenmeli (yavas: $slowGap, hizli: $fastGap)",
            fastGap < slowGap
        )
    }

    @Test
    fun `dt sifir veya negatifse son cikti korunur, durum bozulmaz`() {
        val f = filter()
        f.filter(1.0f, dt)
        val stable = f.filter(2.0f, dt)

        assertEquals(stable, f.filter(9.0f, 0.0f), 1e-6f)
        assertEquals(stable, f.filter(9.0f, -0.1f), 1e-6f)
        // Durum bozulmadi: normal dt ile devam edebilmeli
        assertNotEquals(stable, f.filter(3.0f, dt))
    }

    @Test
    fun `gurultu bastirilir - salinim genligi kucululur`() {
        val f = filter()
        val outputs = mutableListOf<Float>()
        repeat(20) { i ->
            outputs += f.filter(if (i % 2 == 0) 0.0f else 0.04f, dt)
        }

        // Ham genlik 0.04. Filtre oturduktan sonra genlik belirgin sekilde kucuk olmali.
        val settled = outputs.takeLast(6)
        val amplitude = settled.max() - settled.min()

        assertTrue("genlik bastirilmali, olculen: $amplitude", amplitude < 0.02f)
    }
}
