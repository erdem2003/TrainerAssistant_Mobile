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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `pushup.md` setup bolumu — kurulum kontrolleri.
 *
 * REFERANS ISKELET: yan gorus, gecerli push-up kurulumu.
 * Yan goruste sol/sag omuz ust uste biner, o yuzden aralarina kucuk bir fark konur
 * (shoulder_width_ratio ~0.13 -> SIDE bandi).
 */
class SetupValidatorTest {

    private val frameNanos = 66_700_000L

    private fun setupFrame(
        shoulderGap: Float = 0.04f,      // yan gorus: omuzlar neredeyse ust uste
        torsoScale: Float = 1.0f,        // 1.0 -> torso_length = 0.30
        ankleY: Float = 0.50f,
        ankleX: Float? = null,           // null -> kalcanin 0.50 onunde (yatay govde)
        confidence: Float = 0.9f,
        ankleConfidence: Float = 0.9f,
        bodyOffsetX: Float = 0f,
        timestampNanos: Long = 0L,
    ): PoseFrame {
        val shoulderX = 0.20f + bodyOffsetX
        val hipX = shoulderX + 0.30f * torsoScale

        // SIMETRIK yerlesim: sol/sag noktalar x'in iki yaninda esit uzaklikta.
        // Tek yone kaydirmak `mid_shoulder`'i da kaydirir ve omuz araligini buyutmek
        // torso_length'i degistirirdi — iki bagimsiz parametre birbirine baglanirdi.
        fun both(a: LandmarkType, b: LandmarkType, x: Float, y: Float, l: Float, gap: Float = 0f) =
            listOf(a to Landmark(x - gap / 2f, y, l), b to Landmark(x + gap / 2f, y, l))

        val landmarks = buildList {
            addAll(both(LEFT_SHOULDER, RIGHT_SHOULDER, shoulderX, 0.50f, confidence, shoulderGap))
            addAll(both(LEFT_ELBOW, RIGHT_ELBOW, shoulderX, 0.65f, confidence))
            addAll(both(LEFT_WRIST, RIGHT_WRIST, shoulderX, 0.80f, confidence))
            addAll(both(LEFT_HIP, RIGHT_HIP, hipX, 0.50f, confidence))
            addAll(both(LEFT_KNEE, RIGHT_KNEE, hipX + 0.30f, 0.50f, confidence))
            addAll(both(LEFT_ANKLE, RIGHT_ANKLE, ankleX ?: (hipX + 0.50f), ankleY, ankleConfidence))
        }.toMap()

        return PoseFrame(landmarks, imageWidth = 1, imageHeight = 1, timestampNanos = timestampNanos)
    }

    private fun validate(frame: PoseFrame, fps: Double = 25.0) =
        SetupValidator().validate(frame, fps)

    // ---------- Gecerli kurulum ----------

    @Test
    fun `gecerli yan gorus kurulumu hazir`() {
        val result = validate(setupFrame())

        assertTrue("dusen kontroller: ${result.failed}", result.isReady)
        assertEquals(ViewType.SIDE, result.detectedView)
        assertNull(result.primaryIssue)
    }

    // ---------- CORRECT_ANGLE ----------

    @Test
    fun `on gorus reddedilir`() {
        // Omuzlar tam acik -> shoulder_width_ratio yuksek -> FRONT
        val result = validate(setupFrame(shoulderGap = 0.25f))

        assertFalse(result.isReady)
        assertTrue(SetupCheck.CORRECT_ANGLE in result.failed)
        assertEquals(ViewType.FRONT, result.detectedView)
    }

    @Test
    fun `belirsiz gorus bandi da reddedilir`() {
        // Oran 0.35-0.60 arasi: hangi gorus oldugundan emin degiliz.
        // Emin olmadigimiz bir goruse gore olcmek, yanlis goruse gore olcmekle aynidir.
        val result = validate(setupFrame(shoulderGap = 0.14f))

        assertFalse(result.isReady)
        assertTrue(SetupCheck.CORRECT_ANGLE in result.failed)
        assertNull("belirsiz bant bir goruse atanmamali", result.detectedView)
    }

    // ---------- CORRECT_DISTANCE ----------

    @Test
    fun `cok uzak reddedilir`() {
        // torso_length = 0.30 * 0.25 = 0.075  <  0.09
        val result = validate(setupFrame(torsoScale = 0.25f))

        assertFalse(result.isReady)
        assertTrue(SetupCheck.CORRECT_DISTANCE in result.failed)
    }

