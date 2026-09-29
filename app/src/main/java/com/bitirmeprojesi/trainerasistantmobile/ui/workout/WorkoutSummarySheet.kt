package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import com.bitirmeprojesi.trainerasistant.core.workout.FormScore
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistant.core.health.ExerciseEnergy
import com.bitirmeprojesi.trainerasistant.core.health.HealthMetrics
import com.bitirmeprojesi.trainerasistant.core.session.RepClip
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBanner
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBannerType
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimFullScreenDialog
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimListGroup
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimListItem
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimStatTile
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimStatTone
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSwitch
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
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
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutSummarySheet(
    record: WorkoutRecord,
    /** Profil kilosu. `null` ise kalori gösterilmez. */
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
    /** Misafir modu: doluysa paylaşım yerine "hesap aç, kaydet" gösterilir. */
    onSignUp: (() -> Unit)? = null,
    /** Sunucu kaydı yazarken bu antrenmanı kişisel form rekoru saydı. */
    personalRecord: Boolean = false,
) {
    // Figma `Sonrası / Antrenman özeti` (40:323): tam ekran, iki anahtar, "Paylaş ve bitir".
    val c = HacimTheme.colors
    val activeSeconds = record.sets.fold(0f) { acc, set -> acc + set.durationSeconds }
    val kcal = HealthMetrics.estimatedCalories(weightKg = weightKg, activeSeconds = activeSeconds, met = ExerciseEnergy.metFor(record.exerciseId))
    val repsWithErrors = record.sets.sumOf { it.repsWithErrors }
    val cleanPct = if (record.totalReps > 0) ((record.totalReps - repsWithErrors) * 100f / record.totalReps).roundToInt() else 0
    var shareFeed by remember { mutableStateOf(true) }
    var includeClip by remember { mutableStateOf(errorClips.isNotEmpty()) }
    var showShareCard by remember { mutableStateOf(false) }
    // Paylaşım başarılı olunca ekran kendiliğinden kapanır ("Paylaş ve bitir").
    var finishAfterShare by remember { mutableStateOf(false) }
    LaunchedEffect(sharedToFeed, finishAfterShare) { if (sharedToFeed && finishAfterShare) onDismiss() }

    if (showShareCard) {
        ShareCardDialog(ShareCardData.from(record), onDismiss = { showShareCard = false })
    }

    HacimFullScreenDialog(onDismiss, lightBars = true) {
        Column(Modifier.fillMaxSize().background(c.bgCanvas).systemBarsPadding().padding(horizontal = HacimSpacing.screen)) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = HacimSpacing.md, bottom = HacimSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
            ) {
                Text("Antrenman bitti", style = HacimType.caption, color = c.textSecondary)
                Text("${exerciseLabel(record.exerciseId)} · ${record.totalSets} set", style = HacimType.h1, color = c.textPrimary)
                FormScore.of(record)?.let { score -> FormScoreCard(score, personalRecord) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HacimStatTile("${record.totalReps}", "tekrar", "${record.totalSets} sette", Modifier.weight(1f), tone = HacimStatTone.Brand)
                    HacimStatTile("%$cleanPct", "temiz", if (repsWithErrors == 0) "hatasız" else "$repsWithErrors hatalı", Modifier.weight(1f), tone = HacimStatTone.BrandSubtle)
                    val secs = activeSeconds.roundToInt()
                    HacimStatTile("%d:%02d".format(secs / 60, secs % 60), "süre", kcal?.let { "~${it.roundToInt()} kcal" } ?: "aktif", Modifier.weight(1f))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    record.sets.flatMap { it.reps }.forEach { rep ->
                        Box(Modifier.size(17.dp, 10.dp).clip(RoundedCornerShape(HacimRadius.sm)).background(if (rep.formErrors.isEmpty()) c.bgBrand else c.bgReward))
                    }
                }
                Text(
                    record.sets.joinToString(" · ") { "Set ${it.index} · ${it.repCount - it.repsWithErrors}/${it.repCount}" } + " temiz",
                    style = HacimType.caption, color = c.textSecondary,
                )
                romDropHint(record)?.let { drop -> Text(stringResource(R.string.workout_summary_rom_drop, drop), style = HacimType.caption, color = c.textReward) }
                if (onSignUp != null) {
                    HacimBanner(
                        HacimBannerType.Info, "Bu antrenman henüz kaydedilmedi",
                        "Hesap açarsan ilerlemen, serin ve form geçmişin saklanır. Bu antrenman da ilk kaydın olur.",
                    )
                } else HacimListGroup {
                    HacimListItem(
                        "Sosyal akışa paylaş", subtitle = "Arkadaşların antrenman kartını görür", leadingIcon = HacimIcons.People,
                        onClick = { if (!sharedToFeed) shareFeed = !shareFeed },
                        trailing = { HacimSwitch(shareFeed, { shareFeed = it }, enabled = !sharedToFeed) },
                    )
                    if (errorClips.isNotEmpty()) {
                        HacimListItem(
                            "Hatalı tekrarın iskelet klibini ekle", subtitle = "Yalnız eklem noktaları · görüntü yok (ADR 0015)", leadingIcon = HacimIcons.Replay,
                            onClick = { if (shareFeed && !sharedToFeed) includeClip = !includeClip },
                            trailing = { HacimSwitch(includeClip && shareFeed, { includeClip = it }, enabled = shareFeed && !sharedToFeed) },
                        )
                    }
                    HacimListItem("Görsel kart olarak paylaş", subtitle = "PNG kartı başka bir uygulamaya gönder", leadingIcon = HacimIcons.Share, onClick = { showShareCard = true })
                }
                if (shareToFeedError != null) {
                    HacimBanner(HacimBannerType.Error, "Paylaşılamadı", shareToFeedError, actionLabel = "Tamam", onAction = onDismissShareToFeedError)
                }
            }
            if (onSignUp != null) {
                HacimButton("Hesap aç, kaydet", onSignUp, Modifier.fillMaxWidth(), icon = HacimIcons.ArrowRight)
                HacimButton("Kaydetmeden çık", onDismiss, Modifier.fillMaxWidth().padding(top = HacimSpacing.sm, bottom = HacimSpacing.lg), style = HacimButtonStyle.Ghost)
            } else if (shareFeed && !sharedToFeed) {
                HacimButton(
                    "Paylaş ve bitir",
                    {
                        finishAfterShare = true
                        onShareToFeed("", if (includeClip) errorClips.firstOrNull() else null)
                    },
                    Modifier.fillMaxWidth(), style = HacimButtonStyle.Reward, icon = HacimIcons.Share, loading = sharingToFeed,
                )
                HacimButton("Paylaşmadan bitir", onDismiss, Modifier.fillMaxWidth().padding(top = HacimSpacing.sm, bottom = HacimSpacing.lg), style = HacimButtonStyle.Ghost, enabled = !sharingToFeed)
            } else {
                HacimButton(if (sharedToFeed) "Paylaşıldı · bitir" else "Bitir", onDismiss, Modifier.fillMaxWidth().padding(bottom = HacimSpacing.lg))
            }
        }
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

/** Form puanı (0-100): hatasız ve tam hareket açıklığıyla yapılan tekrarların payı. */
@Composable
private fun FormScoreCard(score: Int, personalRecord: Boolean) {
    val c = HacimTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.xl))
            .background(if (personalRecord) c.bgRewardSubtle else c.bgSurface).padding(HacimSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
    ) {
        Text("$score", style = HacimType.displayL, color = if (personalRecord) c.textReward else c.textBrand)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs)) {
            Text("Form puanı", style = HacimType.h3, color = c.textPrimary)
            Text(
                if (personalRecord) "Kişisel rekor! Bu egzersizde en iyi formun."
                else "Hatasız ve tam açıklıkta yapılan tekrarlar puanı yükseltir.",
                style = HacimType.caption, color = c.textSecondary,
            )
        }
    }
}


