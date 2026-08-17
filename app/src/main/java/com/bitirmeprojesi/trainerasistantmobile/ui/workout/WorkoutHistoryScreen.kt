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
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Antrenman gecmisi.
 *
 * Her satir bir antrenman: tarih, tekrar/set sayisi ve HATALI TEKRAR SAYISI.
 * Son sutun bilincli — kullanici listeye bakip hangi antrenmanda zorlandigini
 * gorebilmeli, ayrintiya girmeden.
 */
@Composable
fun WorkoutHistoryScreen(
    onOpenWorkout: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutHistoryViewModel = hiltViewModel(),
) {
    val listState = rememberLazyListState()

    // Liste sonuna yaklasinca sonraki sayfayi iste. Esik 3 satir: kullanici
    // dibe varmadan yukleme baslasin, bekleme hissedilmesin.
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
            .background(FigmaColors.Background),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = FigmaDimens.ScreenPadding,
                end = FigmaDimens.ScreenPadding,
                top = 36.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BackButton(onClick = onBack)
                    Text(
                        text = "Antrenman geçmişi",
                        color = FigmaColors.OnDark,
                        fontFamily = MontserratAlternates,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        modifier = Modifier.padding(start = 14.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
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
                            color = FigmaColors.OnDark,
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
                        .padding(horizontal = FigmaDimens.ScreenPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = message,
                        color = FigmaColors.OnDark,
                        fontFamily = MontserratAlternates,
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
            .clip(RoundedCornerShape(18.dp))
            .background(FigmaColors.Surface.copy(alpha = 0.45f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = formatDate(item.startedAt),
                color = FigmaColors.OnDark,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            Text(
                text = "${item.totalReps} tekrar · ${item.totalSets} set",
                color = FigmaColors.Muted,
                fontFamily = MontserratAlternates,
                fontSize = 12.sp,
            )
        }

        // Hatali tekrar sayisi. Sifirsa VURGU RENGI, varsa uyari rengi —
        // listeye bakan kullanici hangi gun zorlandigini anlasin.
        val hasErrors = item.repsWithErrors > 0
        Text(
            text = if (hasErrors) "${item.repsWithErrors} hatalı" else "temiz",
            color = if (hasErrors) FigmaColors.Error else FigmaColors.Accent,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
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
            color = FigmaColors.OnDark,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
        )
        Text(
            text = "İlk antrenmanını tamamladığında burada görünecek.",
            color = FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
    }
}

private val dateFormatter = DateTimeFormatter.ofPattern("d MMMM · HH:mm", Locale("tr"))

private fun formatDate(epochMs: Long): String =
    dateFormatter.format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))
