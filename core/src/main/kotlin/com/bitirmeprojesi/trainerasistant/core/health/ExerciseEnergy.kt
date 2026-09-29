package com.bitirmeprojesi.trainerasistant.core.health

import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord

/**
 * Egzersiz basina metabolik esdeger (MET).
 *
 * ★ NEDEN `HealthMetrics`'TEN AYRI BIR DOSYA ★
 * `HealthMetrics` saf matematik: kilo ve sure verilir, kalori doner. Buradaki
 * degerler ise EGZERSIZ KATALOGUNA ait bilgi ve kaynagi literatur. Ikisini ayni
 * dosyaya koymak, formul degistiginde katalogu, katalog buyudugunde formulu
 * yeniden okumak demekti.
 *
 * `core/session/ExerciseProfile`'a da konmadi: orada analiz zinciri (feature
 * cikarici, FSM ayarlari) var ve kalori gostermek isteyen bir ekranin analiz
 * zincirini kurmasi gerekmiyor. Istatistik ekrani sunucudan gelen `exercise_id`
 * metniyle calisiyor, oturum nesnesiyle degil.
 *
 * ★ KAYNAK ★
 * Compendium of Physical Activities (2011), kod 02054:
 * "calisthenics (e.g., push-ups, sit-ups, pull-ups, jumping jacks),
 *  vigorous effort" = 8.0
 *
 * ★ SINAV VE MEKIK AYNI DEGERI PAYLASIYOR VE BU KASITLI ★
 * Sinav daha fazla kas kutlesi calistiriyor, dolayisiyla gercekte daha yuksek bir
 * MET beklenir. Ama Compendium ikisini AYNI satirda topluyor ve ayri bir degeri
 * yok. Farkli sayilar yazmak, kaynagi olmayan bir hassasiyet uydurmak olurdu —
 * ±%40 hata payi olan bir tahminde ustelik anlamsiz bir hassasiyet.
 *
 * Yeni egzersiz eklenirken buraya bir satir eklenir; kaynagi da yazilir.
 */
object ExerciseEnergy {

    /**
     * Bilinmeyen egzersiz icin MET.
     *
     * "Hafif/orta kalistenik" (Compendium 02052 = 3.5) secildi, vigorous degil:
     * tanimadigimiz bir egzersizin yogun oldugunu VARSAYMAK, kaloriyi sistematik
     * olarak sisirirdi. Bilmedigimiz yerde AZ tahmin etmek dogru taraf.
     */
    const val DEFAULT_MET = 3.5f

    private val MET_BY_EXERCISE = mapOf(
        WorkoutRecord.PUSH_UP to 8.0f,
        WorkoutRecord.SIT_UP to 8.0f,
        // Compendium kod 02052: "squats, slow or explosive effort" = 5.0.
        // ★ SINAV VE MEKIKTEN FARKLI, VE BU SEFER KAYNAK GERCEKTEN AYIRIYOR ★
        // Sinav/mekik ayni "calisthenics, vigorous" satirindan geliyordu ve
        // ayirmak uydurma olurdu. Squat'in Compendium'da KENDI satiri var.
        WorkoutRecord.SQUAT to 5.0f,
        // Lunge ve glute bridge BİLEREK yok: kaynağı doğrulanmış bir MET değeri
        // eklenene kadar kalori "tahmin yok" gösterilir (uydurma sayı yerine).
    )

    fun metFor(exerciseId: String): Float = MET_BY_EXERCISE[exerciseId] ?: DEFAULT_MET

    /** Kataloğun MET degeri TANIMLI mi — arayuzde "tahmin yok" demek icin. */
    fun isKnown(exerciseId: String): Boolean = exerciseId in MET_BY_EXERCISE
}
