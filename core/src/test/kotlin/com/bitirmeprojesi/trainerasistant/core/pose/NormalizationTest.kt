package com.bitirmeprojesi.trainerasistant.core.pose

import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_ELBOW
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_HIP
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_SHOULDER
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_WRIST
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_HIP
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_SHOULDER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * test-vectors.md Bolum 3 — N1-N6 + olcek degismezligi.
 *
 * Vektorler image-normalized koordinatta (x/h, y/h) verilmis. Testte `imageHeight = 1`
 * kullaniliyor, boylece girdi degerleri dogrudan o koordinat sistemine denk geliyor.
 * Gercek piksel degerleriyle ayni sonucun ciktigi ayrica test ediliyor
 * (bkz. `cozunurluk degismezligi`).
 */
class NormalizationTest {

    private val eps = 1e-4f

    private fun frame(
        vararg points: Triple<LandmarkType, Pair<Float, Float>, Float>,
        imageHeight: Int = 1,
    ): PoseFrame = PoseFrame(
        landmarks = points.associate { (type, xy, likelihood) ->
            type to Landmark(xy.first, xy.second, likelihood)
        },
        imageWidth = imageHeight,
        imageHeight = imageHeight,
        timestampNanos = 0L
    )

    private infix fun LandmarkType.at(xy: Pair<Float, Float>) = Triple(this, xy, 0.9f)
    private fun LandmarkType.weak(xy: Pair<Float, Float>) = Triple(this, xy, 0.3f)

    /** HAM girdi noktasi. [NormPoint] degil: o, cikti tipidir — ikisini karistirmamak icin. */
    private data class P(override val x: Float, override val y: Float) : Point2D

    /** test-vectors.md §3 girdi iskeleti. */
    private fun baseFrame(vararg extra: Triple<LandmarkType, Pair<Float, Float>, Float>) = frame(
        LEFT_SHOULDER at (0.40f to 0.30f),
        RIGHT_SHOULDER at (0.60f to 0.30f),
        LEFT_HIP at (0.45f to 0.55f),
        RIGHT_HIP at (0.55f to 0.55f),
        *extra
    )

    // ---------- Ara degerler ----------

    @Test
    fun `torso uzunlugu capa noktalarindan hesaplanir`() {
        // mid_shoulder = (0.50, 0.30), mid_hip = (0.50, 0.55) -> torso = 0.25
        val basis = baseFrame().normalizationBasis()!!

        assertEquals(0.25f, basis.torsoLength, eps)
    }

    // ---------- N1-N4: normalize koordinat donusumu ----------

    @Test
    fun `N1 - origin mid_hip`() {
        val basis = baseFrame().normalizationBasis()!!
        val p = basis.normalize(P(0.50f, 0.55f))

        assertEquals(0.0f, p.x, eps)
        assertEquals(0.0f, p.y, eps)
    }

    @Test
    fun `N2 - omuz tam bir torso yukarida, y NEGATIF`() {
        // KRITIK VEKTOR: isaret ters cikarsa y ekseni yonu yanlis anlasilmistir ve
        // butun "kalca yuksekligi" kurallari sessizce ters doner.
        val basis = baseFrame().normalizationBasis()!!
        val p = basis.normalize(P(0.50f, 0.30f))

        assertEquals(0.0f, p.x, eps)
        assertEquals(-1.0f, p.y, eps)
    }

    @Test
    fun `N3 - yatay olcek`() {
        val basis = baseFrame().normalizationBasis()!!
        val p = basis.normalize(P(0.75f, 0.55f))

        assertEquals(1.0f, p.x, eps)
        assertEquals(0.0f, p.y, eps)
    }

    @Test
    fun `N4 - asagi yon POZITIF`() {
        val basis = baseFrame().normalizationBasis()!!
        val p = basis.normalize(P(0.50f, 0.80f))

        assertEquals(0.0f, p.x, eps)
        assertEquals(1.0f, p.y, eps)
    }

    // ---------- Olcek degismezligi ----------

    @Test
    fun `olcek degismezligi - iskelet 2x buyuyup otelenince normalize degerler ayni kalir`() {
        // Kisi kameraya yaklasti VE boyu daha uzun. Ham piksellerin hepsi degisti.
        // test-vectors.md §3: 2x buyutme + (0.1, 0.1) oteleme.
        val scaled = frame(
            LEFT_SHOULDER at (0.90f to 0.70f),
            RIGHT_SHOULDER at (1.30f to 0.70f),
            LEFT_HIP at (1.00f to 1.20f),
            RIGHT_HIP at (1.20f to 1.20f)
        )
        val basis = scaled.normalizationBasis()!!

        assertEquals(0.50f, basis.torsoLength, eps)

        // N1-N4'un 2x + oteleme karsiliklari AYNI sonucu vermeli.
        fun t(x: Float, y: Float) = P(x * 2f + 0.1f, y * 2f + 0.1f)

        basis.normalize(t(0.50f, 0.55f)).let {   // N1
            assertEquals(0.0f, it.x, eps); assertEquals(0.0f, it.y, eps)
        }
        basis.normalize(t(0.50f, 0.30f)).let {   // N2
            assertEquals(0.0f, it.x, eps); assertEquals(-1.0f, it.y, eps)
        }
        basis.normalize(t(0.75f, 0.55f)).let {   // N3
            assertEquals(1.0f, it.x, eps); assertEquals(0.0f, it.y, eps)
        }
        basis.normalize(t(0.50f, 0.80f)).let {   // N4
            assertEquals(0.0f, it.x, eps); assertEquals(1.0f, it.y, eps)
        }
    }

