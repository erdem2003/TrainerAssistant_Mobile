package com.bitirmeprojesi.trainerasistant.core.progress

import com.bitirmeprojesi.trainerasistant.core.health.HealthMetrics
import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.workout.CompletedRep
import com.bitirmeprojesi.trainerasistant.core.workout.CompletedSet
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * ADIM 20 — ilerleme istatistikleri ve saglik metrikleri.
 */
class ProgressStatsTest {

    private val dayMillis = 86_400_000L

    private fun rep(index: Int, vararg errors: FormError) = CompletedRep(
        index = index,
        durationSeconds = 2f,
        eccentricSeconds = 1f,
        concentricSeconds = 1f,
        rom = 0.9f,
        formErrors = errors.toList(),
    )

    private fun record(day: Long, vararg setSizes: Int, errorEvery: Int = 0): WorkoutRecord {
        var repIndex = 0
        val sets = setSizes.mapIndexed { i, size ->
            CompletedSet(
                index = i + 1,
                startedAtMillis = day * dayMillis,
                endedAtMillis = day * dayMillis + 60_000,
                reps = (1..size).map {
                    repIndex++
                    if (errorEvery > 0 && repIndex % errorEvery == 0) {
                        rep(it, FormError.HIP_SAG)
                    } else {
                        rep(it)
                    }
                },
            )
        }
        return WorkoutRecord("id$day", WorkoutRecord.PUSH_UP, day * dayMillis, null, sets)
    }

    private val dayOf: (Long) -> Long = { it / dayMillis }

    // ---------- seri ----------

    @Test
    fun `arka arkaya gunler seri olusturur`() {
        assertEquals(3, ProgressStats.currentStreak(listOf(10L, 11L, 12L), today = 12L))
    }

    @Test
    fun `BUGUN antrenman yoksa dunku seri KIRILMAZ`() {
        // Seriyi sabah 09:00'da "kirildi" gostermek, kullaniciyi gunun geri
        // kalaninda denemekten vazgecirir. Ceza gun bittiginde verilir.
        assertEquals(3, ProgressStats.currentStreak(listOf(10L, 11L, 12L), today = 13L))
    }

    @Test
    fun `iki gun bosluk seriyi kirar`() {
        assertEquals(0, ProgressStats.currentStreak(listOf(10L, 11L, 12L), today = 14L))
    }

    @Test
    fun `arada bosluk olan gunler sayilmaz`() {
        assertEquals(2, ProgressStats.currentStreak(listOf(5L, 9L, 10L), today = 10L))
    }

    @Test
    fun `hic antrenman yoksa seri sifir`() {
        assertEquals(0, ProgressStats.currentStreak(emptyList(), today = 10L))
    }

    @Test
    fun `en uzun seri gecmisin tamamina bakar`() {
        // 1-2-3 (3 gun) ... 10-11 (2 gun)
        assertEquals(3, ProgressStats.longestStreak(listOf(1L, 2L, 3L, 10L, 11L)))
    }

    // ---------- rekorlar ----------

    @Test
    fun `rekorlar en yuksek degerleri bulur`() {
        val records = listOf(
            record(1, 10, 8),   // oturum 18, en iyi set 10
            record(2, 12),      // oturum 12, en iyi set 12
        )

        val pr = ProgressStats.personalRecords(records, listOf(1L, 2L))

        assertEquals(12, pr.bestSetReps)
        assertEquals(18, pr.bestSessionReps)
        assertEquals(2, pr.longestStreak)
    }

    @Test
    fun `form rekoru KUCUK oturumlari saymaz`() {
        // Tek tekrarlik bir oturumda "%100 temiz form" rekor degil, kucuk ornek yanilgisi.
        val kucuk = record(1, 1)                      // 1 tekrar, hatasiz
        val buyuk = record(2, 10, errorEvery = 2)     // 10 tekrar, yarisi hatali

        val pr = ProgressStats.personalRecords(listOf(kucuk, buyuk))

        assertEquals(0.5f, pr.bestFormRatio!!, 0.01f)
    }

