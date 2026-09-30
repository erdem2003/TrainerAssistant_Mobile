package com.bitirmeprojesi.trainerasistantmobile.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistant.core.progress.SleepInsight
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.formErrorLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.EXERCISE_OPTIONS
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBadge
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimEmptyState
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimStatTile
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimStatTone
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTone
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTopBarLarge
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.hacimCard
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/** Ekranın çizim için ihtiyaç duyduğu her şey — galeri Figma örnek verisiyle doldurur. */
data class ProgressUi(
    val period: StatPeriod,
    val today: LocalDate,
    val loading: Boolean = false,
    val failed: Boolean = false,
    val empty: Boolean = false,
    val totalReps: Int = 0,
    val previousReps: Int? = null,
    val activeDays: Int = 0,
    val bars: List<StatBar> = emptyList(),
    /** Ay: gün → tekrar. */
    val monthReps: Map<Int, Int> = emptyMap(),
    /** Egzersiz başlığı → tekrar. */
    val byExercise: List<Pair<String, Int>> = emptyList(),
    val cleanPercent: Int? = null,
    val cleanDeltaPoints: Int? = null,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    /** Hata etiketi (kısa ad) → dönemde kaç tekrar. */
    val topError: Pair<String, Int>? = null,
    val sleepText: String? = null,
)

/**
 * İlerleme — Figma `09 — İlerleme` (Hafta 43:2 · Ay 43:137 · Boş 43:259 · Yükleniyor 43:339).
 *
 * ★ ÖLÇÜLEN İLE TAHMİN EDİLEN AYRI ★
 * Buradaki her sayı doğrudan sayılmış veri (tekrar, temiz oran, seri). Kalori gibi
 * model tahminleri bu sekmede gösterilmiyor.
 */
@Composable
fun StatisticScreen(
    modifier: Modifier = Modifier,
    viewModel: StatisticsViewModel = hiltViewModel(),
    onOpenErrorDistribution: () -> Unit = {},
    onOpenBadges: () -> Unit = {},
    onStartWorkout: () -> Unit = {},
) {
    val today = remember { LocalDate.now() }
    val period = viewModel.period
    val current = viewModel.range(today)
    val previous = viewModel.previousRange(today)
    val currentDays = viewModel.daysIn(current)
    val clean = viewModel.cleanRatio(current)
    val prevClean = previous?.let { viewModel.cleanRatio(it) }
    val titles = EXERCISE_OPTIONS.associate { it.id to stringResource(it.titleRes) }
    val ui = ProgressUi(
        period = period,
        today = today,
        loading = viewModel.loading && viewModel.days.isEmpty(),
        failed = viewModel.failed,
        empty = !viewModel.hasAnyWorkout,
        totalReps = currentDays.sumOf { it.reps },
        previousReps = previous?.let { r -> viewModel.daysIn(r).sumOf { it.reps } },
        activeDays = currentDays.count { it.reps > 0 },
        bars = viewModel.bars(today),
        monthReps = viewModel.monthReps(today),
        byExercise = viewModel.byExercise(today).map { (id, reps) -> (titles[id] ?: id) to reps },
        cleanPercent = clean?.let { (it * 100).roundToInt() },
        cleanDeltaPoints = if (clean != null && prevClean != null) ((clean - prevClean) * 100).roundToInt() else null,
        streak = viewModel.currentStreak,
        bestStreak = viewModel.bestStreak,
        topError = viewModel.topError(today)?.let { formErrorLabel(it.error) to it.occurrences },
        sleepText = viewModel.sleepInsight?.let { sleepText(it) },
    )
    // ADR 0019: banner yalnızca İlerleme ve Geçmiş'in altında.
    androidx.compose.foundation.layout.Column(modifier) {
        ProgressContent(
            ui = ui,
            onSelectPeriod = viewModel::selectPeriod,
            onRetry = viewModel::refresh,
            onOpenErrorDistribution = onOpenErrorDistribution,
            onOpenBadges = onOpenBadges,
            onStartWorkout = onStartWorkout,
            modifier = Modifier.weight(1f),
            footer = {
                com.bitirmeprojesi.trainerasistantmobile.ui.report.WeeklyReportCard()
                com.bitirmeprojesi.trainerasistantmobile.ads.NativeAdCard()
                com.bitirmeprojesi.trainerasistantmobile.ui.rewards.NabizPlusCard()
            },
        )
        com.bitirmeprojesi.trainerasistantmobile.ads.BannerAd()
    }
}

