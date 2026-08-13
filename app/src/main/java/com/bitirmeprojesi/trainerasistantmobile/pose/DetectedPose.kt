package com.bitirmeprojesi.trainerasistantmobile.pose

import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseLandmark

/**
 * ML Kit'ten bagimsiz, sade pose verisi.
 *
 * Bu sinif ML Kit tiplerini ICERMEZ — sadece sayilar. Boylece :app'in geri kalani
 * ve ADIM 7'den sonra :core, ML Kit'in varligini bilmez.
 *
 * ADIM 7'de bu dosya :core moduline tasinacak ve `PoseFrame` adini alacak.
 *
 * @param imageWidth  Landmark koordinatlarinin ait oldugu goruntunun genisligi.
 * @param imageHeight Ayni goruntunun yuksekligi.
 *
 * Bu iki alan ADIM 6'da onemli: landmark'lar analiz goruntusunun (or. 640x480)
 * koordinat sisteminde geliyor, ekrana cizerken preview boyutuna olceklenecek.
 */
data class DetectedPose(
    val landmarks: List<Landmark>,
    val imageWidth: Int,
    val imageHeight: Int,
) {
    val isEmpty: Boolean get() = landmarks.isEmpty()

    companion object {
        val EMPTY = DetectedPose(emptyList(), 0, 0)
    }
}

/**
 * @param type ML Kit landmark indeksi (0 = NOSE, 11 = LEFT_SHOULDER, ...).
 * @param likelihood Bu noktanin ne kadar guvenilir oldugu [0, 1].
 *   0.5 altindaki degerler kullanilmayacak (pose-math confidence gating kurali).
 */
data class Landmark(
    val type: Int,
    val x: Float,
    val y: Float,
    val likelihood: Float,
)

/**
 * ML Kit -> sade veri donusumu. ADIM 12'deki "Adapter" katmani bu.
 *
 * @param rotationDegrees Frame'e uygulanan rotasyon. 90/270 derecede goruntunun
 *   en-boy oranı yer degistirir; ML Kit landmark'lari DONDURULMUS goruntunun
 *   koordinat sisteminde dondurur, o yuzden genislik/yukseklik de takas edilmeli.
 */
internal fun Pose.toDetectedPose(
    rotationDegrees: Int,
    proxyWidth: Int,
    proxyHeight: Int,
): DetectedPose {
    val landmarks: List<PoseLandmark> = allPoseLandmarks
    if (landmarks.isEmpty()) return DetectedPose.EMPTY

    val rotated = rotationDegrees == 90 || rotationDegrees == 270
    val width = if (rotated) proxyHeight else proxyWidth
    val height = if (rotated) proxyWidth else proxyHeight

    return DetectedPose(
        landmarks = landmarks.map { lm ->
            Landmark(
                type = lm.landmarkType,
                x = lm.position.x,
                y = lm.position.y,
                likelihood = lm.inFrameLikelihood
            )
        },
        imageWidth = width,
        imageHeight = height
    )
}
