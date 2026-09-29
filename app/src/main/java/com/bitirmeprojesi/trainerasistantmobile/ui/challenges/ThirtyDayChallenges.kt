package com.bitirmeprojesi.trainerasistantmobile.ui.challenges

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.PlanApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ActiveChallengeDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ChallengeCatalogDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ChallengeDayDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ChallengeJoinRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ChallengesDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.safeApiCall
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBadge
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonSize
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimEmptyState
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTone
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTopBarBack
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
 * 30 günlük meydan okumalar ("30 günde 100 şınav"). Sunucu yalnız başlangıç
 * gününü saklıyor; her günün hedefi ve yapılan tekrar kayıtlardan geliyor.
 */
@HiltViewModel
class ThirtyDayViewModel @Inject constructor(
    private val api: PlanApi,
    private val gson: Gson,
) : ViewModel() {

    var data by mutableStateOf<ChallengesDto?>(null)
        private set
    var loading by mutableStateOf(true)
        private set
    var failed by mutableStateOf(false)
        private set
    var busy by mutableStateOf<String?>(null)
        private set

    fun refresh() {
        viewModelScope.launch {
            val result = safeApiCall(gson) { api.challenges(LocalDate.now().toString(), offsetMinutes()) }
            if (result is ApiResult.Success) data = result.data
            failed = result !is ApiResult.Success && data == null
            loading = false
        }
    }

    fun join(id: String) = mutate(id) {
        (safeApiCall(gson) { api.joinChallenge(id, ChallengeJoinRequest(LocalDate.now().toString(), offsetMinutes())) }
            as? ApiResult.Success)?.let { data = it.data }
    }

    fun leave(id: String) = mutate(id) {
        if (safeApiCall(gson) { api.leaveChallenge(id) } is ApiResult.Success) {
            data = data?.let { d -> d.copy(active = d.active.filterNot { it.id == id }) }
        }
    }

    private fun mutate(id: String, block: suspend () -> Unit) {
        if (busy != null) return
        busy = id
        viewModelScope.launch {
            block()
            busy = null
        }
    }

    private fun offsetMinutes(): Int = ZoneId.systemDefault().rules.getOffset(Instant.now()).totalSeconds / 60
}

fun challengeTitle(id: String): String = when (id) {
    "pushup_100" -> "30 günde 100 şınav"
    "squat_30" -> "30 gün squat: 100 tekrara"
    "situp_30" -> "30 gün mekik: 80 tekrara"
    else -> "30 günlük meydan okuma"
}

private fun exerciseNoun(id: String): String = when (id) {
    "push_up" -> "şınav"
    "squat" -> "squat"
    "sit_up" -> "mekik"
    else -> "tekrar"
}

private fun ActiveChallengeDto.today(): ChallengeDayDto? = days.getOrNull(dayIndex - 1)

