package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bitirmeprojesi.trainerasistant.core.health.ExerciseEnergy
import com.bitirmeprojesi.trainerasistant.core.health.HealthMetrics
import com.bitirmeprojesi.trainerasistant.core.session.RepClip
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.social.ShareToFeedWithClipDialog
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import kotlin.math.roundToInt

/**
 * Antrenman bittiginde acilan ozet.
 *
 * ★ NEDEN AYRI BIR EKRAN ★
 * Set karti antrenman SIRASINDA gorunuyor ve kisa kalmak zorunda — kullanici
 * set arasinda nefesleniyor, uzun bir dokum okumuyor. Antrenman bittiginde ise
 * degerlendirme zamani: butun setler yan yana, hangi sette hareket araliginin
 * dustugu, toplam kalori.
 *
 * Onceki halde antrenman bitince yalnizca bir yukleme bandi cikiyordu; yapilan
 * isin ozeti hicbir yerde gorunmuyordu.
 *
 * ★ SET SET HAREKET ARALIGI ASIL KATKI ★
 * "3. sette %72'ye dustu" bilgisi, tekrar sayisinin soylemedigi seyi soyluyor:
 * kullanici yoruldukca sig iniyor ama sayac hala tekrar sayiyor. Bu veri
 * (`rom`) bugune kadar kaydediliyordu ve hicbir yerde gosterilmiyordu.
 */
