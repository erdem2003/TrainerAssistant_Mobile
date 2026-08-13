package com.bitirmeprojesi.trainerasistant.core.perf

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Zaman damgalari elle verildigi icin bu testler deterministik:
 * Thread.sleep yok, emulator yok, rastgelelik yok. Ayni girdi hep ayni sonuc.
 */
class FrameStatsTest {

    private val ms = 1_000_000L  // 1 ms = 1.000.000 ns

    // ---------- FPS ----------

    @Test
    fun `33 ms araliklarla gelen frameler 30 FPS verir`() {
        val stats = FrameStats(windowSize = 10)
        // 5 frame, aralarinda 4 aralik, toplam 133.33 ms
        listOf(0L, 33_333_333L, 66_666_666L, 100_000_000L, 133_333_333L)
            .forEach { stats.record(it, 1 * ms) }

        assertEquals(30.0, stats.snapshot().fps, 0.01)
    }

    @Test
    fun `tek frame ile FPS hesaplanamaz`() {
        val stats = FrameStats(windowSize = 10)
        stats.record(0L, 1 * ms)

        val snapshot = stats.snapshot()
        assertEquals(0.0, snapshot.fps, 0.0)
        assertEquals(1, snapshot.sampleCount)
    }

    @Test
    fun `aralik sayisi frame sayisinin bir eksigidir`() {
        val stats = FrameStats(windowSize = 10)
        // 3 frame, 2 aralik, toplam 100 ms -> 2 / 0.1 = 20 FPS
        // Eger yanlislikla 3 / 0.1 hesaplansaydi 30 cikardi.
        listOf(0L, 50 * ms, 100 * ms).forEach { stats.record(it, 1 * ms) }

        assertEquals(20.0, stats.snapshot().fps, 0.01)
    }

    // ---------- Yuzdelikler ----------

    @Test
    fun `p95 en yavas frame'i gosterir ortalama gizlerdi`() {
        val stats = FrameStats(windowSize = 10)
        val durations = listOf(1_100_000L, 1_200_000L, 1_300_000L, 1_500_000L, 8_700_000L)
        durations.forEachIndexed { i, d -> stats.record(i * 33L * ms, d) }

        val snapshot = stats.snapshot()

        // Ortalama 2.76 ms olurdu ve "sorun yok" derdi.
        // p95 takilan frame'i gosteriyor.
        assertEquals(8.7, snapshot.processingP95Ms, 0.01)
        assertEquals(1.3, snapshot.processingP50Ms, 0.01)
    }

    @Test
    fun `siralamadan bagimsiz sonuc verir`() {
        val stats = FrameStats(windowSize = 10)
        // Ayni degerler ters sirada girilse de p95 ayni olmali
        val durations = listOf(8_700_000L, 1_500_000L, 1_300_000L, 1_200_000L, 1_100_000L)
        durations.forEachIndexed { i, d -> stats.record(i * 33L * ms, d) }

        assertEquals(8.7, stats.snapshot().processingP95Ms, 0.01)
    }

    // ---------- Kayan pencere ----------

    @Test
    fun `pencere tasinca en eski frame atilir`() {
        val stats = FrameStats(windowSize = 3)
        repeat(5) { i -> stats.record(i * 33L * ms, (i + 1) * ms) }

        val snapshot = stats.snapshot()
        assertEquals(3, snapshot.sampleCount)
        // Son 3 frame'in sureleri: 3ms, 4ms, 5ms -> p95 = 5ms
        // Ilk ikisi (1ms, 2ms) pencereden dusmus olmali.
        assertEquals(5.0, snapshot.processingP95Ms, 0.01)
    }

    @Test
    fun `eski yavas frameler pencereden dusunce p95 iyilesir`() {
        val stats = FrameStats(windowSize = 3)
        // Once kotu bir frame
        stats.record(0L, 50 * ms)
        stats.record(33 * ms, 1 * ms)
        stats.record(66 * ms, 1 * ms)
        assertEquals(50.0, stats.snapshot().processingP95Ms, 0.01)

        // Iki iyi frame daha -> kotu frame pencereden dusmeli
        stats.record(99 * ms, 1 * ms)
        stats.record(132 * ms, 1 * ms)
        assertEquals(1.0, stats.snapshot().processingP95Ms, 0.01)
    }

    // ---------- Dusen frame tahmini ----------

    @Test
    fun `duzenli akista dusen frame yok`() {
        val stats = FrameStats(windowSize = 10)
        repeat(6) { i -> stats.record(i * 33L * ms, 1 * ms) }

        assertEquals(0, stats.snapshot().estimatedDroppedFrames)
    }

    @Test
    fun `buyuk bosluk atlanan frame olarak sayilir`() {
        val stats = FrameStats(windowSize = 10)
        // Araliklar: 33, 33, 100, 33 ms
        // Medyan aralik 33 ms. 100/33 ≈ 3 -> 2 frame atlanmis.
        listOf(0L, 33 * ms, 66 * ms, 166 * ms, 199 * ms)
            .forEach { stats.record(it, 1 * ms) }

        assertEquals(2, stats.snapshot().estimatedDroppedFrames)
    }

    // ---------- Reset ----------

    @Test
    fun `reset tum olcumu temizler`() {
        val stats = FrameStats(windowSize = 10)
        repeat(5) { i -> stats.record(i * 33L * ms, 1 * ms) }
        stats.reset()

        val snapshot = stats.snapshot()
        assertEquals(0, snapshot.sampleCount)
        assertEquals(0.0, snapshot.fps, 0.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `pencere boyutu birden kucuk olamaz`() {
        FrameStats(windowSize = 1)
    }
}
