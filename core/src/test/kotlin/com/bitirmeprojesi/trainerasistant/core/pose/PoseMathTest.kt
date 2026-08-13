package com.bitirmeprojesi.trainerasistant.core.pose

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Vektorler `.claude/skills/pose-math/references/test-vectors.md` dosyasindan.
 * Beklenen degerler ELLE hesaplandi — implementasyonun ciktisi kopyalanmadi.
 * (Implementasyondan uretilen "beklenen deger" hicbir seyi test etmez.)
 *
 * Ayni vektorler ileride Python tarafinda da kosacak (ADIM 9 parity kontrolu).
 */
class PoseMathTest {

    private val eps = 0.01f

    /** Test icin sade nokta tipi — likelihood tasimaya gerek yok. */
    private data class P(override val x: Float, override val y: Float) : Point2D

    // ---------- angleAt: A1-A6 ----------

    @Test
    fun `A1 dik aci`() {
        assertEquals(90f, angleAt(P(0f, 0f), P(1f, 0f), P(1f, 1f)), eps)
    }

    @Test
    fun `A2 tam duz - acos burada NaN uretirdi`() {
        // Kol tam acikken (lockout) bu duruma dusuyoruz. En kritik vektor.
        assertEquals(180f, angleAt(P(0f, 0f), P(1f, 0f), P(2f, 0f)), eps)
    }

    @Test
    fun `A3 genis aci irrasyonel koordinat`() {
        assertEquals(120f, angleAt(P(0f, 0f), P(2f, 0f), P(3f, 1.7320508f)), eps)
    }

    @Test
    fun `A4 negatif koordinatli dik aci`() {
        assertEquals(90f, angleAt(P(1f, 1f), P(0f, 0f), P(1f, -1f)), eps)
    }

    @Test
    fun `A5 ust uste binen vektorler sifir aci`() {
        assertEquals(0f, angleAt(P(0f, 0f), P(1f, 0f), P(0.5f, 0f)), eps)
    }

    @Test
    fun `A6 olcek degismezligi`() {
        // A1 ile ayni geometrik iliski, 5x olcek.
        // Bu vektor gecmiyorsa normalizasyon yanlis yerde uygulaniyordur.
        assertEquals(90f, angleAt(P(3f, 4f), P(0f, 0f), P(4f, -3f)), eps)
    }

    @Test
    fun `aci hicbir girdide NaN olmaz`() {
        // acos kullanilsaydi bu dongude NaN cikardi.
        val points = listOf(0f, 0.0001f, 1f, 1000f)
        points.forEach { d ->
            val angle = angleAt(P(0f, 0f), P(1f, 0f), P(1f + d, 0f))
            assertTrue("d=$d icin NaN uretildi", !angle.isNaN())
        }
    }

    // ---------- angleToVertical: V1-V4 ----------

    @Test
    fun `V1 tam dikey sifir derece`() {
        assertEquals(0f, angleToVertical(P(0f, 0f), P(0f, 1f)), eps)
    }

    @Test
    fun `V2 tam yatay doksan derece`() {
        assertEquals(90f, angleToVertical(P(0f, 0f), P(1f, 0f)), eps)
    }

    @Test
    fun `V3 diyagonal kirkbes derece`() {
        assertEquals(45f, angleToVertical(P(0f, 0f), P(1f, 1f)), eps)
    }

    @Test
    fun `V4 sol egilim sag ile ayni`() {
        // Mutlak deger aliniyor: yon degil, sapma miktari onemli.
        assertEquals(45f, angleToVertical(P(0f, 0f), P(-1f, 1f)), eps)
    }

    // ---------- angleToHorizontal: H1-H3 ----------

    @Test
    fun `H1 tam yatay sifir derece`() {
        assertEquals(0f, angleToHorizontal(P(0f, 0f), P(1f, 0f)), eps)
    }

    @Test
    fun `H2 tam dikey doksan derece`() {
        assertEquals(90f, angleToHorizontal(P(0f, 0f), P(0f, 1f)), eps)
    }

    @Test
    fun `H3 diyagonal kirkbes derece`() {
        assertEquals(45f, angleToHorizontal(P(0f, 0f), P(1f, 1f)), eps)
    }

    // ---------- distance ----------

    @Test
    fun `mesafe pisagor`() {
        assertEquals(5f, distance(P(0f, 0f), P(3f, 4f)), eps)
    }

    @Test
    fun `ayni noktanin mesafesi sifir`() {
        assertEquals(0f, distance(P(2f, 3f), P(2f, 3f)), eps)
    }
}