@Composable
fun WorkoutSummarySheet(
    record: WorkoutRecord,
    /** Profil kilosu. `null` ise kalori yerine sebebi yaziliyor. */
    weightKg: Float?,
    onDismiss: () -> Unit,
    /** ADR 0014 Faz S4 + ADR 0015 Faz S11 — `CameraPreview`'ın bu antrenmanın
     * SON setinden gelen hatalı tekrar klipleri. Yalnızca bu ekranda anlamlı:
     * geçmiş antrenmanlarda klip verisi zaten bellekte kalmıyor. */
    errorClips: List<RepClip> = emptyList(),
    sharingToFeed: Boolean = false,
    sharedToFeed: Boolean = false,
    shareToFeedError: String? = null,
    onShareToFeed: (note: String, clip: RepClip?) -> Unit = { _, _ -> },
    onDismissShareToFeedError: () -> Unit = {},
) {
    val activeSeconds = record.sets.fold(0f) { acc, set -> acc + set.durationSeconds }
    val kcal = HealthMetrics.estimatedCalories(
        weightKg = weightKg,
        activeSeconds = activeSeconds,
        met = ExerciseEnergy.metFor(record.exerciseId),
    )
    val repsWithErrors = record.sets.sumOf { it.repsWithErrors }
    var showShareCard by remember { mutableStateOf(false) }
    var showShareToFeed by remember { mutableStateOf(false) }

    if (showShareCard) {
        ShareCardDialog(
            record = record,
            weightKg = weightKg,
            isPersonalRecord = false,
            onDismiss = { showShareCard = false },
        )
    }

    if (showShareToFeed) {
        ShareToFeedWithClipDialog(
            sharing = sharingToFeed,
            availableClips = errorClips,
            onConfirm = { note, clip -> onShareToFeed(note, clip) },
            onDismiss = { showShareToFeed = false },
        )
    }

    // Paylaşım başarılı olunca diyalog kendiliğinden kapanır — kullanıcının
    // "paylaşıldı" halini görüp elle kapatması gerekmez.
    LaunchedEffect(sharedToFeed) {
        if (sharedToFeed) showShareToFeed = false
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(SHEET_BG)
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.workout_summary_title),
                color = NabizColors.OnDark,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
            )

            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth()) {
                BigStat(
                    record.totalReps.toString(),
                    stringResource(R.string.workout_summary_reps),
                    Modifier.weight(1f),
                )
                BigStat(
                    record.totalSets.toString(),
                    stringResource(R.string.workout_summary_sets),
                    Modifier.weight(1f),
                )
                BigStat(
                    formatMinutes(activeSeconds),
                    stringResource(R.string.workout_summary_duration),
                    Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(18.dp))
            if (kcal != null) {
                Text(
                    text = stringResource(R.string.set_summary_calories, kcal.roundToInt()),
                    color = NabizColors.Accent,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                )
                Text(
                    text = stringResource(R.string.metric_calories_caveat),
                    color = NabizColors.Muted,
                    fontFamily = NabizDisplay,
                    fontSize = 10.sp,
                )
            } else {
                // Sayiyi uydurmak yerine NEDEN yok oldugunu yaziyoruz; kullanici
                // eksigi kapatabilsin.
                Text(
                    text = stringResource(R.string.workout_summary_no_weight),
                    color = NabizColors.Muted,
                    fontFamily = NabizDisplay,
                    fontSize = 12.sp,
                )
            }

            Spacer(Modifier.height(20.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                record.sets.forEach { set ->
                    val rom = set.reps.takeIf { it.isNotEmpty() }
                        ?.map { it.rom }?.average()?.toFloat() ?: 0f
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(NabizColors.Card.copy(alpha = 0.5f))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.workout_summary_set_row, set.index),
                            color = NabizColors.OnDark,
                            fontFamily = NabizDisplay,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                        )
                        Text(
                            text = stringResource(
                                R.string.workout_summary_set_detail,
                                set.repCount,
                                (rom * 100).roundToInt(),
                            ),
                            color = NabizColors.Muted,
                            fontFamily = NabizDisplay,
                            fontSize = 12.sp,
                        )
                    }
                }
            }

            romDropHint(record)?.let { drop ->
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.workout_summary_rom_drop, drop),
                    color = NabizColors.Error,
                    fontFamily = NabizDisplay,
                    fontSize = 12.sp,
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = if (repsWithErrors == 0) {
                    stringResource(R.string.workout_summary_clean)
                } else {
                    stringResource(R.string.workout_summary_errors, repsWithErrors)
                },
                color = if (repsWithErrors == 0) NabizColors.Accent else NabizColors.Error,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
            )

            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(NabizColors.Card)
                    .clickable(onClick = { showShareCard = true })
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.workout_summary_share),
                    color = NabizColors.OnDark,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                )
            }

            // ADR 0014 (Faz S4) — `ShareCardDialog`'un ÜSTÜNDEKİ butondan farklı:
            // o cihazda bir PNG üretiyor, bu buton `social-service`'e gerçek
            // bir gönderi açıyor. Zaten paylaşıldıysa buton devre dışı kalır.
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(if (sharedToFeed) NabizColors.Card.copy(alpha = 0.4f) else NabizColors.Card)
                    .clickable(enabled = !sharedToFeed, onClick = { showShareToFeed = true })
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (sharedToFeed) "Sosyal feed'e paylaşıldı" else "Arkadaşlarla paylaş (Sosyal)",
                    color = if (sharedToFeed) NabizColors.Muted else NabizColors.OnDark,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                )
            }
            if (shareToFeedError != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = shareToFeedError,
                    color = NabizColors.Error,
                    fontFamily = NabizDisplay,
                    fontSize = 11.sp,
                )
            }

            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(NabizColors.Accent)
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.workout_summary_close),
                    color = NabizColors.Background,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun BigStat(value: String, caption: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = NabizColors.OnDark,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
        )
        Text(
            text = caption,
            color = NabizColors.Muted,
            fontFamily = NabizDisplay,
            fontSize = 11.sp,
        )
    }
}

/**
 * Son setin hareket araligi ilkinden anlamli olcude dustuyse kac puan dustugu.
 *
 * ESIK 8 PUAN: olcum gurultusu birkac puan oynatiyor ve her kucuk dususte uyari
 * vermek uyariyi anlamsizlastirirdi. Tek setlik antrenmanda karsilastirilacak
 * bir sey yok, `null` doner.
 */
private fun romDropHint(record: WorkoutRecord): Int? {
    if (record.sets.size < 2) return null
    fun romOf(index: Int): Float? = record.sets[index].reps
        .takeIf { it.isNotEmpty() }?.map { it.rom }?.average()?.toFloat()

    val first = romOf(0) ?: return null
    val last = romOf(record.sets.lastIndex) ?: return null
    val drop = ((first - last) * 100).roundToInt()
    return drop.takeIf { it >= MIN_ROM_DROP }
}

private fun formatMinutes(seconds: Float): String {
    val minutes = (seconds / 60f).roundToInt()
    return "$minutes dk"
}

private const val MIN_ROM_DROP = 8

/** Set kartiyla ayni zemin — ikisi arka arkaya goruluyor. */
private val SHEET_BG = androidx.compose.ui.graphics.Color(0xFF352F47)
