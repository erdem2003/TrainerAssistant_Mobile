package com.bitirmeprojesi.trainerasistant.core.pose

import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_ELBOW
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_SHOULDER
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_WRIST
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_SHOULDER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PoseFrameTest {

    private fun frameOf(vararg entries: Pair<LandmarkType, Float>): PoseFrame =
        PoseFrame(
            landmarks = entries.associate { (type, likelihood) ->
                type to Landmark(x = 100f, y = 200f, likelihood = likelihood)
            },
            imageWidth = 480,
            imageHeight = 640,
            timestampNanos = 1_000_000L
        )

    // ---------- Erisim ----------

    @Test
    fun `var olmayan landmark null doner`() {
        val frame = frameOf(LEFT_SHOULDER to 0.9f)

        assertNull(frame[LEFT_ELBOW])
    }

    @Test
    fun `var olan landmark degerleriyle doner`() {
        val frame = frameOf(LEFT_SHOULDER to 0.9f)

        val landmark = frame[LEFT_SHOULDER]
        assertEquals(100f, landmark?.x)
        assertEquals(200f, landmark?.y)
        assertEquals(0.9f, landmark?.likelihood)
    }

    // ---------- Guven esigi ----------

    @Test
    fun `esik degeri dahildir`() {
        // Tam 0.5 KABUL edilir. Bu sinir pose-math'te "0.5 altindaki reddedilir"
        // olarak tanimli; "0.5 ve alti" degil.
        val frame = frameOf(LEFT_SHOULDER to 0.5f)

        assertTrue(frame.isReliable(LEFT_SHOULDER))
    }

    @Test
    fun `esigin hemen altindaki deger reddedilir`() {
        val frame = frameOf(LEFT_SHOULDER to 0.49f)

        assertFalse(frame.isReliable(LEFT_SHOULDER))
    }

    @Test
    fun `olmayan landmark guvenilir sayilmaz`() {
        val frame = frameOf(LEFT_SHOULDER to 0.9f)

        // Landmark yoksa "guvenilir degil" demek dogru davranis;
        // exception firlatmak ya da true donmek degil.
        assertFalse(frame.isReliable(LEFT_ELBOW))
    }

    // ---------- Coklu kontrol ----------

    @Test
    fun `tum noktalar guvenilirse true doner`() {
        val frame = frameOf(
            LEFT_SHOULDER to 0.9f,
            LEFT_ELBOW to 0.8f,
            LEFT_WRIST to 0.7f
        )

        assertTrue(frame.areReliable(LEFT_SHOULDER, LEFT_ELBOW, LEFT_WRIST))
    }

    @Test
    fun `tek bir zayif nokta tumunu gecersiz kilar`() {
        // elbow_angle icin uc nokta gerekiyor; biri belirsizse aci hesaplanamaz.
        val frame = frameOf(
            LEFT_SHOULDER to 0.9f,
            LEFT_ELBOW to 0.3f,      // zayif
            LEFT_WRIST to 0.9f
        )

        assertFalse(frame.areReliable(LEFT_SHOULDER, LEFT_ELBOW, LEFT_WRIST))
    }

    @Test
    fun `eksik nokta tumunu gecersiz kilar`() {
        val frame = frameOf(
            LEFT_SHOULDER to 0.9f,
            LEFT_ELBOW to 0.9f
            // LEFT_WRIST hic yok
        )

        assertFalse(frame.areReliable(LEFT_SHOULDER, LEFT_ELBOW, LEFT_WRIST))
    }

    @Test
    fun `ozel esik verilebilir`() {
        val frame = frameOf(LEFT_SHOULDER to 0.55f)

        // Setup Validator daha yuksek esik (0.6) kullaniyor
        assertTrue(frame.isReliable(LEFT_SHOULDER, threshold = 0.5f))
        assertFalse(frame.isReliable(LEFT_SHOULDER, threshold = 0.6f))
    }

    // ---------- Bos frame ----------

    @Test
    fun `bos frame hicbir noktayi guvenilir saymaz`() {
        assertTrue(PoseFrame.EMPTY.isEmpty)
        assertFalse(PoseFrame.EMPTY.isReliable(LEFT_SHOULDER))
        assertNull(PoseFrame.EMPTY[RIGHT_SHOULDER])
    }

    // ---------- Zaman damgasi ----------

    @Test
    fun `zaman damgasi korunur`() {
        val frame = PoseFrame(
            landmarks = emptyMap(),
            imageWidth = 480,
            imageHeight = 640,
            timestampNanos = 123_456_789L
        )

        // ADIM 11'de One-Euro filtresi dt'yi bu degerden hesaplayacak.
        assertEquals(123_456_789L, frame.timestampNanos)
    }
}
