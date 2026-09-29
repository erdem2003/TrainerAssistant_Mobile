package com.bitirmeprojesi.trainerasistantmobile.ui.dashboard

import com.bitirmeprojesi.trainerasistantmobile.data.repository.RewardsRepository
import com.bitirmeprojesi.trainerasistantmobile.widget.WidgetState
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistant.core.health.UserProfile
import com.bitirmeprojesi.trainerasistant.core.progress.ProgressStats
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WorkoutSummaryDto
import com.bitirmeprojesi.trainerasistantmobile.data.repository.AuthRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanDay
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanItem
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.UserRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.WorkoutRepository
import com.bitirmeprojesi.trainerasistantmobile.reminder.ReminderCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** Haftanin bir gunu — grafigin tek sutunu. */
data class DayReps(
    val date: LocalDate,
    val reps: Int,
    val isToday: Boolean,
)

/** Istatistik sekmesinin turetilmis toplamlari. */
data class WorkoutTotals(
    val workouts: Int,
    val reps: Int,
    val sets: Int,
    val repsWithErrors: Int,
    val bestDay: DayReps?,
    /** Bugunden geriye kesintisiz antrenman yapilan gun sayisi. */
    val streakDays: Int,
    /** `exercise_id` → toplam tekrar. */
    val repsByExercise: Map<String, Int>,
) {
    /** Hesap `:core`'da — bkz. [ProgressStats.cleanRepRatio]. */
    val cleanRepRatio: Float
        get() = ProgressStats.cleanRepRatio(reps, repsWithErrors) ?: 0f

    companion object {
        val EMPTY = WorkoutTotals(0, 0, 0, 0, null, 0, emptyMap())
    }
}