    @Test
    fun `cozunurluk degismezligi - 480p ve 1080p ayni sonucu verir`() {
        // Ayni sahne, iki farkli cihaz. Adim 1'in (x/image_height) varlik sebebi bu.
        fun atHeight(h: Int) = frame(
            LEFT_SHOULDER at (0.40f * h to 0.30f * h),
            RIGHT_SHOULDER at (0.60f * h to 0.30f * h),
            LEFT_HIP at (0.45f * h to 0.55f * h),
            RIGHT_HIP at (0.55f * h to 0.55f * h),
            LEFT_ELBOW at (0.75f * h to 0.55f * h),
            imageHeight = h
        )

        val small = atHeight(480)
        val large = atHeight(1080)

        val pSmall = small.normalized(LEFT_ELBOW, small.normalizationBasis()!!)!!
        val pLarge = large.normalized(LEFT_ELBOW, large.normalizationBasis()!!)!!

        assertEquals(pSmall.x, pLarge.x, eps)
        assertEquals(pSmall.y, pLarge.y, eps)
        // N3 ile ayni nokta: tam 1 torso sagda
        assertEquals(1.0f, pLarge.x, eps)
        assertEquals(0.0f, pLarge.y, eps)
    }

    // ---------- N5 / N6: gecerlilik kapisi ----------

    @Test
    fun `N5 - torso 0_04 ise capa null`() {
        val f = frame(
            LEFT_SHOULDER at (0.40f to 0.51f),
            RIGHT_SHOULDER at (0.60f to 0.51f),
            LEFT_HIP at (0.45f to 0.55f),
            RIGHT_HIP at (0.55f to 0.55f)
        )

        assertNull(f.normalizationBasis())
    }

    @Test
    fun `N6 - torso 0_05 sinir dahil, hesaplanir`() {
        val f = frame(
            LEFT_SHOULDER at (0.40f to 0.05f),
            RIGHT_SHOULDER at (0.60f to 0.05f),
            LEFT_HIP at (0.45f to 0.10f),
            RIGHT_HIP at (0.55f to 0.10f)
        )
        val basis = f.normalizationBasis()

        assertNotNull(basis)
        assertEquals(0.05f, basis!!.torsoLength, eps)
    }

    // ---------- Guven kapisi ----------

    @Test
    fun `capa landmarklarindan biri guvensizse capa null`() {
        // ADR 0004: kalca veya omuz guvensizse HICBIR normalize feature uretilemez.
        val f = frame(
            LEFT_SHOULDER at (0.40f to 0.30f),
            RIGHT_SHOULDER at (0.60f to 0.30f),
            LEFT_HIP.weak(0.45f to 0.55f),
            RIGHT_HIP at (0.55f to 0.55f)
        )

        assertNull(f.normalizationBasis())
    }

    @Test
    fun `capa landmarklarindan biri eksikse capa null`() {
        val f = frame(
            LEFT_SHOULDER at (0.40f to 0.30f),
            RIGHT_SHOULDER at (0.60f to 0.30f),
            LEFT_HIP at (0.45f to 0.55f)
            // RIGHT_HIP yok
        )

        assertNull(f.normalizationBasis())
    }

    @Test
    fun `capa saglam ama hedef landmark guvensizse normalized null`() {
        val f = baseFrame(LEFT_ELBOW.weak(0.75f to 0.55f))
        val basis = f.normalizationBasis()!!

        assertNull(f.normalized(LEFT_ELBOW, basis))
    }

    @Test
    fun `hedef landmark hic yoksa normalized null`() {
        val f = baseFrame()
        val basis = f.normalizationBasis()!!

        assertNull(f.normalized(LEFT_WRIST, basis))
    }

    @Test
    fun `bos frame capa uretmez`() {
        assertNull(PoseFrame.EMPTY.normalizationBasis())
    }

    // ---------- Aci degismezligi ----------

    @Test
    fun `aci normalize koordinatta da ayni cikar`() {
        // pose-math §4: acilar zaten olcek ve oteleme degismezdir. Normalizasyonun
        // aciyi BOZMADIGININ kaniti — bozsaydi ADIM 8'in tum vektorleri gecersiz olurdu.
        val f = baseFrame(
            LEFT_ELBOW at (0.62f to 0.48f),
            LEFT_WRIST at (0.62f to 0.62f)
        )
        val basis = f.normalizationBasis()!!

        val rawAngle = angleAt(
            f[LEFT_SHOULDER]!!, f[LEFT_ELBOW]!!, f[LEFT_WRIST]!!
        )
        val normAngle = angleAt(
            f.normalized(LEFT_SHOULDER, basis)!!,
            f.normalized(LEFT_ELBOW, basis)!!,
            f.normalized(LEFT_WRIST, basis)!!
        )

        assertEquals(rawAngle, normAngle, 0.01f)
    }
}
