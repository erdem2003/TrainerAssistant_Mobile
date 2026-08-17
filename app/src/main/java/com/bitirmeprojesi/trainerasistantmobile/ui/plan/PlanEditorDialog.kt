package com.bitirmeprojesi.trainerasistantmobile.ui.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanItem
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.EXERCISE_OPTIONS
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates
import java.time.LocalTime

/**
 * Gunluk program duzenleyici.
 *
 * ★ HER EGZERSIZ HER ZAMAN LISTEDE, secilebilir/secilemez halde ★
 * "Egzersiz ekle" dugmesi + acilir liste de olabilirdi ama katalogda iki egzersiz
 * var; iki maddelik bir listeyi arkasina saklamak fazladan iki dokunus demekti.
 * Katalog buyudugunde (bes-alti egzersiz) bu yapinin degismesi gerekecek.
 *
 * SECILMEYEN EGZERSIZIN HEDEFI KORUNUYOR: kullanici mekigi kapatip tekrar acinca
 * yazdigi 8 geri geliyor. Sifirlamak, yanlislikla kapatmanin cezasi olurdu.
 */
@Composable
fun PlanEditorDialog(
    current: List<PlanItem>,
    saving: Boolean,
    onConfirm: (List<PlanItem>) -> Unit,
    onDismiss: () -> Unit,
) {
    // Egzersiz basina secim durumu ve hedef. `mutableStateMapOf` kullaniliyor
    // cunku iki ayri alan (secili mi, kac tekrar) egzersize gore degisiyor.
    val selected = remember {
        mutableStateMapOf<String, Boolean>().apply {
            EXERCISE_OPTIONS.forEach { option ->
                put(option.id, current.any { it.exerciseId == option.id })
            }
        }
    }
    val targets = remember {
        mutableStateMapOf<String, Int>().apply {
            EXERCISE_OPTIONS.forEach { option ->
                put(
                    option.id,
                    current.firstOrNull { it.exerciseId == option.id }?.targetReps
                        ?: DEFAULT_TARGET,
                )
            }
        }
    }
    val times = remember {
        mutableStateMapOf<String, LocalTime?>().apply {
            EXERCISE_OPTIONS.forEach { option ->
                put(option.id, current.firstOrNull { it.exerciseId == option.id }?.scheduledTime)
            }
        }
    }

    var showEmptyWarning by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(FigmaColors.Surface)
                .padding(20.dp),
        ) {
            Text(
                text = stringResource(R.string.plan_editor_title),
                color = FigmaColors.OnDark,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.plan_editor_subtitle),
                color = FigmaColors.Muted,
                fontFamily = MontserratAlternates,
                fontSize = 12.sp,
            )

            Spacer(Modifier.height(18.dp))
            // Katalog buyuyunce diyalog ekrani tasmasin.
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                EXERCISE_OPTIONS.forEach { option ->
                    ExerciseRow(
                        title = stringResource(option.titleRes),
                        selected = selected[option.id] == true,
                        target = targets[option.id] ?: DEFAULT_TARGET,
                        time = times[option.id],
                        onToggle = {
                            selected[option.id] = selected[option.id] != true
                            showEmptyWarning = false
                        },
                        onTargetChange = { targets[option.id] = it },
                        onTimeChange = { times[option.id] = it },
                    )
                }
            }

            if (showEmptyWarning) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.plan_editor_empty_warning),
                    color = FigmaColors.Error,
                    fontFamily = MontserratAlternates,
                    fontSize = 12.sp,
                )
            }

            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(
                        if (saving) FigmaColors.Accent.copy(alpha = 0.5f)
                        else FigmaColors.Accent,
                    )
                    .clickable(enabled = !saving) {
                        val items = EXERCISE_OPTIONS
                            .filter { selected[it.id] == true }
                            .map { option ->
                                PlanItem(
                                    // Yeni kalemin id'si SUNUCUDA uretiliyor;
                                    // burada bos gecmek zorundayiz ve yaniti
                                    // beklerken bu deger hicbir yerde
                                    // kullanilmiyor.
                                    id = "",
                                    exerciseId = option.id,
                                    targetReps = targets[option.id] ?: DEFAULT_TARGET,
                                    doneReps = 0,
                                    scheduledTime = times[option.id],
                                    completed = false,
                                )
                            }

                        // BOS PROGRAM KAYDEDILEBILIR OLMAMALI: sunucu bos listeyi
                        // kabul ediyor (programi silmenin yolu bu) ama kullanici
                        // "Kaydet"e basarken silmek istedigini soylememis olur.
                        if (items.isEmpty()) showEmptyWarning = true else onConfirm(items)
                    }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(
                        if (saving) R.string.plan_editor_saving else R.string.action_save,
                    ),
                    color = FigmaColors.Background,
                    fontFamily = MontserratAlternates,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }

            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = FigmaColors.Muted,
                    fontFamily = MontserratAlternates,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clickable(onClick = onDismiss)
                        .padding(8.dp),
                )
            }
        }
    }
}

