package com.bitirmeprojesi.trainerasistant.core.pose

import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_ELBOW
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_SHOULDER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PoseSmootherTest {

    private val height = 1000
    private val frameNanos = 66_700_000L   // ~15 FPS

    private fun frame(
        x: Float,
        y: Float = 500f,
        likelihood: Float = 0.9f,
        timestampNanos: Long,
        type: LandmarkType = LEFT_ELBOW,
    ) = PoseFrame(
        landmarks = mapOf(type to Landmark(x, y, likelihood)),
        imageWidth = height,
        imageHeight = height,
        timestampNanos = timestampNanos
    )

    private fun PoseFrame.x(type: LandmarkType = LEFT_ELBOW) = this[type]!!.x

    // ---------- Temel davranis ----------

    @Test
    fun `ilk frame degismeden gecer`() {
        val smoother = PoseSmoother()
        val out = smoother.smooth(frame(x = 500f, timestampNanos = 0L))

        assertEquals(500f, out.x(), 1e-3f)
    }

    @Test
    fun `frame ustverisi korunur`() {
        val smoother = PoseSmoother()
        val input = frame(x = 500f, timestampNanos = 123L)
        val out = smoother.smooth(input)

        assertEquals(input.imageWidth, out.imageWidth)
        assertEquals(input.imageHeight, out.imageHeight)
        assertEquals(input.timestampNanos, out.timestampNanos)
        assertEquals(0.9f, out[LEFT_ELBOW]!!.likelihood, 1e-6f)
    }

    @Test
    fun `titreme bastirilir`() {
        // Landmark 500 ve 508 piksel arasinda salaniyor (tipik ML Kit gurultusu).
        val smoother = PoseSmoother()
        val outputs = mutableListOf<Float>()
        repeat(20) { i ->
            val raw = if (i % 2 == 0) 500f else 508f
            outputs += smoother.smooth(frame(x = raw, timestampNanos = i * frameNanos)).x()
        }

        val settled = outputs.takeLast(6)
        val amplitude = settled.max() - settled.min()

        assertTrue("ham genlik 8 px, filtreli genlik kucuk olmali: $amplitude", amplitude < 4f)
    }

    @Test
    fun `sabit girdide sapma olmaz`() {
        val smoother = PoseSmoother()
        var last = 0f
        repeat(10) { i ->
            last = smoother.smooth(frame(x = 500f, timestampNanos = i * frameNanos)).x()
        }

        assertEquals(500f, last, 1e-2f)
    }

    // ---------- Guven kapisi ----------

    @Test
    fun `guvensiz landmark filtreyi beslemez ve ham gecer`() {
        val smoother = PoseSmoother()
        // Once saglam bir gecmis olustur
        repeat(5) { i -> smoother.smooth(frame(x = 500f, timestampNanos = i * frameNanos)) }

        // Guvensiz ve cok uzakta bir olcum geldi
        val weak = smoother.smooth(
            frame(x = 900f, likelihood = 0.3f, timestampNanos = 5 * frameNanos)
        )
        assertEquals("guvensiz deger ham gecmeli", 900f, weak.x(), 1e-3f)

        // Filtre bu degeri YUTMAMALI: saglam olcum geri geldiginde 500 civarinda olmali,
        // 900'e dogru cekilmis olmamali.
        val back = smoother.smooth(frame(x = 500f, timestampNanos = 6 * frameNanos)).x()

        assertTrue("filtre durumu bozulmamali, olculen: $back", abs(back - 500f) < 5f)
    }

    // ---------- Kesinti / reset ----------

    @Test
    fun `500 ms uzeri kesintide filtre sifirlanir`() {
        val smoother = PoseSmoother()
        repeat(5) { i -> smoother.smooth(frame(x = 500f, timestampNanos = i * frameNanos)) }

        // 600 ms sonra cok farkli bir konumda geri geldi
        val gapNanos = 5 * frameNanos + 600_000_000L
        val out = smoother.smooth(frame(x = 800f, timestampNanos = gapNanos)).x()

        // Sifirlandigi icin ilk ornek gibi davranmali: aynen gecmeli.
        assertEquals(800f, out, 1e-3f)
    }

    @Test
    fun `500 ms altindaki kesintide filtre korunur`() {
        val smoother = PoseSmoother()
        repeat(5) { i -> smoother.smooth(frame(x = 500f, timestampNanos = i * frameNanos)) }

        val gapNanos = 5 * frameNanos + 200_000_000L
        val out = smoother.smooth(frame(x = 800f, timestampNanos = gapNanos)).x()

        // Gecmis korundugu icin 800'e tam gitmemeli.
        assertNotEquals(800f, out)
        assertTrue("gecmis korunmali: $out", out < 800f)
    }

    @Test
    fun `reset butun filtreleri temizler`() {
        val smoother = PoseSmoother()
        repeat(5) { i -> smoother.smooth(frame(x = 500f, timestampNanos = i * frameNanos)) }
        smoother.reset()

        val out = smoother.smooth(frame(x = 800f, timestampNanos = 5 * frameNanos)).x()

        assertEquals(800f, out, 1e-3f)
    }

    @Test
    fun `zaman geriye giderse filtre sifirlanir`() {
        // Kamera yeniden baslarsa sensor zaman damgasi geriye atlayabilir.
        val smoother = PoseSmoother()
        repeat(5) { i -> smoother.smooth(frame(x = 500f, timestampNanos = 1_000_000_000L + i * frameNanos)) }

        val out = smoother.smooth(frame(x = 800f, timestampNanos = 0L)).x()

        assertEquals(800f, out, 1e-3f)
    }

    // ---------- Landmark bagimsizligi ----------

    @Test
    fun `her landmark kendi filtresini tutar`() {
        val smoother = PoseSmoother()

        // Iki landmark, biri sabit digeri hareketli
        repeat(6) { i ->
            val f = PoseFrame(
                landmarks = mapOf(
                    LEFT_ELBOW to Landmark(500f, 500f, 0.9f),
                    LEFT_SHOULDER to Landmark(100f + i * 40f, 300f, 0.9f)
                ),
                imageWidth = height,
                imageHeight = height,
                timestampNanos = i * frameNanos
            )
            smoother.smooth(f)
        }

        val last = smoother.smooth(
            PoseFrame(
                landmarks = mapOf(
                    LEFT_ELBOW to Landmark(500f, 500f, 0.9f),
                    LEFT_SHOULDER to Landmark(340f, 300f, 0.9f)
                ),
                imageWidth = height,
                imageHeight = height,
                timestampNanos = 6 * frameNanos
            )
        )

        // Sabit olan sabit kalmali, hareketli olan hareketi izlemeli.
        assertEquals(500f, last.x(LEFT_ELBOW), 1e-2f)
        assertTrue("hareketli landmark ilerlemeli", last.x(LEFT_SHOULDER) > 200f)
    }

    // ---------- Sinir durumlar ----------

    @Test
    fun `bos frame aynen doner`() {
        val smoother = PoseSmoother()
        val out = smoother.smooth(PoseFrame.EMPTY)

        assertSame(PoseFrame.EMPTY, out)
    }

    @Test
    fun `cozunurluk degismezligi - ayni sahne ayni oranli sonucu verir`() {
        // Filtre image-normalized birimde calisiyor; ayni hareket 480p ve 1080p'de
        // ayni ORANSAL sonucu vermeli. Pikselde filtreleseydik beta cihaza gore degisirdi.
        fun runAt(h: Int): Float {
            val smoother = PoseSmoother()
            var out = 0f
            repeat(8) { i ->
                val raw = (if (i % 2 == 0) 0.50f else 0.52f) * h
                out = smoother.smooth(
                    PoseFrame(
                        landmarks = mapOf(LEFT_ELBOW to Landmark(raw, 0.5f * h, 0.9f)),
                        imageWidth = h,
                        imageHeight = h,
                        timestampNanos = i * frameNanos
                    )
                ).x()
            }
            return out / h
        }

        assertEquals(runAt(480), runAt(1080), 1e-4f)
    }

    @Test
    fun `ayni girdi ayni ciktiyi verir`() {
        val values = listOf(500f, 520f, 540f, 535f, 560f)
        fun run(): List<Float> {
            val smoother = PoseSmoother()
            return values.mapIndexed { i, v ->
                smoother.smooth(frame(x = v, timestampNanos = i * frameNanos)).x()
            }
        }

        assertEquals(run(), run())
    }
}
