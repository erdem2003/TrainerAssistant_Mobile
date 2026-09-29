package com.bitirmeprojesi.trainerasistantmobile.ui.quests

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.PlanApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.QuestClaimRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.QuestDayDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.QuestDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.safeApiCall
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBadge
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonSize
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTone
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.hacimCard
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/**
 * Günlük görevler + seviye. Görevler sunucuda kullanıcı + tarihten türetiliyor,
 * ilerleme o günün antrenmanlarından; burası yalnız gösterir ve ödülü toplar.
 */
@HiltViewModel
class DailyQuestsViewModel @Inject constructor(
    private val api: PlanApi,
    private val gson: Gson,
) : ViewModel() {

    var day by mutableStateOf<QuestDayDto?>(null)
        private set
    var claiming by mutableStateOf<String?>(null)
        private set
    /** Son toplanan ödül — kısa kutlama satırı. */
    var justEarned by mutableStateOf<Int?>(null)
        private set

    fun refresh() {
        viewModelScope.launch {
            val result = safeApiCall(gson) { api.quests(LocalDate.now().toString(), offsetMinutes()) }
            if (result is ApiResult.Success) day = result.data
        }
    }

    fun claim(quest: QuestDto) {
        val current = day ?: return
        if (claiming != null) return
        claiming = quest.id
        viewModelScope.launch {
            val result = safeApiCall(gson) {
                api.claimQuest(QuestClaimRequest(current.date, quest.id, offsetMinutes()))
            }
            if (result is ApiResult.Success) {
                justEarned = result.data.xp - current.xp
                day = result.data
            }
            claiming = null
        }
    }

    private fun offsetMinutes(): Int = ZoneId.systemDefault().rules.getOffset(Instant.now()).totalSeconds / 60
}

@Composable
fun DailyQuestsCard(modifier: Modifier = Modifier, viewModel: DailyQuestsViewModel = hiltViewModel()) {
    LaunchedEffect(Unit) { viewModel.refresh() }
    val day = viewModel.day ?: return
    val c = HacimTheme.colors
    Column(
        modifier.fillMaxWidth().hacimCard(HacimRadius.xl, c.bgSurface).padding(HacimSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            Icon(HacimIcons.Flame, null, Modifier.size(22.dp), tint = c.iconBrand)
            Text("Günlük görevler", style = HacimType.h3, color = c.textPrimary, modifier = Modifier.weight(1f))
            HacimBadge("Seviye ${day.level}", HacimTone.Brand)
        }
        LevelBar(day)
        day.quests.forEach { quest ->
            QuestRow(quest, claiming = viewModel.claiming == quest.id, onClaim = { viewModel.claim(quest) })
        }
        viewModel.justEarned?.takeIf { it > 0 }?.let {
            Text("+$it XP kazandın", style = HacimType.bodyMStrong, color = c.textReward)
        }
    }
}

@Composable
private fun LevelBar(day: QuestDayDto) {
    val c = HacimTheme.colors
    val span = (day.nextLevelXp - day.levelStartXp).coerceAtLeast(1)
    val into = (day.xp - day.levelStartXp).coerceIn(0, span)
    Column(verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs)) {
        ProgressBar(into.toFloat() / span, c.bgBrand)
        // Karşılaştırmasız sayı yok (design-system §7): sonraki seviyeye kalan.
        Text(
            "${day.xp} XP · seviye ${day.level + 1} için ${day.nextLevelXp - day.xp} XP",
            style = HacimType.caption, color = c.textSecondary,
        )
    }
}

@Composable
private fun QuestRow(quest: QuestDto, claiming: Boolean, onClaim: () -> Unit) {
    val c = HacimTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs)) {
            Text(questTitle(quest), style = HacimType.bodyMStrong, color = c.textPrimary)
            ProgressBar(quest.progress.toFloat() / quest.target.coerceAtLeast(1), if (quest.completed) c.bgReward else c.bgBrand)
            Text(progressLabel(quest), style = HacimType.caption, color = c.textSecondary)
        }
        when {
            quest.claimed -> HacimBadge("Toplandı", HacimTone.Success)
            quest.completed -> HacimButton(
                "+${quest.xp} XP", onClaim, style = HacimButtonStyle.Reward, size = HacimButtonSize.M, loading = claiming,
            )
            else -> HacimBadge("+${quest.xp} XP", HacimTone.Neutral)
        }
    }
}

@Composable
private fun ProgressBar(fraction: Float, color: androidx.compose.ui.graphics.Color) {
    val c = HacimTheme.colors
    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(c.bgSurfaceMuted)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(color))
    }
}

private fun exerciseName(id: String?): String = when (id) {
    "push_up" -> "Şınav"
    "squat" -> "Squat"
    "sit_up" -> "Mekik"
    else -> "Egzersiz"
}

private fun questTitle(q: QuestDto): String = when (q.kind) {
    "REPS" -> "Bugün ${q.target} tekrar yap"
    "CLEAN_REPS" -> "${q.target} temiz tekrar yap"
    "SETS" -> "${q.target} set tamamla"
    "EXERCISE_REPS" -> "${exerciseName(q.exerciseId)} ile ${q.target} tekrar"
    "ACTIVE_SECONDS" -> "${q.target / 60} dakika aktif antrenman"
    else -> "Görev"
}

private fun progressLabel(q: QuestDto): String =
    if (q.kind == "ACTIVE_SECONDS") "${q.progress / 60} / ${q.target / 60} dk"
    else "${q.progress} / ${q.target}"