@Composable
fun ProgressContent(
    ui: ProgressUi,
    onSelectPeriod: (StatPeriod) -> Unit,
    onRetry: () -> Unit,
    onOpenErrorDistribution: () -> Unit,
    onOpenBadges: () -> Unit,
    onStartWorkout: () -> Unit,
    modifier: Modifier = Modifier,
    /** Kaydırılan içeriğin sonunda ek içerik (Nabız+ kartı). Galeri önizlemesi boş verir. */
    footer: @Composable () -> Unit = {},
) {
    val c = HacimTheme.colors
    Column(modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()) {
        HacimTopBarLarge("İlerleme", action = {
            var menu by remember { mutableStateOf(false) }
            Box {
                HacimIconButton(HacimIcons.More, "Diğer", { menu = true })
                DropdownMenu(menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Başarımlar") }, onClick = { menu = false; onOpenBadges() })
                    DropdownMenuItem(text = { Text("Hata dağılımı") }, onClick = { menu = false; onOpenErrorDistribution() })
                    DropdownMenuItem(text = { Text("Yenile") }, onClick = { menu = false; onRetry() })
                }
            }
        })
        val bodyModifier = Modifier.fillMaxWidth().padding(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.sm)
        when {
            ui.empty && !ui.loading -> Column(bodyModifier.weight(1f).padding(bottom = HacimSpacing.x2xl), verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg)) {
                PeriodSegments(ui.period, onSelectPeriod)
                Spacer(Modifier.weight(1f))
                HacimEmptyState(
                    R.drawable.ill3d_trophy,
                    "Grafikler ilk antrenmandan sonra dolar.",
                    "Tekrar, temiz oran ve seri burada haftalık karşılaştırmayla görünür.",
                    actionLabel = "Antrenmana başla",
                    onAction = onStartWorkout,
                )
                Spacer(Modifier.weight(1f))
            }
            ui.failed && !ui.loading -> Column(bodyModifier.weight(1f).padding(bottom = HacimSpacing.x2xl), verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg)) {
                PeriodSegments(ui.period, onSelectPeriod)
                Spacer(Modifier.weight(1f))
                HacimEmptyState(
                    R.drawable.ill3d_cloud_off,
                    "İlerleme yüklenemedi.",
                    "Bağlantını kontrol edip tekrar dene; antrenman kayıtların güvende.",
                    actionLabel = "Tekrar dene",
                    onAction = onRetry,
                )
                Spacer(Modifier.weight(1f))
            }
            else -> Column(
                bodyModifier.verticalScroll(rememberScrollState()).padding(bottom = HacimSpacing.x2xl),
                verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
            ) {
                PeriodSegments(ui.period, onSelectPeriod)
                if (ui.loading) {
                    HacimSkeleton(Modifier.fillMaxWidth().height(166.dp), HacimRadius.x2xl)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HacimSkeleton(Modifier.weight(1f).height(110.dp), HacimRadius.lg)
                        HacimSkeleton(Modifier.weight(1f).height(110.dp), HacimRadius.lg)
                    }
                    HacimSkeleton(Modifier.fillMaxWidth().height(76.dp), HacimRadius.x2xl)
                } else {
                    if (ui.period == StatPeriod.MONTH) {
                        MonthCard(ui)
                        if (ui.byExercise.isNotEmpty()) ByExerciseCard(ui.byExercise)
                    } else {
                        BarsCard(ui)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HacimStatTile(
                            value = ui.cleanPercent?.let { "%$it" } ?: "—",
                            label = "temiz oran",
                            delta = when {
                                ui.cleanPercent == null -> "henüz tekrar yok"
                                ui.cleanDeltaPoints == null -> periodContext(ui.period)
                                else -> "${signed(ui.cleanDeltaPoints)} puan"
                            },
                            modifier = Modifier.weight(1f),
                        )
                        HacimStatTile(
                            value = "${ui.streak} gün",
                            label = "seri",
                            delta = "en iyisi ${ui.bestStreak}",
                            modifier = Modifier.weight(1f),
                            tone = HacimStatTone.RewardSubtle,
                        )
                    }
                    ui.topError?.let { (label, count) -> FixCard(label, count, ui.period, onOpenErrorDistribution) }
                    ui.sleepText?.let { SleepCard(it) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinkTile("Başarımlar", HacimIcons.Trophy, onOpenBadges, Modifier.weight(1f))
                        LinkTile("Hata dağılımı", HacimIcons.Chart, onOpenErrorDistribution, Modifier.weight(1f))
                    }
                    footer()
                }
            }
        }
    }
}

// ------------------------------------------------------------------ parçalar

