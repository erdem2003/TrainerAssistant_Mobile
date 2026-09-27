package com.bitirmeprojesi.trainerasistantmobile.ui.schedule

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanDay
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanDayMark
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanItem
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.DashboardViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBadge
import com.bitirmeprojesi.trainerasistantmobile.ui.plan.PlanEditorDialog
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimEmptyState
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTone
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.hacimCard
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Program — Figma `07 — Program` (hafta · tamamlanan gün · kaçırılan · boş · yükleniyor).
 *
 * Gün tamamlanması SAKLANMAZ, kayıtlardan türetilir (ADR 0012) — ekran yalnızca
 * `PlanDay.completed` / `PlanDayMark`'ı gösterir, kendi hesaplamaz.
 */
data class ScheduleUi(
    val today: LocalDate,
    val selected: LocalDate,
    val weekStart: LocalDate,
    val marks: Map<LocalDate, PlanDayMark>,
    val day: PlanDay?,
    val error: String?,
)

@Composable
fun ScheduleScreen(
    dashboard: DashboardViewModel,
    modifier: Modifier = Modifier,
    viewModel: ScheduleViewModel = hiltViewModel(),
    onOpenTemplates: () -> Unit = {},
) {
    val today = remember { LocalDate.now() }
    var planDialog by remember { mutableStateOf(false) }
    // Sekmeye her girişte yeniden okunuyor: Bugün'de yapılan değişikliği bilmesi için.
    LaunchedEffect(Unit) { viewModel.refresh() }
    ScheduleContent(
        ui = ScheduleUi(today, viewModel.selected, viewModel.windowStart, viewModel.marks, viewModel.day, viewModel.error),
        onSelect = viewModel::select,
        onShiftWeek = viewModel::shiftWeeks,
        onAddExercise = { planDialog = true },
        onOpenTemplates = onOpenTemplates,
        modifier = modifier,
    )
    // Düzenleyici bu ekranın: SEÇİLİ güne yazar (kabuğunki her zaman bugüne yazıyor).
    if (planDialog) {
        val selected = viewModel.selected
        PlanEditorDialog(
            current = viewModel.day?.items.orEmpty(),
            saving = viewModel.savingPlan,
            onConfirm = { items ->
                viewModel.savePlan(items) {
                    planDialog = false
                    // Bugün değiştiyse Bugün sekmesinin kopyası da tazelensin.
                    if (selected == today) dashboard.refresh()
                }
            },
            onDismiss = { planDialog = false },
            date = selected,
        )
    }
}

@Composable
fun ScheduleContent(
    ui: ScheduleUi,
    onSelect: (LocalDate) -> Unit,
    onShiftWeek: (Long) -> Unit,
    onAddExercise: () -> Unit,
    onOpenTemplates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = HacimTheme.colors
    val tr = Locale("tr")
    Column(
        modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = HacimSpacing.screen, end = HacimSpacing.screen, bottom = HacimSpacing.x2xl),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
    ) {
        Row(Modifier.fillMaxWidth().height(72.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Program", style = HacimType.h1, color = c.textPrimary, modifier = Modifier.weight(1f))
            HacimIconButton(HacimIcons.ChevronLeft, "Önceki hafta", { onShiftWeek(-1) })
            Box(Modifier.width(HacimSpacing.sm))
            HacimIconButton(HacimIcons.ChevronRight, "Sonraki hafta", { onShiftWeek(1) })
        }
        WeekStrip(ui, onSelect)

        val dayTitle = (if (ui.selected == ui.today) "Bugün · " else "") +
            ui.selected.format(DateTimeFormatter.ofPattern(if (ui.selected == ui.today) "d MMMM" else "d MMMM · EEEE", tr))
        val day = ui.day
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(dayTitle, style = HacimType.h2, color = c.textPrimary)
            if (day != null && day.items.isNotEmpty()) Text("${day.items.count { it.completed }} / ${day.items.size} tamam", style = HacimType.label, color = c.textBrand)
        }

        when {
            day == null && ui.error == null -> repeat(3) { HacimSkeleton(Modifier.fillMaxWidth().height(72.dp), HacimRadius.xl) }
            day == null -> HacimEmptyState(R.drawable.ill3d_cloud_off, "Program yüklenemedi.", "Bağlantını kontrol edip tekrar dene.", actionLabel = "Tekrar dene", onAction = { onSelect(ui.selected) }, secondaryAction = true)
            day.items.isEmpty() -> HacimEmptyState(
                R.drawable.ill3d_calendar, "${ui.selected.format(DateTimeFormatter.ofPattern("d MMMM", tr))} için plan yok.",
                "Dinlenme günü de bir plandır. İstersen bir egzersiz ekleyebilirsin.",
                actionLabel = "Egzersiz ekle", onAction = onAddExercise,
            )
            else -> {
                if (day.completed) CompletedBanner(ui.selected, day)
                day.items.forEach { PlanRow(it, missed = ui.selected.isBefore(ui.today) && !it.completed) }
                if (ui.selected.isBefore(ui.today) && !day.completed) {
                    Text("Bu günün antrenmanı tamamlanmadı. Plan kaydırılmaz — seri yarın kaldığın yerden devam eder.", style = HacimType.bodyM, color = c.textSecondary)
                }
                if (!ui.selected.isBefore(ui.today)) HacimButton("Egzersiz ekle", onAddExercise, Modifier.fillMaxWidth(), style = HacimButtonStyle.Secondary, icon = HacimIcons.Plus)
            }
        }

        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.xl)).background(c.bgBrandSubtle).clickable(onClick = onOpenTemplates).padding(HacimSpacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        ) {
            Column(Modifier.weight(1f)) {
                Text("Hazır program şablonları", style = HacimType.bodyMStrong, color = c.textBrand)
                Text("Başlangıç · Dayanıklılık · Form odaklı", style = HacimType.caption, color = c.textBrand)
            }
            Icon(HacimIcons.ChevronRight, null, Modifier.size(20.dp), tint = c.iconBrand)
        }
    }
}

