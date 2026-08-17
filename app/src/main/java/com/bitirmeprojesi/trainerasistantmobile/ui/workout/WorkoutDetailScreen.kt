package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.RepDetailDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.SetDetailDto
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
 * Antrenman detayi — uygulamanin ASIL FARKI.
 *
 * Hicbir sayac uygulamasi "3. tekrarinda kalcan cokmustu" demiyor. Bunu
 * soyleyebilmemizin sebebi `reps` tablosunda TEKRAR BASINA bir satir tutmamiz;
 * bu ekran o semanin gorsel karsiligi.
 *
 * Tasarim: Figma "Workout · Antrenman Detayi".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutDetailScreen(
    workoutId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(workoutId) { viewModel.load(workoutId) }

    val workout = viewModel.workout

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FigmaColors.Background),
    ) {
        when {
            viewModel.loading && workout == null -> CircularProgressIndicator(
                color = FigmaColors.OnDark,
                strokeWidth = 2.dp,
                modifier = Modifier.align(Alignment.Center).size(32.dp),
            )

            viewModel.error != null && workout == null -> Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = FigmaDimens.ScreenPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = viewModel.error.orEmpty(),
                    color = FigmaColors.OnDark,
                    fontFamily = MontserratAlternates,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                PillButton(text = "Tekrar dene", onClick = viewModel::retry)
            }

            workout != null -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = FigmaDimens.ScreenPadding,
                    end = FigmaDimens.ScreenPadding,
                    top = 36.dp,
                    bottom = 32.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BackButton(onClick = onBack)
                        Text(
                            text = formatDate(workout.startedAt),
                            color = FigmaColors.OnDark,
                            fontFamily = MontserratAlternates,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(start = 14.dp),
                        )
                    }
                }

                item {
                    SummaryRow(
                        totalReps = workout.totalReps,
                        totalSets = workout.totalSets,
                        durationText = formatDuration(workout.startedAt, workout.endedAt),
                    )
                }

                item { FormQualityCard(sets = workout.sets) }

                items(workout.sets, key = { it.index }) { set ->
                    SetBlock(set)
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(totalReps: Int, totalSets: Int, durationText: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        listOf(
            totalReps.toString() to "tekrar",
            totalSets.toString() to "set",
            durationText to "süre",
        ).forEach { (value, caption) ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = value,
                    color = FigmaColors.OnDark,
                    fontFamily = MontserratAlternates,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                )
                Text(
                    text = caption,
                    color = FigmaColors.Muted,
                    fontFamily = MontserratAlternates,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

/**
 * Form kalitesi = hatasiz tekrar orani.
 *
 * SUNUCUDAN GELMIYOR, BURADA HESAPLANIYOR: turetilmis bir deger ve ham veriden
 * her zaman uretilebilir. Saklamak, tanimi degistigi gun eski kayitlari yanlis
 * yapardi.
 */
@Composable
private fun FormQualityCard(sets: List<SetDetailDto>) {
    val allReps = sets.flatMap { it.reps }
    val clean = allReps.count { it.formErrors.isEmpty() }
    val ratio = if (allReps.isEmpty()) 0f else clean.toFloat() / allReps.size

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(FigmaColors.Surface.copy(alpha = 0.5f))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Form kalitesi",
                color = FigmaColors.OnDark.copy(alpha = 0.8f),
                fontFamily = MontserratAlternates,
                fontSize = 14.sp,
            )
            Text(
                text = "%${(ratio * 100).toInt()}",
                color = FigmaColors.Accent,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(FigmaColors.OnDark.copy(alpha = 0.12f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(FigmaColors.Accent),
            )
        }
    }
}

/** Bir set: baslik + tekrar izgarasi + hangi tekrarda ne oldugu. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetBlock(set: SetDetailDto) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Set ${set.index}",
                color = FigmaColors.OnDark,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
            )
            Text(
                text = "${set.repCount} tekrar",
                color = FigmaColors.OnDark.copy(alpha = 0.55f),
                fontFamily = MontserratAlternates,
                fontSize = 13.sp,
            )
        }

        // HER HUCRE BIR TEKRAR. `FlowRow`: tekrar sayisi degiskken, sabit sutun
        // sayisi vermek 7 tekrarlik bir sette bos hucreler birakirdi.
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(FigmaColors.Surface.copy(alpha = 0.4f))
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            set.reps.forEach { rep -> RepCell(rep) }
        }

        val explanation = describeErrors(set.reps)
        if (explanation != null) {
            Text(
                text = explanation,
                color = FigmaColors.Error.copy(alpha = 0.9f),
                fontFamily = MontserratAlternates,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun RepCell(rep: RepDetailDto) {
    val hasError = rep.formErrors.isNotEmpty()
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (hasError) FigmaColors.Error.copy(alpha = 0.9f)
                else FigmaColors.Accent.copy(alpha = 0.85f)
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = rep.index.toString(),
            color = FigmaColors.Dark,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
        )
    }
}

/**
 * "3. ve 7. tekrar: kalca dusmesi" cumlesini uretir.
 *
 * Hata TURUNE gore grupluyor, tekrara gore degil: kullanicinin ogrenmesi
 * gereken sey hangi HATAYI yaptigi, hangi sirada oldugu ikincil.
 */
private fun describeErrors(reps: List<RepDetailDto>): String? {
    val byError = mutableMapOf<String, MutableList<Int>>()
    reps.forEach { rep ->
        rep.formErrors.forEach { error ->
            byError.getOrPut(error) { mutableListOf() }.add(rep.index)
        }
    }
    if (byError.isEmpty()) return null

    return byError.entries.joinToString("  ·  ") { (error, indexes) ->
        val list = when (indexes.size) {
            1 -> "${indexes[0]}."
            else -> indexes.dropLast(1).joinToString(", ") { "$it." } + " ve ${indexes.last()}."
        }
        "$list tekrar: ${formErrorLabel(error)}"
    }
}

/**
 * Sunucudan gelen enum adini Turkce metne cevirir.
 *
 * BILINMEYEN DEGER COKERTMEZ: sunucuya yeni bir hata turu eklendiginde ham ad
 * gosteriliyor. Kullanici anlamayabilir ama uygulama calismaya devam eder.
 */
private fun formErrorLabel(raw: String): String = when (raw) {
    "HIP_SAG" -> "kalça düşmesi"
    "INSUFFICIENT_DEPTH" -> "yetersiz derinlik"
    "HIP_PIKE" -> "kalça yukarıda"
    "ASYMMETRY" -> "asimetri"
    "TOO_FAST" -> "çok hızlı"
    else -> raw.lowercase(Locale.ROOT).replace('_', ' ')
}

private val dateFormatter = DateTimeFormatter.ofPattern("d MMMM · HH:mm", Locale("tr"))

private fun formatDate(epochMs: Long): String =
    dateFormatter.format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))

private fun formatDuration(startMs: Long, endMs: Long?): String {
    if (endMs == null) return "—"
    val totalSeconds = ((endMs - startMs) / 1000).coerceAtLeast(0)
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
