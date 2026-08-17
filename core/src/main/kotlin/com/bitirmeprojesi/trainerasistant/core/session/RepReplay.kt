package com.bitirmeprojesi.trainerasistant.core.session

import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame

/**
 * Oynatilabilir bir tekrar.
 *
 * ★ NEDEN YALNIZCA HATALI TEKRARLAR SAKLANIYOR ★
 * Ozelligin amaci "neyi yanlis yaptim" sorusunu cevaplamak. Temiz bir tekrari
 * yeniden izlemek bilgi tasimiyor ve butun tekrarlari saklamak belleği tekrar
 * sayisiyla dogru orantili buyuturdu — 40 tekrarlik bir oturumda tampon
 * sinirinin bir anlami kalmazdi.
 */
data class RepClip(
    /** Set icindeki sira — [com.bitirmeprojesi.trainerasistant.core.workout.CompletedRep.index] ile ayni. */
    val repIndex: Int,
    /** Tekrarin kareleri, zaman sirasinda. SMOOTHED — ekranda gorulen iskeletin aynisi. */
    val frames: List<PoseFrame>,
    /** Bu tekrarda bulunan hatalar, onceliğe gore sirali. */
    val errors: List<FormError>,
) {
    /** Tekrarin gercek suresi; oynatma hizi bundan turetiliyor. */
    val durationSeconds: Float
        get() {
            if (frames.size < 2) return 0f
            return (frames.last().timestampNanos - frames.first().timestampNanos) / 1_000_000_000f
        }

    /**
     * Klip tam mi, yoksa tamponun sonundan mi kirpildi?
     *
     * Kirpilmis bir klip yine de gosteriliyor — hareketin son kismini gormek
     * hicbir sey gormemekten iyi — ama arayuz bunu SOYLEMELI. Sessizce kirpilmis
     * bir kayit, kullaniciya tekrarin gercekten oyle basladigini dusundururdu.
     */
    var isTruncated: Boolean = false
        internal set
}

/**
 * Son N saniyelik kareleri tutan SINIRLI halka tampon.
 *
 * ★ NEDEN SINIRLI OLMAK ZORUNDA ★
 * ADR 0009 yerel depolamayi kaldirdi; kareler yalnizca bellekte. Sinirsiz bir
 * tampon 10 dakikalik bir antrenmanda sessizce buyuyup bellegi tuketirdi ve
 * belirtisi de "uygulama bir sure sonra kapaniyor" gibi teshisi zor bir sey
 * olurdu.
 *
 * ★ IKI SINIR BIRDEN ★
 * - **Sure**: en yeni kareye gore [windowSeconds]'ten eski kareler atilir.
 *   Dogru dilimlemeyi bu saglar; FPS degisse bile pencere ayni sureyi kapsar.
 * - **Kare sayisi**: [maxFrames] mutlak tavan. Sure siniri tek basina yeterli
 *   degil — FPS beklenmedik sekilde yukselirse pencere ayni kalir ama icindeki
 *   kare sayisi artar. Bellek garantisini veren bu sinir.
 *
 * THREAD: Durum tutar, senkronize DEGILDIR. Boru hattinin geri kalani gibi tek
 * thread'den (analiz thread'i) cagrilmalidir.
 */
class RepFrameBuffer(
    private val windowSeconds: Float = DEFAULT_WINDOW_SECONDS,
    private val maxFrames: Int = DEFAULT_MAX_FRAMES,
) {

    private val frames = ArrayDeque<PoseFrame>()

    /** Tampondaki kare sayisi — test ve teshis icin. */
    val size: Int get() = frames.size

    fun record(frame: PoseFrame) {
        // Bos kare SAKLANMIYOR: iskeleti olmayan bir kareyi oynatmak, videoda
        // bos bir kare gostermek demek. Tekrarin ortasinda tespit koptuysa klip
        // o kadar kisalir; olan da budur.
        if (frame.isEmpty) return

        frames.addLast(frame)

        val cutoff = frame.timestampNanos - (windowSeconds * 1_000_000_000L).toLong()
        while (frames.isNotEmpty() && frames.first().timestampNanos < cutoff) {
            frames.removeFirst()
        }
        while (frames.size > maxFrames) {
            frames.removeFirst()
        }
    }

    /**
     * Biten bir tekrarin karelerini cikarir.
     *
     * Tekrarin baslangici HESAPLANIYOR, saklanmiyor: FSM zaten `durationSeconds`
     * uretiyor ve tekrar `endNanos`'ta kapaniyor. Ayrica bir "tekrar basladi"
     * zaman damgasi tutmak, ayni bilgiyi iki yerde tutmak olurdu.
     *
     * @return Klip, ya da hicbir kare denk gelmediyse `null`.
     */
    fun slice(endNanos: Long, durationSeconds: Float): RepClip? {
        if (durationSeconds <= 0f) return null

        val startNanos = endNanos - (durationSeconds * 1_000_000_000L).toLong()
        val selected = frames.filter { it.timestampNanos in startNanos..endNanos }
        if (selected.isEmpty()) return null

        val clip = RepClip(repIndex = 0, frames = selected, errors = emptyList())
        // Tekrarin basi tamponun disinda kaldiysa klip eksik. Ilk karenin
        // istenen baslangictan belirgin sekilde SONRA olmasi bunun isareti.
        clip.isTruncated = selected.first().timestampNanos > startNanos + TRUNCATION_SLACK_NANOS
        return clip
    }

    fun clear() = frames.clear()

    companion object {
        /**
         * Kac saniyelik gecmis tutulur.
         *
         * 15 saniye: en yavas tekrar bile (kontrollu bir squat ~6 sn) rahatca
         * siğar, uzerine pay kalir. Daha uzun tutmanin faydasi yok — dilimlenen
         * sey her zaman TEK bir tekrar.
         */
        const val DEFAULT_WINDOW_SECONDS = 15f

        /**
         * Mutlak kare tavani. 15 FPS hedefinde 15 saniye ~225 kare; 450 iki kat
         * pay birakiyor ve ~250 KB'a denk geliyor.
         */
        const val DEFAULT_MAX_FRAMES = 450

        /** Bu kadar gecikme kirpma sayilmaz — bir kare araligindan az. */
        private const val TRUNCATION_SLACK_NANOS = 100_000_000L  // 100 ms
    }
}