@Composable
private fun PeriodSegments(selected: StatPeriod, onSelect: (StatPeriod) -> Unit) {
    val c = HacimTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.lg)).background(c.bgSurface).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(StatPeriod.WEEK to "Hafta", StatPeriod.MONTH to "Ay", StatPeriod.ALL to "Tümü").forEach { (p, label) ->
            val on = p == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(HacimRadius.md))
                    .background(if (on) c.bgInverse else c.bgSurface)
                    .clickable { onSelect(p) }.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = HacimType.bodyMStrong, color = if (on) c.textInverse else c.textSecondary) }
        }
    }
}

@Composable
private fun BarsCard(ui: ProgressUi) {
    val c = HacimTheme.colors
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.x2xl)).background(c.bgSurface).padding(18.dp), verticalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text("${ui.totalReps} tekrar", style = HacimType.h1, color = c.textPrimary)
                Text(repsDelta(ui), style = HacimType.bodyMStrong, color = c.textBrand)
            }
            Text(rangeLabel(ui), style = HacimType.caption, color = c.textSecondary)
        }
        val max = ui.bars.maxOfOrNull { it.reps }?.coerceAtLeast(1) ?: 1
        // Vurgulanan çubuk: bugün (Hafta) ya da bu ay (Tümü).
        val highlight = if (ui.period == StatPeriod.WEEK) ui.today.dayOfWeek.value - 1 else ui.bars.lastIndex
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            ui.bars.forEachIndexed { i, bar ->
                val on = i == highlight && bar.reps > 0
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (on) Text(bar.reps.toString(), style = HacimType.label, color = c.textBrand)
                    val h = if (bar.reps == 0) 6.dp else (64f * bar.reps / max).coerceAtLeast(10f).dp
                    Box(
                        Modifier.width(30.dp).height(h).clip(RoundedCornerShape(10.dp))
                            .background(if (bar.reps == 0) c.borderDefault else if (on) c.bgBrand else c.bgBrandSubtle),
                    )
                    Text(bar.label, style = HacimType.label, color = if (i == highlight) c.textBrand else c.textSecondary, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MonthCard(ui: ProgressUi) {
    val c = HacimTheme.colors
    val month = ui.today.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale("tr")).replaceFirstChar { it.uppercase() }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.x2xl)).background(c.bgSurface).padding(18.dp), verticalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
        Text("$month · ${ui.totalReps} tekrar", style = HacimType.h2, color = c.textPrimary)
        Text("${repsDelta(ui)} · ${ui.activeDays} aktif gün", style = HacimType.bodyMStrong, color = c.textBrand)
        // Figma 43:160: günler 1'den başlayarak 7'li satırlara dizilir; son satır
        // doldurulur. Gelecek günler ve ay sonrası hücreler soluk.
        val length = ui.today.lengthOfMonth()
        val max = ui.monthReps.values.maxOrNull()?.coerceAtLeast(1) ?: 1
        val cells = (1..((length + 6) / 7 * 7)).toList()
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    week.forEach { day ->
                        val reps = ui.monthReps[day] ?: 0
                        val color = when {
                            day > ui.today.dayOfMonth -> c.bgSurfaceMuted
                            reps == 0 -> c.borderDefault
                            reps * 3 <= max -> c.bgBrand.copy(alpha = 0.3f)
                            reps * 3 <= max * 2 -> c.bgBrand.copy(alpha = 0.6f)
                            else -> c.bgBrand
                        }
                        Box(Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(10.dp)).background(color))
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("az", style = HacimType.caption, color = c.textSecondary)
            listOf(0.3f, 0.6f, 1f).forEach { a -> Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(c.bgBrand.copy(alpha = a))) }
            Text("çok", style = HacimType.caption, color = c.textSecondary)
        }
    }
}

@Composable
private fun ByExerciseCard(items: List<Pair<String, Int>>) {
    val c = HacimTheme.colors
    val max = items.maxOf { it.second }.coerceAtLeast(1)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.x2xl)).background(c.bgSurface).padding(18.dp), verticalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
        Text("Egzersize göre", style = HacimType.h3, color = c.textPrimary)
        items.forEach { (title, reps) ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    Text(title, style = HacimType.bodyMStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
                    Text(reps.toString(), style = HacimType.bodyMStrong, color = c.textSecondary)
                }
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.borderDefault)) {
                    Box(Modifier.fillMaxWidth(reps.toFloat() / max).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(c.bgBrand))
                }
            }
        }
    }
}

