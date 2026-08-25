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
 * `torso_angle_vertical` — govdenin (kalca->omuz) DIKEY eksenle acisi, derece [0, 90].
 *
 * 0 = govde dimdik (oturuyor/ayakta), 90 = govde tamamen yatay (sirt ustu yatis).
 *
 * MEKIGIN govde acisi olcumu. Ayrica squat spec'inde one egilme icin tanimli
 * (`feature-spec.md`).
 *
 * NEDEN [torsoInclination] YETMIYOR: o olcum omuz->AYAK BILEGI dogrusunu aliyor ve
 * push-up'ta govde ile bacak ayni dogru uzerinde oldugu icin dogru calisiyor. Mekikte
 * dizler bukulu, ayak bilegi neredeyse kalcanin altinda — omuz->ayak bilegi dogrusu
 * govdeyi HIC temsil etmiyor. Govde acisi kalca->omuz'dan olculmeli.
 *
 * @return Omuz ya da kalca noktalarinin hicbiri guvenilir degilse `null`.
 */
fun PoseFrame.torsoAngleVertical(basis: NormalizationBasis): Float? {
    val midHip = midNormalized(LEFT_HIP, RIGHT_HIP, basis) ?: return null
    val midShoulder = midNormalized(LEFT_SHOULDER, RIGHT_SHOULDER, basis) ?: return null
    return angleToVertical(midHip, midShoulder)
}

/**
 * `neck_flexion` — NOSE-omuz-kalca acisi, vertex OMUZDA. Derece [0, 180].
 *
 * `situp.md` `features`: `neck_flexion = angle_at(NOSE, mid_shoulder, mid_hip)`.
 * `NECK_PULL` hatasinin girdisi — eller ensedeyken basi asagi/one cekmek bu
 * aciyi kisisel notrunden (rahat sirtustu yatis) kucultur.
 *
 * NEDEN KULAK DEGIL BURUN: `LandmarkType` yalnizca 17 nokta tasiyor ve `EAR`
 * bunlardan biri degil. Baş acisinin dogru olcumu kulak-omuz dogrusudur; burun
 * yuzun ucunde oldugu icin kisinin nereye baktigina da hassas — bu yuzden
 * `NECK_PULL` `severity: safety` olsa da spec'te `warning_only: true` (bkz.
 * `SitUpFormAnalyzer`): dusuk guvenli bir olcum uyari uretir, tekrari
 * GECERSIZ KILMAZ. Motor zaten form bulgularini hicbir zaman sayima
 * bagli tutmuyor — bu ayrim icin ozel bir kod gerekmiyor.
 *
 * ★ ONCEDEN "wrist_ear_distance" TABANLI BIR VERSIYON DUSUNULMUS VE
 * BILEGIN MEKIKTE GORUNMEZ OLMASI YUZUNDEN VAZGECILMISTI ★ (eski kod yorumu,
 * bkz. git gecmisi). Bu formul BILEK KULLANMIYOR — yalnizca NOSE + omuz + kalca,
 * ucu de mekik sirasinda genelde gorunur durumda. Eski itiraz artik gecersiz.
 */
fun PoseFrame.neckFlexion(basis: NormalizationBasis): Float? {
    val nose = normalized(LandmarkType.NOSE, basis) ?: return null
    val midShoulder = midNormalized(LEFT_SHOULDER, RIGHT_SHOULDER, basis) ?: return null
    val midHip = midNormalized(LEFT_HIP, RIGHT_HIP, basis) ?: return null
    return angleAt(nose, midShoulder, midHip)
}

// ---------------------------------------------------------------------------
//  Taraf guvenleri ve secime gore aci
// ---------------------------------------------------------------------------

/** Dirsek zincirinin (omuz-dirsek-bilek) guveni. */
fun PoseFrame.elbowConfidence(side: BodySide): Float? = when (side) {
    BodySide.LEFT -> chainConfidence(LEFT_SHOULDER, LEFT_ELBOW, LEFT_WRIST)
    BodySide.RIGHT -> chainConfidence(RIGHT_SHOULDER, RIGHT_ELBOW, RIGHT_WRIST)
}

/** Diz zincirinin (kalca-diz-ayak bilegi) guveni. */
fun PoseFrame.kneeConfidence(side: BodySide): Float? = when (side) {
    BodySide.LEFT -> chainConfidence(LEFT_HIP, LEFT_KNEE, LEFT_ANKLE)
    BodySide.RIGHT -> chainConfidence(RIGHT_HIP, RIGHT_KNEE, RIGHT_ANKLE)
}

/**
 * Taraf secimi hangi eklem zincirinin guvenine bakacak.
 *
 * NEDEN EGZERSIZE GORE DEGISIYOR:
 * Taraf, o egzersizin FAZ SINYALINI tasiyan zincire gore secilmeli. Push-up'ta bu
 * dirsek zinciri (omuz-dirsek-bilek). Mekikte eller ensede — bilek kapali, dirsek
 * zincirinin guveni surekli dusuk. Dirsege bakilsaydi taraf hic secilemez, secilemeyince
 * TUM feature'lar `null` doner ve kayit veri setinden elenirdi. Mekikte guvenilir olan
 * ve hareketi tasiyan zincir diz zinciri (kalca-diz-ayak bilegi).
 */
enum class SideChain {
    ELBOW,
    KNEE;

    fun confidence(frame: PoseFrame, side: BodySide): Float? = when (this) {
        ELBOW -> frame.elbowConfidence(side)
        KNEE -> frame.kneeConfidence(side)
    }
}

/**
 * Secime gore dirsek acisi.
 *
 * [SideChoice.BOTH] durumunda iki tarafin ORTALAMASI alinir — gurultuyu azaltir.
 * Bir taraf hesaplanamiyorsa digeri kullanilir; ikisi de yoksa `null`.
 */
fun PoseFrame.elbowAngle(choice: SideChoice): Float? = angleByChoice(
    choice = choice,
    left = { elbowAngle(BodySide.LEFT) },
    right = { elbowAngle(BodySide.RIGHT) }
)

/** Secime gore diz acisi. Bkz. [elbowAngle]. */
fun PoseFrame.kneeAngle(choice: SideChoice): Float? = angleByChoice(
    choice = choice,
    left = { kneeAngle(BodySide.LEFT) },
    right = { kneeAngle(BodySide.RIGHT) }
)

private inline fun angleByChoice(
    choice: SideChoice,
    left: () -> Float?,
    right: () -> Float?,
): Float? = when (choice) {
    SideChoice.LEFT -> left()
    SideChoice.RIGHT -> right()
    SideChoice.BOTH -> {
        val l = left()
        val r = right()
        when {
            l != null && r != null -> (l + r) / 2f
            else -> l ?: r
        }
    }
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
