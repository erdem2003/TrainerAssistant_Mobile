package com.bitirmeprojesi.trainerasistantmobile.ui.stats

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistant.core.health.UserProfile
import com.bitirmeprojesi.trainerasistant.core.progress.DayPerformance
import com.bitirmeprojesi.trainerasistant.core.progress.PersonalRecords
import com.bitirmeprojesi.trainerasistant.core.progress.ProgressStats
import com.bitirmeprojesi.trainerasistant.core.progress.SleepInsight
import com.bitirmeprojesi.trainerasistant.core.progress.SleepInsights
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.DayStats
import com.bitirmeprojesi.trainerasistantmobile.data.repository.HealthRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.StatsRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.UserRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Grafigin zaman cozunurlugu.
 *
 * ★ "Day" GUNUN SAATLERI DEMEK DEGIL, GUNLUK KOVA DEMEK ★
 * Referans tasarimda "Day" secili ve grafikte Pzt-Paz cubuklari var; yani
 * secim, cubuklarin NEYI temsil ettigini belirliyor. Saatlik kirilim
 * yapilamazdi zaten: sunucu gunluk topluyor ve saat bazinda veri dondurmuyor.
 */
enum class StatPeriod(val buckets: Int, val spanDays: Long) {
    /** Son 7 gun, gun gun. */
    DAY(7, 7),

    /** Son 8 hafta, hafta hafta. */
    WEEK(8, 8 * 7),

    /** Son 6 ay, ay ay. */
    MONTH(6, 6 * 31),
}

/** Grafigin tek cubugu. */
data class StatBucket(
    /** Kovanin ilk gunu — etiket ve secim anahtari. */
    val start: LocalDate,
    val label: String,
    val reps: Int,
    val sets: Int,
    val workouts: Int,
    val activeSeconds: Float,
    val calories: Float?,
    /** Kovadaki gunlerin TOPLAMI — su birikimli bir miktar. */
    val waterMl: Int,
    /**
     * Kovadaki gecelerin ORTALAMASI, toplami degil.
     *
     * ★ SU'DAN FARKLI TOPLANIYOR ★
     * "Bu hafta 56 saat uyudun" anlamsiz bir cumle; uyku gecelik bir sure ve
     * karsilastirilabilir olmasi icin ortalanmasi gerekiyor. Su ise gercekten
     * birikiyor — "bu hafta 14 litre ictin" anlamli.
     *
     * `null` = kovada hic kayit yok. Kayitsiz geceleri 0 saymak ortalamayi
     * asagi cekerdi.
     */
    val sleepMinutes: Int?,
)

/**
 * Bir form hatasinin donem icindeki degisimi.
 *
 * ★ NEDEN ORAN, HAM SAYI DEGIL ★
 * "HIP_SAG 12 kez" bilgisi tek basina anlamsiz: 200 tekrarda 12 ile 20 tekrarda
 * 12 tamamen farkli. Oran (hatali tekrar / toplam tekrar) iki donemi
 * karsilastirilabilir kiliyor.
 */
data class FormTrendItem(
    val error: String,
    /** Donemin ILK yarisindaki oran. */
    val earlierRate: Float,
    /** Donemin SON yarisindaki oran. */
    val recentRate: Float,
    val recentOccurrences: Int,
) {
    /** Negatif = iyilesme. */
    val delta: Float get() = recentRate - earlierRate
    val improved: Boolean get() = delta < 0f
}

/**
 * Istatistik sekmesinin durumu.
 *
 * NEDEN `DashboardViewModel`'E EKLENMEDI:
 * Kabuk ViewModel'i BUGUNE dair veriyi tutuyor ve dort sekme onu paylasiyor.
 * Istatistik ise gezinilebilir bir DONEM kavramina sahip ve 6 aya kadar veri
 * cekiyor; bunu her sekme gecisinde yeniden okunan ortak ViewModel'e koymak,
 * Anasayfa'ya her donuste 6 aylik sorgu atmak demekti.
 */
