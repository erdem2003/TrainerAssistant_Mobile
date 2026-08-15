package com.bitirmeprojesi.trainerasistant.core.session

import com.bitirmeprojesi.trainerasistant.core.pose.Landmark
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PoseRecordingTest {

    private val sample = PoseFrame(
        landmarks = mapOf(
            LandmarkType.LEFT_SHOULDER to Landmark(0.3f, 0.5f, 0.95f),
            LandmarkType.LEFT_ELBOW to Landmark(0.42f, 0.62f, 0.81f),
        ),
        imageWidth = 480,
        imageHeight = 640,
        timestampNanos = 123_456_789L,
    )

    // ---------- Gidis-donus ----------

    @Test
    fun `frame kaydedilip geri okunabilir`() {
        val restored = PoseRecording.decodeFrame(PoseRecording.encodeFrame(sample))

        assertEquals(sample, restored)
    }

    @Test
    fun `landmarki olmayan frame de gidip gelir`() {
        val empty = sample.copy(landmarks = emptyMap())
        val restored = PoseRecording.decodeFrame(PoseRecording.encodeFrame(empty))

        assertEquals(empty, restored)
    }

    @Test
    fun `tam kayit gidip gelir`() {
        val frames = PushUpSequence.set(count = 2)
        val restored = PoseRecording.decode(PoseRecording.encode(frames))

        assertEquals(frames, restored)
    }

    @Test
    fun `kayit basligi yaziliyor`() {
        val lines = PoseRecording.encode(listOf(sample))

        assertEquals(PoseRecording.HEADER, lines.first())
        assertEquals(2, lines.size)
    }

    // ---------- Sayisal kesinlik ----------

    @Test
    fun `ondalik degerler kayipsiz tasinir`() {
        // Locale tuzagi: Turkce locale'de String.format virgullu ondalik uretir ve
        // dosya baska bir cihazda okunamaz. Float.toString() locale bagimsizdir.
        val precise = sample.copy(
            landmarks = mapOf(
                LandmarkType.LEFT_SHOULDER to Landmark(0.123456f, 0.987654f, 0.5f)
            )
        )
        val restored = PoseRecording.decodeFrame(PoseRecording.encodeFrame(precise))

        assertEquals(precise, restored)
    }

    @Test
    fun `satirda virgullu ondalik YOK`() {
        val line = PoseRecording.encodeFrame(sample)

        // Alan ayraci olarak virgul kullaniliyor; ondalik ayraci da virgul olsaydi
        // format cozulemez hale gelirdi.
        assertTrue("nokta bekleniyor: $line", line.contains("0.3"))
    }

    // ---------- Hata durumlari ----------

    @Test(expected = IllegalArgumentException::class)
    fun `bozuk satir sessizce atlanmaz`() {
        // Kismi okuma, testin neyi olctugunu belirsiz kilar — patlamak dogrusu.
        PoseRecording.decodeFrame("123;480")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `bilinmeyen landmark tipi reddedilir`() {
        PoseRecording.decodeFrame("1;480;640;LEFT_TENTACLE,0.1,0.2,0.9")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `baslik yoksa reddedilir`() {
        PoseRecording.decode(listOf(PoseRecording.encodeFrame(sample)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `bos kayit reddedilir`() {
        PoseRecording.decode(emptyList())
    }

    @Test
    fun `bos satirlar atlanir`() {
        // Dosya sonundaki yeni satir kaydi bozmamali.
        val lines = PoseRecording.encode(listOf(sample)) + listOf("", "  ")

        assertEquals(1, PoseRecording.decode(lines).size)
    }

    // ---------- Replay ----------

    @Test
    fun `kayittan oynatma canli akisla AYNI sonucu verir`() {
        // Replay altyapisinin butun anlami bu: kayit, canli veriyle birebir ayni
        // sayimi uretmiyorsa regresyon testi olarak kullanilamaz.
        val frames = PushUpSequence.set(count = 3 + 4)

        val live = WorkoutSession().let { s ->
            frames.forEach { s.update(it, 25.0) }
            s
        }
        val replayed = WorkoutSession().let { s ->
            PoseRecording.decode(PoseRecording.encode(frames)).forEach { s.update(it, 25.0) }
            s
        }

        val liveCount = live.update(frames.last(), 25.0).repCount
        val replayCount = replayed.update(frames.last(), 25.0).repCount

        assertEquals(4, liveCount)
        assertEquals(liveCount, replayCount)
    }
}
