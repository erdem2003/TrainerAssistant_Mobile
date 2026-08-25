package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WorkoutSummaryDto
import com.bitirmeprojesi.trainerasistantmobile.ui.components.BackButton
import com.bitirmeprojesi.trainerasistantmobile.ui.components.PillButton
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Antrenman gecmisi — Nabız (Figma node 75:91).
 *
 * Her satir bir antrenman: tarih, egzersiz, tekrar sayisi + sure. Sure
 * `endedAt - startedAt`'tan turetiliyor (uc taraf da bitmemis bir antrenmanda
 * `endedAt == null` olabilir, o zaman "—" gosterilir — uydurulmaz).
 */
@Composable
fun WorkoutHistoryScreen(
    onOpenWorkout: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutHistoryViewModel = hiltViewModel(),
) {
    val listState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= viewModel.items.lastIndex - 3 && viewModel.items.isNotEmpty()
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { shouldLoadMore }.collect { if (it) viewModel.loadMore() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NabizColors.Background),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = NabizDimens.ScreenPadding,
                end = NabizDimens.ScreenPadding,
                top = 36.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BackButton(onClick = onBack)
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Antrenman Geçmişi",
                    color = NabizColors.OnDark,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.Black,
                    fontSize = 26.sp,
                )
                Spacer(Modifier.height(14.dp))
            }

            items(viewModel.items, key = { it.id }) { item ->
                WorkoutRow(item = item, onClick = { onOpenWorkout(item.id) })
            }

            if (viewModel.loading) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = NabizColors.OnDark,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }

        if (viewModel.isEmpty) {
            EmptyState(modifier = Modifier.align(Alignment.Center))
        }

        viewModel.error?.let { message ->
            if (viewModel.items.isEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = NabizDimens.ScreenPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = message,
                        color = NabizColors.OnDark,
                        fontFamily = NabizBody,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(20.dp))
                    PillButton(text = "Tekrar dene", onClick = viewModel::refresh)
                }
            }
        }
    }
}

@Composable
private fun WorkoutRow(item: WorkoutSummaryDto, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NabizDimens.CardRadius))
            .background(NabizColors.Card)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = formatDate(item.startedAt),
                color = NabizColors.MutedMore,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = exerciseLabel(item.exerciseId),
                color = NabizColors.OnDark,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
            )
        }
        Text(
            text = "${item.totalReps} tekrar · ${formatDuration(item.startedAt, item.endedAt)}",
            color = NabizColors.MutedMore,
            fontFamily = NabizBody,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Henüz antrenman yok",
            color = NabizColors.OnDark,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
        )
        Text(
            text = "İlk antrenmanını tamamladığında burada görünecek.",
            color = NabizColors.Muted,
            fontFamily = NabizBody,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
    }
}

private val dateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale("tr"))

private fun formatDate(epochMs: Long): String =
    dateFormatter.format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))

private fun formatDuration(startMs: Long, endMs: Long?): String {
    if (endMs == null) return "—"
    val minutes = ((endMs - startMs) / 1000).coerceAtLeast(0) / 60
    return if (minutes == 0L) "<1dk" else "${minutes}dk"
}
