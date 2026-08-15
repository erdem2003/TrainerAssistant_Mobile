package com.bitirmeprojesi.trainerasistant.core.ml

import com.bitirmeprojesi.trainerasistant.core.pose.BodySide
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_ELBOW
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_SHOULDER
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_WRIST
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_ELBOW
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_SHOULDER
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_WRIST
import com.bitirmeprojesi.trainerasistant.core.pose.NormalizationBasis
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.pose.SideChoice
import com.bitirmeprojesi.trainerasistant.core.pose.distance
import com.bitirmeprojesi.trainerasistant.core.pose.elbowAngle
import com.bitirmeprojesi.trainerasistant.core.pose.hipAngle
import com.bitirmeprojesi.trainerasistant.core.pose.kneeAngle
import com.bitirmeprojesi.trainerasistant.core.pose.normalizationBasis
import com.bitirmeprojesi.trainerasistant.core.pose.normalized
import com.bitirmeprojesi.trainerasistant.core.pose.shoulderWidthRatio
import com.bitirmeprojesi.trainerasistant.core.pose.torsoInclination
import kotlin.math.abs

/**
 * Sinif landirici icin feature vektoru.
 *
 * GOREV: bir kareyi `TOP` / `BOTTOM` / `NOT_PUSHUP` diye ayirt etmeye yetecek en kucuk
 * sayi kumesi. Form hatasi tespiti BU VEKTORUN ISI DEGIL — o ayri bir katman
 * (`PushUpFeatures` + esikler).
 *
 * TASARIM KURALLARI:
 *
 * 1. **Sol/sag ayri verilmez.** Yan goruste uzaktaki uzuv kapali; iki tarafi da
 *    beslemek yarisi gurultu olan bir vektor uretir. [SideChoice] ile secilen tarafin
 *    degeri kullanilir, boylece kullanicinin hangi yone baktigi da onemsizlesir.
 *
 * 2. **Aynalamaya dayanikli.** Veri setleri yatay cevirme ile cogaltiliyor
 *    (bir kismi zaten aynalanmis geldi). Isaretli yatay olcumler aynalaninca isaret
 *    degistirir; o yuzden [ELBOW_OFFSET] mutlak deger.
 *
 * 3. **Kalibrasyona gore normalize EDILMEZ.** Cazip ama dongusel: faz sinyali zaten
 *    kalibrasyondan turuyor, onu girdi vermek modele cevabi soylemek olur.
 *
 * 4. **Az boyut.** Elde birkac yuz BAGIMSIZ tekrar var (kare sayisi degil — ayni
 *    tekrarin kareleri birbirinin ayni). 25 boyut asiri ogrenme demek. Yetmezse eklenir.
 */
object PoseFeatures {

    const val ELBOW_ANGLE = 0
    const val WRIST_SHOULDER_DIST = 1
    const val ELBOW_OFFSET = 2
    const val TORSO_INCLINATION = 3
    const val HIP_ANGLE = 4
    const val KNEE_ANGLE = 5
    const val SHOULDER_WIDTH_RATIO = 6

    /** CSV basligi ve model girdisi ayni sirada olmali; tek kaynak burasi. */
    val NAMES = listOf(
        "elbow_angle",            // derece  — TOP/BOTTOM ana sinyali
        "wrist_shoulder_dist",    // torso   — kol uzanimi; elbow_angle'a yedek
        "elbow_offset",           // torso   — dirsegin govdeden yanal uzakligi (mutlak)
        "torso_inclination",      // derece  — ayakta (90) vs plank (0)
        "hip_angle",              // derece  — oturuyor mu (90 vs 175)
        "knee_angle",             // derece  — squat mi
        "shoulder_width_ratio",   // oran    — yan mi on mu gorus
    )

    val SIZE = NAMES.size

