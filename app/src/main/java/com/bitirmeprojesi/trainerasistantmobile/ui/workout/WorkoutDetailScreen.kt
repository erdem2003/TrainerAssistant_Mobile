package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.RepDetailDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.SetDetailDto
import com.bitirmeprojesi.trainerasistantmobile.ui.components.BackButton
import com.bitirmeprojesi.trainerasistantmobile.ui.components.PillButton
import com.bitirmeprojesi.trainerasistantmobile.ui.components.PillButtonStyle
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
 * Antrenman detayi — Nabız (Figma node 75:69).
 *
 * NOT: Figma'da bir "TEKRARI OYNAT" CTA'si var ama gecmis bir antrenmanin
 * tekrarlarinda iskelet-oynatma icin veri (RepClip) tutulmuyor — o sadece
 * canli oturumun bellek-ici tamponunda var (bkz. `RepFrameBuffer`). Sahte bir
 * dugme koyup hicbir sey yapmamasi yerine bu turda BUTON EKLENMEDI; form
 * hatalari asagida tur BASINA gruplanmis liste olarak duruyor (mevcut
 * `SetBlock` tekrar-tekrar izgarasindan zaten turetilebilir bir goruntu).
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
    var shareDialogOpen by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NabizColors.Background),
    ) {
        when {
            viewModel.loading && workout == null -> CircularProgressIndicator(
                color = NabizColors.OnDark,
                strokeWidth = 2.dp,
                modifier = Modifier.align(Alignment.Center).size(32.dp),
            )

            viewModel.error != null && workout == null -> Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = NabizDimens.ScreenPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = viewModel.error.orEmpty(),
                    color = NabizColors.OnDark,
                    fontFamily = NabizBody,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                PillButton(text = "Tekrar dene", onClick = viewModel::retry)
            }

            workout != null -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = NabizDimens.ScreenPadding,
                    end = NabizDimens.ScreenPadding,
                    top = 36.dp,
                    bottom = 32.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BackButton(onClick = onBack)
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "${formatEyebrowDate(workout.startedAt)} · ${exerciseLabel(workout.exerciseId).uppercase(Locale.getDefault())}",
                        color = NabizColors.MutedMore,
                        fontFamily = NabizBody,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = sessionLabel(workout.startedAt),
                        color = NabizColors.OnDark,
                        fontFamily = NabizDisplay,
                        fontWeight = FontWeight.Black,
                        fontSize = 30.sp,
                    )
                }

                item {
                    val allReps = workout.sets.flatMap { it.reps }
                    val clean = allReps.count { it.formErrors.isEmpty() }
                    val ratio = if (allReps.isEmpty()) 0f else clean.toFloat() / allReps.size
                    SummaryRow(
                        totalReps = workout.totalReps,
                        durationText = formatDuration(workout.startedAt, workout.endedAt),
                        cleanPercent = (ratio * 100).toInt(),
                    )
                }

                item {
                    // Faz S4 (ADR 0014): paylaşıldıktan sonra buton "Paylaşıldı"
                    // metnine döner ve devre dışı kalır — aynı workout_id ikinci
                    // kez paylaşılamıyor (backend'in doğal anahtarı zaten bunu
                    // reddediyor, ama tekrar tekrar denemeye izin vermek yerine
                    // burada da kapatmak daha net).
                    PillButton(
                        text = if (viewModel.shared) "Paylaşıldı" else "Arkadaşlarla paylaş",
                        onClick = { shareDialogOpen = true },
                        enabled = !viewModel.shared,
                        loading = viewModel.sharing,
                        style = PillButtonStyle.Secondary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (viewModel.shareError != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = viewModel.shareError.orEmpty(),
                            color = NabizColors.Error,
                            fontFamily = NabizBody,
                            fontSize = 12.sp,
                        )
                    }
                }

                val errorCounts = countErrorsByType(workout.sets)
                if (errorCounts.isNotEmpty()) {
                    item {
                        Text(
                            text = "FORM HATALARI",
                            color = NabizColors.Muted,
                            fontFamily = NabizBody,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                        )
                    }
                    items(errorCounts.entries.toList(), key = { it.key }) { (error, count) ->
                        ErrorRow(label = formErrorLabel(error), count = count)
                    }
                }

                items(workout.sets, key = { it.index }) { set ->
                    SetBlock(set)
                }
            }
        }

        if (shareDialogOpen) {
            ShareToFeedDialog(
                sharing = viewModel.sharing,
                onConfirm = { note ->
                    viewModel.share(note)
                },
                onDismiss = { shareDialogOpen = false },
            )
        }
    }

    // Paylaşım başarılı olunca diyalog KENDİLİĞİNDEN kapanır — kullanıcının
    // "Paylaşıldı" halini görüp elle kapatması gerekmez.
    LaunchedEffect(viewModel.shared) {
        if (viewModel.shared) shareDialogOpen = false
    }
}

