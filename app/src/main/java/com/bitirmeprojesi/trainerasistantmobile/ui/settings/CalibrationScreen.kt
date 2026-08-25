package com.bitirmeprojesi.trainerasistantmobile.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.remember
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
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.CalibrationDto
import com.bitirmeprojesi.trainerasistantmobile.data.repository.FeatureRepository
import com.bitirmeprojesi.trainerasistantmobile.ui.components.BackButton
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

// Nabiz redesign (Figma node 76:56, "Nabız · 27 — Kalibrasyon") ile birebir.
private val BG = NabizColors.Background
private val CARD = NabizColors.Card
private val ACC = NabizColors.Accent

private val EXERCISE_LABELS = mapOf(
    "push_up" to "Şınav",
    "sit_up" to "Mekik",
    "squat" to "Squat",
)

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
                is ApiResult.NetworkError ->
                    error = "Sunucuya ulaşılamıyor. İnternet bağlantını kontrol et."
                is ApiResult.Failure -> error = "Kalibrasyon bilgisi alınamadı."
            }
            loading = false
        }
    }
}

/**
 * D1 — kalibrasyonun SONUCUNU gösterir, YENİ bir ölçüm akışı DEĞİL.
 *
 * Ölçümün kendisi zaten her antrenman oturumunun ilk 3 tekrarında oluyor
 * (`SessionHud` → `CalibrationPanel`, `:core` `CalibrationCollector`). Bu
 * ekran o sonuçların sunucuya yazılmış hâlini gözden geçiriyor — aynı akışı
 * ikinci kez kurmak, kullanıcıya iki farklı yerde aynı şeyi yaptırırdı.
 */
@Composable
fun CalibrationScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalibrationViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { viewModel.load() }

    Box(modifier = modifier.fillMaxSize().background(BG)) {
        when {
            viewModel.loading && viewModel.profiles.isEmpty() -> CircularProgressIndicator(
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

            viewModel.profiles.isEmpty() -> Column(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Henüz kalibrasyon yok",
                    color = NabizColors.OnDark,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Bir egzersize başladığında ilk 3 tekrar otomatik ölçülür.",
                    color = NabizColors.Muted,
                    fontFamily = NabizBody,
                    fontSize = 13.sp,
                )
            }

            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 78.dp, bottom = 32.dp),
            ) {
                item {
                    Text(
                        "Kalibrasyon Geçmişi",
                        color = NabizColors.OnDark,
                        fontFamily = NabizDisplay,
                        fontWeight = FontWeight.Black,
                        fontSize = 28.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Oturumlarda otomatik ölçülen kişisel eşiklerin.",
                        color = NabizColors.Muted,
                        fontFamily = NabizBody,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(24.dp))
                }

                items(viewModel.profiles) { profile ->
                    CalibrationCard(profile)
                    Spacer(Modifier.height(16.dp))
                }
            }
        }

        BackButton(onClick = onBack, modifier = Modifier.padding(22.dp))
    }
}

@Composable
private fun CalibrationCard(profile: CalibrationDto) {
    val formatter = remember(profile.calibratedAt) {
        DateTimeFormatter.ofPattern("d MMMM, HH:mm")
    }
    val dateLabel = remember(profile.calibratedAt) {
        Instant.ofEpochMilli(profile.calibratedAt)
            .atZone(ZoneId.systemDefault())
            .format(formatter)
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CARD)
            .padding(20.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                EXERCISE_LABELS[profile.exerciseId] ?: profile.exerciseId,
                color = NabizColors.OnDark,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            "Son ölçüm: $dateLabel",
            color = NabizColors.MutedMore,
            fontFamily = NabizBody,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(18.dp))
        profile.measuredValues.entries.sortedBy { it.key }.forEach { (key, value) ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    key.replace('_', ' '),
                    color = NabizColors.Muted,
                    fontFamily = NabizBody,
                    fontSize = 12.sp,
                )
                Text(
                    "%.1f".format(value),
                    color = ACC,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "Örnek sayısı",
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontSize = 12.sp,
            )
            Text(
                "${profile.sampleCount} tekrar",
                color = ACC,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
            )
        }
    }
}
