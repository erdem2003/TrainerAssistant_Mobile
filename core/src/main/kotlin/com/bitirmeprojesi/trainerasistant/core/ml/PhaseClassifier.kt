package com.bitirmeprojesi.trainerasistant.core.ml

/**
 * Sinif ciktisi. Sira SOZLESME — modelin egitildigi siranin aynisi olmali, yoksa
 * tahminler sessizce kayar.
 *
 * NEDEN [START]/[PEAK], NEDEN `TOP`/`BOTTOM` DEGIL:
 * Motor `p = 1.0`'a "hareketin baslangic/dinlenme noktasi" diyor. Push-up'ta bu nokta
 * fiziksel olarak YUKARIDA (kollar acik), mekikte ise ASAGIDA (sirt ustu yatis).
 * `TOP` ismi ikinci egzersizde hareketle celisiyordu: mekikte "TOP" yerde yatmak
 * demek olurdu. Isimler yone degil, hareketteki ROLE gore secildi.
 */
enum class PhaseClass {
    /** Hareketin dinlenme/baslangic noktasi. `p = 1.0`. */
    START,

    /** Hareketin zorlanma noktasi. `p = 0.0`. */
    PEAK,

    /** Kisi bu egzersizi yapmiyor — faz sorusu anlamsiz. */
    OTHER,
}

/**
 * Bir karenin sinif olasiliklari.
 *
 * @param probabilities Softmax ciktisi, [PhaseClass] sirasinda. Toplami 1.
 */
class ClassifierOutput(val probabilities: FloatArray) {

    init {
        require(probabilities.size == PhaseClass.entries.size) {
            "Beklenen ${PhaseClass.entries.size} olasilik, gelen ${probabilities.size}"
        }
    }

    val start: Float get() = probabilities[PhaseClass.START.ordinal]
    val peak: Float get() = probabilities[PhaseClass.PEAK.ordinal]
    val other: Float get() = probabilities[PhaseClass.OTHER.ordinal]

    /** En yuksek olasilikli sinif. */
    val best: PhaseClass
        get() {
            var bestIndex = 0
            for (i in 1 until probabilities.size) {
                if (probabilities[i] > probabilities[bestIndex]) bestIndex = i
            }
            return PhaseClass.entries[bestIndex]
        }

    val confidence: Float get() = probabilities[best.ordinal]

    /**
     * Surekli faz sinyali `p in [0,1]` — ya da kisi sinav pozisyonunda degilse `null`.
     *
     * NEDEN OLASILIK, NEDEN DUZ SINIF ETIKETI DEGIL:
     * [com.bitirmeprojesi.trainerasistant.core.pose.RepFsm] histerezisli esiklerle
     * calisiyor (0.85/0.90 ve 0.30/0.40) ve bu histerezis SUREKLI bir sinyal
     * gerektiriyor. Uc degerli bir etiket verirsek histerezis anlamsizlasir ve
     * FSM'in butun titreme korumasi kaybolur — ki o koruma tam olarak "sahte
     * tekrar sayma" sorununa karsi yazilmisti.
     *
     * NEDEN `start / (start + peak)`:
     * Ham `start` degerini kullanmak [PhaseClass.OTHER] olasiligini sinyale karistirir:
     * kisi pozisyondan cikmaya basladiginda `start` duser ve FSM bunu "harekete gecti"
     * sanar. Ikisinin arasinda normalize etmek sinyali "baslangicta mi tepede mi"
     * sorusuna indirger; "bu egzersizi yapiyor mu" sorusu ayri bir kapida cevaplanir.
     *
     * @param otherThreshold Bunun uzerinde `null` doner — FSM HOLD'a gecer,
     *   devam eden tekrar korunur ama ilerlemez.
     */
    fun phaseSignal(otherThreshold: Float = DEFAULT_OTHER_THRESHOLD): Float? {
        if (other > otherThreshold) return null
        val sum = start + peak
        // Ikisi de sifira yakinsa oran anlamsiz; olcmektense olcmemek dogru.
        if (sum < MIN_DECIDABLE_MASS) return null
        return start / sum
    }

    companion object {
        /** Bunun uzerinde kisi egzersiz pozisyonunda sayilmaz. */
        const val DEFAULT_OTHER_THRESHOLD = 0.5f

        /** `start + peak` bunun altindaysa oran gurultuden ibarettir. */
        const val MIN_DECIDABLE_MASS = 1e-3f
    }
}

/**
 * Kare sinif landirici — modelin `:core` tarafindaki sozlesmesi.
 *
 * NEDEN ARAYUZ, NEDEN DOGRUDAN TFLite DEGIL:
 * `:core` saf JVM'dir ve ucuncu parti bagimlilik almaz (ADR 0008). TFLite bir
 * Android kutuphanesi; `:core`'a koymak `import android.*` yasagini deler ve
 * emulatorsuz test kosma yetenegini kaybettirir.
 *
 * Bolum su sekilde: `:core` NE oldugunu tanimlar (girdi sirasi, cikti anlami,
 * faz sinyaline donusum), `:app` NASIL kosturuldugunu saglar (TFLite yorumlayici).
 * Testlerde sahte bir implementasyon yeterli.
 */
interface PhaseClassifier {

    /**
     * Bu modelin bekledigi feature'lar — [PoseFeatures.NAMES] katalog indeksleri,
     * modelin egitildigi SIRADA.
     *
     * NEDEN MODEL KENDI SOYLUYOR:
     * Her egzersizin modeli farkli sutunlarla egitiliyor (mekik kol feature'larini
     * hic istemiyor). Cagiran tarafin hangi egzersizin hangi sutunlari istedigini
     * bilmesi gerekseydi ayni bilgi iki yerde tutulurdu; biri guncellenip digeri
     * unutuldugunda model calismaya devam eder ama YANLIS sutunlarla.
     *
     * `PoseFeatures.extract(frame, basis, choice, featureIndices)` ile kullanilir.
     */
    val featureIndices: IntArray

    /**
     * @param features [featureIndices] sirasinda, HAM (olceklenmemis) degerler.
     *   Standardizasyon modelin parcasi ve implementasyonun sorumlulugu — cagiran
     *   tarafa birakmak, iki yerde tutulan bir `mean`/`std` cifti demektir ve
     *   biri guncellenip digeri unutuldugunda hata sessizdir.
     *
     * @return Olasiliklar; model hazir degilse ya da girdi gecersizse `null`.
     */
    fun classify(features: FloatArray): ClassifierOutput?
}