private val DAY_LETTERS = listOf("P", "S", "Ç", "P", "C", "C", "P")

@Composable
private fun WeekStrip(ui: ScheduleUi, onSelect: (LocalDate) -> Unit) {
    val c = HacimTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (i in 0 until 7) {
            val d = ui.weekStart.plusDays(i.toLong())
            val on = d == ui.selected
            val shape = RoundedCornerShape(HacimRadius.lg)
            val mark = ui.marks[d]
            val dot: Color? = when {
                mark == null || mark.itemCount == 0 -> null
                mark.completed -> if (on) c.textOnBrand else c.textSuccess
                d.isBefore(ui.today) -> c.bgReward
                else -> if (on) c.textOnBrand else c.bgBrand.copy(alpha = 0.5f)
            }
            Column(
                Modifier.width(44.dp)
                    .then(if (on) Modifier.shadow(8.dp, shape, ambientColor = c.bgBrand, spotColor = c.bgBrand) else Modifier)
                    .clip(shape).background(if (on) c.bgBrand else c.bgSurface)
                    .clickable { onSelect(d) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(DAY_LETTERS[i], style = HacimType.label, color = if (on) c.textOnBrand else c.textSecondary)
                Text("${d.dayOfMonth}", style = HacimType.h3, color = if (on) c.textOnBrand else c.textPrimary)
                Box(Modifier.size(6.dp).clip(CircleShape).background(dot ?: Color.Transparent))
            }
        }
    }
}

@Composable
private fun CompletedBanner(date: LocalDate, day: PlanDay) {
    val c = HacimTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.xl)).background(c.bgSuccessSubtle).padding(HacimSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        Image(painterResource(R.drawable.ill3d_medal), null, Modifier.size(56.dp))
        Column {
            Text("${date.format(DateTimeFormatter.ofPattern("d MMMM", Locale("tr")))} programı tamamlandı", style = HacimType.bodyMStrong, color = c.textSuccess)
            Text("Kayıtlardan hesaplandı · ${day.items.size}/${day.items.size} egzersiz", style = HacimType.caption, color = c.textSecondary)
        }
    }
}

@Composable
private fun PlanRow(item: PlanItem, missed: Boolean) {
    val c = HacimTheme.colors
    Row(
        Modifier.fillMaxWidth().hacimCard(HacimRadius.xl, c.bgSurface).padding(HacimSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(item.scheduledTime?.toString() ?: "—", style = HacimType.h3, color = c.textPrimary)
            Text("saat", style = HacimType.caption, color = c.textSecondary)
        }
        Box(Modifier.width(2.dp).height(40.dp).background(c.borderDefault))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(exerciseLabel(item.exerciseId), style = HacimType.h3, color = c.textPrimary)
            Text("${item.targetReps} tekrar hedef · ${item.doneReps} yapıldı", style = HacimType.caption, color = c.textSecondary)
        }
        when {
            item.completed -> HacimBadge("Bitti", HacimTone.Success)
            missed -> HacimBadge("Kaçırıldı", HacimTone.Reward)
            else -> HacimBadge("Sırada", HacimTone.Neutral)
        }
    }
}