    /**
     * Bu karenin feature vektoru.
     *
     * @return Feature'lardan **herhangi biri** hesaplanamiyorsa `null`.
     *
     * NEDEN HEPSI YA DA HICBIRI:
     * Eksik degeri sifirla doldurmak modele yanlis bilgi ogretir — 0 derece gecerli
     * bir acidir. Eksik veriyi maskelemek de bu olcekte gereksiz karmasiklik.
     * Tam vektor uretilemeyen kare egitimden DUSER; bu ayni zamanda kalite filtresidir:
     * bacaklari kadraj disinda kalan bir video kendiliginde elenir.
     */
    fun extract(
        frame: PoseFrame,
        basis: NormalizationBasis,
        choice: SideChoice,
    ): FloatArray? {
        val elbowAngle = frame.elbowAngle(choice) ?: return null
        val wristShoulder = frame.wristShoulderDistance(basis, choice) ?: return null
        val elbowOffset = frame.elbowOffset(basis, choice) ?: return null
        val inclination = frame.torsoInclination(basis) ?: return null
        val hipAngle = frame.hipAngleByChoice(choice) ?: return null
        val kneeAngle = frame.kneeAngle(choice) ?: return null
        val widthRatio = frame.shoulderWidthRatio(basis) ?: return null

        return floatArrayOf(
            elbowAngle, wristShoulder, elbowOffset,
            inclination, hipAngle, kneeAngle, widthRatio,
        )
    }

    /** Capayi da kendi hesaplayan kolaylik surumu. */
    fun extract(frame: PoseFrame, choice: SideChoice): FloatArray? {
        val basis = frame.normalizationBasis() ?: return null
        return extract(frame, basis, choice)
    }
}

/**
 * Omuz ile bilek arasi mesafe, torso biriminde.
 *
 * NEDEN VAR: dirsek acisinin geometrik ikizi (ucgenin kirisi), ama FARKLI landmark
 * ucluleri uzerinden hesaplanmiyor — ayni ucluyu kullaniyor. Degeri, dirsek acisi
 * gurultulendiginde (kol tam acikken aci landmark gurultusune asiri duyarli)
 * daha kararli bir olcum sunmasi.
 *
 * Ayrica plank ayriminda ise yarar: dirsek ustu plankta onkol yerde, bilek omzun
 * cok onunde; sinav dibinde bilek omzun altinda.
 */
fun PoseFrame.wristShoulderDistance(
    basis: NormalizationBasis,
    choice: SideChoice,
): Float? = byChoice(choice,
    left = { sideDistance(basis, LEFT_SHOULDER, LEFT_WRIST) },
    right = { sideDistance(basis, RIGHT_SHOULDER, RIGHT_WRIST) },
)

/**
 * Dirsegin omuzdan yatay uzakligi, torso biriminde, MUTLAK.
 *
 * Mutlak: veri setleri yatay cevirme ile cogaltiliyor ve isaretli bir yatay olcum
 * aynalaninda isaret degistirir. Buyukluk aynalamadan etkilenmez.
 */
fun PoseFrame.elbowOffset(
    basis: NormalizationBasis,
    choice: SideChoice,
): Float? = byChoice(choice,
    left = { sideHorizontalGap(basis, LEFT_SHOULDER, LEFT_ELBOW) },
    right = { sideHorizontalGap(basis, RIGHT_SHOULDER, RIGHT_ELBOW) },
)

/** [SideChoice]'a gore kalca acisi — `PoseAngles` yalnizca [BodySide] surumunu veriyor. */
fun PoseFrame.hipAngleByChoice(choice: SideChoice): Float? = byChoice(choice,
    left = { hipAngle(BodySide.LEFT) },
    right = { hipAngle(BodySide.RIGHT) },
)

private fun PoseFrame.sideDistance(
    basis: NormalizationBasis,
    a: com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType,
    b: com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType,
): Float? {
    val pa = normalized(a, basis) ?: return null
    val pb = normalized(b, basis) ?: return null
    return distance(pa, pb)
}

private fun PoseFrame.sideHorizontalGap(
    basis: NormalizationBasis,
    a: com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType,
    b: com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType,
): Float? {
    val pa = normalized(a, basis) ?: return null
    val pb = normalized(b, basis) ?: return null
    return abs(pb.x - pa.x)
}

/** [SideChoice.BOTH] durumunda iki tarafin ortalamasi; biri yoksa digeri. */
private inline fun byChoice(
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
