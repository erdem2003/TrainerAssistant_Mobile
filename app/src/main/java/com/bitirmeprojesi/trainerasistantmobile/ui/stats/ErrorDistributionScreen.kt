package com.bitirmeprojesi.trainerasistantmobile.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.formErrorLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.formErrorTip
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.FeatureRepository
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimChip
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimEmptyState
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTopBarBack
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.roundToInt

private const val RANGE_DAYS = 30L

/** Çip sırası ve kısa adları — Figma 43:430. */
private val EXERCISE_CHIPS = listOf(
    WorkoutRecord.PUSH_UP to "Şınav",
    WorkoutRecord.SQUAT to "Squat",
    WorkoutRecord.LUNGE to "Lunge",
    WorkoutRecord.GLUTE_BRIDGE to "Glute bridge",
    WorkoutRecord.SIT_UP to "Mekik",
    WorkoutRecord.BENCH_PRESS to "Bench",
    WorkoutRecord.DEADLIFT to "Deadlift",
)

@HiltViewModel
class ErrorDistributionViewModel @Inject constructor(
    private val repository: FeatureRepository,
) : ViewModel() {

    var exercise by mutableStateOf(WorkoutRecord.PUSH_UP)
        private set
    var totalReps by mutableStateOf(0)
        private set
    var repsWithErrors by mutableStateOf(0)
        private set
    var errors by mutableStateOf<List<Pair<String, Int>>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    var failed by mutableStateOf(false)
        private set

    init {
        load()
    }

    fun select(id: String) {
        if (id == exercise) return
        exercise = id
        load()
    }

    fun load() {
        loading = true
        failed = false
        val requested = exercise
        viewModelScope.launch {
            val to = LocalDate.now()
            val result = repository.errorDistribution(to.minusDays(RANGE_DAYS - 1), to, requested)
            if (requested != exercise) return@launch
            when (result) {
                is ApiResult.Success -> {
                    totalReps = result.data.totalReps
                    repsWithErrors = result.data.repsWithErrors
                    errors = result.data.errors.sortedByDescending { it.occurrences }.map { it.errorName to it.occurrences }
                }
                else -> failed = true
            }
            loading = false
        }
    }
}

/** Ekran durumu — galeri Figma örnek verisiyle doldurur. */
data class ErrorDistributionUi(
    val exercise: String,
    val totalReps: Int = 0,
    val repsWithErrors: Int = 0,
    /** Hata adı (`FormError`) → tekrar sayısı, çoktan aza. */
    val errors: List<Pair<String, Int>> = emptyList(),
    val loading: Boolean = false,
    val failed: Boolean = false,
)

/**
 * Hata dağılımı — Figma `İlerleme / Hata dağılımı` (43:410).
 *
 * Figma'daki "Hatalı bir tekrarı izle" düğmesi yok: tekrar klibi yalnız oturum sırasında
 * bellekte duruyor (ADR 0009), geçmişten izlenemez. Hata başına uyku ilişkisi rozeti de
 * yok: o karşılaştırma hata bazında hesaplanmıyor.
 */
@Composable
fun ErrorDistributionScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ErrorDistributionViewModel = hiltViewModel(),
) {
    ErrorDistributionContent(
        ui = ErrorDistributionUi(
            exercise = viewModel.exercise,
            totalReps = viewModel.totalReps,
            repsWithErrors = viewModel.repsWithErrors,
            errors = viewModel.errors,
            loading = viewModel.loading,
            failed = viewModel.failed,
        ),
        onSelect = viewModel::select,
        onRetry = viewModel::load,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun ErrorDistributionContent(
    ui: ErrorDistributionUi,
    onSelect: (String) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = HacimTheme.colors
    Column(modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()) {
        HacimTopBarBack("Hata dağılımı", onBack)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.sm, bottom = HacimSpacing.x3xl),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
        ) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
                EXERCISE_CHIPS.forEach { (id, label) -> HacimChip(label, selected = id == ui.exercise, onClick = { onSelect(id) }) }
            }
            when {
                ui.loading -> {
                    HacimSkeleton(Modifier.fillMaxWidth().height(20.dp))
                    HacimSkeleton(Modifier.fillMaxWidth().height(300.dp), HacimRadius.x2xl)
                }
                ui.failed -> HacimEmptyState(
                    R.drawable.ill3d_cloud_off, "Hata dağılımı yüklenemedi.",
                    "Bağlantını kontrol edip tekrar dene.", actionLabel = "Tekrar dene", onAction = onRetry,
                )
                ui.totalReps == 0 -> HacimEmptyState(
                    R.drawable.ill3d_dumbbell, "Son 30 günde bu egzersiz yok.",
                    "Bu egzersizle antrenman yaptıkça en sık hataların burada sıralanır.",
                )
                ui.errors.isEmpty() -> HacimEmptyState(
                    R.drawable.ill3d_medal, "Son 30 günde hatasız.",
                    "${ui.totalReps} tekrarın hiçbirinde form hatası yakalanmadı.",
                )
                else -> {
                    val pct = (ui.repsWithErrors * 100f / ui.totalReps).roundToInt()
                    Text(
                        "Son $RANGE_DAYS gün · ${ui.totalReps} tekrar · ${ui.repsWithErrors} hatalı (%$pct)",
                        style = HacimType.bodyM, color = c.textSecondary,
                    )
                    val max = ui.errors.first().second.coerceAtLeast(1)
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.x2xl)).background(c.bgSurface).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
                    ) {
                        ui.errors.forEach { (name, count) ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth()) {
                                    Text(formErrorLabel(name), style = HacimType.bodyMStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
                                    Text("$count tekrar", style = HacimType.caption, color = c.textSecondary)
                                }
                                Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(c.borderDefault)) {
                                    Box(Modifier.fillMaxWidth(count.toFloat() / max).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(c.bgReward))
                                }
                                Text(formErrorTip(ui.exercise, name), style = HacimType.caption, color = c.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}


/** Hatanın tek cümlelik düzeltme ipucu — egzersize göre (derinlik şınavda ve squatta farklı). */
