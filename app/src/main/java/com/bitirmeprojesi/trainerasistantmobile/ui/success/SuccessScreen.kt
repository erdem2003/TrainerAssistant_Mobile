package com.bitirmeprojesi.trainerasistantmobile.ui.success

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistant.core.progress.ProgressStats
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.WorkoutRepository
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSystemBars
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/**
 * Seri bilgisi — kutlamanin sus kismi. Gecmis gelmezse `null` kalir ve ekran
 * yalnizca tekrar sayisini gosterir; bekletilmez.
 */
data class SuccessStreak(val current: Int, val best: Int)

@HiltViewModel
class SuccessViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
) : ViewModel() {
    var streak by mutableStateOf<SuccessStreak?>(null)
        private set

    init {
        viewModelScope.launch {
            val history = workoutRepository.history(limit = HISTORY_LIMIT)
            if (history !is ApiResult.Success) return@launch
            val zone = ZoneId.systemDefault()
            val active = history.data.items.map { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate().toEpochDay() }
            // Bugun ve Ilerleme sekmeleriyle AYNI hesap (`:core`).
            streak = SuccessStreak(
                current = ProgressStats.currentStreak(activeDays = active, today = LocalDate.now().toEpochDay()),
                best = ProgressStats.longestStreak(active),
            )
        }
    }

    private companion object {
        const val HISTORY_LIMIT = 200
    }
}

/**
 * Gunun programi tamamlandiginda gosterilen kutlama — Figma `Sonrasi / Basari` (40:392).
 *
 * Rota yalnizca `totalReps` tasiyor (`success/{totalReps}`). Figma'daki "Yeni
 * rozet" hapi rozet sunucuda hesaplandigi icin burada BILINMIYOR; onun yerine
 * gercekten bilinen seri gosteriliyor — seri rekor kirdiysa "Yeni rekor".
 */
@Composable
fun SuccessScreen(
    totalReps: Int,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SuccessViewModel = hiltViewModel(),
) {
    SuccessContent(totalReps, viewModel.streak, onContinue, modifier)
}

@Composable
fun SuccessContent(totalReps: Int, streak: SuccessStreak?, onContinue: () -> Unit, modifier: Modifier = Modifier) {
    val c = HacimTheme.colors
    HacimSystemBars(lightBars = false)
    Column(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF4A5CFF), Color(0xFF1A26B8))))
            .systemBarsPadding()
            .padding(horizontal = HacimSpacing.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
    ) {
        Spacer(Modifier.height(30.dp))
        Image(painterResource(R.drawable.ill3d_medal), null, Modifier.size(256.dp))
        Text(stringResource(R.string.success_reps, totalReps), style = HacimType.displayL, color = c.textOnBrand, textAlign = TextAlign.Center)
        Text(
            buildString {
                append(stringResource(R.string.success_plan_done))
                if (streak != null && streak.current > 0) {
                    append(' ')
                    append(stringResource(R.string.success_streak, streak.current, streak.best))
                }
            },
            style = HacimType.bodyL, color = c.textOnBrand, textAlign = TextAlign.Center,
        )
        if (streak != null && streak.current >= 2 && streak.current >= streak.best) {
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.15f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(HacimIcons.Flame, null, Modifier.size(24.dp), tint = c.textOnBrand)
                Text(stringResource(R.string.success_record, streak.current), style = HacimType.bodyMStrong, color = c.textOnBrand)
            }
        }
        Spacer(Modifier.weight(1f))
        HacimButton(stringResource(R.string.success_home), onContinue, Modifier.fillMaxWidth().padding(bottom = HacimSpacing.lg), style = HacimButtonStyle.Secondary)
    }
}
