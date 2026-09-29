package com.bitirmeprojesi.trainerasistantmobile.ui.stats

import com.bitirmeprojesi.trainerasistantmobile.data.repository.RewardsRepository
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistant.core.progress.DayPerformance
import com.bitirmeprojesi.trainerasistant.core.progress.ProgressStats
import com.bitirmeprojesi.trainerasistant.core.progress.SleepInsight
import com.bitirmeprojesi.trainerasistant.core.progress.SleepInsights
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.DayStats
import com.bitirmeprojesi.trainerasistantmobile.data.repository.HealthRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.StatsRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/**
 * İlerleme sekmesinin dönemi — Figma `09 — İlerleme` segmentleri.
 *
 *  - [WEEK]  "Hafta": bu takvim haftası (Pzt–Paz), gün gün çubuk; geçen haftanın
 *                     AYNI günleriyle karşılaştırılır (Cuma günü yarım haftayı tam
 *                     haftayla kıyaslamak her zaman "düşüş" gösterirdi).
 *  - [MONTH] "Ay":    bu takvim ayı, gün gün ısı haritası + egzersiz kırılımı;
 *                     önceki ayın AYNI günleriyle karşılaştırılır (ay ortasında
 *                     yarım ayı tam ayla kıyaslamak her zaman "düşüş" gösterirdi).
 *  - [ALL]   "Tümü":  son 6 ay, ay ay çubuk. Karşılaştırılacak önceki dönem yok.
 */
enum class StatPeriod { WEEK, MONTH, ALL }

/** Grafiğin tek çubuğu (Hafta/Tümü). */
data class StatBar(val start: LocalDate, val label: String, val reps: Int)

/** Dönemdeki en sık form hatası — "Neyi düzeltmeliyim?" kartı. */
data class TopFormError(val error: String, val occurrences: Int)

/**
 * İlerleme sekmesinin durumu.
 *
 * NEDEN `DashboardViewModel`'E EKLENMEDİ:
 * Kabuk ViewModel'i BUGÜNE dair veriyi tutuyor ve dört sekme onu paylaşıyor.
 * İlerleme ise gezinilebilir bir DÖNEM kavramına sahip ve 6 aya kadar veri
 * çekiyor; bunu ortak ViewModel'e koymak Bugün'e her dönüşte 6 aylık sorgu demekti.
 */
