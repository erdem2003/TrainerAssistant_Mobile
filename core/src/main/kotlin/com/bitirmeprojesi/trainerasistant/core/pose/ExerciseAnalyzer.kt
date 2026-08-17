package com.bitirmeprojesi.trainerasistant.core.pose

/**
 * Bir karenin egzersize ozel olcumleri.
 *
 * Boru hattinin ortak ihtiyaci bu uc alan: olcek, hangi taraf secildi ve (kural
 * yolunda) faz sinyalinin ham degeri. Egzersize ozel form feature'lari
 * implementasyonlarda yasar ve disari cikmaz.
 */
interface ExerciseFeatures {
    /** Olcek referansi, image-normalized birimde. */
    val torsoLength: Float?

    /** Bu karede hangi taraf kullanildi. */
    val side: SideChoice?

    /**
     * Faz sinyalinin HAM degeri (push-up: dirsek acisi, mekik: kalca acisi).
     *
     * Yalnizca KURAL yolunda kullanilir; model varsa faz sinyali agin olasiligindan
     * turer ve bu deger okunmaz.
     */
    val phaseSignalRaw: Float?
}

/**
 * Bir egzersizin feature cikarimi + form yorumu.
 *
 * NEDEN TEK ARAYUZ, NEDEN AYRI "extractor" VE "form analyzer" DEGIL:
 * Ikisi ayri olsaydi form yorumcusuna feature'lar [ExerciseFeatures] arayuz tipiyle
 * gecerdi ve her implementasyon kendi somut tipine geri cast yapmak zorunda kalirdi.
 * Cast, profilin dogru cifti kurdugunu VARSAYAR — yanlis eslestirildiginde derleyici
 * susar, uygulama calisma aninda coker. Burada cikarim ve yorum ayni nesnede oldugu
 * icin somut tip hic disari cikmiyor: [extract] sonucunu implementasyon kendi icinde
 * saklar, [observe] onu okur.
 *
 * DURUM TUTAR: taraf secimi histerezisi, hiz gecmisi ve tekrar ici uc degerler.
 * THREAD: senkronize DEGILDIR, tek thread'den (analiz thread'i) cagrilmalidir.
 */
interface ExerciseAnalyzer {

    /** Bu karenin feature'lari. Sonraki [observe] / [onRepEnd] bu kareyi kullanir. */
    fun extract(frame: PoseFrame): ExerciseFeatures

    /**
     * En son [extract] edilen kareyi form acisindan gozler.
     *
     * @param repState FSM'in o andaki durumu — bazi olcumler yalnizca belirli
     *   fazlarda anlamlidir (ornegin notr durus yalnizca [RepState.TOP]'ta).
     */
    fun observe(repState: RepState)

    /** Tekrar kapandiginda form yorumu. Sayilmayan tekrarlarda cagrilmaz. */
    fun onRepEnd(summary: RepSummary): List<FormFinding>

    /** Yeni set ya da yeni oturum. */
    fun reset()

    /**
     * Kisisel form referansi hazir mi?
     *
     * Form yorumu yapmayan bir egzersizde her zaman `false` — kullaniciya
     * "referans toplaniyor" diye bir sey gostermenin anlami yok.
     */
    val hasReference: Boolean
}
