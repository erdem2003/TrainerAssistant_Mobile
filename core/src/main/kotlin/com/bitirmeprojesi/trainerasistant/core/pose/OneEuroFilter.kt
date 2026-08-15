package com.bitirmeprojesi.trainerasistant.core.pose

import kotlin.math.abs

/**
 * One-Euro filter — hiza uyarlanan alcak geciren filtre.
 *
 * TEK DOGRULUK KAYNAGI: `.claude/skills/pose-math/SKILL.md` Bolum 6.
 * Vektorler: `references/test-vectors.md` E1-E5.
 *
 * NEDEN EMA DEGIL:
 * Basit EMA'da tek bir sabit vardir ve takas degismez: gurultuyu azaltmak gecikmeyi
 * artirir. Push-up'in dip noktasinda ikisine birden ihtiyacimiz var — kullanici dipte
 * beklerken aci titremesin (yoksa ADIM 15 sahte gecis gorup tekrari iki kez sayar),
 * ama hizli inerken aci geriden gelmesin (yoksa sesli komut gec kalir).
 *
 * One-Euro kesme frekansini olculen hiza gore ayarlar:
 *
 *     cutoff = min_cutoff + beta * |dx_hat|
 *
 * Yavasta cutoff duser -> agir filtre -> stabil.
 * Hizlida cutoff yukselir -> hafif filtre -> gecikmesiz.
 *
 * THREAD: Durum tutar, senkronize DEGILDIR. Tek thread'den (analiz thread'i) cagrilmalidir.
 *
 * BIRIM UYARISI: [beta] girdinin birimine baglidir. Bu projede filtre
 * **image-normalized** koordinatta calisir (x/image_height), ham pikselde degil —
 * yoksa ayni beta 480p ve 1080p'de farkli davranir. Bkz. [PoseSmoother].
 */
class OneEuroFilter(
    private val minCutoff: Float = DEFAULT_MIN_CUTOFF,
    private val beta: Float = DEFAULT_BETA,
    private val dCutoff: Float = DEFAULT_D_CUTOFF,
) {
    private var previousInput = 0f
    private var previousOutput = 0f
    private var previousDerivative = 0f
    private var hasPrevious = false

    /** Son uretilen deger; hic ornek gormediyse `null`. */
    val lastOutput: Float?
        get() = if (hasPrevious) previousOutput else null

    /**
     * @param value Yeni ham olcum.
     * @param dtSeconds Onceki ornekten bu yana GERCEK gecen sure (saniye).
     *   Sabit FPS varsayilarak sabit deger verilmesi yasaktir — frame dustugunde
     *   filtre yanlis hizlanir. E5 vektoru bu hatayi yakalamak icin var.
     * @return Filtrelenmis deger.
     */
    fun filter(value: Float, dtSeconds: Float): Float {
        // Ilk ornek: gecmis yok, girdi aynen gecer (E1).
        if (!hasPrevious) {
            previousInput = value
            previousOutput = value
            previousDerivative = 0f
            hasPrevious = true
            return value
        }

        // Zaman ilerlememisse yeni bilgi yok: turev sonsuza giderdi.
        // Durumu bozmadan son ciktiyi tekrarliyoruz.
        if (dtSeconds <= 0f) return previousOutput

        val dt = dtSeconds.toDouble()

        // Hiz tahmini ve onun kendi (sabit kesmeli) filtresi.
        val derivative = (value - previousInput).toDouble() / dt
        val alphaD = alpha(dCutoff.toDouble(), dt)
        val smoothedDerivative = alphaD * derivative + (1.0 - alphaD) * previousDerivative

        // Isin ozu: hiz buyudukce kesme frekansi yukselir, filtre hafifler.
        val cutoff = minCutoff + beta * abs(smoothedDerivative)
        val alphaX = alpha(cutoff, dt)
        val output = alphaX * value + (1.0 - alphaX) * previousOutput

        previousInput = value
        previousDerivative = smoothedDerivative.toFloat()
        previousOutput = output.toFloat()
        return previousOutput
    }

    /**
     * Filtreyi sifirlar: bir sonraki ornek "ilk ornek" gibi davranir.
     *
     * Kesinti sonrasi cagrilir. Eski durumu korumak, aradaki bosluk boyunca kullanicinin
     * hic hareket etmedigini varsaymak olurdu — oysa muhtemelen tam tersi olmustur.
     */
    fun reset() {
        previousInput = 0f
        previousOutput = 0f
        previousDerivative = 0f
        hasPrevious = false
    }

    /**
     * Double'da hesaplaniyor: Python tarafi (parity) bastan sona double kullanacak,
     * ve tau/dt orani kucuk dt'lerde Float'ta cabuk hassasiyet kaybediyor.
     */
    private fun alpha(cutoff: Double, dt: Double): Double {
        val tau = 1.0 / (2.0 * Math.PI * cutoff)
        return 1.0 / (1.0 + tau / dt)
    }

    companion object {
        /**
         * Phase 2'de gercek kayitla kalibre edilecek — bunlar NIHAI DEGER DEGIL.
         * pose-math Bolum 6'daki baslangic parametreleri.
         */
        const val DEFAULT_MIN_CUTOFF = 1.0f
        const val DEFAULT_BETA = 0.5f
        const val DEFAULT_D_CUTOFF = 1.0f
    }
}
