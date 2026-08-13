package com.bitirmeprojesi.trainerasistant.core.pose

import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_ANKLE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_ELBOW
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_HIP
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_KNEE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_SHOULDER
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_WRIST
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PoseAnglesTest {

    private val eps = 0.01f

    private fun frame(
        vararg points: Triple<LandmarkType, Pair<Float, Float>, Float>,
    ): PoseFrame = PoseFrame(
        landmarks = points.associate { (type, xy, likelihood) ->
            type to Landmark(xy.first, xy.second, likelihood)
        },
        imageWidth = 480,
        imageHeight = 640,
        timestampNanos = 0L
    )

    private infix fun LandmarkType.at(xy: Pair<Float, Float>) = Triple(this, xy, 0.9f)
    private fun LandmarkType.weak(xy: Pair<Float, Float>) = Triple(this, xy, 0.3f)

    // ---------- Dirsek acisi ----------

    @Test
    fun `dirsek acisi ucten-uca vektor`() {
        // test-vectors.md §7 — gercekci bir yan gorus iskelet parcasi
        val f = frame(
            LEFT_SHOULDER at (0.50f to 0.40f),
            LEFT_ELBOW at (0.62f to 0.48f),
            LEFT_WRIST at (0.62f to 0.62f)
        )

        assertEquals(123.69f, f.elbowAngle(BodySide.LEFT)!!, eps)
    }

    @Test
    fun `kol tam acikken yaklasik 180 derece`() {
        val f = frame(
            LEFT_SHOULDER at (100f to 100f),
            LEFT_ELBOW at (100f to 200f),
            LEFT_WRIST at (100f to 300f)
        )

        assertEquals(180f, f.elbowAngle(BodySide.LEFT)!!, eps)
    }

    @Test
    fun `kol tam bukulu ise aci kucuk`() {
        val f = frame(
            LEFT_SHOULDER at (100f to 100f),
            LEFT_ELBOW at (100f to 200f),
            LEFT_WRIST at (100f to 110f)   // bilek omuza geri katlanmis
        )

        val angle = f.elbowAngle(BodySide.LEFT)!!
        assertEquals(0f, angle, 6f)  // ~0-6 derece
    }

    // ---------- Guven kapisi ----------

    @Test
    fun `zayif bilek dirsek acisini null yapar`() {
        val f = frame(
            LEFT_SHOULDER at (0.50f to 0.40f),
            LEFT_ELBOW at (0.62f to 0.48f),
            LEFT_WRIST.weak(0.62f to 0.62f)
        )

        // Guvenilmez noktaya dayanan aci uretip ona gore kocluk yapmaktansa
        // hicbir sey soylememeyi seciyoruz.
        assertNull(f.elbowAngle(BodySide.LEFT))
    }

    @Test
    fun `eksik landmark null verir`() {
        val f = frame(
            LEFT_SHOULDER at (0.50f to 0.40f),
            LEFT_ELBOW at (0.62f to 0.48f)
            // bilek yok
        )

        assertNull(f.elbowAngle(BodySide.LEFT))
    }

    @Test
    fun `bos frame null verir`() {
        assertNull(PoseFrame.EMPTY.elbowAngle(BodySide.LEFT))
        assertNull(PoseFrame.EMPTY.kneeAngle(BodySide.LEFT))
        assertNull(PoseFrame.EMPTY.hipAngle(BodySide.LEFT))
    }

    // ---------- Diz acisi ----------

    @Test
    fun `ayakta dururken diz acisi 180'e yakin`() {
        val f = frame(
            LEFT_HIP at (100f to 300f),
            LEFT_KNEE at (100f to 450f),
            LEFT_ANKLE at (100f to 600f)
        )

        assertEquals(180f, f.kneeAngle(BodySide.LEFT)!!, eps)
    }

    @Test
    fun `parallel squat'ta diz acisi 90 derece`() {
        // Ust bacak yatay, alt bacak dikey
        val f = frame(
            LEFT_HIP at (200f to 400f),
            LEFT_KNEE at (100f to 400f),
            LEFT_ANKLE at (100f to 550f)
        )

        assertEquals(90f, f.kneeAngle(BodySide.LEFT)!!, eps)
    }

    // ---------- Kalca acisi ----------

    @Test
    fun `kalca acisi govde duzlugu`() {
        // test-vectors.md §7 — ~duz govde
        val f = frame(
            LEFT_SHOULDER at (0.50f to 0.40f),
            LEFT_HIP at (0.35f to 0.45f),
            LEFT_KNEE at (0.20f to 0.47f)
        )

        assertEquals(169.16f, f.hipAngle(BodySide.LEFT)!!, eps)
    }

    // ---------- Taraf ayrimi ----------

    @Test
    fun `sag taraf istendiginde sol veriyle hesap yapilmaz`() {
        val f = frame(
            LEFT_SHOULDER at (0.50f to 0.40f),
            LEFT_ELBOW at (0.62f to 0.48f),
            LEFT_WRIST at (0.62f to 0.62f)
        )

        assertNull(f.elbowAngle(BodySide.RIGHT))
    }
}
