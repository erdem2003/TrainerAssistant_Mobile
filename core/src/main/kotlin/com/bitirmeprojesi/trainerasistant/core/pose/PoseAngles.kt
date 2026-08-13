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

/**
 * Vucudun sag/sol tarafi.
 *
 * DIKKAT: Bu DETECTOR'in sol/sagi. On kamerada goruntu aynali oldugu icin
 * [LEFT] kullanicinin sag tarafi olabilir. Simetrik hesaplarda (dirsek acisi gibi)
 * fark etmez; asimetri olcen feature'larda (ADIM 12+) hesaba katilmali.
 */
enum class BodySide { LEFT, RIGHT }

/**
 * Dirsek acisi: omuz - dirsek - bilek.
 *
 * Push-up'in ANA FAZ SINYALI. Kol tam duz ~180, tam bukulu ~40-60 derece.
 *
 * @return Derece [0, 180], veya uc noktadan biri guvenilir degilse `null`.
 *   `null` donmek bilincli: guvenilmez landmark'a dayanan bir aci uretip
 *   ona gore "biraz daha asagi in" demek, hic bir sey dememekten kotudur.
 */
fun PoseFrame.elbowAngle(side: BodySide): Float? {
    val shoulder = if (side == BodySide.LEFT) LEFT_SHOULDER else RIGHT_SHOULDER
    val elbow = if (side == BodySide.LEFT) LEFT_ELBOW else RIGHT_ELBOW
    val wrist = if (side == BodySide.LEFT) LEFT_WRIST else RIGHT_WRIST
    return angleAtOrNull(shoulder, elbow, wrist)
}

/**
 * Diz acisi: kalca - diz - ayak bilegi.
 *
 * Squat'in ANA FAZ SINYALI. Ayakta ~175-180, parallel ~90, derin ~60-70 derece.
 */
fun PoseFrame.kneeAngle(side: BodySide): Float? {
    val hip = if (side == BodySide.LEFT) LEFT_HIP else RIGHT_HIP
    val knee = if (side == BodySide.LEFT) LEFT_KNEE else RIGHT_KNEE
    val ankle = if (side == BodySide.LEFT) LEFT_ANKLE else RIGHT_ANKLE
    return angleAtOrNull(hip, knee, ankle)
}

/**
 * Kalca acisi: omuz - kalca - diz.
 *
 * Squat'ta govde-kalca iliskisi. Push-up'ta govde duzlugunun IKINCIL gostergesi —
 * tek basina yeterli DEGIL: hem sarkma hem yukari kalkma aciyi 180'den uzaklastirir,
 * isaretsiz aci ikisini ayirt edemez. Push-up icin `hip_vertical_offset` gerekecek
 * (ADIM 12).
 */
fun PoseFrame.hipAngle(side: BodySide): Float? {
    val shoulder = if (side == BodySide.LEFT) LEFT_SHOULDER else RIGHT_SHOULDER
    val hip = if (side == BodySide.LEFT) LEFT_HIP else RIGHT_HIP
    val knee = if (side == BodySide.LEFT) LEFT_KNEE else RIGHT_KNEE
    return angleAtOrNull(shoulder, hip, knee)
}

/**
 * Uc landmark'tan aci — hepsi guvenilirse.
 *
 * pose-math §2: bagli landmark'lardan biri esigin altindaysa feature `null` doner.
 * Varsayilan deger atanmaz, son bilinen deger kullanilmaz, tahmin edilmez.
 */
private fun PoseFrame.angleAtOrNull(
    a: LandmarkType,
    b: LandmarkType,
    c: LandmarkType,
): Float? {
    if (!areReliable(a, b, c)) return null
    val pa = this[a] ?: return null
    val pb = this[b] ?: return null
    val pc = this[c] ?: return null
    return angleAt(pa, pb, pc)
}
