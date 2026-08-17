package com.bitirmeprojesi.trainerasistant.core.progress

/** Bir gunun antrenman performansi — uyku karsilastirmasinin girdisi. */
data class DayPerformance(
    val epochDay: Long,
    val reps: Int,
    val repsWithErrors: Int,
)

/**
 * Uyku ile form kalitesi karsilastirmasinin sonucu.
 *
 * Uc durumdan biri; "veri yetersiz" de gecerli bir SONUC ve gizlenmiyor.
 * Yetersiz veriyle sayi gostermek, olmayan bir bulguyu varmis gibi sunmak olurdu.
 */
sealed interface SleepInsight {

    /**
     * Karsilastirma yapilabildi.
     *
     * @param medianMinutes Kullanicinin KENDI medyani — sabit bir "7 saat" esigi
     *   degil. CLAUDE.md §2: esikler mutlak degil, kisisel kalibrasyona goreli.
     * @param lowErrorRate Medyanin ALTINDA uyunan gunlerdeki hatali tekrar orani.
     * @param highErrorRate Medyan ve UZERINDE uyunan gunlerdeki oran.
     */
    data class Ready(
        val medianMinutes: Int,
        val lowSleepDays: Int,
        val highSleepDays: Int,
        val lowSleepAvgMinutes: Int,
        val highSleepAvgMinutes: Int,
        val lowErrorRate: Float,
        val highErrorRate: Float,
    ) : SleepInsight {

        /** Az uyunan gunlerde form daha mi kotu? */
        val worseWhenTired: Boolean get() = lowErrorRate > highErrorRate

        /** Iki oran arasindaki fark, YUZDE PUANI. */
        val gapPoints: Float get() = kotlin.math.abs(lowErrorRate - highErrorRate) * 100f
    }

    /** Hem uyku hem antrenman kaydi olan gun sayisi yeterli degil. */
    data class NeedMoreData(val daysWithBoth: Int, val daysRequired: Int) : SleepInsight

    /**
     * Veri var ama uyku sureleri birbirine cok yakin.
     *
     * Her gece ayni sure uyuyan birinde "az uyku" diye bir grup yok; medyan
     * bolmesi rastgele bir ayrim uretirdi ve aradaki fark gurultuden ibaret
     * olurdu.
     */
    data object NotDistinguishable : SleepInsight
}

/**
 * Uyku suresi ile form hatasi orani arasindaki iliski.
 *
 * ★ BU BIR KORELASYON, NEDENSELLIK DEGIL ★
 * Az uyunan gunlerde form hatasinin artmasi, uykunun SEBEP oldugunu kanitlamaz:
 * ayni gun stresli olmak, gec saatte calismak ya da yorgun olmak hem uykuyu hem
 * formu etkiliyor olabilir. Arayuz bunu acikca yaziyor ve "uyu ki formun
 * duzelsin" gibi bir tavsiye vermiyor.
 *
 * ★ NEDEN MEDYAN, SABIT ESIK DEGIL ★
 * "7 saatin altinda az uyku" demek, 6 saat uyuyan biri icin her gunu "az uyku"
 * yapardi ve karsilastirilacak ikinci grup kalmazdi. Kullanicinin kendi
 * medyani, onun kendi normaline gore bir ayrim uretiyor.
 *
 * ★ NEDEN SIKI ESIKLER ★
 * Kucuk orneklemde her sey "iliskili" gorunur. Uc ayri kapi var (gun sayisi,
 * tekrar sayisi, uyku farki) ve hepsi gecilmeden sonuc gosterilmiyor —
 * cunku yanlis bir bulgu, hic bulgu olmamasindan kotudur.
 */
object SleepInsights {

    /** Karsilastirma icin gereken, iki verisi de olan gun sayisi. */
    const val MIN_DAYS_WITH_BOTH = 6

