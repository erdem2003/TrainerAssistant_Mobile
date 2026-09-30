package com.bitirmeprojesi.trainerasistantmobile.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistant.core.progress.ProgressStats
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanItem
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.DashboardViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBadge
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBanner
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBannerType
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimEmptyState
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimStatTile
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimStatTone
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTone
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.hacimCard
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Bugün — Figma `06 — Bugün` (Normal · Yükleniyor · Boş · Hata).
 *
 * Sayılar uydurulmuyor: yalnızca `DashboardViewModel`'in gerçekten bildiği değerler.
 * Haftalık karşılaştırma verisi olmadığı için delta "son 7 gün" bağlamıyla yazılıyor
 * (design-system §7: karşılaştırma yoksa birim ve bağlam).
 */
data class HomeUi(
    val date: LocalDate,
    val greetingName: String?,
    val initials: String,
    val todayReps: Int,
    val goalReps: Int,
    val plan: List<PlanItem>?,
    val weekReps: Int,
    val streakDays: Int,
    val loading: Boolean,
    val error: String?,
    /** Önceki 7 günün toplamı; karşılaştırma bağlamı (design-system §7). */
    val previousWeekReps: Int? = null,
    val bestStreak: Int = 0,
    val waterMl: Int = 0,
    /** Dün gece uyku; `null` = girilmedi. */
    val sleepMinutes: Int? = null,
    /** Sunucuya ulaşılamadı ama eldeki veri gösteriliyor — Figma 30:375 bandı. */
    val offline: Boolean = false,
)

@Composable
fun HomeScreen(
    onStartWorkout: () -> Unit,
    onEditGoal: () -> Unit,
    onEditPlan: () -> Unit,
    viewModel: DashboardViewModel,
    modifier: Modifier = Modifier,
    onOpenProfile: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenTemplates: () -> Unit = {},
    onOpenChallenges: () -> Unit = {},
) {
    val name = viewModel.email?.substringBefore('@')?.replaceFirstChar { it.titlecase(Locale("tr")) }
    val log: DailyLogViewModel = hiltViewModel()
    var waterSheet by remember { mutableStateOf(false) }
    var sleepSheet by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    if (waterSheet) WaterSheet(
        currentMl = log.waterMl, saving = log.saving,
        onSave = { log.addWater(it) { waterSheet = false } },
        onReset = { log.resetWater { waterSheet = false } },
        onDismiss = { waterSheet = false },
    )
    if (sleepSheet) SleepSheet(
        currentMinutes = log.sleepMinutes, weekAverage = log.sleepWeekAverage, saving = log.saving,
        onSave = { log.setSleep(it) { sleepSheet = false } },
        onDismiss = { sleepSheet = false },
    )
    HomeContent(
        ui = HomeUi(
            date = LocalDate.now(),
            greetingName = name,
            initials = (name ?: "?").take(2),
            todayReps = viewModel.todayReps,
            goalReps = viewModel.dailyGoalReps,
            plan = viewModel.todayPlan?.items,
            weekReps = viewModel.week.sumOf { it.reps },
            streakDays = viewModel.totals.streakDays,
            loading = viewModel.loading && viewModel.todayPlan == null,
            error = viewModel.error.takeIf { viewModel.todayPlan == null },
            previousWeekReps = (7..13).sumOf { viewModel.repsByDate[today.minusDays(it.toLong())] ?: 0 },
            bestStreak = ProgressStats.longestStreak(viewModel.repsByDate.filterValues { it > 0 }.keys.map { it.toEpochDay() }),
            waterMl = log.waterMl,
            sleepMinutes = log.sleepMinutes,
            offline = viewModel.error != null && viewModel.todayPlan != null,
        ),
        onStartWorkout = onStartWorkout, onEditGoal = onEditGoal, onEditPlan = onEditPlan,
        onOpenProfile = onOpenProfile, onOpenNotifications = onOpenNotifications, onOpenTemplates = onOpenTemplates,
        onOpenWater = { waterSheet = true }, onOpenSleep = { sleepSheet = true },
        modifier = modifier,
        topBanner = {
            com.bitirmeprojesi.trainerasistantmobile.ui.rewards.StreakProtectBanner(
                activeDays = viewModel.repsByDate.filterValues { it > 0 }.keys,
            )
            // Uyarlanabilir program: uygulanınca bugünün programı yeniden okunur.
            com.bitirmeprojesi.trainerasistantmobile.ui.plan.ProgramSuggestionBanner(onApplied = viewModel::refresh)
        },
        bottomContent = {
            com.bitirmeprojesi.trainerasistantmobile.ui.challenges.ActiveChallengesStrip(onOpen = onOpenChallenges)
            com.bitirmeprojesi.trainerasistantmobile.ui.quests.DailyQuestsCard()
            com.bitirmeprojesi.trainerasistantmobile.ads.NativeAdCard()
        },
    )
}