@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val statsRepository: StatsRepository,
    private val healthRepository: HealthRepository,
    private val userRepository: UserRepository,
    private val workoutRepository: WorkoutRepository,
) : ViewModel() {

    var period by mutableStateOf(StatPeriod.DAY)
        private set

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    var buckets by mutableStateOf<List<StatBucket>>(emptyList())
        private set

    /** Kullanicinin dokundugu cubuk. `null` ise en sonuncusu (bugun/bu hafta). */
    var selectedBucket by mutableStateOf<LocalDate?>(null)
        private set

    var formTrend by mutableStateOf<List<FormTrendItem>>(emptyList())
        private set

    /**
     * Uyku ile form kalitesi karsilastirmasi.
     *
     * ★ ISTEMCIDE HESAPLANIYOR VE BU DOGRU YER ★
     * Uyku `health-service`'te, form hatalari `workout-service`'te. Sunucuda
     * hesaplamak, iki servisten birinin digerine SENKRON cagri yapmasini
     * gerektirirdi — ADR 0005 bunu asgariye indirmek istiyor. Iki veri de zaten
     * bu ekran icin cekiliyor; birlestirmek bedava.
     *
     * Ileride `analytics-service` ikisini de olay akisindan dinledigi icin
     * (ADR 0006) hesap oraya tasinabilir; o zaman da bu alan sunucudan gelen
     * hazir sonucu tasir, sekli degismez.
     */
    var sleepInsight by mutableStateOf<SleepInsight?>(null)
        private set

    /**
     * Kisisel rekorlar.
     *
     * ★ DONEMDEN BAGIMSIZ ★
     * Sayfanin geri kalani Gun/Hafta/Ay secimine gore degisiyor ama rekor
     * tanimi geregi TUM ZAMANLARIN en iyisi. "Bu haftaki rekorum" diye bir sey
     * yok. Bu yuzden donem degistiginde yeniden hesaplanmiyor.
     *
     * Kaynak son [HISTORY_LIMIT] antrenman; sunucunun sayfa siniri bu. Daha
     * eski bir rekor varsa gorunmez — kabul edilmis sinir, cunku butun gecmisi
     * sayfalayarak dolasmak ekrani acilmaz kilardi.
     */
    var records by mutableStateOf<PersonalRecords?>(null)
        private set

    private var profile: UserProfile? = null
    private var days: List<DayStats> = emptyList()

    /**
     * Beyan edilen olculer — VKI ve antrenman hacmi bunlardan turuyor.
     *
     * `null` KALABILIR: kullanici kilo/boy girmek zorunda degil. O durumda
     * turetilmis metrikler tire gosteriyor, varsayilan deger ATANMIYOR.
     */
    val weightKg: Float? get() = profile?.weightKg
    val heightCm: Float? get() = profile?.heightCm

    /** Secili cubuk; hicbiri secilmediyse sonuncusu. */
    val current: StatBucket?
        get() = buckets.firstOrNull { it.start == selectedBucket } ?: buckets.lastOrNull()

    /** Donem boyunca kova basina ortalama kalori. Kilo yoksa `null`. */
    val averageCalories: Float?
        get() {
            val known = buckets.mapNotNull { it.calories }
            return if (known.isEmpty()) null else known.sum() / known.size
        }

    val totalReps: Int get() = buckets.sumOf { it.reps }
    val totalSets: Int get() = buckets.sumOf { it.sets }
    val totalWorkouts: Int get() = buckets.sumOf { it.workouts }
    val totalActiveSeconds: Float get() = buckets.fold(0f) { acc, b -> acc + b.activeSeconds }

    /** Donemdeki temiz tekrar orani. Hesap `:core`'da — [ProgressStats.cleanRepRatio]. */
    val cleanRepRatio: Float
        get() = ProgressStats.cleanRepRatio(
            totalReps = days.sumOf { it.reps },
            repsWithErrors = days.sumOf { it.repsWithErrors },
        ) ?: 0f

    init {
        refresh()
    }

    fun selectPeriod(next: StatPeriod) {
        if (next == period) return
        period = next
        // Secim SIFIRLANIYOR: "3. cubuk" farkli donemde farkli bir zaman
        // araligini gosterir ve secimi tasimak, kullanicinin dokunmadigi bir
        // kovayi secili birakirdi.
        selectedBucket = null
        refresh()
    }

    fun selectBucket(start: LocalDate) {
        selectedBucket = if (selectedBucket == start) null else start
    }

    fun refresh() {
        if (loading) return
        loading = true
        error = null

        viewModelScope.launch {
            (userRepository.getProfile() as? ApiResult.Success)?.let { profile = it.data }

            val today = LocalDate.now()
            val from = bucketStart(today.minusDays(period.spanDays - 1), period)

            when (val result = statsRepository.daily(from, today)) {
                is ApiResult.Success -> days = result.data
                is ApiResult.Failure -> {
                    error = result.message
                    days = emptyList()
                }

                is ApiResult.NetworkError -> {
                    error = NETWORK_MESSAGE
                    days = emptyList()
                }
            }

            // Su takibi ISTEGE BAGLI: hatasi ekranin geri kalanini durdurmasin.
            // Antrenman verisi olmadan istatistik anlamsiz, su olmadan degil.
            val water = (healthRepository.waterRange(from, today) as? ApiResult.Success)
                ?.data.orEmpty()
            val sleep = (healthRepository.sleepRange(from, today) as? ApiResult.Success)
                ?.data.orEmpty()
            todayWaterMl = water[today] ?: 0
            todaySleepMinutes = sleep[today]

            buckets = buildBuckets(from, today, water, sleep)
            formTrend = buildFormTrend()

            // ★ GUNLUK KIRILIM KULLANILIYOR, KOVA DEGIL ★
            // Karsilastirma gece bazinda: haftalik kovalara toplanmis veriyle
            // "az uyunan gun" diye bir sey tanimlanamaz.
            loadRecords()

            sleepInsight = SleepInsights.compare(
                performance = days.map {
                    DayPerformance(
                        epochDay = it.date.toEpochDay(),
                        reps = it.reps,
                        repsWithErrors = it.repsWithErrors,
                    )
                },
                sleepByDay = sleep.mapKeys { it.key.toEpochDay() },
            )
            loading = false
        }
    }

    /** Bugunun su toplami — diyalog bunu gosteriyor. */
    var todayWaterMl by mutableStateOf(0)
        private set

    var savingWater by mutableStateOf(false)
        private set

    /** Bugunun uykusu. `null` = henuz girilmedi. */
    var todaySleepMinutes by mutableStateOf<Int?>(null)
        private set

    var savingSleep by mutableStateOf(false)
        private set

    /**
     * Bugunun uyku suresini kaydeder.
     *
     * ★ TARIH BUGUN, YANI UYANILAN GUN ★
     * Sunucu `log_date`'i uyanilan gun olarak tanimliyor (bkz. 002_sleep.sql).
     * Kullanici sabah kaydediyor ve "bugun 7 saat uyudum" derken kalktigi gunu
     * kastediyor.
     */
    fun setSleep(minutes: Int) {
        if (savingSleep) return
        savingSleep = true
        viewModelScope.launch {
            when (val result = healthRepository.setSleep(LocalDate.now(), minutes)) {
                is ApiResult.Success -> {
                    todaySleepMinutes = result.data
                    refreshTodayBucket()
                }

                is ApiResult.Failure -> error = result.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
            savingSleep = false
        }
    }

    /** Kaydi tamamen kaldirir — 0 yazmaktan farkli, ortalamaya girmez. */
    fun clearSleep() {
        if (savingSleep) return
        savingSleep = true
        viewModelScope.launch {
            when (healthRepository.deleteSleep(LocalDate.now())) {
                is ApiResult.Success -> {
                    todaySleepMinutes = null
                    refreshTodayBucket()
                }

                is ApiResult.Failure -> error = SLEEP_DELETE_MESSAGE
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
            savingSleep = false
        }
    }

    /**
     * Bugune su ekler.
     *
     * ★ SUNUCUNUN DONDURDUGU TOPLAM YAZILIYOR, YEREL TOPLAMA YAPILMIYOR ★
     * `todayWaterMl += amount` yazsaydik ve sunucu ust sinirda kirpsaydi
     * (20 L) ekran gercekte kaydedilenden farkli bir sayi gosterirdi.
     */
    fun addWater(amountMl: Int) {
        if (savingWater) return
        savingWater = true
        viewModelScope.launch {
            when (val result = healthRepository.addWater(LocalDate.now(), amountMl)) {
                is ApiResult.Success -> {
                    todayWaterMl = result.data
                    refreshTodayBucket()
                }

                is ApiResult.Failure -> error = result.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
            savingWater = false
        }
    }

    /** Yanlislikla eklenen suyu geri almanin yolu. */
    fun resetWater() {
        if (savingWater) return
        savingWater = true
        viewModelScope.launch {
            when (val result = healthRepository.setWater(LocalDate.now(), 0)) {
                is ApiResult.Success -> {
                    todayWaterMl = result.data
                    refreshTodayBucket()
                }

                is ApiResult.Failure -> error = result.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
            savingWater = false
        }
    }

    /**
     * Su/uyku degisince yalnizca BUGUNUN kovasi guncelleniyor.
     *
     * Butun donemi yeniden cekmek dogru sonucu verirdi ama her "+200 ml"
     * dokunusunda 6 aylik sorgu atmak demekti. Degisen tek sey bugun.
     *
     * ★ HAFTA/AY GORUNUMUNDE UYKU ORTALAMASI KUCUK BIR HATA TASIYOR ★
     * Bugunun degeri kovadaki diger gecelerle yeniden ortalanmiyor; bugunun
     * ham degeri yaziliyor. Bir sonraki tam yenilemede duzeliyor. Dogru
     * ortalamayi burada hesaplamak, kovadaki diger gecelerin listesini bellekte
     * tutmayi gerektirirdi — gorunur olmayan bir hata icin fazla makine.
     */
    private fun refreshTodayBucket() {
        val todayBucket = bucketStart(LocalDate.now(), period)
        buckets = buckets.map {
            if (it.start == todayBucket) {
                it.copy(waterMl = todayWaterMl, sleepMinutes = todaySleepMinutes)
            } else {
                it
            }
        }
    }

    /**
     * Kisisel rekorlari antrenman gecmisinden hesaplar.
     *
     * ★ `ProgressStats.personalRecords` KULLANILAMADI ★
     * O fonksiyon tam `WorkoutRecord` istiyor — set ve tekrar ayrintisiyla.
     * Sunucudan gelen `WorkoutSummaryDto` bunu tasimiyor; her antrenmanin
     * ayrintisini cekmek 200 istek demekti. Bu yuzden `bestSetReps` sunucuda
     * hesaplaniyor ve rekorlar burada ozetlerden turetiliyor.
     *
     * `ProgressStats.longestStreak` ise OLDUGU GIBI kullaniliyor: yalnizca gun
     * listesi istiyor ve o elimizde.
     *
     * Hatasi YUTULUYOR: rekorlar ekranin susu, gelmezse bolum gorunmuyor ve
     * geri kalan calismaya devam ediyor.
     */
    private suspend fun loadRecords() {
        val history = workoutRepository.history(limit = HISTORY_LIMIT)
        if (history !is ApiResult.Success) return

        val items = history.data.items
        if (items.isEmpty()) {
            records = null
            return
        }

        val zone = ZoneId.systemDefault()
        val activeDays = items
            .map { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate().toEpochDay() }

        records = PersonalRecords(
            bestSetReps = items.maxOf { it.bestSetReps },
            bestSessionReps = items.maxOf { it.totalReps },
            longestStreak = ProgressStats.longestStreak(activeDays),
            // Cok az tekrarli bir antrenman "hatasiz" cikabilir ve bu bir rekor
            // degil. `:core`'daki esik aynen kullaniliyor.
            bestFormRatio = items
                .filter { it.totalReps >= ProgressStats.MIN_REPS_FOR_FORM_RECORD }
                .maxOfOrNull {
                    (it.totalReps - it.repsWithErrors).toFloat() / it.totalReps
                },
        )
    }

    fun dismissError() {
        error = null
    }

    private fun buildBuckets(
        from: LocalDate,
        today: LocalDate,
        water: Map<LocalDate, Int>,
        sleep: Map<LocalDate, Int>,
    ): List<StatBucket> {
        val weight = profile?.weightKg
        val byBucket = days.groupBy { bucketStart(it.date, period) }
        val waterByBucket = water.entries.groupBy({ bucketStart(it.key, period) }, { it.value })
        val sleepByBucket = sleep.entries.groupBy({ bucketStart(it.key, period) }, { it.value })

        // ★ BOS KOVALAR DA CIZILIYOR ★
        // Yalnizca verisi olan gunleri gostermek, antrenman yapilmayan gunleri
        // grafikten SILERDI ve arka arkaya iki dolu cubuk "iki gun ust uste
        // calistim" gibi okunurdu. Bosluk da bilgidir.
        val starts = generateSequence(bucketStart(from, period)) { next(it) }
            .takeWhile { it <= today }
            .toList()
            .takeLast(period.buckets)

        return starts.map { start ->
            val group = byBucket[start].orEmpty()
            StatBucket(
                start = start,
                label = labelFor(start),
                reps = group.sumOf { it.reps },
                sets = group.sumOf { it.sets },
                workouts = group.sumOf { it.workouts },
                activeSeconds = group.fold(0f) { acc, d -> acc + d.activeSeconds },
                calories = weight?.let { kg ->
                    group.fold(0f) { acc, d -> acc + (d.calories(kg) ?: 0f) }
                },
                waterMl = waterByBucket[start]?.sum() ?: 0,
                // Toplam DEGIL ortalama — gerekcesi StatBucket.sleepMinutes'ta.
                sleepMinutes = sleepByBucket[start]?.takeIf { it.isNotEmpty() }?.average()
                    ?.roundToInt(),
            )
        }
    }

    /**
     * Form hatasi trendi — donemin ilk yarisi ile son yarisinin karsilastirmasi.
     *
     * ★ NEDEN IKI YARI, GUNLUK EGRI DEGIL ★
     * Gunluk hata orani cok gurultulu: bir gun 8 tekrar yapip 2'sinde hata
     * yapmak %25 verir ve bu bir egilim degil, kucuk orneklem. Donemi ikiye
     * bolmek her tarafa daha fazla tekrar koyuyor ve okunabilir tek bir
     * karsilastirma uretiyor.
     *
     * `:core`'daki [com.bitirmeprojesi.trainerasistant.core.progress.ProgressStats.formTrend]
     * ayni isi gunluk noktalar halinde yapiyor ama `WorkoutRecord` istiyor —
     * bizde yalnizca sunucudan gelen gunluk toplamlar var, tekrar ayrintisi yok.
     */
    private fun buildFormTrend(): List<FormTrendItem> {
        if (days.isEmpty()) return emptyList()

        val sorted = days.sortedBy { it.date }
        val split = sorted.size / 2
        val earlier = sorted.take(split)
        val recent = sorted.drop(split)

        // Tek gunluk veri varsa "once/sonra" diye bir sey yok.
        if (earlier.isEmpty() || recent.isEmpty()) return emptyList()

        fun rate(part: List<DayStats>, error: String): Float {
            val reps = part.sumOf { it.reps }
            if (reps <= 0) return 0f
            return part.sumOf { it.formErrors[error] ?: 0 }.toFloat() / reps
        }

        val errors = sorted.flatMap { it.formErrors.keys }.toSet()
        return errors.map { error ->
            FormTrendItem(
                error = error,
                earlierRate = rate(earlier, error),
                recentRate = rate(recent, error),
                recentOccurrences = recent.sumOf { it.formErrors[error] ?: 0 },
            )
        }.sortedByDescending { it.recentRate }
    }

    private fun bucketStart(date: LocalDate, period: StatPeriod): LocalDate = when (period) {
        StatPeriod.DAY -> date
        StatPeriod.WEEK -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        StatPeriod.MONTH -> date.withDayOfMonth(1)
    }

    private fun next(start: LocalDate): LocalDate = when (period) {
        StatPeriod.DAY -> start.plusDays(1)
        StatPeriod.WEEK -> start.plusWeeks(1)
        StatPeriod.MONTH -> start.plusMonths(1)
    }

    private fun labelFor(start: LocalDate): String = when (period) {
        StatPeriod.DAY -> start.dayOfWeek
            .getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())

        // Haftanin etiketi ayin gunu: "12" = 12'sinde baslayan hafta.
        // Hafta numarasi (ISO) teknik olarak dogru ama kullanici "37. hafta"nin
        // ne zaman oldugunu bilmiyor.
        StatPeriod.WEEK -> start.dayOfMonth.toString()

        StatPeriod.MONTH -> start.month
            .getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())
    }

    private companion object {
        const val NETWORK_MESSAGE = "Bağlantı kurulamadı."
        const val SLEEP_DELETE_MESSAGE = "Uyku kaydı silinemedi."

        /** Sunucunun `page_size_max` degeri. Fazlasi sessizce kirpilir. */
        const val HISTORY_LIMIT = 200
    }
}

/** Saniyeyi "12 dk" / "1 sa 05 dk" bicimine cevirir. */
fun formatDuration(seconds: Float): String {
    val total = seconds.roundToInt()
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    return if (hours > 0) "$hours sa ${minutes.toString().padStart(2, '0')} dk"
    else "$minutes dk"
}
