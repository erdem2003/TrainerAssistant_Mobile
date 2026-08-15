package com.bitirmeprojesi.trainerasistant.core.ml

/**
 * Sinif ciktisi. Sira [PoseFeatures.NAMES] gibi SOZLESME — modelin egitildigi
 * siranin aynisi olmali, yoksa tahminler sessizce kayar.
 */
enum class PhaseClass { TOP, BOTTOM, NOT_PUSHUP }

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

    val top: Float get() = probabilities[PhaseClass.TOP.ordinal]
    val bottom: Float get() = probabilities[PhaseClass.BOTTOM.ordinal]
    val notPushUp: Float get() = probabilities[PhaseClass.NOT_PUSHUP.ordinal]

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
     * NEDEN `top / (top + bottom)`:
     * Ham `top` degerini kullanmak `NOT_PUSHUP` olasiligini sinyale karistirir:
     * kisi pozisyondan cikmaya basladiginda `top` duser ve FSM bunu "inise gecti"
     * sanar. Ikisinin arasinda normalize etmek sinyali "tepe mi dip mi" sorusuna
     * indirger; "sinav mi degil mi" sorusu ayri bir kapida cevaplanir.
     *
     * @param notPushUpThreshold Bunun uzerinde `null` doner — FSM HOLD'a gecer,
     *   devam eden tekrar korunur ama ilerlemez.
     */
    fun phaseSignal(notPushUpThreshold: Float = DEFAULT_NOT_PUSHUP_THRESHOLD): Float? {
        if (notPushUp > notPushUpThreshold) return null
        val sum = top + bottom
        // Ikisi de sifira yakinsa oran anlamsiz; olcmektense olcmemek dogru.
        if (sum < MIN_DECIDABLE_MASS) return null
        return top / sum
    }

    companion object {
        /** Bunun uzerinde kisi sinav pozisyonunda sayilmaz. */
        const val DEFAULT_NOT_PUSHUP_THRESHOLD = 0.5f

        /** `top + bottom` bunun altindaysa oran gurultuden ibarettir. */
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
fun interface PhaseClassifier {

    /**
     * @param features [PoseFeatures.NAMES] sirasinda, HAM (olceklenmemis) degerler.
     *   Standardizasyon modelin parcasi ve implementasyonun sorumlulugu — cagiran
     *   tarafa birakmak, iki yerde tutulan bir `mean`/`std` cifti demektir ve
     *   biri guncellenip digeri unutuldugunda hata sessizdir.
     *
     * @return Olasiliklar; model hazir degilse ya da girdi gecersizse `null`.
     */
    fun classify(features: FloatArray): ClassifierOutput?
}