@Composable
private fun ShareToFeedDialog(
    sharing: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var note by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(NabizColors.Card)
                .padding(22.dp),
        ) {
            Text(
                text = "Arkadaşlarla paylaş",
                color = NabizColors.OnDark,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Bu antrenman kartı Sosyal sekmesindeki feed'de arkadaşlarına görünür.",
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(16.dp))
            TextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("Bir not ekle (opsiyonel)") },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = NabizColors.Background,
                    unfocusedContainerColor = NabizColors.Background,
                    focusedTextColor = NabizColors.OnDark,
                    unfocusedTextColor = NabizColors.OnDark,
                    cursorColor = NabizColors.Accent,
                    focusedIndicatorColor = NabizColors.Accent,
                    unfocusedIndicatorColor = NabizColors.IconInactive,
                ),
            )
            Spacer(Modifier.height(18.dp))
            PillButton(
                text = "Paylaş",
                onClick = { onConfirm(note) },
                loading = sharing,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SummaryRow(totalReps: Int, durationText: String, cleanPercent: Int) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(
            Triple(totalReps.toString(), "TOPLAM TEKRAR", false),
            Triple(durationText, "SÜRE", false),
            Triple("%$cleanPercent", "TEMİZ ORAN", true),
        ).forEach { (value, caption, highlight) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(NabizDimens.CardRadius))
                    .background(NabizColors.Card)
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = value,
                    color = if (highlight) NabizColors.Accent else NabizColors.OnDark,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = caption,
                    color = NabizColors.MutedMore,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ErrorRow(label: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(NabizColors.Card)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = NabizColors.OnDark.copy(alpha = 0.85f),
            fontFamily = NabizBody,
            fontSize = 13.sp,
        )
        Text(
            text = "$count tekrar",
            color = NabizColors.MutedMore,
            fontFamily = NabizBody,
            fontSize = 13.sp,
        )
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
                color = NabizColors.OnDark,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
            )
            Text(
                text = "${set.repCount} tekrar",
                color = NabizColors.OnDark.copy(alpha = 0.55f),
                fontFamily = NabizBody,
                fontSize = 13.sp,
            )
        }

        androidx.compose.foundation.layout.FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(NabizColors.Card)
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            set.reps.forEach { rep -> RepCell(rep) }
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
            .background(if (hasError) NabizColors.Error.copy(alpha = 0.9f) else NabizColors.Accent.copy(alpha = 0.85f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = rep.index.toString(),
            color = NabizColors.Background,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
        )
    }
}

private fun countErrorsByType(sets: List<SetDetailDto>): Map<String, Int> {
    val counts = mutableMapOf<String, Int>()
    sets.forEach { set ->
        set.reps.forEach { rep ->
            rep.formErrors.forEach { error -> counts[error] = (counts[error] ?: 0) + 1 }
        }
    }
    return counts
}

/**
 * Sunucudan gelen enum adini Turkce metne cevirir.
 *
 * BILINMEYEN DEGER COKERTMEZ: sunucuya yeni bir hata turu eklendiginde ham ad
 * gosteriliyor. Kullanici anlamayabilir ama uygulama calismaya devam eder.
 */
private fun formErrorLabel(raw: String): String = when (raw) {
    "HIP_SAG" -> "Kalça sarkması"
    "INSUFFICIENT_DEPTH" -> "Yetersiz derinlik"
    "HIP_PIKE" -> "Kalça yukarıda"
    "ASYMMETRY" -> "Asimetri"
    "TOO_FAST" -> "Çok hızlı"
    "NECK_PULL" -> "Boyun çekme"
    else -> raw.lowercase(Locale.ROOT).replace('_', ' ').replaceFirstChar { it.titlecase(Locale.getDefault()) }
}

private val eyebrowDateFormatter = DateTimeFormatter.ofPattern("d MMMM", Locale("tr")).let {
    { epochMs: Long -> it.format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())).uppercase(Locale("tr")) }
}

private fun formatEyebrowDate(epochMs: Long): String = eyebrowDateFormatter(epochMs)

/** Saat dilimine gore turetilmis seans etiketi — uydurma degil, gercek saatten hesaplaniyor. */
private fun sessionLabel(epochMs: Long): String {
    val hour = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).hour
    return when (hour) {
        in 5..11 -> "Sabah seansı"
        in 12..16 -> "Öğlen seansı"
        in 17..21 -> "Akşam seansı"
        else -> "Gece seansı"
    }
}

private fun formatDuration(startMs: Long, endMs: Long?): String {
    if (endMs == null) return "—"
    val minutes = ((endMs - startMs) / 1000).coerceAtLeast(0) / 60
    return if (minutes == 0L) "<1dk" else "${minutes}dk"
}
