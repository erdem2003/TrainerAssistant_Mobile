package com.bitirmeprojesi.trainerasistant.core.progress

import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord

/**
 * Ilerleme istatistikleri — `analytics` servisinin (Phase 10) sozlesmesi.
 *
 * NEDEN `:core`'DA VE SAF FONKSIYON OLARAK:
 * Bu hesaplar once cihazda kosacak, sonra sunucuda. Ayni sonucu vermeleri gerekiyor
 * — "telefonda 12 gunluk seri, sunucuda 11" turu bir tutarsizlik kullanicinin
 * urune guvenini bitirir. Saf fonksiyon olduklari icin ikisinde de ayni kod kosar
 * ve emulatorsuz test edilirler.
 *
 * NEDEN SQL DEGIL:
 * Seri hesabi, form egilimi ve rekorlar SQL'de yazilabilirdi ama o zaman mantik
 * veritabanina gomulur ve sunucu tarafinda YENIDEN yazilmasi gerekirdi. Iki
 * implementasyon zamanla ayrisir — projenin `pose-math` icin verdigi ayni karar.
 */

/** Bir gunun ozeti. `epochDay` = 1970-01-01'den beri gecen gun sayisi. */
data class DaySummary(val epochDay: Long, val reps: Int)

/** Kisisel rekorlar. */
data class PersonalRecords(
    /** Tek sette yapilan en yuksek tekrar. */
    val bestSetReps: Int = 0,
    /** Tek oturumda yapilan en yuksek tekrar. */
    val bestSessionReps: Int = 0,
    /** En uzun gun serisi. */
    val longestStreak: Int = 0,
    /** En iyi form orani: hatasiz tekrar / toplam tekrar. */
    val bestFormRatio: Float? = null,
)

/** Form egiliminin tek noktasi. */
data class FormTrendPoint(
    val epochDay: Long,
    /** Bu gun yapilan tekrarlarin kacinda bu hata vardi, [0,1]. */
    val errorRate: Float,
    val totalReps: Int,
)

object ProgressStats {

    /**
     * Su anki gun serisi.
     *
     * BUGUN HENUZ ANTRENMAN YAPILMADIYSA SERI KIRILMAZ — dun yapildiysa devam
     * ediyor sayilir. Sebep davranissal: seriyi sabah 09:00'da "kirildi" gostermek,
     * kullaniciyi gunun geri kalaninda denemekten vazgecirir. Ceza, gun bittiginde
     * verilir.
     *
     * @param activeDays Antrenman yapilan gunler (epoch day), sirali olmak zorunda degil.
     * @param today Bugunun epoch day degeri.
     */
    fun currentStreak(activeDays: Collection<Long>, today: Long): Int {
        if (activeDays.isEmpty()) return 0
        val days = activeDays.toHashSet()

        // Seri bugunden ya da dunden baslayabilir.
        var cursor = when {
            today in days -> today
            (today - 1) in days -> today - 1
            else -> return 0
        }

        var streak = 0
        while (cursor in days) {
            streak++
            cursor--
        }
        return streak
    }

    /** Gecmisteki en uzun seri. */
    fun longestStreak(activeDays: Collection<Long>): Int {
        if (activeDays.isEmpty()) return 0
        val sorted = activeDays.distinct().sorted()

        var best = 1
        var current = 1
        for (i in 1 until sorted.size) {
            current = if (sorted[i] == sorted[i - 1] + 1) current + 1 else 1
            if (current > best) best = current
        }
        return best
    }

    /**
     * Kisisel rekorlar.
     *
     * Form orani YALNIZCA yeterince tekrar iceren oturumlarda hesaplaniyor:
     * tek tekrarlik bir oturumda "%100 temiz form" gercek bir rekor degil, kucuk
     * ornek yanilgisidir.
     */
    fun personalRecords(
        records: List<WorkoutRecord>,
        activeDays: Collection<Long> = emptyList(),
    ): PersonalRecords {
        if (records.isEmpty()) return PersonalRecords(longestStreak = longestStreak(activeDays))

        val allSets = records.flatMap { it.sets }
        val allReps = allSets.flatMap { it.reps }

        val bestFormRatio = records
            .filter { it.totalReps >= MIN_REPS_FOR_FORM_RECORD }
            .mapNotNull { record ->
                val reps = record.sets.flatMap { it.reps }
                if (reps.isEmpty()) null
                else reps.count { it.formErrors.isEmpty() }.toFloat() / reps.size
            }
            .maxOrNull()

        return PersonalRecords(
            bestSetReps = allSets.maxOfOrNull { it.repCount } ?: 0,
            bestSessionReps = records.maxOfOrNull { it.totalReps } ?: 0,
            longestStreak = longestStreak(activeDays),
            bestFormRatio = bestFormRatio,
        )
    }

