package com.bitirmeprojesi.trainerasistant.core.pose

/**
 * Bu projede kullanilan vucut noktalari.
 *
 * Pose detector 33 nokta uretiyor ama goz, kulak, agiz, bas parmak, serce gibi
 * noktalar HICBIR feature'da kullanilmiyor. Tasimanin ve saklamanin anlami yok —
 * burada sadece gercekten kullandigimiz 17 nokta var.
 *
 * DIKKAT: Bu enum bilincli olarak detector'in indeks numaralarini TASIMAZ.
 * ML Kit'in "11 = LEFT_SHOULDER" numaralandirmasi :app tarafindaki adapter'da
 * duruyor. Boylece ileride baska bir pose kutuphanesine gecilirse ya da kendi
 * modelimizi kullanirsak, :core'da tek satir degismez.
 *
 * SOL/SAG UYARISI: Bunlar DETECTOR'in sol/sagi. On kamerada goruntu aynali
 * oldugu icin LEFT_SHOULDER kullanicinin SAG omzu olabilir. Asimetri olcen
 * feature'lar (ADIM 12+) bunu hesaba katmali.
 */
enum class LandmarkType {
    NOSE,

    LEFT_SHOULDER,
    RIGHT_SHOULDER,
    LEFT_ELBOW,
    RIGHT_ELBOW,
    LEFT_WRIST,
    RIGHT_WRIST,

    LEFT_HIP,
    RIGHT_HIP,
    LEFT_KNEE,
    RIGHT_KNEE,
    LEFT_ANKLE,
    RIGHT_ANKLE,

    LEFT_HEEL,
    RIGHT_HEEL,
    LEFT_FOOT_INDEX,
    RIGHT_FOOT_INDEX,
}
