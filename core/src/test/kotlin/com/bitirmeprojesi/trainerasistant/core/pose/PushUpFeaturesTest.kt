package com.bitirmeprojesi.trainerasistant.core.pose

import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_ANKLE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_ELBOW
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_HIP
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_KNEE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_SHOULDER
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_WRIST
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_ANKLE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_ELBOW
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_HIP
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_KNEE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_SHOULDER
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_WRIST
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * feature-spec.md Bolum 2 — turetilmis push-up feature'lari.
 *
 * Koordinatlar image-normalized; `imageHeight = 1` kullanildigi icin girdi degerleri
 * dogrudan o sisteme denk geliyor (NormalizationTest ile ayni yontem).
 *
 * REFERANS ISKELET — yan gorus, kusursuz plank:
 *
 *     omuz (0.20, 0.50)   kalca (0.50, 0.50)   diz (0.80, 0.50)   bilek/ayak (1.00, 0.50)
 *     torso_length = 0.30
 *
 * Yan goruste sol ve sag landmark'lar ust uste bindigi icin ikisi de ayni noktaya konuyor.
 */
class PushUpFeaturesTest {

    private val eps = 1e-3f
    private val frameNanos = 66_700_000L    // 0.0667 s, ~15 FPS

    /**
     * @param hipY Kalcanin y'si — sarkma/pike testleri bunu oynatir.
     * @param bodyOffsetY Tum vucudu asagi oteler (hiz testi icin).
     */
    private fun pushUpFrame(
        hipY: Float = 0.50f,
        ankleY: Float = 0.50f,
        bodyOffsetY: Float = 0f,
        elbow: Pair<Float, Float> = 0.20f to 0.65f,
        wrist: Pair<Float, Float> = 0.20f to 0.80f,
        ankleLikelihood: Float = 0.9f,
        timestampNanos: Long = 0L,
    ): PoseFrame {
        fun pair(type1: LandmarkType, type2: LandmarkType, x: Float, y: Float, l: Float = 0.9f) =
            listOf(type1 to Landmark(x, y + bodyOffsetY, l), type2 to Landmark(x, y + bodyOffsetY, l))

        val landmarks = buildList {
            addAll(pair(LEFT_SHOULDER, RIGHT_SHOULDER, 0.20f, 0.50f))
            addAll(pair(LEFT_HIP, RIGHT_HIP, 0.50f, hipY))
            addAll(pair(LEFT_KNEE, RIGHT_KNEE, 0.80f, 0.50f))
            addAll(pair(LEFT_ANKLE, RIGHT_ANKLE, 1.00f, ankleY, ankleLikelihood))
            addAll(pair(LEFT_ELBOW, RIGHT_ELBOW, elbow.first, elbow.second))
            addAll(pair(LEFT_WRIST, RIGHT_WRIST, wrist.first, wrist.second))
        }.toMap()

        return PoseFrame(
            landmarks = landmarks,
            imageWidth = 1,
            imageHeight = 1,
            timestampNanos = timestampNanos
        )
    }

    private fun extract(frame: PoseFrame) = PushUpFeatureExtractor().extract(frame)

    // ---------- torso_length ----------

    @Test
    fun `torso_length referans iskelette 0_30`() {
        assertEquals(0.30f, extract(pushUpFrame()).torsoLength!!, eps)
    }

    // ---------- hip_vertical_offset ----------

    @Test
    fun `kusursuz plankta hip_vertical_offset sifir`() {
        // Omuz, kalca ve diz ayni yatay dogruda -> sapma yok.
        assertEquals(0.0f, extract(pushUpFrame()).hipVerticalOffset!!, eps)
    }

    @Test
    fun `kalca sarkinca hip_vertical_offset POZITIF`() {
        // Kalca 0.09 asagi indi. y asagi arttigi icin isaret POZITIF olmali.
        // torso = sqrt(0.30^2 + 0.09^2) = 0.313209  ->  0.09 / 0.313209 = 0.28735
        val f = extract(pushUpFrame(hipY = 0.59f))

        assertEquals(0.28735f, f.hipVerticalOffset!!, eps)
        assertTrue("sarkma pozitif olmali", f.hipVerticalOffset!! > 0f)
    }

    @Test
    fun `kalca yukari kalkinca hip_vertical_offset NEGATIF`() {
        // Simetrik durum: kalca 0.09 yukarida (pike).
        val f = extract(pushUpFrame(hipY = 0.41f))

        assertEquals(-0.28735f, f.hipVerticalOffset!!, eps)
        assertTrue("pike negatif olmali", f.hipVerticalOffset!! < 0f)
    }

    @Test
    fun `sarkma ve pike ayni buyuklukte, zit isaretli`() {
        // KRITIK: hip_angle bu ikisini ayirt EDEMEZ (ikisi de aciyi 180'den uzaklastirir).
        // hip_vertical_offset'in var olma sebebi tam olarak bu ayrim.
        val sag = extract(pushUpFrame(hipY = 0.59f)).hipVerticalOffset!!
        val pike = extract(pushUpFrame(hipY = 0.41f)).hipVerticalOffset!!

        assertEquals(sag, -pike, eps)
    }

