package com.bitirmeprojesi.trainerasistant.core.pose

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewTransformTest {

    private val eps = 0.01f

    // ---------- Olcek yok, bant yok ----------

    @Test
    fun `ayni boyutta goruntu ve gorunum birebir eslenir`() {
        val t = ViewTransform.fitCenter(
            imageWidth = 640, imageHeight = 480,
            viewWidth = 640f, viewHeight = 480f
        )

        assertEquals(1f, t.scale, eps)
        assertEquals(0f, t.offsetX, eps)
        assertEquals(0f, t.offsetY, eps)
        assertEquals(0f, t.mapX(0f), eps)
        assertEquals(640f, t.mapX(640f), eps)
        assertEquals(480f, t.mapY(480f), eps)
    }

    // ---------- Letterbox: ust-alt bant ----------

    @Test
    fun `dikey gorunumde ust ve alt bant olusur`() {
        // 480x640 goruntu, 1080x2400 ekran
        // scale = min(1080/480, 2400/640) = min(2.25, 3.75) = 2.25
        // olcekli boyut: 1080 x 1440 -> yanlarda bant YOK, ustte/altta (2400-1440)/2 = 480
        val t = ViewTransform.fitCenter(
            imageWidth = 480, imageHeight = 640,
            viewWidth = 1080f, viewHeight = 2400f
        )

        assertEquals(2.25f, t.scale, eps)
        assertEquals(0f, t.offsetX, eps)
        assertEquals(480f, t.offsetY, eps)

        // Goruntunun sol-ust kosesi ekranda bandin hemen altinda
        assertEquals(0f, t.mapX(0f), eps)
        assertEquals(480f, t.mapY(0f), eps)

        // Sag-alt kose
        assertEquals(1080f, t.mapX(480f), eps)
        assertEquals(1920f, t.mapY(640f), eps)
    }

    // ---------- Pillarbox: sag-sol bant ----------

    @Test
    fun `yatay gorunumde sag ve sol bant olusur`() {
        // 480x640 goruntu, 2400x1080 ekran
        // scale = min(2400/480, 1080/640) = min(5.0, 1.6875) = 1.6875
        // olcekli boyut: 810 x 1080 -> yanlarda (2400-810)/2 = 795
        val t = ViewTransform.fitCenter(
            imageWidth = 480, imageHeight = 640,
            viewWidth = 2400f, viewHeight = 1080f
        )

        assertEquals(1.6875f, t.scale, eps)
        assertEquals(795f, t.offsetX, eps)
        assertEquals(0f, t.offsetY, eps)
    }

    // ---------- Merkez korunur ----------

    @Test
    fun `goruntunun merkezi gorunumun merkezine duser`() {
        val t = ViewTransform.fitCenter(
            imageWidth = 480, imageHeight = 640,
            viewWidth = 1080f, viewHeight = 2400f
        )

        // Bu test tum donusumun tutarliligini yakalar: olcek veya kaydirma
        // yanlissa merkez kayar.
        assertEquals(540f, t.mapX(240f), eps)
        assertEquals(1200f, t.mapY(320f), eps)
    }

    // ---------- Aynalama ----------

    @Test
    fun `aynalama x eksenini ters cevirir y'ye dokunmaz`() {
        val normal = ViewTransform.fitCenter(
            imageWidth = 480, imageHeight = 640,
            viewWidth = 1080f, viewHeight = 2400f,
            mirrorX = false
        )
        val mirrored = ViewTransform.fitCenter(
            imageWidth = 480, imageHeight = 640,
            viewWidth = 1080f, viewHeight = 2400f,
            mirrorX = true
        )

        // Sol kenar saga, sag kenar sola gider
        assertEquals(0f, normal.mapX(0f), eps)
        assertEquals(1080f, mirrored.mapX(0f), eps)

        assertEquals(1080f, normal.mapX(480f), eps)
        assertEquals(0f, mirrored.mapX(480f), eps)

        // y degismez
        assertEquals(normal.mapY(320f), mirrored.mapY(320f), eps)
    }

    @Test
    fun `aynalamada merkez yerinde kalir`() {
        val t = ViewTransform.fitCenter(
            imageWidth = 480, imageHeight = 640,
            viewWidth = 1080f, viewHeight = 2400f,
            mirrorX = true
        )

        // Aynanin ekseni merkezden gecer -> merkez sabit kalmali.
        // Bu deger kayiyorsa aynalama yanlis referansa gore yapiliyordur.
        assertEquals(540f, t.mapX(240f), eps)
    }

    @Test
    fun `iki kez aynalamak baslangica dondurur`() {
        val t = ViewTransform.fitCenter(
            imageWidth = 480, imageHeight = 640,
            viewWidth = 1080f, viewHeight = 2400f,
            mirrorX = true
        )
        val normal = t.copy(mirrorX = false)

        // mirrored(x) + normal(x) her zaman ekran genisligine esit olmali
        listOf(0f, 120f, 240f, 360f, 480f).forEach { x ->
            assertEquals(1080f, t.mapX(x) + normal.mapX(x), eps)
        }
    }

    // ---------- Gecersiz girdi ----------

    @Test
    fun `sifir boyutlu goruntu bos donusum verir`() {
        val t = ViewTransform.fitCenter(
            imageWidth = 0, imageHeight = 0,
            viewWidth = 1080f, viewHeight = 2400f
        )

        assertEquals(ViewTransform.EMPTY, t)
    }

    @Test
    fun `gorunum henuz olculmemisse bos donusum verir`() {
        // Compose'da ilk cizimde boyut 0 olabilir.
        val t = ViewTransform.fitCenter(
            imageWidth = 480, imageHeight = 640,
            viewWidth = 0f, viewHeight = 0f
        )

        assertEquals(ViewTransform.EMPTY, t)
    }

    // ---------- Olcek yonu ----------

    @Test
    fun `fit center kucuk olcegi secer taşma olmaz`() {
        val t = ViewTransform.fitCenter(
            imageWidth = 480, imageHeight = 640,
            viewWidth = 1080f, viewHeight = 2400f
        )

        // max() secilseydi scale 3.75 olur ve goruntu yanlardan tasardi.
        assertTrue("scale kucuk olan secilmeli", t.scale < 3.75f)
        assertTrue("olcekli genislik gorunume sigmali", 480 * t.scale <= 1080f + eps)
        assertTrue("olcekli yukseklik gorunume sigmali", 640 * t.scale <= 2400f + eps)
    }
}