@Composable
fun ThirtyDayChallengesScreen(
    onBack: () -> Unit,
    onStartWorkout: (exerciseId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ThirtyDayViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { viewModel.refresh() }
    val c = HacimTheme.colors
    Column(modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()) {
        HacimTopBarBack("30 günlük meydan okuma", onBack)
        val data = viewModel.data
        Column(
            Modifier.verticalScroll(rememberScrollState())
                .padding(start = HacimSpacing.screen, end = HacimSpacing.screen, bottom = HacimSpacing.x2xl),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
        ) {
            when {
                data == null && viewModel.failed -> HacimEmptyState(
                    R.drawable.ill3d_cloud_off, "Meydan okumalar yüklenemedi.", "Bağlantını kontrol edip tekrar dene.",
                    actionLabel = "Tekrar dene", onAction = viewModel::refresh,
                )
                data == null -> repeat(3) { Box(Modifier.fillMaxWidth().height(120.dp).hacimCard(HacimRadius.xl, c.bgSurface)) }
                else -> {
                    Text(
                        "Her gün hedef biraz artar, her 7. gün dinlenme. Tekrarlar antrenmanlarından sayılır.",
                        style = HacimType.bodyM, color = c.textSecondary,
                    )
                    data.catalog.forEach { item ->
                        ChallengeCard(
                            item, data.active.firstOrNull { it.id == item.id }, viewModel.busy == item.id,
                            onJoin = { viewModel.join(item.id) }, onLeave = { viewModel.leave(item.id) },
                            onStart = { onStartWorkout(item.exerciseId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChallengeCard(
    item: ChallengeCatalogDto,
    active: ActiveChallengeDto?,
    busy: Boolean,
    onJoin: () -> Unit,
    onLeave: () -> Unit,
    onStart: () -> Unit,
) {
    val c = HacimTheme.colors
    Column(
        Modifier.fillMaxWidth().hacimCard(HacimRadius.xl, c.bgSurface).padding(HacimSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            Icon(HacimIcons.Calendar, null, Modifier.size(22.dp), tint = c.iconBrand)
            Text(challengeTitle(item.id), style = HacimType.h3, color = c.textPrimary, modifier = Modifier.weight(1f))
            when {
                active?.finished == true -> HacimBadge("Bitti", HacimTone.Success)
                active != null -> HacimBadge("Gün ${active.dayIndex}/${item.days}", HacimTone.Brand)
            }
        }
        if (active == null) {
            Text(
                "${item.startTarget} ${exerciseNoun(item.exerciseId)} ile başla, ${item.days}. gün ${item.finalTarget}.",
                style = HacimType.bodyM, color = c.textSecondary,
            )
            HacimButton("Katıl", onJoin, Modifier.fillMaxWidth(), style = HacimButtonStyle.Secondary, size = HacimButtonSize.M, loading = busy)
            return@Column
        }
        DayGrid(active.days)
        Text(
            "${active.completedDays}/${active.workDays} gün tamam",
            style = HacimType.caption, color = c.textSecondary,
        )
        val today = active.today()
        if (active.finished) {
            Text("Meydan okuma bitti. İstersen baştan başla.", style = HacimType.bodyM, color = c.textSecondary)
            HacimButton("Yeniden başla", onJoin, Modifier.fillMaxWidth(), size = HacimButtonSize.M, loading = busy)
        } else if (today != null) {
            Text(
                when (today.status) {
                    "REST" -> "Bugün dinlenme günü."
                    "DONE" -> "Bugünkü hedef tamam: ${today.done}/${today.target} ${exerciseNoun(item.exerciseId)}."
                    else -> "Bugün: ${today.target} ${exerciseNoun(item.exerciseId)} · ${today.done} yapıldı"
                },
                style = HacimType.bodyMStrong, color = c.textPrimary,
            )
            if (today.status == "TODAY") {
                HacimButton("Başla", onStart, Modifier.fillMaxWidth(), size = HacimButtonSize.M, icon = HacimIcons.ArrowRight)
            }
        }
        HacimButton("Bırak", onLeave, Modifier.fillMaxWidth(), style = HacimButtonStyle.Ghost, size = HacimButtonSize.M, enabled = !busy)
    }
}

/** 30 gün, 6 sütun × 5 satır. Renk: tamam = marka, kaçırılan = mercan, dinlenme = soluk. */
@Composable
private fun DayGrid(days: List<ChallengeDayDto>) {
    val c = HacimTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        days.chunked(6).forEachIndexed { row, chunk ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                chunk.forEachIndexed { col, day ->
                    val (bg, fg) = when (day.status) {
                        "DONE" -> c.bgBrand to c.textOnBrand
                        "MISSED" -> c.bgRewardSubtle to c.textReward
                        "REST" -> c.bgSurfaceMuted to c.textDisabled
                        else -> c.bgBrandSubtle to c.textBrand
                    }
                    Box(
                        Modifier.weight(1f).aspectRatio(1.4f).clip(RoundedCornerShape(HacimRadius.sm)).background(bg)
                            .then(if (day.status == "TODAY") Modifier.border(2.dp, c.borderBrand, RoundedCornerShape(HacimRadius.sm)) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (day.status == "REST") "—" else "${day.target}",
                            style = HacimType.label, color = fg,
                        )
                    }
                }
            }
        }
    }
}

/** Bugün ekranı: süren meydan okumaların kısa özeti. Yoksa hiç görünmez. */
@Composable
fun ActiveChallengesStrip(onOpen: () -> Unit, modifier: Modifier = Modifier, viewModel: ThirtyDayViewModel = hiltViewModel()) {
    LaunchedEffect(Unit) { viewModel.refresh() }
    val active = viewModel.data?.active?.filterNot { it.finished }.orEmpty()
    if (active.isEmpty()) return
    val c = HacimTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
        active.forEach { challenge ->
            val today = challenge.today()
            Row(
                Modifier.fillMaxWidth().hacimCard(HacimRadius.xl, c.bgSurface).clickable(onClick = onOpen).padding(HacimSpacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs)) {
                    Text(challengeTitle(challenge.id), style = HacimType.bodyMStrong, color = c.textPrimary)
                    Text(
                        when (today?.status) {
                            "REST" -> "Gün ${challenge.dayIndex} · dinlenme"
                            "DONE" -> "Gün ${challenge.dayIndex} · bugünkü hedef tamam"
                            null -> "Gün ${challenge.dayIndex}"
                            else -> "Gün ${challenge.dayIndex} · bugün ${today.target} (${today.done} yapıldı)"
                        },
                        style = HacimType.caption, color = c.textSecondary,
                    )
                    if (today != null && today.target > 0) Progress(today.done.toFloat() / today.target, if (today.status == "DONE") c.bgReward else c.bgBrand)
                }
                Icon(HacimIcons.ChevronRight, null, Modifier.size(20.dp), tint = c.iconSecondary)
            }
        }
    }
}

@Composable
private fun Progress(fraction: Float, color: Color) {
    val c = HacimTheme.colors
    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(c.bgSurfaceMuted)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(color))
    }
}