    /** Her grupta en az bu kadar gun olmali. */
    const val MIN_DAYS_PER_GROUP = 3

    /**
     * Her grupta en az bu kadar tekrar olmali.
     *
     * 4 tekrarin 1'inde hata %25 verir ama bu bir oran degil, tek bir olay.
     * 20 tekrar, oranin anlamli olmaya basladigi kaba alt sinir.
     */
    const val MIN_REPS_PER_GROUP = 20

    /**
     * Iki grubun ortalama uykusu en az bu kadar dakika farkli olmali.
     *
     * 30 dakika: altinda kalan fark, kullanicinin uyku suresini 15 dakikalik
     * adimlarla girdigi dusunuldugunde olcum belirsizliginin icinde kalir.
     */
    const val MIN_SLEEP_GAP_MINUTES = 30

    /**
     * @param performance Antrenman yapilan gunler. Tekrari olmayan gunler
     *   cagiran taraf tarafindan elenmis olmali degil — burada eleniyor.
     * @param sleepByDay `epochDay` → uyku dakikasi. Yalnizca KAYDI OLAN gunler;
     *   girilmemis geceler bu haritada bulunmamali (0 olarak degil).
     */
    fun compare(
        performance: List<DayPerformance>,
        sleepByDay: Map<Long, Int>,
    ): SleepInsight {
        // Iki verisi de olan gunler. Antrenman yapilmayan gun form hatasi
        // orani uretmiyor; uyku kaydi olmayan gun de gruplanamiyor.
        val paired = performance
            .filter { it.reps > 0 && sleepByDay.containsKey(it.epochDay) }
            .map { it to sleepByDay.getValue(it.epochDay) }

        if (paired.size < MIN_DAYS_WITH_BOTH) {
            return SleepInsight.NeedMoreData(paired.size, MIN_DAYS_WITH_BOTH)
        }

        val median = medianOf(paired.map { it.second })
        val low = paired.filter { it.second < median }
        val high = paired.filter { it.second >= median }

        if (low.size < MIN_DAYS_PER_GROUP || high.size < MIN_DAYS_PER_GROUP) {
            // Medyan bolmesi dengeli iki grup uretemedi — genelde herkesin ayni
            // sureyi uyudugu durumda olur.
            return SleepInsight.NotDistinguishable
        }

        val lowReps = low.sumOf { it.first.reps }
        val highReps = high.sumOf { it.first.reps }
        if (lowReps < MIN_REPS_PER_GROUP || highReps < MIN_REPS_PER_GROUP) {
            return SleepInsight.NeedMoreData(paired.size, MIN_DAYS_WITH_BOTH)
        }

        val lowAvg = low.map { it.second }.average()
        val highAvg = high.map { it.second }.average()
        if (highAvg - lowAvg < MIN_SLEEP_GAP_MINUTES) {
            return SleepInsight.NotDistinguishable
        }

        return SleepInsight.Ready(
            medianMinutes = median,
            lowSleepDays = low.size,
            highSleepDays = high.size,
            lowSleepAvgMinutes = lowAvg.toInt(),
            highSleepAvgMinutes = highAvg.toInt(),
            lowErrorRate = low.sumOf { it.first.repsWithErrors }.toFloat() / lowReps,
            highErrorRate = high.sumOf { it.first.repsWithErrors }.toFloat() / highReps,
        )
    }

    /**
     * Medyan.
     *
     * CIFT SAYIDA ELEMANDA ORTA IKININ ORTALAMASI DEGIL, USTTEKI aliniyor.
     * Sebep: bolme `< median` / `>= median` seklinde yapiliyor ve ortalama
     * alinsaydi hicbir eleman tam medyana esit olmayabilirdi; ustteki elemani
     * secmek, alt grubun her zaman dolu olmasini saglar.
     */
    private fun medianOf(values: List<Int>): Int {
        val sorted = values.sorted()
        return sorted[sorted.size / 2]
    }
}
