package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.bitirmeprojesi.trainerasistant.core.health.ExerciseEnergy
import com.bitirmeprojesi.trainerasistant.core.health.HealthMetrics
import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.workout.CompletedSet
import com.bitirmeprojesi.trainerasistantmobile.R
import java.util.Locale
import kotlin.math.roundToInt

/** "2.4" — bir ondalik, cihazin ayraciyla. */
internal fun formatOneDecimal(value: Float): String =
    String.format(Locale.getDefault(), "%.1f", value)

/**
 * Set kapandiginda gosterilen ozet.
 *
 * NEDEN SET SONUNDA, TEKRAR SONUNDA DEGIL:
 * Tekrar sirasinda kullanici ekrani goremiyor (yere bakiyor) — o an gorsel bilgi
 * bosa gider, sesli kocluk onun isi. Set bittiginde ise kullanici dogruluyor ve
 * nefesleniyor; DEGERLENDIRME icin dogru an tam burasi.
 *
 * NE GOSTERILIYOR: sayi, sure, ve varsa hangi hatanin kac kez tekrarlandigi.
 * Hata YOKSA bunu acikca soyluyoruz — "hata yok" bilgisi, hata listesi kadar
 * degerli ve kullaniciya dogru yaptigini soylemeyen bir koc eksik kocluk yapar.
 */
@Composable
fun SetSummaryCard(
    set: CompletedSet,
    /** Kalori tahmini icin — profil kilosu. `null` ise kalori GOSTERILMEZ. */
    weightKg: Float?,
    /** MET secimi egzersize gore degisiyor (bkz. `ExerciseEnergy`). */
    exerciseId: String,
    modifier: Modifier = Modifier,
    /**
     * Bu setin oynatilabilir tekrarlari — `repIndex` kumesi.
     *
     * Nokta ancak klibi VARSA tiklanabilir. Butun hatali noktalari tiklanabilir
     * gostermek, tamponun kacirdigi bir tekrarda bos bir pencere acardi; tiklanan
     * seyin bir sey yapmamasi, tiklanamaz olmasindan kotu.
     */
    replayableReps: Set<Int> = emptySet(),
    onReplayRep: (Int) -> Unit = {},
    /** D2 — bu sette hem hatalı hem temiz bir referans tekrar varsa `true`. */
    canCompare: Boolean = false,
    onCompare: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(34.dp))
            .background(NabizColors.Card)
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(
            text = stringResource(R.string.set_summary_title, set.index),
            color = Color.White,
            fontFamily = NabizDisplay,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
        )

        // Iki sayi yan yana, esit genislikte — tasarimdaki hali.
        Row(modifier = Modifier.fillMaxWidth()) {
            SummaryStat(
                value = set.repCount.toString(),
                caption = stringResource(R.string.set_summary_reps),
                modifier = Modifier.weight(1f),
            )
            SummaryStat(
                value = "${set.durationSeconds.roundToInt()} sn",
                caption = stringResource(R.string.set_summary_duration_label),
                modifier = Modifier.weight(1f),
            )
        }

        // ★ ANTRENMAN ORTASINDA KISA KALIYOR ★
        // Kalori ve tempo tek satirda, yan yana. Ayrintili dokum (set set
        // hareket araligi, hata dagilimi) antrenman BITTIGINDE acilan ozet
        // ekraninda — kullanici set arasinda uzun bir kart okumamali.
        QuickMetrics(set = set, weightKg = weightKg, exerciseId = exerciseId)

        RepDots(set, replayableReps = replayableReps, onReplayRep = onReplayRep)

        val errors = set.errorCounts()
        if (errors.isEmpty()) {
            Text(
                text = stringResource(R.string.set_summary_clean),
                color = NabizColors.Accent,
                fontFamily = NabizBody,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                errors.entries.sortedBy { it.key.priority }.forEach { (error, count) ->
                    ErrorRow(labelRes = formErrorLabel(error), count = count)
                }
            }
            if (canCompare) {
                Text(
                    text = "Temiz tekrarla karşılaştır",
                    color = NabizColors.Accent,
                    fontFamily = NabizBody,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onCompare)
                        .padding(vertical = 4.dp),
                )
            }
        }
    }
}

/**
 * Kalori, tempo ve hareket araligi — tek satir.
 *
 * ★ UCU DE ZATEN OLCULEN VERIDEN GELIYOR ★
 * `CompletedRep` her tekrarin suresini, inis/cikis ayrimini ve hareket araligini
 * (`rom`) tasiyor; bunlar bugune kadar kaydediliyor ama HICBIR YERDE
 * gosterilmiyordu. Yarim tekrar yapan kullanici sayiyi aliyor ama kimse ona
 * sig indigini soylemiyordu.
 *
 * ★ KALORI KILO YOKSA HIC CIZILMIYOR ★
 * Varsayilan bir kilo atamak (ornegin 70 kg) tamamen hayali bir sayi uretirdi.
 * Sayiyi gostermemek, yanlis gostermekten iyidir.
 */