@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val statsRepository: StatsRepository,
    private val healthRepository: HealthRepository,
    private val workoutRepository: WorkoutRepository,
    private val rewardsRepository: RewardsRepository,
) : ViewModel() {

    var period by mutableStateOf(StatPeriod.WEEK)
        private set

    var loading by mutableStateOf(true)
        private set

    /** Antrenman verisi alınamadı — ekran hata durumuna geçer. */
    var failed by mutableStateOf(false)
        private set

    /** Çekilen tüm günler (dönem + karşılaştırma dönemi). */
    var days by mutableStateOf<List<DayStats>>(emptyList())
        private set

    /**
     * Uyku ile form kalitesi karşılaştırması.
     *
     * ★ İSTEMCİDE HESAPLANIYOR VE BU DOĞRU YER ★
     * Uyku `health-service`'te, form hataları `workout-service`'te. Sunucuda
     * hesaplamak iki servisten birinin diğerine SENKRON çağrı yapmasını
     * gerektirirdi — ADR 0005 bunu asgariye indirmek istiyor.
     */
    var sleepInsight by mutableStateOf<SleepInsight?>(null)
        private set

    /** Bugün (ya da bugün henüz çalışılmadıysa dün) biten ardışık gün serisi. */
    var currentStreak by mutableStateOf(0)
        private set

    /** Tüm zamanların en uzun serisi — son [HISTORY_LIMIT] antrenmandan. */
    var bestStreak by mutableStateOf(0)
        private set

    /** Hiç antrenman kaydı yok: boş durum (Figma 43:259). */
    var hasAnyWorkout by mutableStateOf(true)
        private set

    init {
        refresh()
    }

    fun selectPeriod(next: StatPeriod) {
        if (next == period) return
        period = next
        refresh()
    }

    fun refresh() {
        loading = true
        failed = false
        val requested = period
        viewModelScope.launch {
            val today = LocalDate.now()
            val from = fetchStart(requested, today)
            val result = statsRepository.daily(from, today)
            if (requested != period) return@launch   // kullanıcı bu arada dönem değiştirdi
            when (result) {
                is ApiResult.Success -> days = result.data
                else -> {
                    days = emptyList()
                    failed = true
                }
            }

            // Uyku içgörüsü İSTEĞE BAĞLI: hatası ekranın geri kalanını durdurmasın.
            val sleep = (healthRepository.sleepRange(from, today) as? ApiResult.Success)?.data.orEmpty()
            sleepInsight = SleepInsights.compare(
                performance = days.map {
                    DayPerformance(epochDay = it.date.toEpochDay(), reps = it.reps, repsWithErrors = it.repsWithErrors)
                },
                sleepByDay = sleep.mapKeys { it.key.toEpochDay() },
            )
            loadStreaks(today)
            loading = false
        }
    }

    // ------------------------------------------------------------ dönem aralıkları

    /** Seçili dönemin gösterilen aralığı. */
    fun range(today: LocalDate = LocalDate.now()): ClosedRange<LocalDate> = when (period) {
        StatPeriod.WEEK -> monday(today)..today
        StatPeriod.MONTH -> today.withDayOfMonth(1)..today
        StatPeriod.ALL -> today.withDayOfMonth(1).minusMonths(5)..today
    }

    /** Karşılaştırma aralığı; [StatPeriod.ALL]'da yok. */
    fun previousRange(today: LocalDate = LocalDate.now()): ClosedRange<LocalDate>? = when (period) {
        StatPeriod.WEEK -> monday(today).minusDays(7)..today.minusDays(7)
        StatPeriod.MONTH -> {
            val prevStart = today.withDayOfMonth(1).minusMonths(1)
            prevStart..prevStart.withDayOfMonth(minOf(today.dayOfMonth, prevStart.lengthOfMonth()))
        }
        StatPeriod.ALL -> null
    }

    private fun fetchStart(p: StatPeriod, today: LocalDate): LocalDate = when (p) {
        StatPeriod.WEEK -> monday(today).minusDays(7)
        StatPeriod.MONTH -> today.withDayOfMonth(1).minusMonths(1)
        StatPeriod.ALL -> today.withDayOfMonth(1).minusMonths(5)
    }

    private fun monday(d: LocalDate) = d.minusDays(d.dayOfWeek.value - 1L)

    fun daysIn(r: ClosedRange<LocalDate>): List<DayStats> = days.filter { it.date in r }

    /** Hafta: Pzt–Paz (gelecek günler boş); Tümü: 6 ay. Boş kovalar da çiziliyor — boşluk da bilgidir. */
    fun bars(today: LocalDate = LocalDate.now()): List<StatBar> = when (period) {
        StatPeriod.WEEK -> (0..6).map { i ->
            val d = monday(today).plusDays(i.toLong())
            StatBar(d, WEEKDAY_INITIALS[i], days.firstOrNull { it.date == d }?.reps ?: 0)
        }
        StatPeriod.ALL -> (5 downTo 0).map { back ->
            val m = today.withDayOfMonth(1).minusMonths(back.toLong())
            StatBar(m, MONTH_SHORT[m.monthValue - 1], days.filter { it.date.year == m.year && it.date.month == m.month }.sumOf { it.reps })
        }
        StatPeriod.MONTH -> emptyList()
    }

    /** Bu ayın gün → tekrar haritası (ısı haritası). */
    fun monthReps(today: LocalDate = LocalDate.now()): Map<Int, Int> =
        daysIn(today.withDayOfMonth(1)..today).associate { it.date.dayOfMonth to it.reps }

    /** Dönemin egzersiz kırılımı, çoktan aza. */
    fun byExercise(today: LocalDate = LocalDate.now()): List<Pair<String, Int>> =
        daysIn(range(today)).flatMap { it.byExercise }
            .groupBy { it.exerciseId }
            .map { (id, list) -> id to list.sumOf { it.reps } }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }

    /** Temiz tekrar oranı, [0,1]. Dönemde tekrar yoksa `null`. */
    fun cleanRatio(r: ClosedRange<LocalDate>): Float? = daysIn(r).let { part ->
        ProgressStats.cleanRepRatio(totalReps = part.sumOf { it.reps }, repsWithErrors = part.sumOf { it.repsWithErrors })
    }

    fun topError(today: LocalDate = LocalDate.now()): TopFormError? =
        daysIn(range(today)).flatMap { it.formErrors.entries }
            .groupBy({ it.key }, { it.value })
            .map { (k, v) -> TopFormError(k, v.sum()) }
            .filter { it.occurrences > 0 }
            .maxByOrNull { it.occurrences }

    /**
     * Seriler antrenman geçmişinden.
     *
     * Hatası YUTULUYOR: seri ekranın süsü, gelmezse 0 gösterilir ve geri kalan çalışır.
     */
    private suspend fun loadStreaks(today: LocalDate) {
        val history = workoutRepository.history(limit = HISTORY_LIMIT)
        if (history !is ApiResult.Success) return
        val zone = ZoneId.systemDefault()
        val active = history.data.items
            .map { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() }
            .toSet()
        hasAnyWorkout = active.isNotEmpty() || days.any { it.reps > 0 }
        // Seri dondurmayla korunan günler aktif sayılır (Nabız+).
        val counted = (active + rewardsRepository.state.value.freezeDays).map { it.toEpochDay() }
        bestStreak = ProgressStats.longestStreak(counted)
        // Bugün sekmesiyle AYNI hesap (`:core`) — iki sekme farklı seri göstermesin.
        currentStreak = ProgressStats.currentStreak(activeDays = counted, today = today.toEpochDay())
    }

    private companion object {
        /** Sunucunun `page_size_max` değeri. Fazlası sessizce kırpılır. */
        const val HISTORY_LIMIT = 200
        val WEEKDAY_INITIALS = listOf("P", "S", "Ç", "P", "C", "C", "P")
        val MONTH_SHORT = listOf("Oca", "Şub", "Mar", "Nis", "May", "Haz", "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara")
    }
}
