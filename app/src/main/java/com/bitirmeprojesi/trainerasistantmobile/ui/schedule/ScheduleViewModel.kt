package com.bitirmeprojesi.trainerasistantmobile.ui.schedule

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanDay
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanDayMark
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanItem
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

/**
 * Schedule sekmesinin durumu.
 *
 * NEDEN [com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.DashboardViewModel]'E
 * EKLENMEDI: kabuk ViewModel'i BUGUNE dair veriyi tutuyor ve bes sekme onu
 * paylasiyor. Schedule ise gezinilebilir bir SECILI GUN kavramina sahip; bunu
 * ortak ViewModel'e koymak, kullanici Schedule'da dune bakip Anasayfa'ya
 * dondugunde anasayfanin da dunu gostermesi demekti.
 */
@HiltViewModel
class ScheduleViewModel @Inject constructor(
    private val planRepository: PlanRepository,
) : ViewModel() {

    var selected by mutableStateOf(LocalDate.now())
        private set

    /** Seçili günün programı. `null` ise henüz yüklenmedi. */
    var day by mutableStateOf<PlanDay?>(null)
        private set

    /** Görünen 14 günün işaretleri. Programı olmayan gün haritada YOKTUR. */
    var marks by mutableStateOf<Map<LocalDate, PlanDayMark>>(emptyMap())
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var savingPlan by mutableStateOf(false)
        private set

    /**
     * Serit her zaman PAZARTESI ile basliyor.
     *
     * Haftanin ortasindan baslayan bir serit, gun basliklarini (Pzt/Sal/...)
     * sabit tutamazdi; her gecişte basliklar kayardi ve kullanici hangi
     * sutunun hangi gun oldugunu her seferinde yeniden okumak zorunda kalirdi.
     */
    val windowStart: LocalDate
        get() = selected.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    val windowEnd: LocalDate get() = windowStart.plusDays(WINDOW_DAYS - 1L)

    init {
        loadDay()
        loadMarks()
    }

    fun select(date: LocalDate) {
        if (date == selected) return
        val previousWindow = windowStart
        selected = date
        day = null
        loadDay()
        // Isaretler yalnizca serit KAYDIYSA yeniden cekiliyor; ayni serit
        // icinde gun degistirmek zaten yuklu veriyi degistirmiyor.
        if (windowStart != previousWindow) loadMarks()
    }

    /** Bir hafta ileri/geri. Serit de birlikte kayiyor. */
    fun shiftWeeks(weeks: Long) = select(selected.plusWeeks(weeks))

    /** Antrenman kaydedildikten sonra ilerleme degismis olur. */
    fun refresh() {
        loadDay()
        loadMarks()
    }

    /**
     * SEÇİLİ günün programını yazar. Bugün sekmesinin `DashboardViewModel.savePlan`'i
     * her zaman bugüne yazıyor; Program'da ileri bir gün seçiliyken onu kullanmak
     * kalemi yanlış güne koyardı. Yanıt güncel günü taşıyor, şerit işaretleri ayrıca
     * yenileniyor (gün yeni plan kazanmış ya da kaybetmiş olabilir).
     */
    fun savePlan(items: List<PlanItem>, onSaved: () -> Unit = {}) {
        if (savingPlan) return
        savingPlan = true
        val target = selected
        viewModelScope.launch {
            when (val result = planRepository.save(target, items)) {
                is ApiResult.Success -> {
                    if (target == selected) day = result.data
                    loadMarks()
                    onSaved()
                }

                is ApiResult.Failure -> error = result.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
            savingPlan = false
        }
    }

    private fun loadDay() {
        val target = selected
        viewModelScope.launch {
            when (val result = planRepository.day(target)) {
                is ApiResult.Success ->
                    // Yanit gecikip kullanici baska gune gectiyse ATILIYOR:
                    // yoksa eski gunun programi yeni gunun altinda gorunurdu.
                    if (target == selected) day = result.data

                is ApiResult.Failure -> {
                    if (target == selected) day = PlanDay.empty(target)
                    error = result.message
                }

                is ApiResult.NetworkError -> {
                    if (target == selected) day = PlanDay.empty(target)
                    error = NETWORK_MESSAGE
                }
            }
        }
    }

    private fun loadMarks() {
        val from = windowStart
        val to = windowEnd
        viewModelScope.launch {
            when (val result = planRepository.marks(from, to)) {
                is ApiResult.Success -> if (from == windowStart) marks = result.data
                is ApiResult.Failure -> error = result.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
        }
    }

    fun dismissError() {
        error = null
    }

    private companion object {
        /** Iki hafta — referans tasarimdaki serit uzunlugu. */
        const val WINDOW_DAYS = 14
        const val NETWORK_MESSAGE = "Bağlantı kurulamadı."
    }
}