    @Test
    fun `cok yakin reddedilir`() {
        // torso_length = 0.30 * 2.0 = 0.60  >  0.55
        val result = validate(setupFrame(torsoScale = 2.0f))

        assertFalse(result.isReady)
        assertTrue(SetupCheck.CORRECT_DISTANCE in result.failed)
    }

    @Test
    fun `sinira yakin mesafeler kabul edilir`() {
        // torso 0.10 ve 0.54 — [0.09, 0.55] araliginin iki ucuna yakin ama icinde.
        // Tam sinir degeri test edilmiyor: Float carpma yuvarlamasi kapinin yanlis
        // tarafina dusurebiliyor. Sinir semantigi NormalizationTest N5/N6'da test ediliyor.
        assertFalse(SetupCheck.CORRECT_DISTANCE in validate(setupFrame(torsoScale = 0.34f)).failed)
        assertFalse(SetupCheck.CORRECT_DISTANCE in validate(setupFrame(torsoScale = 1.79f)).failed)
    }

    // ---------- IN_POSITION ----------

    @Test
    fun `govde yeterince yatay degilse reddedilir`() {
        // Ayakta duran biri: ayaklar kalcanin ALTINDA, govde dikeye yakin.
        // omuz (0.20, 0.50) -> ayak (0.50, 1.20):  atan2(0.70, 0.30) = 66.8 derece
        val result = validate(setupFrame(ankleX = 0.50f, ankleY = 1.20f))

        assertFalse(result.isReady)
        assertTrue(SetupCheck.IN_POSITION in result.failed)
    }

    @Test
    fun `ayak bilegi olculemezse IN_POSITION dusuk kalir`() {
        // Egilim hesaplanamiyorsa "pozisyonda" DIYEMEYIZ. Varsayilan gecerli degil.
        val result = validate(setupFrame(ankleConfidence = 0.2f))

        assertTrue(SetupCheck.IN_POSITION in result.failed)
        assertNull(result.torsoInclination)
    }

    // ---------- FULL_BODY_VISIBLE ----------

    @Test
    fun `dusuk guvende tam vucut kontrolu duser`() {
        // Setup esigi artik 0.5 (boru hattinin geri kalaniyla ayni). 0.45 altta kalir.
        val result = validate(setupFrame(confidence = 0.45f, ankleConfidence = 0.45f))

        assertFalse(result.isReady)
        assertTrue(SetupCheck.FULL_BODY_VISIBLE in result.failed)
    }

    @Test
    fun `yan goruste tek tarafin gorunmesi yeterli`() {
        // Uzaktaki uzuv kismen kapali — iki tarafi birden sart kosmak yan gorusu
        // imkansiz kilardi.
        val base = setupFrame()
        val weakened = base.copy(
            landmarks = base.landmarks.mapValues { (type, landmark) ->
                if (type == RIGHT_ANKLE || type == RIGHT_KNEE) {
                    landmark.copy(likelihood = 0.2f)
                } else {
                    landmark
                }
            }
        )

        assertFalse(SetupCheck.FULL_BODY_VISIBLE in validate(weakened).failed)
    }

    @Test
    fun `poz yoksa sadece FULL_BODY_VISIBLE bildirilir`() {
        val result = validate(PoseFrame.EMPTY)

        assertFalse(result.isReady)
        assertEquals(SetupCheck.FULL_BODY_VISIBLE, result.primaryIssue)
        assertNull(result.torsoLength)
    }

    // ---------- ADEQUATE_LIGHT ----------

    @Test
    fun `dusuk FPS isik uyarisi uretir`() {
        // ADIM 4 bulgusu: los ortamda sensor kendiliginden 14 FPS'e dusuyor.
        val result = validate(setupFrame(), fps = 8.0)

        assertFalse(result.isReady)
        assertTrue(SetupCheck.ADEQUATE_LIGHT in result.failed)
    }

    @Test
    fun `FPS henuz olculmediyse isik kontrolu yapilmaz`() {
        // Ilk saniyede FPS 0'dir; bu "karanlik" demek degil, "daha bilmiyoruz" demektir.
        val result = validate(setupFrame(), fps = 0.0)

        assertFalse(SetupCheck.ADEQUATE_LIGHT in result.failed)
    }

    // ---------- CAMERA_STABLE ----------

    @Test
    fun `sabit sahnede drift dusuk`() {
        val validator = SetupValidator()
        var result = validate(setupFrame())
        repeat(40) { i ->
            result = validator.validate(setupFrame(timestampNanos = i * frameNanos), 25.0)
        }

        assertFalse("drift: ${result.cameraDrift}", SetupCheck.CAMERA_STABLE in result.failed)
    }

