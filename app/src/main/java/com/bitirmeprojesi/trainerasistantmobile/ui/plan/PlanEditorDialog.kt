package com.bitirmeprojesi.trainerasistantmobile.ui.plan

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanItem
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.EXERCISE_OPTIONS
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimChip
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSheet
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

/**
 * Bir günün planına egzersiz ekler / günceller / çıkarır — Figma `Program / Plan düzenleyici` (33:499).
 *
 * `date` başlıktaki gün adı için; kaydı çağıran yapar (Bugün: `DashboardViewModel.savePlan`,
 * Program: `ScheduleViewModel.savePlan` — seçili gün). Sunucu günün TÜM listesini alıyor; bu sheet tek bir
 * egzersizi mevcut listeye birleştirip tam listeyi gönderir. Egzersiz başına tek kalem
 * (sunucu kuralı), yani aynı egzersizi seçmek var olanı günceller.
 *
 * ★ SET × TEKRAR ★ Plan modeli set tutmuyor, yalnız hedef tekrar. Set/tekrar girişi
 * kullanıcıya tanıdık birim sunmak için; kaydedilen hedef = set × tekrar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanEditorDialog(
    current: List<PlanItem>,
    saving: Boolean,
    onConfirm: (List<PlanItem>) -> Unit,
    onDismiss: () -> Unit,
    date: LocalDate = LocalDate.now(),
) {
    val c = HacimTheme.colors
    val context = LocalContext.current
    val titles = EXERCISE_OPTIONS.associate { it.id to stringResource(it.titleRes) }
    var exercise by remember {
        mutableStateOf(EXERCISE_OPTIONS.firstOrNull { o -> current.none { it.exerciseId == o.id } }?.id ?: EXERCISE_OPTIONS.first().id)
    }
    val existing = current.firstOrNull { it.exerciseId == exercise }
    var sets by remember(exercise) { mutableIntStateOf(3) }
    var reps by remember(exercise) { mutableIntStateOf(existing?.let { (it.targetReps + 2) / 3 }?.coerceAtLeast(1) ?: 15) }
    var time by remember(exercise) { mutableStateOf(existing?.scheduledTime) }
    val day = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale("tr")).replaceFirstChar { it.uppercase() }

    fun merged(keep: Boolean): List<PlanItem> {
        val others = current.filter { it.exerciseId != exercise }.map { it.copy(id = "") }
        return if (!keep) others else others + PlanItem(
            // Yeni kalemin id'si SUNUCUDA üretiliyor; burada boş geçiliyor.
            id = "", exerciseId = exercise, targetReps = (sets * reps).coerceIn(1, 1000),
            doneReps = 0, scheduledTime = time, completed = false,
        )
    }

    HacimSheet(onDismiss) {
        Text("Egzersiz ekle · $day", style = HacimType.h2, color = c.textPrimary)
        Column(verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm), verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
                EXERCISE_OPTIONS.forEach { o -> HacimChip(titles[o.id] ?: o.id, selected = o.id == exercise, onClick = { exercise = o.id }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
                StepBox("Set", "$sets", Modifier.weight(1f), onMinus = { sets = (sets - 1).coerceAtLeast(1) }, onPlus = { sets = (sets + 1).coerceAtMost(10) })
                StepBox("Tekrar", "$reps", Modifier.weight(1f), onMinus = { reps = (reps - 1).coerceAtLeast(1) }, onPlus = { reps = (reps + 1).coerceAtMost(100) })
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(HacimRadius.lg)).background(c.bgSurfaceMuted)
                        .clickable {
                            val t = time ?: LocalTime.of(19, 0)
                            TimePickerDialog(context, { _, h, m -> time = LocalTime.of(h, m) }, t.hour, t.minute, true).show()
                        }.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs),
                ) {
                    Text("Saat", style = HacimType.caption, color = c.textSecondary)
                    Text(time?.let { "%02d:%02d".format(it.hour, it.minute) } ?: "—", style = HacimType.h2, color = c.textPrimary)
                }
            }
            val equipment = when (exercise) {
                WorkoutRecord.BENCH_PRESS -> "barbell + bench"
                WorkoutRecord.DEADLIFT -> "barbell"
                else -> "ekipman gerekmez"
            }
            Text("${titles[exercise]} · $equipment · yan görüş · hedef ${sets * reps} tekrar", style = HacimType.caption, color = c.textSecondary)
            HacimButton(if (existing != null) "Planı güncelle" else "Plana ekle", { onConfirm(merged(keep = true)) }, Modifier.fillMaxWidth(), loading = saving)
            if (existing != null) {
                HacimButton("Plandan çıkar", { onConfirm(merged(keep = false)) }, Modifier.fillMaxWidth(), style = HacimButtonStyle.Ghost, enabled = !saving)
            }
        }
    }
}

/** Figma'daki Set/Tekrar kutusu + değeri değiştirmek için küçük −/+ (Figma'da etkileşim çizilmemiş). */
@Composable
private fun StepBox(label: String, value: String, modifier: Modifier, onMinus: () -> Unit, onPlus: () -> Unit) {
    val c = HacimTheme.colors
    Column(modifier.clip(RoundedCornerShape(HacimRadius.lg)).background(c.bgSurfaceMuted).padding(14.dp), verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs)) {
        Text(label, style = HacimType.caption, color = c.textSecondary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, style = HacimType.h2, color = c.textPrimary, modifier = Modifier.weight(1f))
            Tap(HacimIcons.Minus, "$label azalt", onMinus)
            Tap(HacimIcons.Plus, "$label artır", onPlus)
        }
    }
}

@Composable
private fun Tap(icon: ImageVector, cd: String, onClick: () -> Unit) {
    Icon(icon, cd, Modifier.clip(RoundedCornerShape(HacimRadius.sm)).clickable(onClick = onClick).padding(4.dp).size(16.dp), tint = HacimTheme.colors.iconSecondary)
}
