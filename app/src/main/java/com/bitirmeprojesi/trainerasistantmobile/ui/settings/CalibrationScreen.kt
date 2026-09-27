package com.bitirmeprojesi.trainerasistantmobile.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.CalibrationDto
import com.bitirmeprojesi.trainerasistantmobile.data.repository.FeatureRepository
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBadge
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBanner
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBannerType
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonSize
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimListGroup
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTone
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTopBarBack
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class CalibrationViewModel @Inject constructor(
    private val repository: FeatureRepository,
) : ViewModel() {

    var profiles by mutableStateOf<List<CalibrationDto>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun load() {
        loading = true
        error = null
        viewModelScope.launch {
            when (val result = repository.calibrations()) {
                is ApiResult.Success -> profiles = result.data
                is ApiResult.NetworkError -> error = "Sunucuya ulaşılamıyor. İnternet bağlantını kontrol et."
                is ApiResult.Failure -> error = "Kalibrasyon bilgisi alınamadı."
            }
            loading = false
        }
    }
}

private val EXERCISES = listOf(WorkoutRecord.PUSH_UP, WorkoutRecord.SQUAT, WorkoutRecord.SIT_UP, WorkoutRecord.BENCH_PRESS, WorkoutRecord.DEADLIFT)

/**
 * Kalibrasyon — Figma `Ayarlar / Kalibrasyon` (50:600).
 *
 * Ölçümün kendisi her oturumun ilk 3 temiz tekrarında oluyor (`CalibrationCollector`);
 * "Başlat/Yenile" o egzersizin oturumunu açar — ikinci bir ölçüm akışı yok.
 */
@Composable
fun CalibrationScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onStartWorkout: (exerciseId: String) -> Unit = {},
    viewModel: CalibrationViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { viewModel.load() }
    CalibrationContent(viewModel.profiles, viewModel.loading, viewModel.error, onBack, onStartWorkout, viewModel::load, modifier)
}

@Composable
internal fun CalibrationContent(
    profiles: List<CalibrationDto>,
    loading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onStart: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = HacimTheme.colors
    val byId = profiles.associateBy { it.exerciseId }
    Column(modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()) {
        HacimTopBarBack("Kalibrasyon", onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = HacimSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
        ) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.xl)).background(c.bgBrandSubtle).padding(HacimSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(HacimIcons.Target, null, Modifier.size(22.dp), tint = c.iconBrand)
                Text("Eşikler mutlak değil, senin hareket aralığına göre. 3 temiz tekrarla kalibre edilir.", style = HacimType.bodyM, color = c.textBrand)
            }
            if (error != null && profiles.isEmpty()) {
                HacimBanner(HacimBannerType.Error, "Kalibrasyon alınamadı", error, actionLabel = "Tekrar dene", onAction = onRetry)
            }
            if (loading && profiles.isEmpty()) {
                HacimSkeleton(Modifier.fillMaxWidth().height(380.dp), HacimRadius.xl)
            } else {
                HacimListGroup {
                    EXERCISES.forEach { id -> CalibrationRow(id, byId[id], onStart) }
                }
            }
        }
    }
}

@Composable
private fun CalibrationRow(exerciseId: String, profile: CalibrationDto?, onStart: (String) -> Unit) {
    val c = HacimTheme.colors
    Row(
        Modifier.fillMaxWidth().background(c.bgSurface).padding(HacimSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(exerciseLabel(exerciseId), style = HacimType.bodyMStrong, color = c.textPrimary)
            val sub = profile?.let {
                "Kalibre · " + Instant.ofEpochMilli(it.calibratedAt).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM", Locale("tr")))
            } ?: "Hiç kalibre edilmedi"
            Text(sub, style = HacimType.caption, color = c.textSecondary)
        }
        if (profile != null) HacimBadge("Hazır", HacimTone.Success) else HacimBadge("Varsayılan", HacimTone.Warning)
        HacimButton(if (profile != null) "Yenile" else "Başlat", { onStart(exerciseId) }, size = HacimButtonSize.M, style = HacimButtonStyle.Secondary)
    }
}
