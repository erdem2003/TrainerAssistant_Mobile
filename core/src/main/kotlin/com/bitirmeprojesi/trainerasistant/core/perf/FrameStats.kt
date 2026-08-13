package com.bitirmeprojesi.trainerasistant.core.perf

import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Frame akisinin saglik olcumu: FPS, islem suresi yuzdelikleri, tahmini dusen frame.
 *
 * ONEMLI: Bu sinif saati OKUMAZ. Zaman damgasi ve islem suresi disaridan verilir.
 * Sebep: gercek saate bagli bir sinif test edilemez (Thread.sleep ile yazilan testler
 * yavastir ve bazen patlar). Zaman disaridan gelince sahte degerlerle KESIN sonuc
 * beklenebilir.
 *
 * Ayni prensip projenin her yerinde gecerli: :core zamani bilmez, kendisine soylenir.
 *
 * Thread guvenligi: [record] analiz thread'inden, [snapshot] UI thread'inden cagrilir.
 *
 * @param windowSize Kac frame geriye bakilacagi. 60 ≈ 30 FPS'te 2 saniye.
 *   Kucuk pencere = anlik durumu gosterir (telefon isininca sayi hemen duser).
 *   Tum gecmisin ortalamasi alinsaydi ilk dakikanin iyi degerleri sonraki
 *   kotulesmeyi gizlerdi.
 */
class FrameStats(private val windowSize: Int = DEFAULT_WINDOW_SIZE) {

    init {
        require(windowSize >= 2) { "windowSize en az 2 olmali, verilen: $windowSize" }
    }

    private val frameTimestamps = ArrayDeque<Long>()
    private val processingDurations = ArrayDeque<Long>()

    /**
     * @param frameTimestampNanos Frame'in kamera zaman damgasi (nanosaniye).
     *   Sistem saati DEGIL — kameranin sensor zaman damgasi kullanilmali.
     * @param processingDurationNanos Bu frame'i islemek ne kadar surdu (nanosaniye).
     */
    @Synchronized
    fun record(frameTimestampNanos: Long, processingDurationNanos: Long) {
        frameTimestamps.addLast(frameTimestampNanos)
        processingDurations.addLast(processingDurationNanos)

        // Pencereyi tasarsa en eskiyi at
        while (frameTimestamps.size > windowSize) {
            frameTimestamps.removeFirst()
            processingDurations.removeFirst()
        }
    }

    @Synchronized
    fun snapshot(): FrameStatsSnapshot {
        val count = frameTimestamps.size
        if (count < 2) {
            // Tek frame ile hiz hesaplanamaz: iki nokta arasi bir aralik gerekir.
            return FrameStatsSnapshot.EMPTY.copy(sampleCount = count)
        }

        val durations = processingDurations.sorted()

        return FrameStatsSnapshot(
            fps = calculateFps(),
            processingP50Ms = percentile(durations, 0.50).nanosToMs(),
            processingP95Ms = percentile(durations, 0.95).nanosToMs(),
            estimatedDroppedFrames = estimateDroppedFrames(),
            sampleCount = count
        )
    }

    @Synchronized
    fun reset() {
        frameTimestamps.clear()
        processingDurations.clear()
    }

    /**
     * FPS = (frame sayisi - 1) / gecen sure
     *
     * "-1" onemli: 5 frame arasinda 5 degil 4 aralik vardir.
     * Bunu unutmak FPS'i oldugundan yuksek gosterir.
     */
    private fun calculateFps(): Double {
        val elapsedNanos = frameTimestamps.last() - frameTimestamps.first()
        if (elapsedNanos <= 0L) return 0.0
        val intervalCount = frameTimestamps.size - 1
        return intervalCount * NANOS_PER_SECOND / elapsedNanos.toDouble()
    }

    /**
     * Ardisik frame'ler arasindaki bosluk, tipik bosluktan belirgin buyukse
     * arada frame atlanmis demektir.
     *
     * Bu bir TAHMINDIR: CameraX KEEP_ONLY_LATEST modunda kac frame attigini
     * bildirmiyor, biz zaman bosluklarindan cikariyoruz.
     *
     * Referans olarak ortalama degil MEDYAN kullaniliyor — birkac buyuk bosluk
     * ortalamayi yukari ceker ve kendi kendini gizler.
     */
    private fun estimateDroppedFrames(): Int {
        val intervals = frameTimestamps.zipWithNext { a, b -> b - a }
        if (intervals.size < 2) return 0

        val medianInterval = percentile(intervals.sorted(), 0.50)
        if (medianInterval <= 0L) return 0

        return intervals.sumOf { interval ->
            val ratio = interval.toDouble() / medianInterval
            if (ratio >= DROP_RATIO_THRESHOLD) (ratio.roundToInt() - 1).coerceAtLeast(0) else 0
        }
    }

    /**
     * Nearest-rank yontemi: sirali listede ceil(p * n). ciftlerde ortalama ALINMAZ,
     * her zaman listedeki gercek bir deger dondurulur.
     *
     * @param sorted KUCUKTEN BUYUGE sirali liste
     */
    private fun percentile(sorted: List<Long>, p: Double): Long {
        if (sorted.isEmpty()) return 0L
        val rank = ceil(p * sorted.size).toInt()
        val index = (rank - 1).coerceIn(0, sorted.size - 1)
        return sorted[index]
    }

    private fun Long.nanosToMs(): Double = this / NANOS_PER_MS

    companion object {
        const val DEFAULT_WINDOW_SIZE = 60

        private const val NANOS_PER_SECOND = 1_000_000_000.0
        private const val NANOS_PER_MS = 1_000_000.0

        /** Bu oranin uzerindeki bosluklar "frame atlandi" sayilir. */
        private const val DROP_RATIO_THRESHOLD = 1.5
    }
}

data class FrameStatsSnapshot(
    val fps: Double,
    val processingP50Ms: Double,
    val processingP95Ms: Double,
    val estimatedDroppedFrames: Int,
    val sampleCount: Int,
) {
    companion object {
        val EMPTY = FrameStatsSnapshot(
            fps = 0.0,
            processingP50Ms = 0.0,
            processingP95Ms = 0.0,
            estimatedDroppedFrames = 0,
            sampleCount = 0
        )
    }
}
