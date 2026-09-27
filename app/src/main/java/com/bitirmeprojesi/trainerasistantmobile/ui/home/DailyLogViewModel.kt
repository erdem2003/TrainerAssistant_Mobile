package com.bitirmeprojesi.trainerasistantmobile.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.HealthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Bugün sekmesinin elle girilen günlük kayıtları — su ve uyku (ADR 0010, `health-service`).
 *
 * NEDEN `DashboardViewModel`'DE DEĞİL: kabuk ViewModel'i antrenman/plan verisini
 * tutuyor; su ve uyku ayrı bir servisten geliyor ve yalnız bu kart kullanıyor.
 *
 * ★ SUNUCUNUN DÖNDÜRDÜĞÜ TOPLAM YAZILIYOR ★ `water += amount` yazılsaydı ve sunucu
 * üst sınırda kırpsaydı ekran gerçekte kaydedilenden farklı bir sayı gösterirdi.
 */
@HiltViewModel
class DailyLogViewModel @Inject constructor(
    private val healthRepository: HealthRepository,
) : ViewModel() {

    var waterMl by mutableStateOf(0)
        private set

    /**
     * Dün geceki uyku. Sunucuda `log_date` UYANILAN gün (bkz. 002_sleep.sql), yani
     * "dün gece" = bugünün kaydı. `null` = henüz girilmedi.
     */
    var sleepMinutes by mutableStateOf<Int?>(null)
        private set

    /** Son 7 gecenin ortalaması (kayıtlı geceler); karşılaştırma bağlamı. */
    var sleepWeekAverage by mutableStateOf<Int?>(null)
        private set

    var saving by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val today = LocalDate.now()
            (healthRepository.water(today) as? ApiResult.Success)?.let { waterMl = it.data }
            val week = (healthRepository.sleepRange(today.minusDays(6), today) as? ApiResult.Success)?.data.orEmpty()
            sleepMinutes = week[today]
            sleepWeekAverage = week.values.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
        }
    }

    fun addWater(amountMl: Int, onDone: () -> Unit) {
        if (saving) return
        saving = true
        viewModelScope.launch {
            when (val r = healthRepository.addWater(LocalDate.now(), amountMl)) {
                is ApiResult.Success -> { waterMl = r.data; onDone() }
                is ApiResult.Failure -> error = r.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
            saving = false
        }
    }

    /** Yanlışlıkla eklenen suyu geri almanın yolu. */
    fun resetWater(onDone: () -> Unit) {
        if (saving) return
        saving = true
        viewModelScope.launch {
            when (val r = healthRepository.setWater(LocalDate.now(), 0)) {
                is ApiResult.Success -> { waterMl = r.data; onDone() }
                is ApiResult.Failure -> error = r.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
            saving = false
        }
    }

    fun setSleep(minutes: Int, onDone: () -> Unit) {
        if (saving) return
        saving = true
        viewModelScope.launch {
            when (val r = healthRepository.setSleep(LocalDate.now(), minutes)) {
                is ApiResult.Success -> { sleepMinutes = r.data; onDone() }
                is ApiResult.Failure -> error = r.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
            saving = false
        }
    }

    fun dismissError() {
        error = null
    }

    private companion object {
        const val NETWORK_MESSAGE = "Bağlantı kurulamadı."
    }
}