@Composable
private fun ExerciseRow(
    title: String,
    selected: Boolean,
    target: Int,
    time: LocalTime?,
    onToggle: () -> Unit,
    onTargetChange: (Int) -> Unit,
    onTimeChange: (LocalTime?) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(FigmaColors.Dark)
            .then(
                if (selected) Modifier.border(
                    1.dp,
                    FigmaColors.Accent,
                    RoundedCornerShape(18.dp),
                ) else Modifier,
            )
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkmark(selected = selected, onClick = onToggle)
            Spacer(Modifier.size(12.dp))
            Text(
                text = title,
                color = if (selected) FigmaColors.OnDark else FigmaColors.Muted,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onToggle),
            )
        }

        // Hedef ve saat YALNIZCA secilince aciliyor: kapali bir egzersizin
        // yanindaki sayi, kaydedilecekmis gibi gorunurdu.
        if (selected) {
            Spacer(Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                StepButton("−") { onTargetChange((target - STEP).coerceAtLeast(MIN_TARGET)) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = target.toString(),
                        color = FigmaColors.Accent,
                        fontFamily = MontserratAlternates,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                    )
                    Text(
                        text = stringResource(R.string.plan_editor_reps),
                        color = FigmaColors.Muted,
                        fontFamily = MontserratAlternates,
                        fontSize = 10.sp,
                    )
                }
                StepButton("+") { onTargetChange((target + STEP).coerceAtMost(MAX_TARGET)) }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.plan_editor_time_label),
                color = FigmaColors.Muted,
                fontFamily = MontserratAlternates,
                fontSize = 11.sp,
            )
            Spacer(Modifier.height(8.dp))
            TimeStrip(selected = time, onSelect = onTimeChange)
        }
    }
}

/**
 * Planlanan saat secimi.
 *
 * TAM BIR SAAT SECICI YERINE SAAT BASI HAZIR DEGERLER: saat opsiyonel bir
 * susleme (alarm kurulmuyor, yalnizca kartta gorunuyor) ve referans tasarim da
 * "8am" / "4pm" gibi saat basi degerler kullaniyor. Dakika hassasiyeti icin
 * acilan bir secici, kazandirmadigi bir hassasiyet icin bir ekran daha eklerdi.
 */
@Composable
private fun TimeStrip(selected: LocalTime?, onSelect: (LocalTime?) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TimeChip(
            label = stringResource(R.string.plan_editor_time_none),
            active = selected == null,
            onClick = { onSelect(null) },
        )
        HOUR_PRESETS.forEach { hour ->
            val time = LocalTime.of(hour, 0)
            TimeChip(
                label = "%02d:00".format(hour),
                active = selected == time,
                onClick = { onSelect(time) },
            )
        }
    }
}

@Composable
private fun TimeChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) FigmaColors.Accent else FigmaColors.Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = if (active) FigmaColors.Background else FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
        )
    }
}

/** Secim isareti — dolu daire + tik. */
@Composable
private fun Checkmark(selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (selected) FigmaColors.Accent else FigmaColors.Surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Text(
                text = "✓",
                color = FigmaColors.Background,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(FigmaColors.Surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = FigmaColors.OnDark,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
        )
    }
}

/** 06:00 - 22:00 arasi saat basi. Disi, plan yapilacak bir saat degil. */
private val HOUR_PRESETS = (6..22).toList()

private const val DEFAULT_TARGET = 10
private const val STEP = 5

/** `plan_items_target_range` kisitiyla ayni (workout-service 003_plan.sql). */
private const val MIN_TARGET = 1
private const val MAX_TARGET = 1000
