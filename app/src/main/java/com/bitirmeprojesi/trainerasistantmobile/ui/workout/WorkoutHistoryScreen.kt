package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import com.bitirmeprojesi.trainerasistantmobile.ads.nativeAdItem
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WorkoutSummaryDto
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.EXERCISE_OPTIONS
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimChip
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimEmptyState
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTopBarBack
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Antrenman geçmişi — Figma `Geçmiş / Liste · Boş · Yükleniyor` (42:254 · 42:406 · 42:449).
 *
 * Satır: tarih · egzersiz · "N tekrar · %X temiz". Liste bu hafta / geçen hafta / daha önce
 * diye gruplanıyor; "bu hafta" başlığı geçen haftayla karşılaştırmayı taşıyor (design-system §7).
 *
 * Figma'nın `Yükleme hatası` (42:338) ekranı cihazda yüklenmeyi bekleyen antrenmanları
 * gösteriyor; uygulamada böyle bir kuyruk yok (ADR 0009), o yüzden yalnız listeyi
 * çekme hatası var.
 */
@Composable
fun WorkoutHistoryScreen(
    onOpenWorkout: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutHistoryViewModel = hiltViewModel(),
) {
    androidx.compose.foundation.layout.Column(modifier) {
        WorkoutHistoryContent(
            items = viewModel.items,
            loading = viewModel.loading,
            error = viewModel.error,
            onOpenWorkout = onOpenWorkout,
            onBack = onBack,
            onRetry = viewModel::refresh,
            onLoadMore = viewModel::loadMore,
            modifier = Modifier.weight(1f),
        )
        // Banner artık gezinme seviyesinde (AppNavigation), burada değil.
    }
}

@Composable
fun WorkoutHistoryContent(
    items: List<WorkoutSummaryDto>,
    loading: Boolean,
    error: String?,
    onOpenWorkout: (String) -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
) {
    val c = HacimTheme.colors
    val titles = EXERCISE_OPTIONS.associate { it.id to stringResource(it.titleRes) }
    var filter by remember { mutableStateOf<String?>(null) }
    val zone = ZoneId.systemDefault()
    fun dayOf(w: WorkoutSummaryDto) = Instant.ofEpochMilli(w.startedAt).atZone(zone).toLocalDate()
    val monday = today.minusDays(today.dayOfWeek.value - 1L)
    val shown = items.filter { filter == null || it.exerciseId == filter }
    val thisWeek = shown.filter { dayOf(it) >= monday }
    val lastWeek = shown.filter { dayOf(it) >= monday.minusDays(7) && dayOf(it) < monday }
    val older = shown.filter { dayOf(it) < monday.minusDays(7) }

    Column(modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()) {
        HacimTopBarBack("Antrenman geçmişi", onBack)
        val pad = Modifier.padding(horizontal = HacimSpacing.screen)
        when {
            loading && items.isEmpty() -> Column(pad.padding(top = HacimSpacing.sm), verticalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
                repeat(6) { HacimSkeleton(Modifier.fillMaxWidth().height(76.dp), HacimRadius.xl) }
            }
            error != null && items.isEmpty() -> HacimEmptyState(
                R.drawable.ill3d_cloud_off, "Geçmiş yüklenemedi.",
                "Bağlantını kontrol edip tekrar dene; kayıtların sunucuda güvende.",
                actionLabel = "Tekrar dene", onAction = onRetry,
            )
            items.isEmpty() -> HacimEmptyState(
                R.drawable.ill3d_dumbbell, "Henüz antrenman kaydın yok.",
                "İlk antrenmanını tamamladığında burada göreceksin.",
                actionLabel = "Antrenmana başla", onAction = onBack,
            )
            else -> {
                val listState = rememberLazyListState()
                val nearEnd by remember { derivedStateOf { (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= listState.layoutInfo.totalItemsCount - 3 } }
                LaunchedEffect(listState) { snapshotFlow { nearEnd }.collect { if (it) onLoadMore() } }
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.sm, bottom = HacimSpacing.x3xl),
                    verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
                ) {
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
                            HacimChip("Tümü", selected = filter == null, onClick = { filter = null })
                            // Yalnız geçmişte gerçekten olan egzersizler — boş filtre sunulmaz.
                            EXERCISE_OPTIONS.filter { o -> items.any { it.exerciseId == o.id } }.forEach { o ->
                                HacimChip(titles[o.id] ?: o.id, selected = filter == o.id, onClick = { filter = o.id })
                            }
                        }
                    }
                    item {
                        val now = thisWeek.sumOf { it.totalReps }
                        val prev = lastWeek.sumOf { it.totalReps }
                        val d = now - prev
                        Text(
                            "Bu hafta · $now tekrar · " + if (prev == 0) "geçen hafta antrenman yok" else "geçen haftadan ${if (d >= 0) "+$d" else "−${-d}"}",
                            style = HacimType.label, color = c.textBrand,
                        )
                    }
                    items(thisWeek, key = { it.id }) { HistoryRow(it, titles, dayOf(it)) { onOpenWorkout(it.id) } }
                    // Yerel reklam: bu haftanın kayıtlarından sonra tek kart.
                    nativeAdItem("history")
                    if (lastWeek.isNotEmpty()) {
                        item { Text("Geçen hafta", style = HacimType.label, color = c.textSecondary) }
                        items(lastWeek, key = { it.id }) { HistoryRow(it, titles, dayOf(it)) { onOpenWorkout(it.id) } }
                    }
                    if (older.isNotEmpty()) {
                        item { Text("Daha önce", style = HacimType.label, color = c.textSecondary) }
                        items(older, key = { it.id }) { HistoryRow(it, titles, dayOf(it)) { onOpenWorkout(it.id) } }
                    }
                    if (loading) item { HacimSkeleton(Modifier.fillMaxWidth().height(76.dp), HacimRadius.xl) }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(w: WorkoutSummaryDto, titles: Map<String, String>, day: LocalDate, onClick: () -> Unit) {
    val c = HacimTheme.colors
    val clean = if (w.totalReps > 0) ((w.totalReps - w.repsWithErrors) * 100f / w.totalReps).roundToInt() else null
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.xl)).background(c.bgSurface).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${day.dayOfMonth}", style = HacimType.h3, color = c.textPrimary)
            Text(day.month.getDisplayName(TextStyle.SHORT, Locale("tr")).replaceFirstChar { it.uppercase() }, style = HacimType.caption, color = c.textSecondary)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titles[w.exerciseId] ?: w.exerciseId, style = HacimType.bodyMStrong, color = c.textPrimary)
            Text(
                "${w.totalReps} tekrar" + (clean?.let { " · %$it temiz" } ?: "") + (w.formScore?.let { " · form $it" } ?: ""),
                style = HacimType.caption, color = c.textSecondary,
            )
        }
        Icon(HacimIcons.ChevronRight, null, Modifier.size(24.dp), tint = c.iconSecondary)
    }
}
