package com.bitirmeprojesi.trainerasistantmobile.pose

import com.bitirmeprojesi.trainerasistant.core.pose.Landmark
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseLandmark

/**
 * ML Kit -> [PoseFrame] donusumu. Mimarinin adapter katmani.
 *
 * ML Kit'in numaralandirmasi (11 = LEFT_SHOULDER gibi) SADECE burada bilinir.
 * :core bu numaralari hic gormez; boylece ileride baska bir pose kutuphanesine
 * gecilirse ya da kendi modelimiz kullanilirsa yalnizca bu dosya degisir.
 */

/**
 * Kullandigimiz 17 nokta. ML Kit 33 nokta veriyor; goz, kulak, agiz ve el detay
 * noktalari hicbir feature'da kullanilmadigi icin bu tabloya hic girmiyor ve
 * donusumde atiliyor.
 */
private val LANDMARK_TYPES: Map<Int, LandmarkType> = mapOf(
    PoseLandmark.NOSE to LandmarkType.NOSE,

    PoseLandmark.LEFT_SHOULDER to LandmarkType.LEFT_SHOULDER,
    PoseLandmark.RIGHT_SHOULDER to LandmarkType.RIGHT_SHOULDER,
    PoseLandmark.LEFT_ELBOW to LandmarkType.LEFT_ELBOW,
    PoseLandmark.RIGHT_ELBOW to LandmarkType.RIGHT_ELBOW,
    PoseLandmark.LEFT_WRIST to LandmarkType.LEFT_WRIST,
    PoseLandmark.RIGHT_WRIST to LandmarkType.RIGHT_WRIST,

    PoseLandmark.LEFT_HIP to LandmarkType.LEFT_HIP,
    PoseLandmark.RIGHT_HIP to LandmarkType.RIGHT_HIP,
    PoseLandmark.LEFT_KNEE to LandmarkType.LEFT_KNEE,
    PoseLandmark.RIGHT_KNEE to LandmarkType.RIGHT_KNEE,
    PoseLandmark.LEFT_ANKLE to LandmarkType.LEFT_ANKLE,
    PoseLandmark.RIGHT_ANKLE to LandmarkType.RIGHT_ANKLE,

    PoseLandmark.LEFT_HEEL to LandmarkType.LEFT_HEEL,
    PoseLandmark.RIGHT_HEEL to LandmarkType.RIGHT_HEEL,
    PoseLandmark.LEFT_FOOT_INDEX to LandmarkType.LEFT_FOOT_INDEX,
    PoseLandmark.RIGHT_FOOT_INDEX to LandmarkType.RIGHT_FOOT_INDEX,
)

/**
 * @param rotationDegrees Frame'e uygulanan rotasyon. 90/270 derecede goruntunun
 *   en-boyu yer degistirir; ML Kit landmark'lari DONDURULMUS goruntunun koordinat
 *   sisteminde dondurur, o yuzden genislik/yukseklik de takas edilmeli.
 *   Takas edilmezse iskelet ezik/kaymis cizilir.
 * @param timestampNanos Kameranin sensor zaman damgasi.
 */
internal fun Pose.toPoseFrame(
    rotationDegrees: Int,
    proxyWidth: Int,
    proxyHeight: Int,
    timestampNanos: Long,
): PoseFrame {
    val detected = allPoseLandmarks
    if (detected.isEmpty()) return PoseFrame.EMPTY

    val rotated = rotationDegrees == 90 || rotationDegrees == 270
    val width = if (rotated) proxyHeight else proxyWidth
    val height = if (rotated) proxyWidth else proxyHeight

    val landmarks = buildMap {
        detected.forEach { mlLandmark ->
            val type = LANDMARK_TYPES[mlLandmark.landmarkType] ?: return@forEach
            put(
                type,
                Landmark(
                    x = mlLandmark.position.x,
                    y = mlLandmark.position.y,
                    likelihood = mlLandmark.inFrameLikelihood
                )
            )
        }
    }

    return PoseFrame(
        landmarks = landmarks,
        imageWidth = width,
        imageHeight = height,
        timestampNanos = timestampNanos
    )
}
