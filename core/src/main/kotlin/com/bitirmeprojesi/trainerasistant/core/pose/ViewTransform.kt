package com.bitirmeprojesi.trainerasistant.core.pose

import kotlin.math.min

/**
 * Goruntu koordinatlarini ekran koordinatlarina ceviren donusum.
 *
 * Landmark'lar analiz goruntusunun koordinat sisteminde gelir (or. 480x640).
 * Ekranda ise preview alanina cizecegiz (or. 1080x2400). Arada uc is var:
 *   1. Olcekleme  — goruntu ekrana sigacak sekilde buyutulur
 *   2. Ortalama   — FIT_CENTER kenarlarda bant birakir, o kaydirma telafi edilir
 *   3. Aynalama   — on kamera goruntusu aynalidir
 *
 * NEDEN :core'da: bu matematik yanlis oldugunda kod HATA VERMEZ, iskelet sadece
 * "biraz garip" gorunur. Kayma mi, olcek mi, aynalama mi oldugunu gozle ayirt etmek
 * cok zor; testle ayirt etmek kolay.
 *
 * Bu sinif [PreviewView.ScaleType.FIT_CENTER] icin gecerlidir. FILL_CENTER'a
 * gecilirse kirpma miktari da hesaba katilmali (bkz. ADIM 3 karari).
 */
data class ViewTransform(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
    val imageWidth: Int,
    val mirrorX: Boolean,
) {
    /**
     * Goruntu x koordinatini ekran x koordinatina cevirir.
     *
     * Aynalamada goruntunun kendi genisligi uzerinden ters cevriliyor
     * (`imageWidth - x`), ekran genisligi uzerinden degil. Ikisi FIT_CENTER'da
     * matematiksel olarak ayni sonucu verir ama bu hali niyeti daha acik anlatir.
     */
    fun mapX(x: Float): Float {
        val sourceX = if (mirrorX) imageWidth - x else x
        return offsetX + sourceX * scale
    }

    fun mapY(y: Float): Float = offsetY + y * scale

    companion object {
        /**
         * FIT_CENTER donusumu hesaplar: goruntunun TAMAMI gorunur, en-boy orani korunur,
         * artan alan iki yana esit bant olarak dagilir.
         *
         * @param mirrorX On kamera icin true. Arka kamera icin false.
         */
        fun fitCenter(
            imageWidth: Int,
            imageHeight: Int,
            viewWidth: Float,
            viewHeight: Float,
            mirrorX: Boolean = false,
        ): ViewTransform {
            if (imageWidth <= 0 || imageHeight <= 0 || viewWidth <= 0f || viewHeight <= 0f) {
                return EMPTY
            }

            // min() -> goruntu tamamen sigar (max olsaydi tasardi = FILL_CENTER)
            val scale = min(viewWidth / imageWidth, viewHeight / imageHeight)

            val scaledWidth = imageWidth * scale
            val scaledHeight = imageHeight * scale

            return ViewTransform(
                scale = scale,
                offsetX = (viewWidth - scaledWidth) / 2f,
                offsetY = (viewHeight - scaledHeight) / 2f,
                imageWidth = imageWidth,
                mirrorX = mirrorX
            )
        }

        /** Gecersiz girdi durumunda: hicbir sey cizilmez. */
        val EMPTY = ViewTransform(
            scale = 0f,
            offsetX = 0f,
            offsetY = 0f,
            imageWidth = 0,
            mirrorX = false
        )
    }
}
