package com.bitirmeprojesi.trainerasistantmobile.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ErrorCountDto
import com.bitirmeprojesi.trainerasistantmobile.data.repository.FeatureRepository
import com.bitirmeprojesi.trainerasistantmobile.ui.components.BackButton
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

// Nabiz redesign (Figma node 76:2, "Nabız · 25 — Hata Dağılımı") ile birebir.
private val BG = NabizColors.Background
private val CARD = NabizColors.Card
private val ACC = NabizColors.Accent
private val TRACK = Color.White.copy(alpha = 0.12f)
private val ERR = NabizColors.Error

private const val RANGE_DAYS = 30L

@HiltViewModel
class ErrorDistributionViewModel @Inject constructor(
    private val repository: FeatureRepository,
) : ViewModel() {

    var totalReps by mutableStateOf(0)
        private set
    var errors by mutableStateOf<List<ErrorCountDto>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private var loaded = false

    fun load() {
        if (loaded || loading) return
        loading = true
        error = null

        viewModelScope.launch {
            val to = LocalDate.now()
            val from = to.minusDays(RANGE_DAYS - 1)
            when (val result = repository.errorDistribution(from, to)) {
                is ApiResult.Success -> {
                    totalReps = result.data.totalReps
                    errors = result.data.errors.sortedByDescending { it.occurrences }
                    loaded = true
                }
                is ApiResult.NetworkError ->
                    error = "Sunucuya ulaşılamıyor. İnternet bağlantını kontrol et."
                is ApiResult.Failure -> error = "Hata dağılımı alınamadı."
            }
            loading = false
        }
    }
}

private fun errorLabelRes(name: String): Int? = when (name) {
    "HIP_SAG" -> R.string.set_error_hip_sag_short
    "HIP_PIKE" -> R.string.set_error_hip_pike_short
    "INSUFFICIENT_DEPTH" -> R.string.set_error_depth_short
    "PARTIAL_LOCKOUT" -> R.string.set_error_lockout_short
    "TOO_FAST" -> R.string.set_error_too_fast_short
    "INSUFFICIENT_FLEXION" -> R.string.set_error_flexion_short
    "INCOMPLETE_RETURN" -> R.string.set_error_return_short
    "FEET_LIFT" -> R.string.set_error_feet_lift_short
    "EXCESSIVE_FORWARD_LEAN" -> R.string.set_error_forward_lean_short
    "HEEL_LIFT" -> R.string.set_error_heel_lift_short
    "INCOMPLETE_EXTENSION" -> R.string.set_error_extension_short
    "NECK_PULL" -> R.string.set_error_neck_pull_short
    else -> null
}

@Composable
fun ErrorDistributionScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ErrorDistributionViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { viewModel.load() }

    Box(modifier = modifier.fillMaxSize().background(BG)) {
        when {
            viewModel.loading && viewModel.errors.isEmpty() -> CircularProgressIndicator(
                color = ACC,
                strokeWidth = 2.dp,
                modifier = Modifier.align(Alignment.Center).size(32.dp),
            )

            viewModel.error != null -> Text(
                text = viewModel.error.orEmpty(),
                color = NabizColors.OnDark,
                fontFamily = NabizBody,
                fontSize = 14.sp,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 22.dp),
            )

            viewModel.errors.isEmpty() -> Column(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResourceCompat(R.string.error_distribution_empty_title),
                    color = NabizColors.OnDark,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResourceCompat(R.string.error_distribution_empty_body),
                    color = NabizColors.Muted,
                    fontFamily = NabizBody,
                    fontSize = 13.sp,
                )
            }

            else -> ErrorDistributionContent(
                totalReps = viewModel.totalReps,
                errors = viewModel.errors,
            )
        }

        BackButton(onClick = onBack, modifier = Modifier.padding(22.dp))
    }
}

@Composable
private fun ErrorDistributionContent(totalReps: Int, errors: List<ErrorCountDto>) {
    val top = errors.first()
    val topLabel = errorLabelRes(top.errorName)?.let { stringResourceCompat(it) } ?: top.errorName
    val topPct = (top.occurrences.toFloat() / totalReps.coerceAtLeast(1) * 100).toInt()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 22.dp, end = 22.dp, top = 78.dp, bottom = 32.dp,
        ),
    ) {
        item {
            Text(
                text = stringResourceCompat(R.string.error_distribution_title),
                color = NabizColors.OnDark,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.Black,
                fontSize = 28.sp,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResourceCompat(R.string.error_distribution_subtitle, RANGE_DAYS.toInt(), totalReps),
                color = NabizColors.MutedMore,
                fontFamily = NabizBody,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(20.dp))

            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(CARD)
                    .padding(20.dp),
            ) {
                Text(
                    text = stringResourceCompat(R.string.error_distribution_top_label),
                    color = NabizColors.Muted,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = topLabel,
                    color = ERR,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResourceCompat(R.string.error_distribution_top_body, topPct),
                    color = NabizColors.MutedMore,
                    fontFamily = NabizBody,
                    fontSize = 12.sp,
                )
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = stringResourceCompat(R.string.error_distribution_breakdown),
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 1.5.sp,
            )
            Spacer(Modifier.height(12.dp))
        }

        items(errors) { row ->
            val label = errorLabelRes(row.errorName)?.let { stringResourceCompat(it) } ?: row.errorName
            val pct = row.occurrences.toFloat() / totalReps.coerceAtLeast(1)
            val isTop = row === top
            ErrorRow(label = label, pct = pct, highlight = isTop)
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun ErrorRow(label: String, pct: Float, highlight: Boolean) {
    Column {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                color = NabizColors.OnDark.copy(alpha = 0.9f),
                fontFamily = NabizBody,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
            )
            Text(
                text = "%${(pct * 100).toInt()}",
                color = if (highlight) ERR else NabizColors.OnDark,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(TRACK),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(pct.coerceIn(0.02f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(ERR),
            )
        }
    }
}

/** `stringResource` çağrısını `R.string` + vararg formatıyla sarmalayan kısa yardımcı. */
@Composable
private fun stringResourceCompat(id: Int, vararg args: Any): String =
    androidx.compose.ui.res.stringResource(id, *args)
