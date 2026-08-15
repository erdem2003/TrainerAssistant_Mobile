package com.bitirmeprojesi.trainerasistant.core.health

/**
 * Kullanici profili — `user` servisinin (Phase 10) sozlesmesi.
 *
 * Alanlar `null` olabilir cunku kullanici hicbirini girmek ZORUNDA degil. Uygulama
 * profil olmadan da tam calisiyor; kilo yalnizca turetilmis metrikleri acar.
 * Zorunlu profil ekrani, ilk acilista kullaniciyi kaybetmenin en hizli yoludur.
 */
data class UserProfile(
    val weightKg: Float? = null,
    val heightCm: Float? = null,
    /** Gunluk tekrar hedefi. */
    val dailyGoalReps: Int = DEFAULT_DAILY_GOAL,
) {
    companion object {
        /**
         * Varsayilan gunluk hedef.
         *
         * 20: yeni baslayan biri icin ulasilabilir, deneyimli biri icin dusuk ama
         * hedefi kullanici zaten degistirecek. Ulasilamayan bir varsayilan, ilk
         * gunden basarisizlik hissi verir.
         */
        const val DEFAULT_DAILY_GOAL = 20
    }
}

/**
 * Sagliga dair turetilmis metrikler.
 *
 * BU DOSYADAKI HER SEY TAHMINDIR ve oyle sunulmalidir. Uygulamanin gercekten
 * OLCTUGU seyler baska yerde: tekrar sayisi, hareket araligi, form hatalari.
 * Kilo ve boy kullanicinin BEYANI; kalori ise bir modelin ciktisi.
 */
object HealthMetrics {

    /**
     * Vucut kitle endeksi.
     *
     * DIKKAT — BU UYGULAMADA SINIRLI ANLAMI VAR:
     * VKI kas ile yagi AYIRT EDEMEZ. Burasi bir kuvvet uygulamasi: kullanici
     * calistikca kas kazanir ve VKI'si YUKSELIR. Yani basarinin olcusu, metrigin
     * kotulesmesi gibi gorunur.
     *
     * Bu yuzden arayuzde tek basina bir SKOR olarak gosterilmiyor; yaninda ne
     * anlama gelmedigi yaziyor ve renkli bir "obez / normal" gostergesi YOK.
     * Sayiyi vermek dogru, yorumu dayatmak degil.
     */
    fun bodyMassIndex(weightKg: Float?, heightCm: Float?): Float? {
        if (weightKg == null || heightCm == null) return null
        if (weightKg <= 0f || heightCm <= 0f) return null
        val heightM = heightCm / 100f
        return weightKg / (heightM * heightM)
    }

    /**
     * Harcanan kalori TAHMINI.
     *
     * `kcal = MET x kilo(kg) x sure(saat)`
     *
     * HATA PAYI YUKSEK — yaklasik +/- %40. Kisinin kas kutlesi, hareket verimliligi
     * ve tekrar temposu sonucu ciddi degistirir. Bu yuzden arayuzde "~" ile ve
     * egilim olarak gosteriliyor, mutlak bir sayi gibi degil.
     *
     * @param activeSeconds YALNIZCA set suresi. Dinlenme sayilmaz — 90 saniye
     *   oturup nefeslenmek sinav caliskmak degildir ve dahil etmek tahmini birkac
     *   kat sisirirdi.
     * @param met Metabolik esdeger. Sinav "kuvvetli kalistenik" sinifinda;
     *   Compendium of Physical Activities bu araligi 3.8-8.0 veriyor.
     */
    fun estimatedCalories(
        weightKg: Float?,
        activeSeconds: Float,
        met: Float = PUSH_UP_MET,
    ): Float? {
        if (weightKg == null || weightKg <= 0f) return null
        if (activeSeconds <= 0f) return 0f
        return met * weightKg * (activeSeconds / SECONDS_PER_HOUR)
    }

    /**
     * Antrenman hacmi: toplam tekrar x vucut agirligi.
     *
     * NEDEN KALORIDEN IYI BIR OLCU:
     * Kuvvet antrenmaninda gelismenin standart olcusu hacimdir ve burada TAHMIN
     * degil, iki olculen sayinin carpimi. Kalori bir modelin ciktisiyken hacim
     * dogrudan veriden geliyor.
     */
    fun volumeKg(totalReps: Int, weightKg: Float?): Float? {
        if (weightKg == null || weightKg <= 0f) return null
        return totalReps * weightKg
    }

    /** Sinav icin metabolik esdeger. Kuvvetli kalistenik. */
    const val PUSH_UP_MET = 8.0f

    private const val SECONDS_PER_HOUR = 3600f
}
