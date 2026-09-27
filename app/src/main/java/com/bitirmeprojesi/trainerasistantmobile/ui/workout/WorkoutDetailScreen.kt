package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.SetDetailDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WorkoutDetailDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WorkoutSummaryDto
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.formErrorLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimEmptyState
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSheet
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimStatTile
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimStatTone
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTextField
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTopBarBack
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Antrenman detayı — Figma `Geçmiş / Detay` (42:495).
 *
 * Figma'daki "Tekrarı oynat" düğmesi yok: geçmiş bir antrenmanın iskelet klibi
 * saklanmıyor, yalnız canlı oturumun bellek-içi tamponunda var (ADR 0009, `RepFrameBuffer`).
 * Sahte bir düğme yerine yalnız "Paylaş" duruyor.
 */
@Composable
fun WorkoutDetailScreen(
    workoutId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(workoutId) { viewModel.load(workoutId) }
    WorkoutDetailContent(
        workout = viewModel.workout,
        previous = viewModel.previous,
        loading = viewModel.loading,
        error = viewModel.error,
        sharing = viewModel.sharing,
        shared = viewModel.shared,
        shareError = viewModel.shareError,
        onShare = viewModel::share,
        onRetry = viewModel::retry,
        onBack = onBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutDetailContent(
    workout: WorkoutDetailDto?,
    previous: WorkoutSummaryDto?,
    loading: Boolean,
    error: String?,
    sharing: Boolean,
    shared: Boolean,
    shareError: String?,
    onShare: (String) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = HacimTheme.colors
    var shareOpen by remember { mutableStateOf(false) }
    LaunchedEffect(shared) { if (shared) shareOpen = false }
    val zone = ZoneId.systemDefault()
    val title = workout?.let {
        val date = Instant.ofEpochMilli(it.startedAt).atZone(zone).format(DateTimeFormatter.ofPattern("d MMMM", Locale("tr")))
        "${exerciseLabel(it.exerciseId)} · $date"
    } ?: "Antrenman"

    Column(modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()) {
        HacimTopBarBack(title, onBack)
        when {
            workout == null && loading -> Column(Modifier.padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.sm), verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg)) {
                HacimSkeleton(Modifier.fillMaxWidth().height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { repeat(3) { HacimSkeleton(Modifier.weight(1f).height(82.dp), HacimRadius.lg) } }
                HacimSkeleton(Modifier.fillMaxWidth().height(160.dp), HacimRadius.xl)
            }
            workout == null -> HacimEmptyState(
                R.drawable.ill3d_cloud_off, error ?: "Antrenman alınamadı.",
                "Bağlantını kontrol edip tekrar dene.", actionLabel = "Tekrar dene", onAction = onRetry,
            )
            else -> Column(Modifier.weight(1f).padding(horizontal = HacimSpacing.screen)) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = HacimSpacing.sm, bottom = HacimSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
                ) {
                    val start = Instant.ofEpochMilli(workout.startedAt).atZone(zone)
                    Text(
                        "${sessionLabel(start.hour)} · %02d:%02d · ${workout.totalSets} set".format(start.hour, start.minute),
                        style = HacimType.caption, color = c.textSecondary,
                    )
                    val reps = workout.sets.flatMap { it.reps }
                    val cleanPct = if (reps.isEmpty()) null else (reps.count { it.formErrors.isEmpty() } * 100f / reps.size).roundToInt()
                    val prevClean = previous?.takeIf { it.totalReps > 0 }?.let { ((it.totalReps - it.repsWithErrors) * 100f / it.totalReps).roundToInt() }
                    val seconds = workout.endedAt?.let { ((it - workout.startedAt) / 1000).coerceAtLeast(0) }
                    val prevSeconds = previous?.endedAt?.let { ((it - previous.startedAt) / 1000).coerceAtLeast(0) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HacimStatTile(
                            "${workout.totalReps}", "toplam tekrar",
                            previous?.let { signed(workout.totalReps - it.totalReps) } ?: "ilk kez",
                            Modifier.weight(1f), tone = HacimStatTone.Brand,
                        )
                        HacimStatTile(
                            cleanPct?.let { "%$it" } ?: "—", "temiz oran",
                            if (cleanPct != null && prevClean != null) "${signed(cleanPct - prevClean)} puan" else "ilk kez",
                            Modifier.weight(1f), tone = HacimStatTone.BrandSubtle,
                        )
                        HacimStatTile(
                            seconds?.let { "%d:%02d".format(it / 60, it % 60) } ?: "—", "süre",
                            if (seconds != null && prevSeconds != null) signedTime(seconds - prevSeconds) else "—",
                            Modifier.weight(1f),
                        )
                    }
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.xl)).background(c.bgSurface).padding(HacimSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        workout.sets.forEach { set -> SetRow(set) }
                    }
                    val errors = errorStats(workout.sets)
                    if (errors.isNotEmpty()) {
                        Text("Form hataları", style = HacimType.h3, color = c.textPrimary)
                        // Çubuk: hatanın tüm hatalar içindeki payı (Figma: 3 ve 2 → %60 / %40).
                        val total = errors.sumOf { it.count }.coerceAtLeast(1)
                        errors.forEach { e ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth()) {
                                    Text(formErrorLabel(e.name), style = HacimType.bodyMStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
                                    Text("${e.count} tekrar · set ${e.sets.joinToString(", ")}", style = HacimType.caption, color = c.textSecondary)
                                }
                                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.borderDefault)) {
                                    Box(Modifier.fillMaxWidth(e.count.toFloat() / total).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(c.bgReward))
                                }
                            }
                        }
                    }
                    if (shareError != null) Text(shareError, style = HacimType.caption, color = c.textError)
                }
                HacimButton(
                    if (shared) "Paylaşıldı" else "Paylaş", { shareOpen = true },
                    Modifier.fillMaxWidth().padding(bottom = HacimSpacing.x3xl),
                    style = HacimButtonStyle.Reward, icon = HacimIcons.Share, enabled = !shared, loading = sharing,
                )
            }
        }
    }
    if (shareOpen && workout != null) {
        // Figma 42:631: kart + "Sosyal akışa paylaş" / "Görsel olarak kaydet" / "Vazgeç".
        ShareCardDialog(ShareCardData.from(workout), onDismiss = { shareOpen = false }, onShareToFeed = onShare, sharing = sharing)
    }
}

