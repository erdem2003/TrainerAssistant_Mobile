package com.bitirmeprojesi.trainerasistant.core.ml

/**
 * Egzersiz basina faz sinif landirici feature alt kumeleri.
 *
 * Her egzersiz [PoseFeatures.NAMES] katalogundan kendi sutunlarini secer. Bu liste
 * ile modelin `meta.json`'undaki `features` listesi **birebir ayni olmalidir**;
 * yukleyici uyusmazlikta hata verir (bkz. `TflitePhaseClassifier`).
 *
 * NEDEN BURADA DA TANIMLI, SADECE meta.json'DA DEGIL:
 * `meta.json` egitilmis modelin ne bekledigini soyler. Bu liste ise veri seti
 * URETILIRKEN hangi sutunlarin yazilacagini soyler — yani modelden ONCE gerekiyor.
 * Ikisi ayni olmak zorunda ve dogrulanmasi da bu yuzden yukleyicide.
 */
object FeatureSets {

    /**
     * Push-up: egitilmis modelin (`pose_classifier.tflite`, 2026-08-15) girdisi.
     *
     * SIRA DEGISTIRILEMEZ — model bu sirayla egitildi ve `scaler` mean/std degerleri
     * sutun sutun buna karsilik geliyor. Yeniden egitilmeden bu liste dokunulmaz.
     */
    val PUSH_UP = listOf(
        "elbow_angle",
        "wrist_shoulder_dist",
        "elbow_offset",
        "torso_inclination",
        "hip_angle",
        "knee_angle",
        "shoulder_width_ratio",
    )

    /**
     * Mekik.
     *
     * KOL FEATURE'LARI BILINCLI OLARAK YOK. Mekikte eller ensede ya da gogüste
     * capraz; bilek govdenin arkasinda kalip kapaniyor. `elbow_angle`,
     * `wrist_shoulder_dist` ve `elbow_offset` istenseydi bu kareler `null` doner ve
     * kayitlarin buyuk kismi veri setinden elenirdi.
     *
     * `torso_inclination` DURUYOR ama faz sinyali degil: omuz->ayak bilegi dogrusu
     * mekikte govdeyi temsil etmiyor (dizler bukulu). Yine de push-up ve plank gibi
     * yatay govdeli pozisyonlari ayirt etmeye yarayan bilgi tasiyor — `OTHER`
     * sinifinin isine yariyor.
     */
    val SIT_UP = listOf(
        "hip_angle",              // faz sinyali
        "torso_angle_vertical",   // govde acisi — kalca->omuz
        "knee_angle",             // dizler bukulu mu (mekik kurulumunun imzasi)
        "torso_inclination",      // yatay govdeli pozisyonlardan ayirmak icin
        "shoulder_width_ratio",   // yan mi on mu gorus
    )

    /**
     * Squat.
     *
     * ★ KATALOGA TEK BIR YENI FEATURE EKLENMEDI ★
     * Bes sutunun besi de zaten vardi. CLAUDE.md §2 "yeni egzersiz eklemek kod
     * yazmak degil, spec yazmaktir" diyordu; ucuncu egzersizde bu iddia FEATURE
     * KATMANINDA dogrulandi. (`squat.md` ayrica `hip_above_knee`, `hip_velocity_y`
     * ve `heel_lift` tanimliyor ama bunlar FORM HATASI tespiti icin — faz
     * siniflandirmanin girdisi degiller.)
     *
     * KOL FEATURE'LARI YOK: squat'ta kollar one uzatiliyor, gogüste capraz ya da
     * ense arkasinda — uc farkli varyant ve hicbiri faz hakkinda bilgi tasimiyor.
     * Istenseydi varyantlar arasi gurultu ekler, ayirt ediciligi dusururdu.
     *
     * `torso_inclination` HEM KAPI HEM AYIRT EDICI: olculdu (12 kayit, 1107
     * pozitif kare) — squat karelerinin %97'si [71, 89] araliginda, negatiflerin
     * yalnizca %6'si. Mekigin diz kapisindan (%85 / %14) belirgin olcude keskin.
     */
    val SQUAT = listOf(
        "knee_angle",             // faz sinyali — ayakta ~175, cömelmede ~30
        "torso_inclination",      // ayakta mi (dik govde) — en guclu ayirt edici
        "hip_angle",              // kalca fleksiyonu; derinlik hakkinda bilgi
        "torso_angle_vertical",   // govdenin one egilmesi
        "shoulder_width_ratio",   // yan mi on mu gorus
    )

    /**
     * Bench press.
     *
     * Push-up'la AYNI 7 sutun, ayni gerekce: geometri neredeyse ozdes (sirt ustu
     * yatay govde, dirsek-govde iliskisi faz sinyali). Yeni feature GEREKMEDI.
     */
    val BENCH_PRESS = PUSH_UP

    /**
     * Deadlift.
     *
     * Kol feature'lari YOK: kollar sadece bari tutuyor, hareketi tasimiyor.
     * `knee_angle` hem AYIRT EDICI (mekik/squat'in aksine deadlift boyunca
     * bacaklar nispeten duz kalir) hem de kurulum kapisinin girdisi.
     */
    val DEADLIFT = listOf(
        "hip_angle",              // faz sinyali — ayakta ~170, egilmede ~70-90
        "knee_angle",             // bacaklar nispeten duz — kurulum kapisi
        "torso_angle_vertical",   // govdenin one egilme derecesi
        "shoulder_width_ratio",   // yan mi on mu gorus
    )
}
