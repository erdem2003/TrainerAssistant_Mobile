package com.bitirmeprojesi.trainerasistant.core.session

import com.bitirmeprojesi.trainerasistant.core.pose.Landmark
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Sentetik push-up sekansi ureteci — testler icin.
 *
 * Gercek bir kayit gelene kadar boru hattini uctan uca kosturmanin tek yolu bu.
 * Uretilen iskelet [com.bitirmeprojesi.trainerasistant.core.pose.SetupValidator]'in
 * TUM kontrollerini gecer, yani `WorkoutSession` gercekten SETUP -> CALIBRATING ->
 * COUNTING akisini yasar.
 *
 * YAN GORUS ISKELETI (image-normalized, imageHeight = 1):
 * ```
 *   omuz (0.30, 0.50)   kalca (0.55, 0.50)   diz (0.75, 0.50)   ayak (0.90, 0.50)
 *   torso_length = 0.25      shoulder_width_ratio = 0.12  -> SIDE
 *   torso_inclination = 0    -> IN_POSITION
 * ```
 *
 * Kol, dirsek acisi PARAMETRE olacak sekilde konumlandiriliyor: bilek yerde sabit,
 * dirsek acisi degistikce dirsek disari aciliyor. Boylece istenen aciyi birebir
 * uretebiliyoruz — FSM zaten yalnizca aciyi goruyor.
 */
object PushUpSequence {

    const val FRAME_NANOS = 66_700_000L      // ~15 FPS

    private const val SHOULDER_X = 0.30f
    private const val SHOULDER_Y = 0.50f
    private const val WRIST_Y = 0.74f
    private const val ELBOW_Y = 0.62f

    /** Omuz-bilek mesafesinin yarisi; dirsek konumu bundan turetiliyor. */
    private const val HALF_CHORD = 0.12

    /**
     * Verilen dirsek acisini uretecek iskelet.
     *
     * @param elbowAngleDegrees Omuz-dirsek-bilek acisi. 180 = kol tam duz.
     */
    fun frame(
        elbowAngleDegrees: Float,
        timestampNanos: Long,
        likelihood: Float = 0.95f,
        shoulderGap: Float = 0.03f,
        bodyOffsetX: Float = 0f,
    ): PoseFrame {
        val elbowX = elbowX(elbowAngleDegrees)

        fun both(
            left: LandmarkType,
            right: LandmarkType,
            x: Float,
            y: Float,
            gap: Float = 0f,
        ) = listOf(
            left to Landmark(x - gap / 2f + bodyOffsetX, y, likelihood),
            right to Landmark(x + gap / 2f + bodyOffsetX, y, likelihood),
        )

        val landmarks = buildList {
            addAll(both(LandmarkType.LEFT_SHOULDER, LandmarkType.RIGHT_SHOULDER, SHOULDER_X, SHOULDER_Y, shoulderGap))
            addAll(both(LandmarkType.LEFT_ELBOW, LandmarkType.RIGHT_ELBOW, elbowX, ELBOW_Y))
            addAll(both(LandmarkType.LEFT_WRIST, LandmarkType.RIGHT_WRIST, SHOULDER_X, WRIST_Y))
            addAll(both(LandmarkType.LEFT_HIP, LandmarkType.RIGHT_HIP, 0.55f, 0.50f, shoulderGap))
            addAll(both(LandmarkType.LEFT_KNEE, LandmarkType.RIGHT_KNEE, 0.75f, 0.50f))
            addAll(both(LandmarkType.LEFT_ANKLE, LandmarkType.RIGHT_ANKLE, 0.90f, 0.50f))
        }.toMap()

        return PoseFrame(
            landmarks = landmarks,
            imageWidth = 1,
            imageHeight = 1,
            timestampNanos = timestampNanos,
        )
    }

    /**
     * Ikizkenar ucgen: |omuz-dirsek| = |dirsek-bilek| = L, |omuz-bilek| = 2 * HALF_CHORD.
     * Dirsekteki aci theta ise  sin(theta/2) = HALF_CHORD / L.
     */
    private fun elbowX(angleDegrees: Float): Float {
        val halfAngle = Math.toRadians(angleDegrees / 2.0)
        val armLength = HALF_CHORD / sin(halfAngle)
        val offset = sqrt(armLength * armLength - HALF_CHORD * HALF_CHORD)
        return SHOULDER_X + offset.toFloat()
    }

    /**
     * Bir tekrarin aci dizisi: tepede bekle -> in -> dipte bekle -> cik.
     *
     * UCTA BEKLEME KARELERI NEDEN BU KADAR COK:
     * One-Euro filtresi sabit hizli bir rampada kalici bir gecikme tasir
     * ((1-alpha)/alpha oraninda). Hareket durdugunda bu gecikme her karede ~%67
     * azalarak kapanir. Yeterince bekleme karesi olmazsa olculen ROM gercektekinden
     * kucuk cikar.
     *
     * Kol TAM ACIKKEN bu ozellikle onemli: 180 derece civarinda dirsek acisi
     * landmark konumuna asiri duyarlidir (0.001 birimlik konum hatasi ~1 derece
     * eder), yani kucuk bir filtre gecikmesi buyuk bir aci hatasina donusur.
     * Bu sentetik verinin kusuru degil, gercek bir olcum zorlugudur — kilitlenme
     * tespitinin neden zor oldugunun sebebi de budur.
     */
    fun repAngles(
        top: Float = 175f,
        bottom: Float = 70f,
        steps: Int = 8,
        hold: Int = 8,
    ): List<Float> {
        val down = (1..steps).map { top + (bottom - top) * it / steps }
        val up = (1..steps).map { bottom + (top - bottom) * it / steps }
        return List(hold) { top } + down + List(hold) { bottom } + up
    }

    /**
     * [count] tekrarlik kesintisiz bir set.
     *
     * SONDA TEPEDE BEKLEME KARELERI VAR ve bu sart:
     * Filtre gecikmesi yuzunden `p` ancak hareket durduktan birkac kare sonra
     * kilitlenme degerine ulasir. Sekans tam tepede biterse SON tekrar hic
     * kapanmaz ve sayac bir eksik kalir.
     *
     * Bu bir kurgu detayi degil, gercek davranisin karsiligi: kullanici seti
     * bitirdikten sonra tepede duruyor, sayac o anda artiyor. Cihazda bu gecikmenin
     * ne kadar oldugu olculmeli (ADIM 16 cihaz dogrulamasi).
     */
    fun set(
        count: Int,
        top: Float = 175f,
        bottom: Float = 70f,
        startNanos: Long = 0L,
        trailingHold: Int = 8,
    ): List<PoseFrame> {
        var clock = startNanos
        return buildList {
            repeat(count) {
                repAngles(top, bottom).forEach { angle ->
                    add(frame(angle, clock))
                    clock += FRAME_NANOS
                }
            }
            repeat(trailingHold) {
                add(frame(top, clock))
                clock += FRAME_NANOS
            }
        }
    }
}