@Composable
fun HomeContent(
    ui: HomeUi,
    onStartWorkout: () -> Unit,
    onEditGoal: () -> Unit,
    onEditPlan: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenTemplates: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenWater: () -> Unit = {},
    onOpenSleep: () -> Unit = {},
    /** Başlığın altında isteğe bağlı bant (seri koruma). Galeri önizlemesi boş verir. */
    topBanner: @Composable () -> Unit = {},
    /** Günün özetinin altında (günlük görevler). Galeri önizlemesi boş verir. */
    bottomContent: @Composable () -> Unit = {},
) {
    val c = HacimTheme.colors
    Column(
        modifier
            .fillMaxSize()
            .background(c.bgCanvas)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.sm, bottom = HacimSpacing.x2xl),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
    ) {
        if (ui.offline) {
            HacimBanner(HacimBannerType.Offline, "Çevrimdışısın", "Son alınan veriler gösteriliyor; bağlanınca yenilenir.")
        }
        Header(ui, onOpenProfile, onOpenNotifications)
        topBanner()
        when {
            ui.loading -> LoadingBlocks()
            ui.error != null -> HacimEmptyState(
                R.drawable.ill3d_cloud_off, "Günün özeti yüklenemedi.",
                "Sunucuya ulaşamadık. Antrenmanı yine de başlatabilirsin; kayıt cihazda tutulur.",
                actionLabel = "Yine de antrenmana başla", onAction = onStartWorkout,
            )
            ui.plan.isNullOrEmpty() -> {
                EmptyPlan(ui, onOpenTemplates, onStartWorkout)
                DailyLogRow(ui, onOpenWater, onOpenSleep)
            }
            else -> {
                GoalHero(ui, onEditGoal)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Bugünün planı", style = HacimType.h3, color = c.textPrimary)
                    Text("Düzenle", style = HacimType.label, color = c.textBrand, modifier = Modifier.clickable(onClick = onEditPlan))
                }
                ui.plan.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
                        row.forEach { PlanCard(it, onStartWorkout, Modifier.weight(1f)) }
                        if (row.size == 1) Box(Modifier.weight(1f))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
                    // Son 7 gün (kayan pencere) — Profil'deki "bu hafta" takvim haftası, ayrı sayı.
                    HacimStatTile("${ui.weekReps}", "tekrar · son 7 gün", weekDelta(ui), Modifier.weight(1f))
                    HacimStatTile(
                        if (ui.streakDays > 0) "${ui.streakDays} gün" else "—", "seri",
                        if (ui.bestStreak > 0) "en iyisi ${ui.bestStreak} gün" else "ilk antrenmanla başlar",
                        Modifier.weight(1f), tone = HacimStatTone.RewardSubtle,
                    )
                }
                DailyLogRow(ui, onOpenWater, onOpenSleep)
            }
        }
        if (!ui.loading && ui.error == null) bottomContent()
    }
}

/** Karşılaştırmasız sayı yasak (design-system §7). */
private fun weekDelta(ui: HomeUi): String {
    val prev = ui.previousWeekReps ?: return "son 7 gün"
    if (prev == 0) return if (ui.weekReps == 0) "ilk haftan" else "geçen hafta antrenman yok"
    val d = ui.weekReps - prev
    return "${if (d >= 0) "+$d" else "−${-d}"} geçen haftaya göre"
}

/** Su ve uyku — elle girilen günlük kayıt (Figma 30:72). Dokununca ilgili sheet açılır. */
@Composable
private fun DailyLogRow(ui: HomeUi, onOpenWater: () -> Unit, onOpenSleep: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
        LogTile(HacimIcons.Drop, "${litres(ui.waterMl)} / ${litres(WATER_GOAL_ML)} L", "su · +250 ml", onOpenWater, Modifier.weight(1f))
        LogTile(HacimIcons.Moon, ui.sleepMinutes?.let { sleepLabel(it) } ?: "—", if (ui.sleepMinutes != null) "uyku · dün gece" else "uyku · ekle", onOpenSleep, Modifier.weight(1f))
    }
}

@Composable
private fun LogTile(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, label: String, onClick: () -> Unit, modifier: Modifier) {
    val c = HacimTheme.colors
    Row(
        modifier.clip(RoundedCornerShape(HacimRadius.xl)).background(c.bgSurface).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = HacimSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = c.iconBrand)
        Column {
            Text(value, style = HacimType.bodyMStrong, color = c.textPrimary, maxLines = 1)
            Text(label, style = HacimType.caption, color = c.textSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun Header(ui: HomeUi, onOpenProfile: () -> Unit, onOpenNotifications: () -> Unit) {
    val c = HacimTheme.colors
    val date = ui.date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("tr"))).replaceFirstChar { it.titlecase(Locale("tr")) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable(onClick = onOpenProfile)) {
            HacimAvatar(ui.initials)
            Column {
                Text(date, style = HacimType.caption, color = c.textSecondary)
                Text(if (ui.greetingName != null) "Selam ${ui.greetingName}" else "Selam", style = HacimType.h2, color = c.textPrimary)
            }
        }
        HacimIconButton(HacimIcons.Bell, "Bildirimler", onOpenNotifications, size = 48.dp)
    }
}

