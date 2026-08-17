package com.bitirmeprojesi.trainerasistantmobile.ui.onboarding

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistant.core.health.FitnessGoal
import com.bitirmeprojesi.trainerasistant.core.health.Sex
import com.bitirmeprojesi.trainerasistant.core.health.UnitConversion
import com.bitirmeprojesi.trainerasistant.core.health.UnitSystem
import com.bitirmeprojesi.trainerasistant.core.health.UserProfile
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Onboarding akisinin TEK ViewModel'i — dort ekran onu paylasiyor.
 *
 * NEDEN EKRAN BASINA AYRI DEGIL:
 * Adimlar arasi deger tasimak gerekiyor ve bunu gezinme argumaniyla yapmak
 * (kilo → boy → yas ekranlarina tek tek gecirmek) her yeni adimda imzalari
 * buyuturdu. Akis TEK BIR BIRIM: kullanici ya tamamlar ya birakir.
 *
 * SUNUCUYA TEK `PUT` ATILIYOR, adim basina degil. Adim basina yazsaydik yarim
 * kalmis profiller olusur ve dort ayri hata durumu ele alinmasi gerekirdi.
 *
 * DEGERLER HER ZAMAN METRIK TUTULUYOR. Kullanici lb/inch secerse yalnizca
 * GOSTERIM donusuyor; `weightKg` ve `heightCm` alanlari degismiyor. Boylece
 * kullanici birim degistirip geri dondugunde sayi kaymiyor.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val repository: UserRepository,
) : ViewModel() {

    // --- Tasarimdaki varsayilanlar (Figma Step1: 70, Step2: 170) ---
    var weightKg by mutableStateOf(DEFAULT_WEIGHT_KG)
        private set
    var heightCm by mutableStateOf(DEFAULT_HEIGHT_CM)
        private set
    var age by mutableStateOf(DEFAULT_AGE)
        private set
    var sex by mutableStateOf(Sex.UNSPECIFIED)
        private set
    var unitSystem by mutableStateOf(UnitSystem.METRIC)
        private set

    /** `null` = henuz secilmedi. Son adimda secim zorunlu. */
    var goal by mutableStateOf<FitnessGoal?>(null)
        private set

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var completed by mutableStateOf(false)
        private set

    // --- Gosterim degerleri -------------------------------------------------
    // Cetvel tam sayi ile calisiyor; donusum ve yuvarlama BURADA yapiliyor ki
    // ekranlar birim mantigi tasimasin.

    /** Cetvelde gosterilecek kilo — secili birime gore. */
    val displayedWeight: Int
        get() = when (unitSystem) {
            UnitSystem.METRIC -> weightKg
            UnitSystem.IMPERIAL -> UnitConversion.kgToLb(weightKg.toFloat()).roundToInt()
        }

    val displayedHeight: Int
        get() = when (unitSystem) {
            UnitSystem.METRIC -> heightCm
            UnitSystem.IMPERIAL -> UnitConversion.cmToInch(heightCm.toFloat()).roundToInt()
        }

    val weightRange: IntRange
        get() = when (unitSystem) {
            // Sunucudaki CHECK kisiti ile ayni: 20-350 kg.
            UnitSystem.METRIC -> 20..350
            UnitSystem.IMPERIAL -> 44..771
        }

    val heightRange: IntRange
        get() = when (unitSystem) {
            // Sunucudaki CHECK kisiti ile ayni: 80-260 cm.
            UnitSystem.METRIC -> 80..260
            UnitSystem.IMPERIAL -> 31..102
        }

    val weightUnitLabel: String
        get() = if (unitSystem == UnitSystem.METRIC) "kg" else "lb"

    val heightUnitLabel: String
        get() = if (unitSystem == UnitSystem.METRIC) "cm" else "inch"

    // --- Olaylar ------------------------------------------------------------

    fun onWeightChange(displayed: Int) {
        weightKg = when (unitSystem) {
            UnitSystem.METRIC -> displayed
            UnitSystem.IMPERIAL -> UnitConversion.lbToKg(displayed.toFloat()).roundToInt()
        }
    }

    fun onHeightChange(displayed: Int) {
        heightCm = when (unitSystem) {
            UnitSystem.METRIC -> displayed
            UnitSystem.IMPERIAL -> UnitConversion.inchToCm(displayed.toFloat()).roundToInt()
        }
    }

    fun onUnitSystemChange(system: UnitSystem) {
        // Saklanan metrik degere DOKUNULMUYOR — yalnizca gosterim degisiyor.
        unitSystem = system
    }

    fun onAgeChange(value: Int) { age = value }
    fun onSexChange(value: Sex) { sex = value }
    fun onGoalChange(value: FitnessGoal) { goal = value }

    /**
     * Akisin son adimi: profili yaz.
     *
     * `onboardingCompleted = true` gonderiliyor; sunucu zaman damgasini kendi
     * koyuyor. Bundan sonra acilista GET yapan istemci `onboardingCompletedAt`
     * dolu gorup dogrudan Feed'e gidiyor.
     */
    fun finish() {
        if (loading) return
        loading = true
        error = null

        viewModelScope.launch {
            val profile = UserProfile(
                sex = sex,
                age = age,
                weightKg = weightKg.toFloat(),
                heightCm = heightCm.toFloat(),
                goal = goal,
                unitSystem = unitSystem,
            )

            when (val result = repository.saveProfile(profile, onboardingCompleted = true)) {
                is ApiResult.Success -> completed = true
                is ApiResult.NetworkError ->
                    error = "Sunucuya ulaşılamıyor. İnternet bağlantını kontrol et."
                is ApiResult.Failure -> error = result.message
            }
            loading = false
        }
    }

    private companion object {
        const val DEFAULT_WEIGHT_KG = 70
        const val DEFAULT_HEIGHT_CM = 170

        /**
         * Yas varsayilani.
         *
         * 25: hedef kitlenin ortasinda ve cetvelin ortasindan baslamak, kullanicinin
         * iki yone de kisa mesafe suruklemesini sagliyor. Sifirdan baslamak,
         * herkesin uzun bir surukleme yapmasi demekti.
         */
        const val DEFAULT_AGE = 25
    }
}
