package com.bitirmeprojesi.trainerasistantmobile.ui.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.DayStats
import com.bitirmeprojesi.trainerasistantmobile.data.repository.StatsRepository
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.formErrorLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.formErrorTip
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimStatTile
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimStatTone
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.hacimCard
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt

/** Son 7 günün özeti ve bir önceki 7 günle karşılaştırması. */
data class WeeklyReport(
    val reps: Int,
    val previousReps: Int,
    val cleanPct: Int?,
    val previousCleanPct: Int?,
    val activeDays: Int,
    val bestDay: LocalDate?,
    val bestDayReps: Int,
    /** En sık form hatası (enum adı) ve kaç tekrarda görüldüğü. */
    val topError: Pair<String, Int>?,
    /** En sık hatanın görüldüğü egzersiz — ipucu metni egzersize göre değişiyor. */
    val topErrorExercise: String?,
) {
    companion object {
        /**
         * `days` en az son 14 günü kapsamalı. Sunucu yalnız verisi olan günleri
         * döndürüyor; boş gün = 0.
         */
        fun from(days: List<DayStats>, today: LocalDate): WeeklyReport {
            val week = days.filter { it.date in today.minusDays(6)..today }
            val prev = days.filter { it.date in today.minusDays(13)..today.minusDays(7) }
            fun clean(list: List<DayStats>): Int? {
                val reps = list.sumOf { it.reps }
                return if (reps == 0) null else ((reps - list.sumOf { it.repsWithErrors }) * 100f / reps).roundToInt()
            }
            val errors = mutableMapOf<String, Int>()
            week.forEach { d -> d.formErrors.forEach { (k, v) -> errors[k] = (errors[k] ?: 0) + v } }
            val top = errors.maxByOrNull { it.value }?.toPair()
            val best = week.filter { it.reps > 0 }.maxByOrNull { it.reps }
            val topExercise = top?.let { _ ->
                week.flatMap { it.byExercise }.groupBy { it.exerciseId }
                    .maxByOrNull { (_, v) -> v.sumOf { it.repsWithErrors } }?.key
            }
            return WeeklyReport(
                reps = week.sumOf { it.reps },
                previousReps = prev.sumOf { it.reps },
                cleanPct = clean(week),
                previousCleanPct = clean(prev),
                activeDays = week.count { it.reps > 0 },
                bestDay = best?.date,
                bestDayReps = best?.reps ?: 0,
                topError = top,
                topErrorExercise = topExercise,
            )
        }
    }
}

@HiltViewModel
class WeeklyReportViewModel @Inject constructor(
    private val stats: StatsRepository,
) : ViewModel() {
    var report by mutableStateOf<WeeklyReport?>(null)
        private set

    fun load() {
        viewModelScope.launch {
            val today = LocalDate.now()
            val result = stats.daily(today.minusDays(13), today)
            if (result is ApiResult.Success) report = WeeklyReport.from(result.data, today)
        }
    }
}

/**
 * Haftalık özet kartı (İlerleme). Karşılaştırmasız sayı yok (design-system §7):
 * her sayı geçen 7 günle yan yana.
 */
@Composable
fun WeeklyReportCard(modifier: Modifier = Modifier, viewModel: WeeklyReportViewModel = hiltViewModel()) {
    LaunchedEffect(Unit) { viewModel.load() }
    val r = viewModel.report ?: return
    val c = HacimTheme.colors
    Column(
        modifier.fillMaxWidth().hacimCard(HacimRadius.xl, c.bgSurface).padding(HacimSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            Icon(HacimIcons.Calendar, null, Modifier.size(22.dp), tint = c.iconBrand)
            Text("Haftalık özet", style = HacimType.h3, color = c.textPrimary, modifier = Modifier.weight(1f))
            Text("son 7 gün", style = HacimType.caption, color = c.textSecondary)
        }
        if (r.reps == 0) {
            Text(
                if (r.previousReps > 0) "Bu hafta henüz antrenman yok. Geçen hafta ${r.previousReps} tekrar yapmıştın."
                else "Bu hafta henüz antrenman yok. İlk antrenmanla özetin burada dolar.",
                style = HacimType.bodyM, color = c.textSecondary,
            )
            return@Column
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HacimStatTile("${r.reps}", "tekrar", repsDelta(r), Modifier.weight(1f), tone = HacimStatTone.Brand)
            HacimStatTile(r.cleanPct?.let { "%$it" } ?: "—", "temiz", cleanDelta(r), Modifier.weight(1f), tone = HacimStatTone.BrandSubtle)
            HacimStatTile("${r.activeDays}/7", "aktif gün", r.bestDay?.let { "en iyi ${dayName(it)}" } ?: "—", Modifier.weight(1f))
        }
        r.topError?.let { (name, count) ->
            Text("En sık hatan: ${formErrorLabel(name)} ($count tekrar)", style = HacimType.bodyMStrong, color = c.textPrimary)
            Text(formErrorTip(r.topErrorExercise.orEmpty(), name), style = HacimType.bodyM, color = c.textSecondary)
        } ?: Text("Bu hafta hiç form hatası yok. Harika!", style = HacimType.bodyMStrong, color = c.textSuccess)
    }
}

private fun repsDelta(r: WeeklyReport): String = when {
    r.previousReps == 0 -> "geçen hafta yok"
    else -> {
        val pct = ((r.reps - r.previousReps) * 100f / r.previousReps).roundToInt()
        if (pct >= 0) "+%$pct geçen haftaya göre" else "−%${-pct} geçen haftaya göre"
    }
}

private fun cleanDelta(r: WeeklyReport): String {
    val now = r.cleanPct ?: return "—"
    val prev = r.previousCleanPct ?: return "ilk ölçüm"
    val d = now - prev
    return if (d >= 0) "+$d puan" else "−${-d} puan"
}

private fun dayName(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EEEE", Locale("tr")))