private val HeroGradient = Brush.linearGradient(listOf(Color(0xFF4A5CFF), Color(0xFF2233E0)))

@Composable
private fun GoalHero(ui: HomeUi, onEditGoal: () -> Unit) {
    val c = HacimTheme.colors
    val shape = RoundedCornerShape(HacimRadius.x3xl)
    val filled = if (ui.goalReps > 0) ((ui.todayReps.toFloat() / ui.goalReps) * 10).toInt().coerceIn(0, 10) else 0
    val next = ui.plan?.firstOrNull { !it.completed }
    Box(
        Modifier.fillMaxWidth()
            .shadow(14.dp, shape, ambientColor = c.bgBrand, spotColor = c.bgBrand)
            .clip(shape).background(HeroGradient)
            .clickable(onClick = onEditGoal),
    ) {
        Image(
            painterResource(R.drawable.ill3d_dumbbell), null,
            Modifier.size(130.dp).align(Alignment.BottomEnd).offset(x = (-8).dp, y = (-24).dp).rotate(14f),
        )
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Günün hedefi", style = HacimType.bodyMStrong, color = c.textOnBrand)
                Text("Düzenle", style = HacimType.label, color = c.textOnBrand.copy(alpha = 0.8f))
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${ui.todayReps}", style = HacimType.displayL, color = c.textOnBrand)
                Text("/ ${ui.goalReps} tekrar", style = HacimType.bodyL, color = c.textOnBrand.copy(alpha = 0.8f), modifier = Modifier.padding(bottom = 10.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(10) { i -> Box(Modifier.size(16.dp, 8.dp).clip(RoundedCornerShape(4.dp)).background(c.textOnBrand.copy(alpha = if (i < filled) 1f else 0.25f))) }
            }
            Text(
                if (next != null) "Sırada: ${exerciseLabel(next.exerciseId)} · ${next.remaining} tekrar" + (next.scheduledTime?.let { " · $it" } ?: "")
                else "Bugünün planı tamam",
                style = HacimType.bodyMStrong, color = c.textOnBrand,
            )
        }
    }
}

@Composable
private fun PlanCard(item: PlanItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = HacimTheme.colors
    Column(
        modifier.hacimCard(HacimRadius.xl, c.bgSurface).clickable(onClick = onClick).padding(HacimSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            when {
                item.completed -> HacimBadge("Bitti", HacimTone.Success)
                item.scheduledTime != null -> HacimBadge(item.scheduledTime.toString(), HacimTone.Reward)
                else -> HacimBadge("Sırada", HacimTone.Neutral)
            }
            if (item.completed) Icon(HacimIcons.Check, null, Modifier.size(18.dp), tint = c.textSuccess)
        }
        Text(exerciseLabel(item.exerciseId), style = HacimType.h3, color = c.textPrimary)
        Text("${item.doneReps} / ${item.targetReps} tekrar", style = HacimType.caption, color = c.textSecondary)
    }
}

@Composable
private fun EmptyPlan(ui: HomeUi, onOpenTemplates: () -> Unit, onFreeWorkout: () -> Unit) {
    val c = HacimTheme.colors
    Column(
        Modifier.fillMaxWidth().hacimCard(HacimRadius.x3xl, c.bgSurface).padding(horizontal = HacimSpacing.x2xl, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        Image(painterResource(R.drawable.ill3d_calendar), null, Modifier.size(160.dp))
        Text("Bugün için plan yok.", style = HacimType.h2, color = c.textPrimary)
        Text("Hazır bir şablon seç ya da serbest antrenmanla başla. İlk setten sonra sayılar burada dolar.", style = HacimType.bodyM, color = c.textSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        HacimButton("Program şablonları", onOpenTemplates, Modifier.fillMaxWidth(), icon = HacimIcons.ArrowRight)
        HacimButton("Serbest antrenman", onFreeWorkout, Modifier.fillMaxWidth(), style = HacimButtonStyle.Ghost)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
        HacimStatTile("${ui.weekReps}", "tekrar · son 7 gün", weekDelta(ui), Modifier.weight(1f))
        HacimStatTile(
            if (ui.streakDays > 0) "${ui.streakDays} gün" else "—", "seri",
            if (ui.bestStreak > 0) "en iyisi ${ui.bestStreak} gün" else "ilk antrenmanla başlar", Modifier.weight(1f),
        )
    }
}

@Composable
private fun LoadingBlocks() {
    HacimSkeleton(Modifier.fillMaxWidth().height(200.dp), HacimRadius.x3xl)
    Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
        HacimSkeleton(Modifier.weight(1f).height(108.dp), HacimRadius.xl)
        HacimSkeleton(Modifier.weight(1f).height(108.dp), HacimRadius.xl)
    }
    HacimSkeleton(Modifier.fillMaxWidth().height(72.dp), HacimRadius.xl)
}