/**
 * Sekmeli kabugun ORTAK verisi.
 *
 * NEDEN TEK ViewModel, EKRAN BASINA BIR TANE DEGIL:
 * Anasayfa, Takvim, Istatistik ve Ayarlar aynı iki kaynagi okuyor — antrenman
 * gecmisi ve profil. Her sekme kendi ViewModel'ini alsaydi sekme degistirmek
 * yeni bir ag cagrisi baslatirdi ve dort ekran ayni anda BIRBIRINDEN FARKLI
 * sayilar gosterebilirdi (biri yenilenmis, digeri bayat). Kabuk seviyesinde tek
 * ornek, tek dogruluk kaynagi demek.
 *
 * NEDEN TOPLAMLAR ISTEMCIDE HESAPLANIYOR:
 * `analytics-service` henuz yok (bkz. Digeradimlar.md). Gunluk toplamlar
 * `workout-service`'in liste ucundan gelen ozetlerden turetiliyor — `total_reps`
 * zaten sunucuda hesaplanmis halde geliyor, burada yalnizca GUNE gore gruplaniyor.
 *
 * Bu gecici bir cozum DEGIL, dogru siralama: analytics servisi kurulunca ayni
 * ekranlar onun hazir toplamlarini okuyacak; ekranlarin yapisi degismeyecek.
 * Simdiden servis kurmak, doldurulmayan bir iskelet uretirdi.
 *
 * SAYFALAMA SINIRI: son [HISTORY_LIMIT] antrenman cekiliyor — sunucunun
 * `page_size_max` degeriyle ayni. Takvim bir ay, grafik bir hafta gosteriyor;
 * ikisi icin de fazlasiyla yeterli. Istatistik "tum zamanlar" demiyor, tam da bu
 * yuzden: sayfalamayi dolasip butun gecmisi toplamak ana ekrani yavaslatirdi.
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val planRepository: PlanRepository,
    private val reminderCoordinator: ReminderCoordinator,
    private val rewardsRepository: RewardsRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    /** Seri dondurmayla korunan günler (Nabız+) — seri hesabında aktif sayılır. */
    var frozenDays by mutableStateOf<Set<LocalDate>>(emptySet())
        private set

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    /** Ham ozetler — takvim ve istatistik bunlardan turuyor. */
    var items by mutableStateOf<List<WorkoutSummaryDto>>(emptyList())
        private set

    /** Son yedi gunun tekrar toplamlari, en eskiden bugune. */
    var week by mutableStateOf<List<DayReps>>(emptyList())
        private set

    /** Gun → o gun yapilan toplam tekrar. Takvim isaretleri icin. */
    var repsByDate by mutableStateOf<Map<LocalDate, Int>>(emptyMap())
        private set

    var totals by mutableStateOf(WorkoutTotals.EMPTY)
        private set

    /** Ayarlar ekrani icin tam profil. `null` ise henuz gelmedi. */
    var profile by mutableStateOf<UserProfile?>(null)
        private set

    var email by mutableStateOf<String?>(null)
        private set

    val dailyGoalReps: Int get() = profile?.dailyGoalReps ?: DEFAULT_GOAL

    /** Bugun yapilan tekrar. Grafikteki son sutunla ayni sayi. */
    val todayReps: Int get() = repsByDate[LocalDate.now()] ?: 0

    /** `0f..1f` arasi kirpiliyor: hedefi asmak cubugu tasirmamali. */
    val goalProgress: Float
        get() = if (dailyGoalReps <= 0) 0f
        else (todayReps.toFloat() / dailyGoalReps).coerceIn(0f, 1f)

    val goalReached: Boolean get() = dailyGoalReps > 0 && todayReps >= dailyGoalReps

    /** En son antrenmanin gunu — "3 gun once" metni icin. `null` ise hic yok. */
    var lastWorkoutDate by mutableStateOf<LocalDate?>(null)
        private set

    var lastWorkoutReps by mutableStateOf(0)
        private set

    /**
     * Bugunun programi. `null` ise henuz yuklenmedi — BOS PROGRAMDAN FARKLI.
     *
     * Ayrimi korumak gerekiyor: yuklenmemis durumda "Program oluştur" gostermek,
     * kullanicinin var olan programini yokmus gibi gosterip uzerine yazmaya
     * davet etmek olurdu.
     */
    var todayPlan by mutableStateOf<PlanDay?>(null)
        private set

    /** Program kaydedilirken; duzenleyicinin dugmesini kilitlemek icin. */
    var savingPlan by mutableStateOf(false)
        private set

    /** A1 — Ayarlar'daki anahtarin durumu. Varsayilan acik. */
    var remindersEnabled by mutableStateOf(true)
        private set

    init {
        refresh()
        // Seri korunduğunda (ödüllü video) Bugün'deki seri hemen güncellensin.
        viewModelScope.launch {
            rewardsRepository.state.collect { rewards ->
                if (rewards.freezeDays != frozenDays) {
                    frozenDays = rewards.freezeDays
                    if (items.isNotEmpty()) applyHistory(items)
                }
            }
        }
        viewModelScope.launch {
            reminderCoordinator.isEnabled().let { remindersEnabled = it }
        }
    }

    /** A1 — Ayarlar'daki anahtar degistiginde cagrilir. */
    fun updateRemindersEnabled(enabled: Boolean) {
        remindersEnabled = enabled
        viewModelScope.launch {
            if (enabled) {
                todayPlan?.let { reminderCoordinator.enable(it) } ?: reminderCoordinator.enable(PlanDay.empty(LocalDate.now()))
            } else {
                reminderCoordinator.disable()
            }
        }
    }

    fun refresh() {
        if (loading) return
        loading = true
        error = null

        viewModelScope.launch {
            when (val result = userRepository.getProfile()) {
                is ApiResult.Success -> profile = result.data
                is ApiResult.Failure -> error = result.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }

            // E-posta yalnizca Ayarlar'da gorunuyor; basarisiz olursa ekranin
            // geri kalani calismaya devam etsin diye hatasi YUTULUYOR.
            (authRepository.me() as? ApiResult.Success)?.let { email = it.data.email }

            when (val history = workoutRepository.history(limit = HISTORY_LIMIT)) {
                is ApiResult.Success -> applyHistory(history.data.items)
                is ApiResult.Failure -> error = history.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }

            // Program EN SONDA: hatasi digerlerinin uzerine yazmasin. Program
            // olmamasi normal bir durum, gecmisin gelmemesi ise gercek bir hata.
            val today = LocalDate.now()
            val result = planRepository.day(today)

            // ★ KAYIT SURERKEN OKUNAN DEGER ATILIYOR ★
            // Yenileme ile kaydetme ayni ani paylasabilir: bu GET, `savePlan`'in
            // PUT'undan once sunucuya varmissa ESKI hedefi getirir ve yeni degerin
            // uzerine yazar — kullanici 30 kaydeder, ekran 20'ye geri doner.
            // Kaydin yaniti zaten guncel programi tasiyor, bu okumaya ihtiyac yok.
            if (!savingPlan) {
                todayPlan = when (result) {
                    is ApiResult.Success -> result.data
                    // Program yoksa sunucu bos liste donuyor, hata donmuyor. Buraya
                    // dusmek gercek bir sorun demek; ama ekranin geri kalani
                    // calissin diye bos programa duselim.
                    is ApiResult.Failure, is ApiResult.NetworkError -> PlanDay.empty(today)
                }
                // A1: uygulama her acildiginda hatirlatmalar guncel programa
                // gore yeniden kurulur. Basarisiz olursa sessizce yutulur —
                // bu arka plan bir kolayliktir, ekranin geri kalanini bloklamamali.
                todayPlan?.let { plan -> reminderCoordinator.reschedule(plan) }
            }

            // Ana ekran widget'ı bu önbellekten okuyor (kendi ağ çağrısı yok).
            if (error == null) WidgetState.save(appContext, todayReps, dailyGoalReps, totals.streakDays)

            loading = false
        }
    }

    /**
     * Bugunun programini yazar.
     *
     * Yanit ZATEN guncel `done_reps` degerlerini tasiyor (sunucu hesapliyor),
     * bu yuzden ayrica yeniden okumaya gerek yok.
     */
    fun savePlan(items: List<PlanItem>, onSaved: () -> Unit = {}) {
        if (savingPlan) return
        savingPlan = true

        viewModelScope.launch {
            val today = LocalDate.now()
            when (val result = planRepository.save(today, items)) {
                is ApiResult.Success -> {
                    todayPlan = result.data
                    reminderCoordinator.reschedule(result.data)
                    onSaved()
                }

                is ApiResult.Failure -> error = result.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
            savingPlan = false
        }
    }

    private fun applyHistory(summaries: List<WorkoutSummaryDto>) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        items = summaries

        val byDay = summaries.groupBy {
            Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate()
        }
        repsByDate = byDay.mapValues { (_, day) -> day.sumOf { it.totalReps } }

        // Bos gunler de sutun olarak duruyor: grafikte bosluk birakmak,
        // "o gun antrenman yok" bilgisini gostermekten daha kotu.
        week = (6 downTo 0).map { back ->
            val date = today.minusDays(back.toLong())
            DayReps(
                date = date,
                reps = repsByDate[date] ?: 0,
                isToday = date == today,
            )
        }

        summaries.maxByOrNull { it.startedAt }?.let { latest ->
            lastWorkoutDate = Instant.ofEpochMilli(latest.startedAt).atZone(zone).toLocalDate()
            lastWorkoutReps = latest.totalReps
        }

        val best = repsByDate.filterValues { it > 0 }.maxByOrNull { it.value }
        totals = WorkoutTotals(
            workouts = summaries.size,
            reps = summaries.sumOf { it.totalReps },
            sets = summaries.sumOf { it.totalSets },
            repsWithErrors = summaries.sumOf { it.repsWithErrors },
            bestDay = best?.let { DayReps(it.key, it.value, it.key == today) },
            // Seri hesabi `:core`'da: ayni sayi ileride sunucuda da uretilecek
            // ve "telefonda 12 gun, sunucuda 11" turu bir fark urune olan
            // guveni bitirir (ProgressStats dosya basi).
            streakDays = ProgressStats.currentStreak(
                activeDays = repsByDate.keys.map { it.toEpochDay() } + frozenDays.map { it.toEpochDay() },
                today = today.toEpochDay(),
            ),
            repsByExercise = summaries
                .groupBy { it.exerciseId }
                .mapValues { (_, list) -> list.sumOf { it.totalReps } },
        )
    }

    /**
     * Gunluk hedefi degistirir.
     *
     * TUM PROFIL GONDERILIYOR: `PUT /v1/users/me` kismi guncelleme kabul etmiyor
     * (service-contract). Elimizdeki profilin tek alani degistirilmis kopyasi
     * yaziliyor — yoksa diger alanlar `null`'lanirdi.
     *
     * Profil henuz gelmediyse HICBIR SEY YAZILMIYOR: eksik bir profili geri
     * yazmak, kullanicinin kilo/boy/hedef verisini silmek olurdu.
     */
    fun setDailyGoal(reps: Int) {
        val current = profile ?: run {
            error = PROFILE_MISSING_MESSAGE
            return
        }
        val clamped = reps.coerceIn(MIN_GOAL, MAX_GOAL)

        viewModelScope.launch {
            val updated = current.copy(dailyGoalReps = clamped)
            when (val saved = userRepository.saveProfile(updated, onboardingCompleted = true)) {
                is ApiResult.Success -> profile = saved.data
                is ApiResult.Failure -> error = saved.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            WidgetState.clear(appContext)
            onDone()
        }
    }

    fun dismissError() {
        error = null
    }

    private companion object {
        /** Sunucunun `page_size_max` degeri. Fazlasini istemek sessizce kirpilir. */
        const val HISTORY_LIMIT = 200
        const val DEFAULT_GOAL = 20

        /** `profiles_daily_goal_range` kisitiyla ayni (user-service 001_initial.sql). */
        const val MIN_GOAL = 1
        const val MAX_GOAL = 1000

        const val NETWORK_MESSAGE = "Bağlantı kurulamadı."
        const val PROFILE_MISSING_MESSAGE = "Profil yüklenmedi, hedef kaydedilemedi."
    }
}
