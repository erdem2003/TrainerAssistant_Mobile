package com.bitirmeprojesi.trainerasistant.core.pose

import kotlin.math.abs

/**
 * Hangi tarafin landmark'lari kullanilacak.
 *
 * [BOTH] = iki taraf da guvenilir, degerlerin ortalamasi alinir. Gurultu azalir.
 */
enum class SideChoice { LEFT, RIGHT, BOTH }

/**
 * Yapiskan (sticky) taraf secimi.
 *
 * NEDEN YAPISKAN:
 * Naif secim her frame'de "hangisi daha yuksek" diye bakardi:
 *
 *   frame 1:  sol 0.82, sag 0.80  ->  SOL
 *   frame 2:  sol 0.79, sag 0.81  ->  SAG      <- 0.02'lik gurultu taraf degistirdi
 *   frame 3:  sol 0.83, sag 0.80  ->  SOL
 *
 * Taraf degistigi anda aci sicrar. Faz sinyali sicrayinca (ADIM 15) state machine
 * sahte bir gecis gorur ve TEKRARI YANLIS SAYAR.
 *
 * Cozum iki farkli esik (Schmitt trigger):
 *   - [BOTH]'tan tek tarafa gecmek icin fark [enterMargin]'i ASMALI
 *   - Tek taraftan [BOTH]'a donmek icin fark [exitMargin]'in ALTINA inmeli
 *
 * Ayni desen ADIM 15'teki rep state machine'de de kullanilacak.
 *
 * THREAD: Durum tutar, senkronize DEGILDIR. Tek bir thread'den (analiz thread'i)
 * cagrilmalidir.
 */
class SideSelector(
    private val enterMargin: Float = DEFAULT_ENTER_MARGIN,
    private val exitMargin: Float = DEFAULT_EXIT_MARGIN,
) {
    init {
        require(exitMargin < enterMargin) {
            "exitMargin ($exitMargin) enterMargin'dan ($enterMargin) kucuk olmali; " +
                "esit olurlarsa histerezis kaybolur ve titreme geri doner"
        }
    }

    var current: SideChoice = SideChoice.BOTH
        private set

    /**
     * @param leftConfidence Sol taraf zincirinin guveni; landmark eksikse `null`.
     * @param rightConfidence Sag taraf icin ayni.
     * @return Secilen taraf, ya da iki taraf da yoksa `null`.
     *   `null` dondugunde [current] DEGISMEZ — veri geri geldiginde onceki secime
     *   devam edilir, sifirdan baslanmaz.
     */
    fun select(leftConfidence: Float?, rightConfidence: Float?): SideChoice? {
        if (leftConfidence == null && rightConfidence == null) return null

        // Tek taraf varsa secim yok: mecburen o taraf.
        if (leftConfidence == null) {
            current = SideChoice.RIGHT
            return current
        }
        if (rightConfidence == null) {
            current = SideChoice.LEFT
            return current
        }

        val diff = leftConfidence - rightConfidence   // + ise sol daha iyi
        val gap = abs(diff)

        current = when (current) {
            SideChoice.BOTH ->
                if (gap >= enterMargin) {
                    if (diff > 0f) SideChoice.LEFT else SideChoice.RIGHT
                } else {
                    SideChoice.BOTH
                }

            SideChoice.LEFT -> when {
                // Sag taraf ARTIK belirgin sekilde iyi -> gercek bir degisim
                diff <= -enterMargin -> SideChoice.RIGHT
                // Iki taraf birbirine yakinsadi -> ortalamaya don
                gap < exitMargin -> SideChoice.BOTH
                // Arada kalan bolge: mevcut secimde KAL (histerezis)
                else -> SideChoice.LEFT
            }

            SideChoice.RIGHT -> when {
                diff >= enterMargin -> SideChoice.LEFT
                gap < exitMargin -> SideChoice.BOTH
                else -> SideChoice.RIGHT
            }
        }
        return current
    }

    /** Yeni bir sete/egzersize gecerken cagrilir. */
    fun reset() {
        current = SideChoice.BOTH
    }

    companion object {
        /** pose-math §8: bu farkin uzerinde tek taraf secilir. */
        const val DEFAULT_ENTER_MARGIN = 0.15f

        /** Tek taraftan ortalamaya donus esigi. Histerezis bosluğu: 0.05. */
        const val DEFAULT_EXIT_MARGIN = 0.10f
    }
}

/**
 * Bir zincirin guveni = zincirdeki EN DUSUK likelihood.
 *
 * NEDEN MINIMUM, NEDEN ORTALAMA DEGIL:
 * Zincir en zayif halkasi kadar guclu. Omuz 0.99, dirsek 0.99, bilek 0.30 ise
 * aci guvenilmez — ortalama 0.76 cikar ve "iyi" gorunurdu.
 *
 * @return Noktalardan biri eksikse `null`.
 */
fun PoseFrame.chainConfidence(vararg types: LandmarkType): Float? {
    var minimum = Float.MAX_VALUE
    types.forEach { type ->
        val likelihood = this[type]?.likelihood ?: return null
        if (likelihood < minimum) minimum = likelihood
    }
    return if (minimum == Float.MAX_VALUE) null else minimum
}