@Composable
private fun QuickMetrics(
    set: CompletedSet,
    weightKg: Float?,
    exerciseId: String,
    modifier: Modifier = Modifier,
) {
    val kcal = HealthMetrics.estimatedCalories(
        weightKg = weightKg,
        activeSeconds = set.durationSeconds,
        met = ExerciseEnergy.metFor(exerciseId),
    )
    val tempo = set.reps.takeIf { it.isNotEmpty() }
        ?.map { it.durationSeconds }?.average()?.toFloat()
    val rom = set.reps.takeIf { it.isNotEmpty() }
        ?.map { it.rom }?.average()?.toFloat()

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        kcal?.let {
            MiniStat(
                value = stringResource(R.string.set_summary_calories, it.roundToInt()),
                caption = stringResource(R.string.workout_summary_calories),
            )
        }
        tempo?.let {
            MiniStat(
                value = stringResource(R.string.set_summary_tempo, formatOneDecimal(it)),
                caption = stringResource(R.string.set_summary_tempo_label),
            )
        }
        rom?.let {
            MiniStat(
                value = stringResource(R.string.set_summary_rom, (it * 100).roundToInt()),
                caption = stringResource(R.string.set_summary_rom_label),
            )
        }
    }
}

@Composable
private fun MiniStat(value: String, caption: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = NabizColors.Accent,
            fontFamily = NabizDisplay,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = caption,
            color = Color.White.copy(alpha = 0.6f),
            fontFamily = NabizBody,
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun SummaryStat(value: String, caption: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            color = Color.White,
            fontFamily = NabizDisplay,
            fontSize = 38.sp,
            fontWeight = FontWeight.Black,
        )
        Text(
            text = caption,
            color = Color.White.copy(alpha = 0.6f),
            fontFamily = NabizBody,
            fontSize = 13.sp,
        )
    }
}

/**
 * Tekrar basina bir nokta — setin form haritasi.
 *
 * TASARIMIN ASIL YENILIGI BU. Onceki kart yalnizca "kalca dusmesi x2" diyordu;
 * bu satir HANGI tekrarlarda oldugunu da gosteriyor. Ayni bilgi antrenman
 * detayi ekraninda da var, orada kalici; burada anlik.
 *
 * Cok tekrarli setlerde noktalar sigmayabilir: `FlowRow` alt satira sariyor.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RepDots(
    set: CompletedSet,
    replayableReps: Set<Int>,
    onReplayRep: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val clean = set.repCount - set.repsWithErrors
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.set_summary_form),
                color = Color.White,
                fontFamily = NabizBody,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "$clean / ${set.repCount}",
                color = Color.White.copy(alpha = 0.6f),
                fontFamily = NabizBody,
                fontSize = 13.sp,
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            set.reps.forEach { rep ->
                val replayable = rep.index in replayableReps

                // ★ OYNATILABILIR NOKTA DAHA BUYUK ★
                // Tiklanabilirligi renk farkiyla anlatmak yeterli degil: noktalar
                // zaten renkle "hatali/temiz" diyor ve ucuncu bir renk anlami
                // bulanıklastirirdi. Boyut farki ayri bir kanal.
                Box(
                    modifier = Modifier
                        .size(if (replayable) 20.dp else 14.dp)
                        .clip(CircleShape)
                        .background(
                            if (rep.formErrors.isEmpty()) NabizColors.Accent
                            else ERROR_RED
                        )
                        .then(
                            if (replayable) {
                                Modifier.clickable { onReplayRep(rep.index) }
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (replayable) {
                        // Kucuk bir "oynat" ucgeni yerine nokta: 20dp'de ucgen
                        // okunmuyor ve dolu bir ic daire "buraya dokun" demeye
                        // yetiyor.
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                        )
                    }
                }
            }
        }

        if (replayableReps.isNotEmpty()) {
            Text(
                text = stringResource(R.string.replay_hint),
                color = Color.White.copy(alpha = 0.55f),
                fontFamily = NabizBody,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun ErrorRow(labelRes: Int, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ERROR_RED.copy(alpha = 0.12f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(labelRes, count),
            color = ERROR_RED,
            fontFamily = NabizBody,
            fontSize = 13.sp,
        )
    }
}

/**
 * Hata -> etiket metni. `internal` cunku oynatma penceresi de ayni metinleri
 * kullaniyor; iki ayri esleme, ayni hatanin iki yerde farkli yazilmasi demekti.
 */
internal fun formErrorLabel(error: FormError): Int = when (error) {
    FormError.HIP_SAG -> R.string.set_error_hip_sag
    FormError.HIP_PIKE -> R.string.set_error_hip_pike
    FormError.INSUFFICIENT_DEPTH -> R.string.set_error_depth
    FormError.PARTIAL_LOCKOUT -> R.string.set_error_lockout
    FormError.TOO_FAST -> R.string.set_error_too_fast
    FormError.INSUFFICIENT_FLEXION -> R.string.set_error_flexion
    FormError.INCOMPLETE_RETURN -> R.string.set_error_return
    FormError.FEET_LIFT -> R.string.set_error_feet_lift
    FormError.EXCESSIVE_FORWARD_LEAN -> R.string.set_error_forward_lean
    FormError.HEEL_LIFT -> R.string.set_error_heel_lift
    FormError.INCOMPLETE_EXTENSION -> R.string.set_error_extension
    FormError.NECK_PULL -> R.string.set_error_neck_pull
}

/** Hata rengi — B1/D2'de kurulan #FF8A80 konvansiyonuyla tutarli. */
private val ERROR_RED = Color(0xFFFF8A80)
