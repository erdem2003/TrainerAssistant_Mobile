package com.bitirmeprojesi.trainerasistant.core.pose

/**
 * Tek bir frame'de tespit edilen vucut duruşu.
 *
 * Bu sinif herhangi bir pose kutuphanesine bagli DEGILDIR — sadece sayilar.
 * ML Kit'ten (veya ileride baska bir kaynaktan) donusum :app tarafindaki
 * adapter'da yapilir.
 *
 * Koordinatlar HAM goruntu piksel degerleridir ([imageWidth] x [imageHeight]
 * sisteminde). Normalizasyon (cihaz bagimsizligi, hip-centered, torso olcegi)
 * ADIM 10'da ayri bir adim olarak gelecek — burada bilincli olarak yok.
 *
 * @param timestampNanos Kameranin sensor zaman damgasi.
 *   Sistem saati DEGIL: sistem saati uyku ve saat degisiminden etkilenir.
 *   ADIM 11'deki One-Euro filtresi ve ADIM 12'deki hiz feature'lari `dt`'yi
 *   bu degerden hesaplayacak. "Sabit FPS varsayma" kuralinin dayanagi budur.
 */
data class PoseFrame(
    val landmarks: Map<LandmarkType, Landmark>,
    val imageWidth: Int,
    val imageHeight: Int,
    val timestampNanos: Long,
) {
    val isEmpty: Boolean get() = landmarks.isEmpty()

    /**
     * Liste yerine Map kullanilmasinin sebebi: ADIM 8'den itibaren erisimler
     * hep tipe gore olacak (`frame[LEFT_ELBOW]`), sirayla gezme olmayacak.
     */
    operator fun get(type: LandmarkType): Landmark? = landmarks[type]

    /**
     * Landmark var mi VE guvenilir mi?
     *
     * pose-math kurali: guveni esigin altindaki landmark'a dayanan feature `null`
     * doner. Varsayilan deger atanmaz, tahmin edilmez — sessizce yanlis olcmektense
     * olcmemek dogrudur.
     */
    fun isReliable(
        type: LandmarkType,
        threshold: Float = DEFAULT_CONFIDENCE_THRESHOLD,
    ): Boolean {
        val likelihood = landmarks[type]?.likelihood ?: return false
        return likelihood >= threshold
    }

    /** Verilen noktalarin HEPSI guvenilir mi? Bir feature'in hesaplanabilmesi icin gerekli. */
    fun areReliable(
        vararg types: LandmarkType,
        threshold: Float = DEFAULT_CONFIDENCE_THRESHOLD,
    ): Boolean = types.all { isReliable(it, threshold) }

    companion object {
        /** pose-math §2 — bu esigin altindaki landmark hesaplarda kullanilmaz. */
        const val DEFAULT_CONFIDENCE_THRESHOLD = 0.5f

        val EMPTY = PoseFrame(
            landmarks = emptyMap(),
            imageWidth = 0,
            imageHeight = 0,
            timestampNanos = 0L
        )
    }
}

/**
 * @param likelihood Bu noktanin ne kadar guvenilir oldugu, [0, 1].
 */
data class Landmark(
    override val x: Float,
    override val y: Float,
    val likelihood: Float,
) : Point2D
