package com.bitirmeprojesi.trainerasistant.core.ml

import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.pose.SideChoice
import com.bitirmeprojesi.trainerasistant.core.pose.normalizationBasis
import com.bitirmeprojesi.trainerasistant.core.session.PushUpSequence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Feature vektoru + offline etiketleme + CSV.
 *
 * Sentetik sinav sekansi kullaniliyor ([PushUpSequence]) — gercek video gerekmiyor,
 * cunku bu katman yalnizca [PoseFrame] goruyor.
 */
class MlPipelineTest {

    private val eps = 1e-3f

    // ---------- Feature vektoru ----------

    @Test
    fun `vektor beklenen boyutta`() {
        val frame = PushUpSequence.frame(120f, 0L)
        val v = PoseFeatures.extract(frame, SideChoice.BOTH)!!

        assertEquals(PoseFeatures.SIZE, v.size)
        assertEquals(7, PoseFeatures.NAMES.size)
    }

    @Test
    fun `dirsek acisi vektorde dogru yerde`() {
        val v = PoseFeatures.extract(PushUpSequence.frame(95f, 0L), SideChoice.BOTH)!!

        assertEquals(95f, v[PoseFeatures.ELBOW_ANGLE], 0.5f)
    }

    @Test
    fun `plank pozisyonunda govde yatay olarak olculur`() {
        val v = PoseFeatures.extract(PushUpSequence.frame(175f, 0L), SideChoice.BOTH)!!

        assertEquals(0f, v[PoseFeatures.TORSO_INCLINATION], 1f)
    }

    @Test
    fun `yan goruste omuz genisligi orani dusuk`() {
        val v = PoseFeatures.extract(PushUpSequence.frame(175f, 0L), SideChoice.BOTH)!!

        assertTrue("yan gorus bekleniyor: ${v[PoseFeatures.SHOULDER_WIDTH_RATIO]}",
            v[PoseFeatures.SHOULDER_WIDTH_RATIO] < 0.35f)
    }

    @Test
    fun `omuz bilege yaklasinca mesafe feature'i azalir`() {
        // NOT: [PushUpSequence] omuzu ve bilegi SABIT tutup yalnizca dirsegi disari
        // aciyor, yani orada bu mesafe hic degismez. Gercekte bilek yerde sabittir ve
        // OMUZ asagi iner. Sentetik uretecin bu kusuru gercek videolarda yok; feature'i
        // burada dogrudan, elle kurulmus iki kare uzerinde test ediyoruz.
        val far = PushUpSequence.frame(175f, 0L)
        val near = far.copy(
            landmarks = far.landmarks.mapValues { (type, l) ->
                if (type.name.endsWith("WRIST")) l.copy(y = l.y - 0.12f) else l
            }
        )

        val a = PoseFeatures.extract(far, SideChoice.BOTH)!![PoseFeatures.WRIST_SHOULDER_DIST]
        val b = PoseFeatures.extract(near, SideChoice.BOTH)!![PoseFeatures.WRIST_SHOULDER_DIST]

        assertTrue("bilek omuza yaklasinca mesafe azalmali: $a -> $b", b < a)
    }

    @Test
    fun `mesafe feature'i dirsek landmarkina IHTIYAC DUYMAZ`() {
        // Dayaniklilik gerekcesi: elbow_angle uc landmark ister, bu feature iki.
        // Dirsek guveni dustugunde model elinde hala bir kol olcumu bulur.
        val frame = PushUpSequence.frame(120f, 0L)
        val basis = frame.normalizationBasis()!!

        assertNotNull(frame.wristShoulderDistance(basis, SideChoice.BOTH))
    }

    @Test
    fun `dirsek aciklik olcumu AYNALAMADAN etkilenmez`() {
        // Veri setlerinin bir kismi yatay cevrilerek cogaltilmis. Isaretli bir yatay
        // olcum aynalaninca isaret degistirirdi; mutlak deger degistirmez.
        val normal = PushUpSequence.frame(90f, 0L)
        val mirrored = normal.copy(
            landmarks = normal.landmarks.mapValues { (_, l) -> l.copy(x = 1f - l.x) }
        )

        val a = PoseFeatures.extract(normal, SideChoice.BOTH)!!
        val b = PoseFeatures.extract(mirrored, SideChoice.BOTH)!!

        assertEquals(a[PoseFeatures.ELBOW_OFFSET], b[PoseFeatures.ELBOW_OFFSET], eps)
        assertEquals(a[PoseFeatures.ELBOW_ANGLE], b[PoseFeatures.ELBOW_ANGLE], eps)
    }

    @Test
    fun `eksik landmark tum vektoru dusurur`() {
        // Sifirla doldurmak yerine kareyi atiyoruz: 0 derece gecerli bir acidir,
        // doldurmak modele yanlis bilgi ogretir.
        val frame = PushUpSequence.frame(120f, 0L)
        val crippled = frame.copy(
            landmarks = frame.landmarks.filterKeys {
                it != com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_ANKLE &&
                    it != com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_ANKLE
            }
        )

        assertNotNull(frame.normalizationBasis())
        assertNull(PoseFeatures.extract(crippled, SideChoice.BOTH))
    }

    // ---------- Etiketleme ----------

