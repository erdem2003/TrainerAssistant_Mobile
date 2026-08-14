package com.bitirmeprojesi.trainerasistant.core.pose

import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_ELBOW
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_SHOULDER
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_WRIST
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SideSelectionTest {

    // ---------- Temel secim ----------

    @Test
    fun `iki taraf yakinsa ortalama kullanilir`() {
        val selector = SideSelector()

        // Fark 0.02 < 0.15 -> BOTH
        assertEquals(SideChoice.BOTH, selector.select(0.82f, 0.80f))
    }

    @Test
    fun `belirgin fark varsa guclu taraf secilir`() {
        val selector = SideSelector()

        assertEquals(SideChoice.LEFT, selector.select(0.95f, 0.40f))
    }

    @Test
    fun `sag taraf gucluyse sag secilir`() {
        val selector = SideSelector()

        assertEquals(SideChoice.RIGHT, selector.select(0.40f, 0.95f))
    }

    // ---------- Histerezis: asil mesele ----------

    @Test
    fun `sinirda salinim taraf degistirmez`() {
        val selector = SideSelector()
        selector.select(0.95f, 0.40f)   // SOL secildi

        // Fark 0.15 ile 0.10 arasinda salinsin. Naif secim burada
        // saniyede birkac kez taraf degistirirdi.
        val results = listOf(
            selector.select(0.60f, 0.48f),   // fark 0.12
            selector.select(0.58f, 0.47f),   // fark 0.11
            selector.select(0.61f, 0.49f),   // fark 0.12
            selector.select(0.59f, 0.48f),   // fark 0.11
        )

        results.forEach { assertEquals(SideChoice.LEFT, it) }
    }

    @Test
    fun `yakinsayinca ortalamaya donulur`() {
        val selector = SideSelector()
        selector.select(0.95f, 0.40f)   // SOL

        // Fark 0.05 < exitMargin (0.10) -> BOTH
        assertEquals(SideChoice.BOTH, selector.select(0.85f, 0.80f))
    }

    @Test
    fun `gercek degisim taraf degistirir`() {
        val selector = SideSelector()
        selector.select(0.95f, 0.40f)   // SOL

        // Sag artik 0.15'ten fazla iyi -> gercekten dondu
        assertEquals(SideChoice.RIGHT, selector.select(0.40f, 0.95f))
    }

    @Test
    fun `giris ve cikis esikleri farkli olmali`() {
        val selector = SideSelector()

        // Fark 0.12: BOTH'tan cikmaya YETMEZ (enter = 0.15)
        assertEquals(SideChoice.BOTH, selector.select(0.62f, 0.50f))

        // Fark 0.16: cikar
        assertEquals(SideChoice.LEFT, selector.select(0.66f, 0.50f))

        // Ayni 0.12 farki simdi SOL'da KALMAYA yeter (exit = 0.10)
        assertEquals(SideChoice.LEFT, selector.select(0.62f, 0.50f))
    }

    // ---------- Eksik veri ----------

    @Test
    fun `bir taraf yoksa digeri secilir`() {
        val selector = SideSelector()

        assertEquals(SideChoice.RIGHT, selector.select(null, 0.80f))
        assertEquals(SideChoice.LEFT, selector.select(0.80f, null))
    }

    @Test
    fun `iki taraf da yoksa null doner ve secim korunur`() {
        val selector = SideSelector()
        selector.select(0.95f, 0.40f)   // SOL

        assertNull(selector.select(null, null))

        // Veri geri gelince onceki secimden devam edilmeli, sifirdan degil.
        // Kadraj disina cikip geri girmek secimi bozmamali.
        assertEquals(SideChoice.LEFT, selector.current)
    }

    // ---------- Reset ----------

    @Test
    fun `reset ortalamaya doner`() {
        val selector = SideSelector()
        selector.select(0.95f, 0.40f)
        selector.reset()

        assertEquals(SideChoice.BOTH, selector.current)
    }

    // ---------- Yapilandirma ----------

    @Test(expected = IllegalArgumentException::class)
    fun `esikler esitse histerezis kaybolur - reddedilir`() {
        SideSelector(enterMargin = 0.15f, exitMargin = 0.15f)
    }

    // ---------- Zincir guveni ----------

    @Test
    fun `zincir guveni en dusuk halkadir`() {
        val frame = PoseFrame(
            landmarks = mapOf(
                LEFT_SHOULDER to Landmark(0f, 0f, 0.99f),
                LEFT_ELBOW to Landmark(0f, 0f, 0.99f),
                LEFT_WRIST to Landmark(0f, 0f, 0.30f)   // zayif halka
            ),
            imageWidth = 480, imageHeight = 640, timestampNanos = 0L
        )

        // Ortalama 0.76 cikardi ve "iyi" gorunurdu. Minimum gercegi soyluyor.
        assertEquals(0.30f, frame.chainConfidence(LEFT_SHOULDER, LEFT_ELBOW, LEFT_WRIST)!!, 0.001f)
    }

    @Test
    fun `eksik landmark zincir guvenini null yapar`() {
        val frame = PoseFrame(
            landmarks = mapOf(
                LEFT_SHOULDER to Landmark(0f, 0f, 0.99f),
                LEFT_ELBOW to Landmark(0f, 0f, 0.99f)
                // bilek yok
            ),
            imageWidth = 480, imageHeight = 640, timestampNanos = 0L
        )

        assertNull(frame.chainConfidence(LEFT_SHOULDER, LEFT_ELBOW, LEFT_WRIST))
    }
}