    @Test
    fun `kayit yoksa rekorlar bostur`() {
        val pr = ProgressStats.personalRecords(emptyList())
        assertEquals(0, pr.bestSetReps)
        assertNull(pr.bestFormRatio)
    }

    // ---------- form egilimi ----------

    @Test
    fun `form egilimi gune gore ORAN dondurur`() {
        val records = listOf(
            record(1, 10, errorEvery = 2),   // 10 tekrarin 5'i hatali
            record(2, 10, errorEvery = 5),   // 10 tekrarin 2'si hatali
        )

        val trend = ProgressStats.formTrend(records, FormError.HIP_SAG, dayOf)

        assertEquals(2, trend.size)
        assertEquals(0.5f, trend[0].errorRate, 0.01f)
        assertEquals(0.2f, trend[1].errorRate, 0.01f)
    }

    @Test
    fun `cok tekrar yapilan gun haksiz yere kotu gorunmez`() {
        // Olculen sey hata SAYISI degil, hata ORANI.
        val az = record(1, 4, errorEvery = 2)    // 4 tekrar, 2 hata -> %50
        val cok = record(2, 40, errorEvery = 4)  // 40 tekrar, 10 hata -> %25

        val trend = ProgressStats.formTrend(listOf(az, cok), FormError.HIP_SAG, dayOf)

        assertEquals(0.5f, trend[0].errorRate, 0.01f)
        assertEquals(0.25f, trend[1].errorRate, 0.01f)
    }

    @Test
    fun `ayni gunun oturumlari birlestirilir`() {
        val trend = ProgressStats.formTrend(
            listOf(record(1, 10, errorEvery = 2), record(1, 10)),
            FormError.HIP_SAG,
            dayOf,
        )

        assertEquals(1, trend.size)
        assertEquals(20, trend[0].totalReps)
        assertEquals(0.25f, trend[0].errorRate, 0.01f)
    }

    @Test
    fun `form kalite indeksi hatasiz tekrar orani`() {
        val index = ProgressStats.formQualityIndex(listOf(record(1, 10, errorEvery = 4)))
        assertEquals(0.8f, index!!, 0.01f)
    }

    // ---------- hedef ----------

    @Test
    fun `hedef ilerlemesi bir ile sinirli`() {
        assertEquals(0.5f, ProgressStats.goalProgress(10, 20), 0.001f)
        assertEquals(1.0f, ProgressStats.goalProgress(40, 20), 0.001f)
        assertEquals(0f, ProgressStats.goalProgress(10, 0), 0.001f)
    }

    // ---------- saglik metrikleri ----------

    @Test
    fun `VKI standart formulu`() {
        // 70 kg, 175 cm -> 70 / 1.75^2 = 22.86
        assertEquals(22.86f, HealthMetrics.bodyMassIndex(70f, 175f)!!, 0.01f)
    }

    @Test
    fun `profil eksikse VKI hesaplanmaz`() {
        assertNull(HealthMetrics.bodyMassIndex(null, 175f))
        assertNull(HealthMetrics.bodyMassIndex(70f, null))
        assertNull("gecersiz deger sessizce sonuc uretmemeli",
            HealthMetrics.bodyMassIndex(0f, 175f))
    }

    @Test
    fun `kalori tahmini MET formulunu izler`() {
        // 8.0 MET x 70 kg x (180/3600) saat = 28 kcal
        assertEquals(28f, HealthMetrics.estimatedCalories(70f, activeSeconds = 180f)!!, 0.1f)
    }

    @Test
    fun `kilo bilinmiyorsa kalori uretilmez`() {
        // Uydurmaktansa gostermemek dogru.
        assertNull(HealthMetrics.estimatedCalories(null, 180f))
    }

    @Test
    fun `hacim tahmin degil carpim`() {
        assertEquals(1400f, HealthMetrics.volumeKg(20, 70f)!!, 0.1f)
    }
}
