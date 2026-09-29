package com.bitirmeprojesi.trainerasistantmobile.ui.rewards

import android.app.Activity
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.RewardType
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Rewards
import com.bitirmeprojesi.trainerasistantmobile.data.repository.RewardsRepository
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBanner
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBannerType
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonSize
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.hacimCard
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * Nabız+ (ödüllü video, ödeme yok): 24 saat reklamsız + seri dondurma hakkı.
 *
 * Ödülü sunucu verir (AdMob SSV); ekran yalnız videoyu başlatır ve sonucu okur.
 */
@HiltViewModel
class RewardsViewModel @Inject constructor(
    private val repository: RewardsRepository,
) : ViewModel() {

    val state = repository.state

    var watching by mutableStateOf<RewardType?>(null)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch { repository.refresh() }
    }

    fun watch(activity: Activity, type: RewardType, then: suspend () -> Unit = {}) {
        if (watching != null) return
        watching = type
        message = null
        viewModelScope.launch {
            val ok = repository.watchFor(activity, type)
            message = when {
                ok && type == RewardType.PLUS -> "Nabız+ açıldı: 24 saat reklamsız."
                ok -> "Seri dondurma hakkı eklendi."
                else -> "Video şu an hazır değil ya da yarıda kaldı. Birazdan tekrar dene."
            }
            if (ok) then()
            watching = null
        }
    }

    /** Dünü korur. Hak yoksa önce video izletir, hak gelince kullanır. */
    fun protect(activity: Activity, day: LocalDate) {
        if (state.value.streakFreezes > 0) {
            viewModelScope.launch { useFreeze(day) }
        } else {
            watch(activity, RewardType.FREEZE) { useFreeze(day) }
        }
    }

    private suspend fun useFreeze(day: LocalDate) {
        message = when (val result = repository.useFreeze(day)) {
            is ApiResult.Success -> "Serin korundu."
            is ApiResult.Failure -> result.message
            is ApiResult.NetworkError -> "Bağlantı kurulamadı."
        }
    }

    fun dismissMessage() {
        message = null
    }
}

/** Nabız+ kartı — açıkken kalan süre, kapalıyken "Video izle, 24 saat reklamsız". */
@Composable
fun NabizPlusCard(modifier: Modifier = Modifier, viewModel: RewardsViewModel = hiltViewModel()) {
    val c = HacimTheme.colors
    val activity = LocalContext.current as? Activity
    val rewards by viewModel.state.collectAsState()
    Column(
        modifier.fillMaxWidth().hacimCard(HacimRadius.xl, c.bgSurface).padding(HacimSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            Icon(HacimIcons.Flame, null, Modifier.size(22.dp), tint = c.iconBrand)
            Text("Nabız+", style = HacimType.h3, color = c.textPrimary, modifier = Modifier.weight(1f))
            if (rewards.plusActive) Text(remaining(rewards), style = HacimType.bodyMStrong, color = c.textBrand)
        }
        Text(
            if (rewards.plusActive) "Reklamlar kapalı. Süre bitince yeni bir videoyla uzatabilirsin."
            else "Kısa bir video izle, 24 saat reklamsız kullan. Ödeme yok.",
            style = HacimType.bodyM, color = c.textSecondary,
        )
        Text(
            "Seri dondurma hakkı: ${rewards.streakFreezes}/${rewards.maxStreakFreezes}",
            style = HacimType.caption, color = c.textSecondary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            HacimButton(
                if (rewards.plusActive) "Video izle, +24 saat" else "Video izle, 24 saat reklamsız",
                { activity?.let { viewModel.watch(it, RewardType.PLUS) } },
                Modifier.weight(1f), style = HacimButtonStyle.Reward, size = HacimButtonSize.M,
                icon = HacimIcons.Play, loading = viewModel.watching == RewardType.PLUS,
            )
        }
        if (rewards.streakFreezes < rewards.maxStreakFreezes) {
            HacimButton(
                "Video izle, seri dondurma hakkı kazan",
                { activity?.let { viewModel.watch(it, RewardType.FREEZE) } },
                Modifier.fillMaxWidth(), style = HacimButtonStyle.Ghost, size = HacimButtonSize.M,
                loading = viewModel.watching == RewardType.FREEZE,
            )
        }
        viewModel.message?.let { Text(it, style = HacimType.caption, color = c.textBrand) }
    }
}

/**
 * Seri dün kırıldıysa (dün antrenman yok, önceki gün var) "Seriyi koru" bandı.
 * `activeDays` antrenman yapılan yerel günler; korunan günler ödül durumundan eklenir.
 */
@Composable
fun StreakProtectBanner(activeDays: Set<LocalDate>, modifier: Modifier = Modifier, viewModel: RewardsViewModel = hiltViewModel()) {
    val activity = LocalContext.current as? Activity
    val rewards by viewModel.state.collectAsState()
    val today = LocalDate.now()
    val yesterday = today.minusDays(1)
    val counted = activeDays + rewards.freezeDays
    val broken = yesterday !in counted && yesterday.minusDays(1) in counted
    LaunchedEffect(Unit) { viewModel.dismissMessage() }
    if (!broken) return
    HacimBanner(
        HacimBannerType.Info,
        "Serin dün kırıldı",
        if (rewards.streakFreezes > 0) "Dondurma hakkınla dünü koruyabilirsin (${rewards.streakFreezes} hak)."
        else "Kısa bir video izle, dünü koru; serin devam etsin.",
        modifier,
        actionLabel = if (rewards.streakFreezes > 0) "Seriyi koru" else "Video izle, koru",
        onAction = { activity?.let { viewModel.protect(it, yesterday) } },
    )
}

/** Seri hesabına eklenecek korunan günler — ekranlar `ProgressStats`'a aktif günlerle birlikte verir. */
fun Rewards.frozenEpochDays(): List<Long> = freezeDays.map { it.toEpochDay() }

private fun remaining(rewards: Rewards): String {
    val ms = (rewards.plusUntilEpochMs ?: return "") - System.currentTimeMillis()
    if (ms <= 0) return ""
    val hours = ms / 3_600_000
    val minutes = (ms % 3_600_000) / 60_000
    return if (hours > 0) "$hours sa $minutes dk" else "$minutes dk"
}
