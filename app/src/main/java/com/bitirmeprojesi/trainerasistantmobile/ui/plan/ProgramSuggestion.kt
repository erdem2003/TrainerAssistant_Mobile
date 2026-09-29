package com.bitirmeprojesi.trainerasistantmobile.ui.plan

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.PlanApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ApplySuggestionRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PlanSuggestionDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.safeApiCall
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBanner
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBannerType
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Uyarlanabilir program: sunucu son 7 günün sonucundan hedef önerir
 * (`workout-service/app/adaptive.py`), burada TEK öneri bant olarak gösterilir.
 * Otomatik uygulanmaz; "Şimdi değil" o öneriyi 7 gün gizler.
 */
@HiltViewModel
class ProgramSuggestionViewModel @Inject constructor(
    private val api: PlanApi,
    private val gson: Gson,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    var suggestion by mutableStateOf<PlanSuggestionDto?>(null)
        private set
    var applying by mutableStateOf(false)
        private set

    private val prefs get() = context.getSharedPreferences("program_suggestion", Context.MODE_PRIVATE)

    fun load() {
        viewModelScope.launch {
            val result = safeApiCall(gson) { api.suggestions(LocalDate.now().toString(), offsetMinutes()) }
            suggestion = (result as? ApiResult.Success)?.data?.items?.firstOrNull { !dismissed(it) }
        }
    }

    fun apply(onApplied: () -> Unit) {
        val s = suggestion ?: return
        if (applying) return
        applying = true
        viewModelScope.launch {
            val result = safeApiCall(gson) {
                api.applySuggestion(ApplySuggestionRequest(LocalDate.now().toString(), s.exerciseId, s.suggestedTarget))
            }
            if (result is ApiResult.Success) {
                suggestion = null
                onApplied()
            }
            applying = false
        }
    }

    fun dismiss() {
        val s = suggestion ?: return
        prefs.edit().putString(key(s), LocalDate.now().plusDays(7).toString()).apply()
        suggestion = null
    }

    private fun key(s: PlanSuggestionDto) = "${s.exerciseId}_${s.direction}"

    private fun dismissed(s: PlanSuggestionDto): Boolean =
        prefs.getString(key(s), null)?.let { LocalDate.parse(it).isAfter(LocalDate.now()) } == true

    private fun offsetMinutes(): Int = ZoneId.systemDefault().rules.getOffset(Instant.now()).totalSeconds / 60
}

private fun exerciseName(id: String): String = when (id) {
    "push_up" -> "Şınav"
    "squat" -> "Squat"
    "sit_up" -> "Mekik"
    "bench_press" -> "Bench press"
    "deadlift" -> "Deadlift"
    "lunge" -> "Lunge"
    "glute_bridge" -> "Glute bridge"
    else -> id
}

private fun body(s: PlanSuggestionDto): String {
    val hits = (s.hitRate * s.plannedDays).roundToInt()
    val clean = s.cleanRatio?.let { (it * 100).roundToInt() }
    return when (s.reason) {
        "CONSISTENT" -> "Son 7 günde hedefini ${s.plannedDays} günün $hits'inde tutturdun" +
            (clean?.let { ", formun %$it temiz" } ?: "") + ". Hedefi ${s.currentTarget} → ${s.suggestedTarget} yapalım mı?"
        "FORM" -> "Temiz oranın %${clean ?: 0}. Hedefi ${s.currentTarget} → ${s.suggestedTarget}'e çekip forma odaklanalım mı?"
        else -> "Hedefi ${s.plannedDays} günün yalnız $hits'inde tutturabildin. ${s.currentTarget} → ${s.suggestedTarget}'e düşürelim mi?"
    }
}

/** Bugün ekranı bandı. Öneri yoksa hiç görünmez. */
@Composable
fun ProgramSuggestionBanner(
    onApplied: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProgramSuggestionViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { viewModel.load() }
    val s = viewModel.suggestion ?: return
    HacimBanner(
        HacimBannerType.Info,
        "${exerciseName(s.exerciseId)} · " + if (s.direction == "UP") "hedefi yükselt" else "hedefi ayarla",
        body(s),
        modifier,
        actionLabel = if (viewModel.applying) "Uygulanıyor…" else "Uygula",
        onAction = { viewModel.apply(onApplied) },
        onClose = viewModel::dismiss,
    )
}
