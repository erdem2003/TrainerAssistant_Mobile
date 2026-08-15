package com.bitirmeprojesi.trainerasistant.core.pose

/**
 * Frame dizisini yumusatir: her landmark'in x ve y'si icin ayri One-Euro filtresi.
 *
 * TEK DOGRULUK KAYNAGI: `.claude/skills/pose-math/SKILL.md` Bolum 3 Adim 2 + Bolum 6.
 *
 * SIRA: Smoothing normalizasyondan ONCE yapilir (ADR 0004). Sebep: normalizasyonun
 * capasi (kalca ve omuz) de gurultuludur. Capa titrerse bu titreme normalize edilmis
 * BUTUN feature'lara yayilir — tek bir landmark'in gurultusu tum sisteme bulasir.
 *
 * FILTRE HANGI BIRIMDE CALISIR:
 * Ic hesap **image-normalized** koordinatta (x / image_height) yapilir, ham pikselde
 * degil. Sebep: `beta` girdinin birimine baglidir; pikselde filtreleseydik ayni beta
 * 480p'de ve 1080p'de farkli davranirdi ve pose-math'teki parametreler cihaza gore
 * degismek zorunda kalirdi.
 *
 * Cikti tekrar piksele cevrilir, yani disariya yine bir [PoseFrame] verilir.
 * `image_height` akis boyunca sabit oldugu icin bu donusum kayipsizdir ve boru hattinin
 * geri kalani (ADIM 10 normalizasyonu dahil) hic degismeden calisir.
 *
 * THREAD: Durum tutar, senkronize DEGILDIR. Tek thread'den cagrilmalidir.
 */
class PoseSmoother(
    private val minCutoff: Float = OneEuroFilter.DEFAULT_MIN_CUTOFF,
    private val beta: Float = OneEuroFilter.DEFAULT_BETA,
    private val dCutoff: Float = OneEuroFilter.DEFAULT_D_CUTOFF,
) {
    /** Bir landmark'in iki ekseni + en son ne zaman guncellendigi. */
    private class LandmarkFilter(
        val x: OneEuroFilter,
        val y: OneEuroFilter,
        var lastTimestampNanos: Long,
    )

    private val filters = HashMap<LandmarkType, LandmarkFilter>()

    /**
     * @return Koordinatlari yumusatilmis yeni bir [PoseFrame]. Girdi degistirilmez.
     */
    fun smooth(frame: PoseFrame): PoseFrame {
        if (frame.isEmpty || frame.imageHeight <= 0) return frame

        val height = frame.imageHeight.toFloat()

        val smoothed = frame.landmarks.mapValues { (type, landmark) ->
            // Guvensiz landmark filtreyi BESLEMEZ ve durumunu BOZMAZ.
            // Ham deger oldugu gibi gecer; zaten asagida confidence gating onu eleyecek.
            // Filtreye vermek, uydurma bir konumu gecmise yazmak olurdu.
            if (landmark.likelihood < PoseFrame.DEFAULT_CONFIDENCE_THRESHOLD) {
                return@mapValues landmark
            }

            val existing = filters[type]
            val elapsedNanos = if (existing == null) 0L else frame.timestampNanos - existing.lastTimestampNanos

            // Uzun kesinti: aradaki bosluk boyunca kullanicinin durdugunu varsayamayiz.
            // Eski durumu tasimak, geri donen landmark'i olmayan bir gecmise dogru cekerdi.
            val filter = if (existing == null || elapsedNanos > RESET_GAP_NANOS || elapsedNanos < 0L) {
                LandmarkFilter(
                    x = OneEuroFilter(minCutoff, beta, dCutoff),
                    y = OneEuroFilter(minCutoff, beta, dCutoff),
                    lastTimestampNanos = frame.timestampNanos,
                ).also { filters[type] = it }
            } else {
                existing
            }

            val dtSeconds = (frame.timestampNanos - filter.lastTimestampNanos) / NANOS_PER_SECOND

            // Filtre image-normalized birimde calisir, sonuc piksele geri cevrilir.
            val smoothedX = filter.x.filter(landmark.x / height, dtSeconds) * height
            val smoothedY = filter.y.filter(landmark.y / height, dtSeconds) * height

            filter.lastTimestampNanos = frame.timestampNanos

            Landmark(x = smoothedX, y = smoothedY, likelihood = landmark.likelihood)
        }

        return frame.copy(landmarks = smoothed)
    }

    /** Yeni bir sete/egzersize gecerken veya kamera yeniden baslatilirken cagrilir. */
    fun reset() {
        filters.clear()
    }

    companion object {
        private const val NANOS_PER_SECOND = 1_000_000_000f

        /** pose-math Bolum 6: bundan uzun kesintide filtre sifirlanir. */
        const val RESET_GAP_MS = 500L
        private const val RESET_GAP_NANOS = RESET_GAP_MS * 1_000_000L
    }
}