/** Figma `ProgressSegment` dizisi: her tekrar bir parça, hatalı tekrar mercan. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetRow(set: SetDetailDto) {
    val c = HacimTheme.colors
    val clean = set.reps.count { it.formErrors.isEmpty() }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text("Set ${set.index}", style = HacimType.bodyMStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
            Text("$clean/${set.reps.size} temiz", style = HacimType.caption, color = c.textSecondary)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            set.reps.forEach { r ->
                Box(Modifier.size(11.dp, 8.dp).clip(RoundedCornerShape(HacimRadius.sm)).background(if (r.formErrors.isEmpty()) c.bgBrand else c.bgReward))
            }
        }
    }
}

private data class ErrorStat(val name: String, val count: Int, val sets: List<Int>)

private fun errorStats(sets: List<SetDetailDto>): List<ErrorStat> =
    sets.flatMap { s -> s.reps.flatMap { r -> r.formErrors.map { it to s.index } } }
        .groupBy({ it.first }, { it.second })
        .map { (name, setNos) -> ErrorStat(name, setNos.size, setNos.distinct().sorted()) }
        .sortedByDescending { it.count }

private fun signed(n: Int) = if (n >= 0) "+$n" else "−${-n}"

private fun signedTime(sec: Long): String {
    val a = kotlin.math.abs(sec)
    return (if (sec >= 0) "+" else "−") + "%d:%02d".format(a / 60, a % 60)
}

private fun sessionLabel(hour: Int): String = when (hour) {
    in 5..11 -> "Sabah seansı"
    in 12..16 -> "Öğlen seansı"
    in 17..21 -> "Akşam seansı"
    else -> "Gece seansı"
}