/** "Neyi düzeltmeliyim?" — koyu içgörü kartı, hata dağılımına açılır. */
@Composable
private fun FixCard(label: String, count: Int, period: StatPeriod, onClick: () -> Unit) {
    val c = HacimTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.x2xl)).background(c.bgInverse).clickable(onClick = onClick).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(HacimRadius.md)).background(c.bgReward), contentAlignment = Alignment.Center) {
            Icon(HacimIcons.Target, null, Modifier.size(24.dp), tint = c.textOnBrand)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Neyi düzeltmeliyim?", style = HacimType.caption, color = c.textInverse)
            Text(label, style = HacimType.bodyMStrong, color = c.textInverse, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${periodPhrase(period)} $count tekrar · en sık hatan", style = HacimType.caption, color = c.textInverse.copy(alpha = 0.7f))
        }
        Icon(HacimIcons.ChevronRight, null, Modifier.size(24.dp), tint = c.textInverse)
    }
}

@Composable
private fun SleepCard(text: String) {
    val c = HacimTheme.colors
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.x2xl)).background(c.bgSurface).padding(18.dp), verticalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Uyku ve form", style = HacimType.h3, color = c.textPrimary, modifier = Modifier.weight(1f))
            HacimBadge("İlişki", HacimTone.Brand)
        }
        Text(text, style = HacimType.bodyM, color = c.textSecondary)
    }
}

@Composable
private fun LinkTile(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier) {
    val c = HacimTheme.colors
    Row(
        modifier.clip(RoundedCornerShape(HacimRadius.lg)).background(c.bgSurface).clickable(onClick = onClick).padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = c.iconPrimary)
        Text(label, style = HacimType.bodyMStrong, color = c.textPrimary)
    }
}

// ------------------------------------------------------------------ metinler

private fun signed(n: Int) = if (n >= 0) "+$n" else "−${-n}"

private fun periodContext(p: StatPeriod) = when (p) {
    StatPeriod.WEEK -> "bu hafta"
    StatPeriod.MONTH -> "bu ay"
    StatPeriod.ALL -> "son 6 ay"
}

private fun periodPhrase(p: StatPeriod) = when (p) {
    StatPeriod.WEEK -> "Bu hafta"
    StatPeriod.MONTH -> "Bu ay"
    StatPeriod.ALL -> "Son 6 ayda"
}

/** Karşılaştırmasız sayı yasak (design-system §7). */
private fun repsDelta(ui: ProgressUi): String {
    val prev = ui.previousReps ?: return periodContext(ui.period)
    val reference = when (ui.period) {
        StatPeriod.WEEK -> "geçen haftaya göre"
        else -> {
            val m = ui.today.withDayOfMonth(1).minusMonths(1).month
            "${m.getDisplayName(TextStyle.FULL_STANDALONE, Locale("tr")).replaceFirstChar { it.uppercase() }}’a göre"
        }
    }
    return if (prev == 0 && ui.period == StatPeriod.WEEK) "ilk haftan" else "${signed(ui.totalReps - prev)} $reference"
}

private fun rangeLabel(ui: ProgressUi): String {
    val tr = Locale("tr")
    return when (ui.period) {
        StatPeriod.WEEK -> {
            val start = ui.today.minusDays(ui.today.dayOfWeek.value - 1L)
            val end = start.plusDays(6)
            fun mon(d: LocalDate) = d.month.getDisplayName(TextStyle.SHORT, tr).replaceFirstChar { it.uppercase() }
            if (start.month == end.month) "${start.dayOfMonth}–${end.dayOfMonth} ${mon(end)}"
            else "${start.dayOfMonth} ${mon(start)}–${end.dayOfMonth} ${mon(end)}"
        }
        else -> "son 6 ay"
    }
}

@Composable
private fun sleepText(insight: SleepInsight): String = when (insight) {
    is SleepInsight.Ready -> {
        val h = insight.medianMinutes / 60
        val m = insight.medianMinutes % 60
        val median = if (m == 0) "$h saatten" else "$h sa $m dk'dan"
        val better = !insight.worseWhenTired
        val gap = insight.gapPoints.roundToInt()
        val days = insight.lowSleepDays + insight.highSleepDays
        if (better) "$median az uyuduğun günlerde temiz oranın %$gap daha yüksek — beklenenin tersi. ($days gün.)"
        else "$median fazla uyuduğun günlerde temiz oranın %$gap daha yüksek. ($days gün.)"
    }
    is SleepInsight.NeedMoreData -> stringResource(R.string.sleep_insight_need_more, insight.daysWithBoth, insight.daysRequired)
    SleepInsight.NotDistinguishable -> stringResource(R.string.sleep_insight_too_similar)
}