    /**
     * Belirli bir form hatasinin gunlere gore orani.
     *
     * BU UYGULAMANIN ASIL FARKI. "Kalca sarkman uc haftada %40 azaldi" cumlesini
     * kurabilmek icin gereken tek sey bu fonksiyon — ham veri (tekrar basina hata
     * listesi) zaten kayitli.
     *
     * Gun basina normalize ediliyor: cok tekrar yapilan bir gun, az tekrar yapilan
     * bir gunden daha kotu gorunmemeli. Olculen sey hata SAYISI degil, hata ORANI.
     */
    fun formTrend(
        records: List<WorkoutRecord>,
        error: FormError,
        dayOf: (Long) -> Long,
    ): List<FormTrendPoint> {
        val byDay = mutableMapOf<Long, Pair<Int, Int>>()   // gun -> (hatali, toplam)

        records.forEach { record ->
            val day = dayOf(record.startedAtMillis)
            val reps = record.sets.flatMap { it.reps }
            if (reps.isEmpty()) return@forEach

            val faulty = reps.count { error in it.formErrors }
            val (prevFaulty, prevTotal) = byDay[day] ?: (0 to 0)
            byDay[day] = (prevFaulty + faulty) to (prevTotal + reps.size)
        }

        return byDay.entries
            .sortedBy { it.key }
            .map { (day, counts) ->
                val (faulty, total) = counts
                FormTrendPoint(
                    epochDay = day,
                    errorRate = if (total == 0) 0f else faulty.toFloat() / total,
                    totalReps = total,
                )
            }
    }

    /**
     * Hatasiz tekrar orani [0,1] — "form kalite indeksi".
     *
     * Kaloriden daha durust bir gelisme olcusu: tahmin degil, sayim.
     *
     * ★ AYNI ORAN DORT YERDE AYRI AYRI YAZILMISTI ★
     * `WorkoutTotals`, `DayStats`, `StatisticsViewModel` ve buradaki
     * `formQualityIndex` ayni ifadeyi tekrarliyordu. Tekrarin tehlikesi
     * ayrisma: biri "hatali tekrarlari cikar", digeri "hatasizlari say"
     * diye degistirilirse ayni ekranda iki farkli yuzde gorunur ve hangisinin
     * dogru oldugu anlasilmaz. Hesap TEK yerde duruyor.
     *
     * Sayim tabanli giris noktasi: elde yalnizca toplamlar varken (sunucudan
     * gelen gunluk ozetler) kullanilir.
     *
     * @return Tekrar yoksa `null` — "hic tekrar yok" ile "%0 temiz" ayni sey degil.
     */
    fun cleanRepRatio(totalReps: Int, repsWithErrors: Int): Float? {
        if (totalReps <= 0) return null
        return (totalReps - repsWithErrors).toFloat() / totalReps
    }

    /**
     * Ayni oranin tekrar duzeyindeki girisi — elde ham kayitlar varken.
     *
     * Matematigi [cleanRepRatio] yapiyor; buradaki tek is sayimlari cikarmak.
     */
    fun formQualityIndex(records: List<WorkoutRecord>): Float? {
        val reps = records.flatMap { record -> record.sets.flatMap { it.reps } }
        return cleanRepRatio(
            totalReps = reps.size,
            repsWithErrors = reps.count { it.formErrors.isNotEmpty() },
        )
    }

    /** Gunluk hedefe gore ilerleme [0,1]. Hedef gecilirse 1.0'da kalir. */
    fun goalProgress(todayReps: Int, goalReps: Int): Float =
        if (goalReps <= 0) 0f else (todayReps.toFloat() / goalReps).coerceIn(0f, 1f)

    /**
     * Form orani rekoru icin gereken en az tekrar.
     *
     * Tek tekrarlik bir oturumda "%100 temiz" gercek bir rekor degil.
     */
    const val MIN_REPS_FOR_FORM_RECORD = 5
}