    @Test
    fun `surekli kayan sahne CAMERA_STABLE dusurur`() {
        val validator = SetupValidator()
        var result: SetupResult? = null
        repeat(40) { i ->
            result = validator.validate(
                setupFrame(bodyOffsetX = i * 0.01f, timestampNanos = i * frameNanos),
                25.0
            )
        }

        assertTrue(SetupCheck.CAMERA_STABLE in result!!.failed)
    }

    @Test
    fun `stabilite kapisi kapatilinca kayan sahne kabul edilir`() {
        // Sayim asamasinda kullanicinin hareket etmesi BEKLENIR: sinav yaparken kalca
        // gercekten iniyor-cikiyor. Kontrol acik kalirsa her tekrarda sayim dururdu.
        val validator = SetupValidator()
        var result: SetupResult? = null
        repeat(40) { i ->
            result = validator.validate(
                setupFrame(bodyOffsetX = i * 0.01f, timestampNanos = i * frameNanos),
                25.0,
                enforceStability = false,
            )
        }

        assertFalse(SetupCheck.CAMERA_STABLE in result!!.failed)
        assertTrue("kurulum hazir olmali", result!!.isReady)
    }

    @Test
    fun `stabilite kapisi kapaliyken drift YINE raporlanir`() {
        // Kapi kapaniyor, olcum kaybolmuyor — debug gostergesinde gorunmeye devam etsin.
        val validator = SetupValidator()
        var result: SetupResult? = null
        repeat(40) { i ->
            result = validator.validate(
                setupFrame(bodyOffsetX = i * 0.01f, timestampNanos = i * frameNanos),
                25.0,
                enforceStability = false,
            )
        }

        assertNotNull(result!!.cameraDrift)
        assertTrue(result!!.cameraDrift!! > 0.05f)
    }

    @Test
    fun `pencere dolmadan stabilite hakkinda karar verilmez`() {
        // Kanit yokken suclamiyoruz: kisi pozisyona girerken tek bir sicrama
        // "telefon sallaniyor" demek degildir.
        val validator = SetupValidator()
        val result = validator.validate(setupFrame(timestampNanos = 0L), 25.0)

        assertNull(result.cameraDrift)
        assertFalse(SetupCheck.CAMERA_STABLE in result.failed)
    }

    @Test
    fun `reset drift gecmisini temizler`() {
        val validator = SetupValidator()
        repeat(40) { i ->
            validator.validate(setupFrame(bodyOffsetX = i * 0.01f, timestampNanos = i * frameNanos), 25.0)
        }
        validator.reset()

        val result = validator.validate(setupFrame(timestampNanos = 41 * frameNanos), 25.0)

        assertNull(result.cameraDrift)
    }

    @Test
    fun `poz kaybolunca drift gecmisi gecersizlesir`() {
        val validator = SetupValidator()
        repeat(40) { i ->
            validator.validate(setupFrame(timestampNanos = i * frameNanos), 25.0)
        }
        validator.validate(PoseFrame.EMPTY, 25.0)

        val result = validator.validate(setupFrame(timestampNanos = 41 * frameNanos), 25.0)

        assertNull("kesinti sonrasi eski konumdan hiz hesaplanmamali", result.cameraDrift)
    }

    // ---------- Oncelik ----------

    @Test
    fun `birden fazla sorunda en oncelikli olan bildirilir`() {
        // Hem poz yok hem isik yetersiz -> once olculebilirlik.
        val result = validate(
            setupFrame(confidence = 0.2f, ankleConfidence = 0.2f, torsoScale = 0.3f),
            fps = 5.0
        )

        assertEquals(SetupCheck.FULL_BODY_VISIBLE, result.primaryIssue)
    }

    @Test
    fun `dusen kontroller oncelik sirasinda gelir`() {
        val result = validate(setupFrame(shoulderGap = 0.25f, torsoScale = 0.25f), fps = 5.0)

        assertEquals(
            listOf(
                SetupCheck.ADEQUATE_LIGHT,
                SetupCheck.CORRECT_DISTANCE,
                SetupCheck.CORRECT_ANGLE,
            ),
            result.failed
        )
    }

    // ---------- Konfigurasyon ----------

    @Test
    fun `motor genel - farkli required_view sadece config ile degisir`() {
        // "Yeni egzersiz eklemek kod yazmak degil" iddiasinin testi.
        val frontConfig = SetupConfig(requiredView = ViewType.FRONT)
        val result = SetupValidator(frontConfig).validate(setupFrame(shoulderGap = 0.25f), 25.0)

        assertFalse(SetupCheck.CORRECT_ANGLE in result.failed)
    }
}
