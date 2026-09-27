package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistant.core.health.ExerciseEnergy
import com.bitirmeprojesi.trainerasistant.core.health.HealthMetrics
import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.workout.CompletedSet
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBadge
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonSize
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTone
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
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
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetSummaryCard(
    set: CompletedSet,
    /** Kalori tahmini icin — profil kilosu. Karttan kalktı; imza çağıranlar için korunuyor. */
    @Suppress("UNUSED_PARAMETER") weightKg: Float?,
    /** MET secimi egzersize gore degisiyor. Karttan kalktı; imza korunuyor. */
    @Suppress("UNUSED_PARAMETER") exerciseId: String,
    modifier: Modifier = Modifier,
    /**
     * Bu setin oynatilabilir tekrarlari — `repIndex` kumesi.
     *
     * Parça ancak klibi VARSA tiklanabilir: tamponun kaçırdığı bir tekrarda boş
     * pencere açmak, tıklanan şeyin bir şey yapmamasından kötü.
     */
    replayableReps: Set<Int> = emptySet(),
    onReplayRep: (Int) -> Unit = {},
    /** D2 — bu sette hem hatalı hem temiz bir referans tekrar varsa `true`. */
    canCompare: Boolean = false,
    onCompare: () -> Unit = {},
) {
    // Figma `Sonrası / Set özeti` (40:181): beyaz kart, üç sayı, tekrar şeridi, hata satırları.
    val c = HacimTheme.colors
    val clean = set.repCount - set.repsWithErrors
    val cleanPct = if (set.repCount > 0) (clean * 100f / set.repCount).roundToInt() else 0
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.x3xl)).background(c.bgSurface).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Set ${set.index} tamam", style = HacimType.h2, color = c.textPrimary, modifier = Modifier.weight(1f))
            HacimBadge("%$cleanPct temiz", if (set.repsWithErrors == 0) HacimTone.Success else HacimTone.Brand)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            Tile("${set.repCount}", "tekrar", c.bgBrand, c.textOnBrand, Modifier.weight(1f))
            Tile("$clean", "temiz", c.bgBrandSubtle, c.textBrand, Modifier.weight(1f))
            Tile("${set.repsWithErrors}", "hatalı", c.bgRewardSubtle, c.textReward, Modifier.weight(1f))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            set.reps.forEach { rep ->
                val replayable = rep.index in replayableReps
                Box(
                    Modifier.size(17.dp, 10.dp).clip(RoundedCornerShape(HacimRadius.sm))
                        .background(if (rep.formErrors.isEmpty()) c.bgBrand else c.bgReward)
                        .then(if (replayable) Modifier.clickable { onReplayRep(rep.index) } else Modifier),
                )
            }
        }
        val errors = set.errorCounts()
        if (errors.isEmpty()) {
            Text(stringResource(R.string.set_summary_clean), style = HacimType.bodyMStrong, color = c.textSuccess)
        } else {
            errors.entries.sortedBy { it.key.priority }.forEach { (error, count) ->
                val reps = set.reps.filter { error in it.formErrors }.map { it.index }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.lg)).background(c.bgRewardSubtle).padding(horizontal = 14.dp, vertical = HacimSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(HacimIcons.Alert, null, Modifier.size(18.dp), tint = c.textReward)
                    Column(Modifier.weight(1f)) {
                        Text(com.bitirmeprojesi.trainerasistantmobile.ui.exercise.formErrorLabel(error.name), style = HacimType.bodyMStrong, color = c.textPrimary)
                        Text("×$count · tekrar ${reps.joinToString(", ")}", style = HacimType.caption, color = c.textSecondary)
                    }
                }
            }
        }
        val firstReplayable = set.reps.firstOrNull { it.index in replayableReps }?.index
        if (firstReplayable != null || canCompare) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (firstReplayable != null) {
                    HacimButton("Tekrarı oynat", { onReplayRep(firstReplayable) }, Modifier.weight(1f), style = HacimButtonStyle.Secondary, size = HacimButtonSize.M, icon = HacimIcons.Replay)
                }
                if (canCompare) {
                    HacimButton("Temizle karşılaştır", onCompare, Modifier.weight(1f), size = HacimButtonSize.M)
                }
            }
        }
    }
}

@Composable
private fun Tile(value: String, label: String, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(HacimRadius.lg)).background(bg).padding(horizontal = HacimSpacing.lg, vertical = HacimSpacing.md), verticalArrangement = Arrangement.spacedBy(HacimSpacing.x2s)) {
        Text(value, style = HacimType.numericM, color = fg)
        Text(label, style = HacimType.caption, color = fg.copy(alpha = 0.8f))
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