    @Test
    fun `sinav kaydinda uclar etiketlenir, arasi atilir`() {
        val frames = PushUpSequence.set(count = 3)
        val result = SequenceLabeler.label(frames, "test.mp4", RecordingClass.PUSH_UP)

        assertTrue(result.report.accepted)
        val labels = result.frames.map { it.label }.toSet()
        assertTrue(FrameLabel.TOP in labels)
        assertTrue(FrameLabel.BOTTOM in labels)
        assertFalse("DISCARD veri setine girmemeli", FrameLabel.DISCARD in labels)
    }

    @Test
    fun `olculen aralik gercek araliga yakin`() {
        val frames = PushUpSequence.set(count = 3, top = 175f, bottom = 70f)
        val report = SequenceLabeler.label(frames, "t.mp4", RecordingClass.PUSH_UP).report

        // Yuzdelik + smoothing bir miktar daraltir; genis tolerans bilincli.
        assertEquals(175f, report.elbowTop!!, 12f)
        assertEquals(70f, report.elbowBottom!!, 12f)
    }

    @Test
    fun `NOT_PUSH_UP kaydinda her gecerli kare negatif`() {
        val frames = PushUpSequence.set(count = 2)
        val result = SequenceLabeler.label(frames, "plank.mp4", RecordingClass.NOT_PUSH_UP)

        assertTrue(result.frames.isNotEmpty())
        assertTrue(result.frames.all { it.label == FrameLabel.NOT_PUSHUP })
    }

    @Test
    fun `hareketsiz sinav kaydi REDDEDILIR`() {
        // Kisi pozisyonda duruyor ama tekrar yapmiyor -> gercek bir hareket yok.
        val frames = (0..60).map { PushUpSequence.frame(170f, it * PushUpSequence.FRAME_NANOS) }
        val report = SequenceLabeler.label(frames, "durgun.mp4", RecordingClass.PUSH_UP).report

        assertFalse(report.accepted)
        assertTrue(report.rejectReason!!.contains("aralig"))
    }

    @Test
    fun `takip kopuk kayit REDDEDILIR`() {
        // Karelerin cogunda vucut yok -> bacaklari kadraj disinda kalan video gibi.
        val good = PushUpSequence.set(count = 1)
        val frames = good.mapIndexed { i, f ->
            if (i % 3 != 0) PoseFrame.EMPTY.copy(timestampNanos = f.timestampNanos) else f
        }
        val report = SequenceLabeler.label(frames, "kopuk.mp4", RecordingClass.PUSH_UP).report

        assertFalse(report.accepted)
        assertTrue(report.rejectReason!!.contains("takip"))
    }

    @Test
    fun `pozisyonda olmayan kareler BEDAVA NEGATIF olur`() {
        // Sinav kaydinin basinda kisi ayakta: govde dik -> NOT_PUSHUP.
        val standing = (0..30).map { i ->
            val f = PushUpSequence.frame(175f, i * PushUpSequence.FRAME_NANOS)
            // Govdeyi dikeye cevir: ayak bileklerini omzun altina al
            f.copy(landmarks = f.landmarks.mapValues { (type, l) ->
                if (type.name.endsWith("ANKLE")) l.copy(x = 0.30f, y = 1.20f) else l
            })
        }
        val pushup = PushUpSequence.set(count = 3, startNanos = 31 * PushUpSequence.FRAME_NANOS)
        val result = SequenceLabeler.label(standing + pushup, "karisik.mp4", RecordingClass.PUSH_UP)

        val negatives = result.frames.count { it.label == FrameLabel.NOT_PUSHUP }
        assertTrue("ayakta gecen kareler negatif olmali, bulunan: $negatives", negatives > 20)
    }

    // ---------- CSV ----------

    @Test
    fun `csv basligi vektor sirasiyla ayni`() {
        val cols = DatasetCsv.header().split(",")

        assertEquals(3 + PoseFeatures.SIZE, cols.size)
        assertEquals(listOf("source", "frame", "label"), cols.take(3))
        assertEquals(PoseFeatures.NAMES, cols.drop(3))
    }

    @Test
    fun `csv satirinda ondalik NOKTA ile yazilir`() {
        // Turkce locale'de virgul yazilsaydi CSV bozulurdu.
        val frames = SequenceLabeler.label(
            PushUpSequence.set(count = 2), "a.mp4", RecordingClass.PUSH_UP
        ).frames
        val row = DatasetCsv.rows("a.mp4", frames).first()

        assertEquals(3 + PoseFeatures.SIZE, row.split(",").size)
        assertTrue("nokta bekleniyor: $row", row.contains("."))
    }

    @Test
    fun `csv kaynak sutunu tasir - kayda gore bolme icin`() {
        val frames = SequenceLabeler.label(
            PushUpSequence.set(count = 2), "a.mp4", RecordingClass.PUSH_UP
        ).frames
        val rows = DatasetCsv.rows("push up 1.mp4", frames)

        assertTrue(rows.all { it.startsWith("push up 1.mp4,") })
    }

    @Test
    fun `ozet sinif dagilimini bildirir`() {
        val a = SequenceLabeler.label(PushUpSequence.set(3), "a.mp4", RecordingClass.PUSH_UP)
        val b = SequenceLabeler.label(PushUpSequence.set(2), "b.mp4", RecordingClass.NOT_PUSH_UP)
        val summary = DatasetSummary(listOf(a.report, b.report))

        val totals = summary.labelTotals()
        assertTrue(totals[FrameLabel.TOP]!! > 0)
        assertTrue(totals[FrameLabel.NOT_PUSHUP]!! > 0)
        assertFalse(FrameLabel.DISCARD in totals)
        assertEquals(2, summary.accepted.size)
    }
}