    @Test
    fun `govde dikeyken hip_vertical_offset null`() {
        // Ayakta duran biri: omuz, kalca, diz ayni x'te. Bolen sifira gider.
        val f = PoseFrame(
            landmarks = mapOf(
                LEFT_SHOULDER to Landmark(0.50f, 0.20f, 0.9f),
                RIGHT_SHOULDER to Landmark(0.50f, 0.20f, 0.9f),
                LEFT_HIP to Landmark(0.50f, 0.50f, 0.9f),
                RIGHT_HIP to Landmark(0.50f, 0.50f, 0.9f),
                LEFT_KNEE to Landmark(0.50f, 0.80f, 0.9f),
                RIGHT_KNEE to Landmark(0.50f, 0.80f, 0.9f),
            ),
            imageWidth = 1, imageHeight = 1, timestampNanos = 0L
        )

        assertNull(extract(f).hipVerticalOffset)
    }

    @Test
    fun `GERCEKCI ayakta durusta da hip_vertical_offset null`() {
        // REGRESYON — 2026-08-14 cihaz olcumu.
        // Kimse tam dikey durmuyor: gercek bir ayakta duruşta omuz-diz yatay farki
        // ~0.16 torso cikiyor. Ilk esik (0.10) bunu gecirdigi icin dimdik duran birine
        // "kalcan yukarida" (hipOff -0.52) dendi. Bu test o duruşu yeniden uretir.
        val f = PoseFrame(
            landmarks = mapOf(
                LEFT_SHOULDER to Landmark(0.50f, 0.20f, 0.9f),
                RIGHT_SHOULDER to Landmark(0.50f, 0.20f, 0.9f),
                LEFT_HIP to Landmark(0.50f, 0.50f, 0.9f),
                RIGHT_HIP to Landmark(0.50f, 0.50f, 0.9f),
                // diz omuzun 0.05 sagi = 0.167 torso (torso = 0.30)
                LEFT_KNEE to Landmark(0.55f, 0.80f, 0.9f),
                RIGHT_KNEE to Landmark(0.55f, 0.80f, 0.9f),
            ),
            imageWidth = 1, imageHeight = 1, timestampNanos = 0L
        )

        assertNull(extract(f).hipVerticalOffset)
    }

    // ---------- torso_inclination ----------

    @Test
    fun `duz plankta torso_inclination sifir`() {
        assertEquals(0.0f, extract(pushUpFrame()).torsoInclination!!, eps)
    }

    @Test
    fun `ayaklar yukarideyken torso_inclination artar`() {
        // omuz (0.20, 0.50) -> ayak (1.00, 0.30):  atan2(0.20, 0.80) = 14.036 derece
        assertEquals(14.036f, extract(pushUpFrame(ankleY = 0.30f)).torsoInclination!!, 0.01f)
    }

    @Test
    fun `IKI ayak bilegi de guvensizse SADECE torso_inclination duser`() {
        // Feature'lar bagimsiz dusmeli: elimizdeki saglam bilgiyi atmiyoruz.
        val f = extract(pushUpFrame(ankleLikelihood = 0.3f))

        assertNull(f.torsoInclination)
        assertNotNull(f.elbowAngle)
        assertNotNull(f.hipVerticalOffset)
        assertNotNull(f.torsoLength)
    }

    @Test
    fun `TEK ayak bilegi yeterli - yan goruste uzak ayak kapalidir`() {
        // Yan gorus push-up'in birincil gorusu ve orada uzaktaki uzuv tanim geregi
        // kismen kapali. Iki tarafi birden sart kosmak 173 videoluk veri setinde
        // kayitlarin yarisindan fazlasini elemisti.
        val frame = pushUpFrame()
        val tekAyak = frame.copy(
            landmarks = frame.landmarks + (LEFT_ANKLE to Landmark(1.00f, 0.50f, 0.2f)),
        )

        val inclination = PushUpFeatureExtractor().extract(tekAyak).torsoInclination
        assertNotNull("uzak ayak kapaliyken de olculebilmeli", inclination)
        assertEquals(0.0f, inclination!!, eps)
    }

    @Test
    fun `ters yone donuk govde ayni inclination verir`() {
        // Kullanici kameraya gore diger yone donunce aci degismemeli.
        // Eski surum burada ~180 doneruyordu: kurulum dogrulayici sinavi hic
        // baslatmiyordu, etiketleyici butun kareleri NOT_PUSHUP sayiyordu.
        val frame = pushUpFrame()
        val aynalanmis = frame.copy(
            landmarks = frame.landmarks.mapValues { (_, m) -> Landmark(1.20f - m.x, m.y, m.likelihood) },
        )

        assertEquals(
            extract(frame).torsoInclination!!,
            PushUpFeatureExtractor().extract(aynalanmis).torsoInclination!!,
            eps,
        )
    }

    // ---------- elbow_angle ----------

