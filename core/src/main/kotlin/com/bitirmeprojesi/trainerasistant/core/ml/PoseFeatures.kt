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
import com.bitirmeprojesi.trainerasistant.core.pose.torsoAngleVertical
import com.bitirmeprojesi.trainerasistant.core.pose.torsoInclination
import kotlin.math.abs

/**
 * Faz sinif landirici icin feature KATALOGU.
 *
 * GOREV: bir kareyi `START` / `PEAK` / `OTHER` diye ayirt etmeye yetecek olcumler.
 * Form hatasi tespiti BU VEKTORUN ISI DEGIL — o ayri bir katman
 * (`ExerciseFeatures` implementasyonlari + esikler).
 *
 * NEDEN SUPERSET + ALT KUME:
 * Baslangicta burasi 7 elemanli SABIT bir vektordu ve push-up'a gore secilmisti.
 * Mekik eklenirken iki sorun cikti:
 *
 *  1. Mekigin ihtiyaci olan [TORSO_ANGLE_VERTICAL] listede yoktu. Listeye eklemek
 *     vektor boyutunu 7'den 8'e cikarir ve **egitilmis push-up modelini bozardi**
 *     (7 girdi bekliyor).
 *  2. Vektorun 3/7'si kol merkezli (dirsek, bilek). Mekikte eller ensede — bilek
 *     kapali. "Hepsi ya da hicbiri" kurali yuzunden TUM vektor `null` donerdi ve
 *     kayitlar `MIN_VALID_RATIO` filtresine takilip elenirdi. Bu tam olarak push-up
 *     veri setini bir kez bosaltan hatanin sinifi (trainer_ann/OZET.md §3).
 *
 * Cozum: [NAMES] artik bilinen TUM feature'larin katalogu; her model kendi alt
 * kumesini `meta.json`'da **isimle** bildiriyor ve [extract] yalnizca o sutunlari
 * uretiyor. Bir modelin istemedigi feature `null` olsa da o modelin vektoru dusmez.
 * Katologa yeni feature eklemek mevcut modellerin hicbirini etkilemez.
 *
 * TASARIM KURALLARI (degismedi):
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
 *    tekrarin kareleri birbirinin ayni). Katalog buyuse de her modelin ALT KUMESI
 *    kucuk kalmali.
 */
object PoseFeatures {

    const val ELBOW_ANGLE = 0
    const val WRIST_SHOULDER_DIST = 1
    const val ELBOW_OFFSET = 2
    const val TORSO_INCLINATION = 3
    const val HIP_ANGLE = 4
    const val KNEE_ANGLE = 5
    const val SHOULDER_WIDTH_RATIO = 6
    const val TORSO_ANGLE_VERTICAL = 7

    /**
     * Bilinen tum feature'lar. Sira **sozlesmedir**: indeks sabitleri ve kayitli
     * `meta.json` dosyalari buna dayaniyor.
     *
     * Yeni feature yalnizca **sona** eklenir. Araya eklemek mevcut indeks sabitlerini
     * kaydirir; modeller isimle esletigi icin tahmin uretmeye devam eder ama YANLIS
     * sutunla — sessiz hatalarin en pahalisi.
     */
    val NAMES = listOf(
        "elbow_angle",            // derece  — push-up faz sinyali
        "wrist_shoulder_dist",    // torso   — kol uzanimi; elbow_angle'a yedek
        "elbow_offset",           // torso   — dirsegin govdeden yanal uzakligi (mutlak)
        "torso_inclination",      // derece  — omuz->ayak bilegi; ayakta (90) vs plank (0)
        "hip_angle",              // derece  — mekik faz sinyali; oturuyor mu (90 vs 175)
        "knee_angle",             // derece  — dizler bukulu mu (mekik kurulum kapisi)
        "shoulder_width_ratio",   // oran    — yan mi on mu gorus
        "torso_angle_vertical",   // derece  — kalca->omuz; mekik govde acisi
    )

    /** Katalog boyutu. Bir MODELIN girdi boyutu degildir — o, alt kumesinin boyudur. */
    val CATALOG_SIZE = NAMES.size

    /**
     * Isim listesini katalog indekslerine cevirir.
     *
     * @throws IllegalArgumentException bilinmeyen bir isimde. Sessizce atlamak,
     *   modelin bekledigi sutunu almadan calismaya devam etmesi demek olurdu.
     */
    fun indicesOf(names: List<String>): IntArray = IntArray(names.size) { i ->
        val index = NAMES.indexOf(names[i])
        require(index >= 0) { "bilinmeyen feature: '${names[i]}' (katalog: $NAMES)" }
        index
    }

    /** Indeks dizisinin isimleri — CSV basligi icin. */
    fun namesOf(indices: IntArray): List<String> = indices.map { NAMES[it] }

    /**
     * Bu karenin, **istenen sutunlardan** olusan feature vektoru.
     *
     * @param indices Katalog indeksleri; [indicesOf] uretir. Cikti bu sirada gelir.
     * @return Istenen sutunlardan **herhangi biri** hesaplanamiyorsa `null`.
     *
     * NEDEN HEPSI YA DA HICBIRI (istenen alt kume icinde):
     * Eksik degeri sifirla doldurmak modele yanlis bilgi ogretir — 0 derece gecerli
     * bir acidir. Eksik veriyi maskelemek de bu olcekte gereksiz karmasiklik.
     * Tam vektor uretilemeyen kare egitimden DUSER; bu ayni zamanda kalite filtresidir.
     *
     * Kural artik yalnizca ISTENEN sutunlara uygulaniyor: bir egzersizin kullanmadigi
     * feature'in olculememesi o egzersizin karesini dusurmez.
     */
    fun extract(
        frame: PoseFrame,
        basis: NormalizationBasis,
        choice: SideChoice,
        indices: IntArray,
    ): FloatArray? {
        val out = FloatArray(indices.size)
        for (i in indices.indices) {
            out[i] = compute(frame, basis, choice, indices[i]) ?: return null
        }
        return out
    }

    /** Capayi da kendi hesaplayan kolaylik surumu. */
    fun extract(frame: PoseFrame, choice: SideChoice, indices: IntArray): FloatArray? {
        val basis = frame.normalizationBasis() ?: return null
        return extract(frame, basis, choice, indices)
    }

    /** Tek bir katalog sutunu. */
    private fun compute(
        frame: PoseFrame,
        basis: NormalizationBasis,
        choice: SideChoice,
        index: Int,
    ): Float? = when (index) {
        ELBOW_ANGLE -> frame.elbowAngle(choice)
        WRIST_SHOULDER_DIST -> frame.wristShoulderDistance(basis, choice)
        ELBOW_OFFSET -> frame.elbowOffset(basis, choice)
        TORSO_INCLINATION -> frame.torsoInclination(basis)
        HIP_ANGLE -> frame.hipAngleByChoice(choice)
        KNEE_ANGLE -> frame.kneeAngle(choice)
        SHOULDER_WIDTH_RATIO -> frame.shoulderWidthRatio(basis)
        TORSO_ANGLE_VERTICAL -> frame.torsoAngleVertical(basis)
        else -> error("katalog disi feature indeksi: $index")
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