    @Test
    fun `kol duzken elbow_angle 180`() {
        // omuz (0.20,0.50) - dirsek (0.20,0.65) - bilek (0.20,0.80): dogrusal
        assertEquals(180f, extract(pushUpFrame()).elbowAngle!!, 0.01f)
    }

    @Test
    fun `kol bukulunce elbow_angle 90`() {
        val f = extract(
            pushUpFrame(elbow = 0.20f to 0.65f, wrist = 0.35f to 0.65f)
        )

        assertEquals(90f, f.elbowAngle!!, 0.01f)
    }

    // ---------- shoulder_velocity_y ----------

    @Test
    fun `ilk frame'de hiz null`() {
        assertNull(extract(pushUpFrame()).shoulderVelocityY)
    }

    @Test
    fun `asagi inerken hiz POZITIF`() {
        // Tum vucut 0.03 asagi indi, dt = 0.0667 s, torso = 0.30
        // (0.03 / 0.30) / 0.0667 = 1.4993 torso/s
        val extractor = PushUpFeatureExtractor()
        extractor.extract(pushUpFrame(timestampNanos = 0L))
        val f = extractor.extract(pushUpFrame(bodyOffsetY = 0.03f, timestampNanos = frameNanos))

        assertEquals(1.4993f, f.shoulderVelocityY!!, eps)
    }

    @Test
    fun `yukari cikarken hiz NEGATIF`() {
        val extractor = PushUpFeatureExtractor()
        extractor.extract(pushUpFrame(bodyOffsetY = 0.03f, timestampNanos = 0L))
        val f = extractor.extract(pushUpFrame(timestampNanos = frameNanos))

        assertEquals(-1.4993f, f.shoulderVelocityY!!, eps)
    }

    @Test
    fun `hareketsizken hiz sifir`() {
        val extractor = PushUpFeatureExtractor()
        extractor.extract(pushUpFrame(timestampNanos = 0L))
        val f = extractor.extract(pushUpFrame(timestampNanos = frameNanos))

        assertEquals(0.0f, f.shoulderVelocityY!!, eps)
    }

    @Test
    fun `500 ms uzeri kesintiden sonra hiz null`() {
        // Arada ne oldugunu bilmiyoruz; turev almak uydurma bir hiz uretirdi.
        val extractor = PushUpFeatureExtractor()
        extractor.extract(pushUpFrame(timestampNanos = 0L))
        val f = extractor.extract(pushUpFrame(bodyOffsetY = 0.03f, timestampNanos = 600_000_000L))

        assertNull(f.shoulderVelocityY)
    }

    @Test
    fun `hiz dt'yi kullanir - ayni yer degistirme, farkli sure, farkli hiz`() {
        // KANIT testi: ciktilar ayni cikarsa sabit FPS varsayiliyordur.
        fun velocityWithGap(gapNanos: Long): Float {
            val extractor = PushUpFeatureExtractor()
            extractor.extract(pushUpFrame(timestampNanos = 0L))
            return extractor.extract(
                pushUpFrame(bodyOffsetY = 0.03f, timestampNanos = gapNanos)
            ).shoulderVelocityY!!
        }

        val fast = velocityWithGap(frameNanos)
        val slow = velocityWithGap(frameNanos * 2)

        assertEquals("iki kat sure -> yari hiz", fast / 2f, slow, eps)
    }

    // ---------- Taraf ve sinir durumlar ----------

    @Test
    fun `secilen taraf sonuca yazilir`() {
        // Iki taraf esit guvenilir -> BOTH (ortalama alinir, gurultu azalir)
        assertEquals(SideChoice.BOTH, extract(pushUpFrame()).side)
    }

    @Test
    fun `capa yoksa tum feature'lar null`() {
        // ADR 0004: kalca/omuz guvensizse hicbir normalize feature uretilemez.
        assertEquals(PushUpFeatures.EMPTY, extract(PoseFrame.EMPTY))
    }

    @Test
    fun `capa kaybolup geri gelince hiz uydurulmaz`() {
        val extractor = PushUpFeatureExtractor()
        extractor.extract(pushUpFrame(timestampNanos = 0L))
        extractor.extract(PoseFrame.EMPTY)

        val back = extractor.extract(pushUpFrame(bodyOffsetY = 0.03f, timestampNanos = frameNanos))

        assertNull("kesinti sonrasi ilk frame'de turev alinmamali", back.shoulderVelocityY)
    }

    @Test
    fun `reset hiz gecmisini temizler`() {
        val extractor = PushUpFeatureExtractor()
        extractor.extract(pushUpFrame(timestampNanos = 0L))
        extractor.reset()

        val f = extractor.extract(pushUpFrame(bodyOffsetY = 0.03f, timestampNanos = frameNanos))

        assertNull(f.shoulderVelocityY)
    }

    @Test
    fun `faz sinyali bayragi elbow_angle'a bagli`() {
        assertTrue(extract(pushUpFrame()).hasPhaseSignal)
        assertTrue(!PushUpFeatures.EMPTY.hasPhaseSignal)
    }
}
