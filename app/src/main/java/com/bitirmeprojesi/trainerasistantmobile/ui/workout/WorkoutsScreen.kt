package com.bitirmeprojesi.trainerasistantmobile.ui.workout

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.DashboardViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.EXERCISE_OPTIONS
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBadge
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTone
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTopBarBack
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.hacimCard
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import kotlin.math.roundToInt

/**
 * Antrenman sekmesi — Figma `08 — Antrenman / Sekme`.
 * Egzersiz seçimi ayrı rota değil, bu sekmenin kendisi (aynı liste iki yerde durmasın).
 */
data class ExerciseRowUi(val id: String, val title: String, val needsEquipment: Boolean, val setupLine: String, val lastLine: String?)

data class WorkoutsUi(val todayReps: Int, val goalReps: Int, val exercises: List<ExerciseRowUi>)

@Composable
fun WorkoutsScreen(
    onStart: (String) -> Unit,
    onOpenHistory: () -> Unit,
    viewModel: DashboardViewModel,
    modifier: Modifier = Modifier,
    onOpenTemplates: () -> Unit = {},
    onOpenChallenges: () -> Unit = {},
) {
    val exercises = EXERCISE_OPTIONS.map { opt ->
        val last = viewModel.items.filter { it.exerciseId == opt.id }.maxByOrNull { it.startedAt }
        val equipment = opt.id == WorkoutRecord.BENCH_PRESS || opt.id == WorkoutRecord.DEADLIFT
        ExerciseRowUi(
            id = opt.id,
            title = stringResource(opt.titleRes),
            needsEquipment = equipment,
            setupLine = when (opt.id) {
                WorkoutRecord.BENCH_PRESS -> "Yan görüş · barbell + bench"
                WorkoutRecord.DEADLIFT -> "Yan görüş · barbell"
                else -> "Yan görüş · ekipman yok"
            },
            lastLine = last?.let {
                val clean = if (it.totalReps > 0) ((it.totalReps - it.repsWithErrors) * 100f / it.totalReps).roundToInt() else 0
                "Son: ${it.totalReps} tekrar · %$clean temiz"
            },
        )
    }
    WorkoutsContent(WorkoutsUi(viewModel.todayReps, viewModel.dailyGoalReps, exercises), onStart, onOpenHistory, onOpenTemplates, modifier, onOpenChallenges)
}

@Composable
fun WorkoutsContent(
    ui: WorkoutsUi,
    onStart: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenTemplates: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenChallenges: () -> Unit = {},
) {
    val c = HacimTheme.colors
    Column(
        modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = HacimSpacing.screen, end = HacimSpacing.screen, bottom = HacimSpacing.x2xl),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
    ) {
        Box(Modifier.fillMaxWidth().height(72.dp), contentAlignment = Alignment.CenterStart) {
            Text("Antrenman", style = HacimType.h1, color = c.textPrimary)
        }
        GoalStrip(ui.todayReps, ui.goalReps)
        Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
            EntryPill("Geçmiş", HacimIcons.Timer, onOpenHistory, Modifier.weight(1f))
            EntryPill("Şablonlar", HacimIcons.Calendar, onOpenTemplates, Modifier.weight(1f))
            EntryPill("30 gün", HacimIcons.Flame, onOpenChallenges, Modifier.weight(1f))
        }
        Text("Egzersiz seç", style = HacimType.h3, color = c.textPrimary)
        ui.exercises.forEach { ExerciseRow(it) { onStart(it.id) } }
    }
}

/** Misafir modu (hesapsız deneme) — yalnız ekipman gerektirmeyen egzersizler. */
private val GUEST_EXERCISES = setOf(WorkoutRecord.PUSH_UP, WorkoutRecord.SIT_UP, WorkoutRecord.SQUAT)

@Composable
fun GuestExercisePickScreen(onPick: (String) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val c = HacimTheme.colors
    // Üst bar kendi kenar boşluğunu taşıyor; ekran boşluğu yalnız içeriğe verilir.
    Column(modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()) {
        HacimTopBarBack("Egzersiz seç", onBack)
        GuestExerciseList(onPick)
    }
}

@Composable
private fun GuestExerciseList(onPick: (String) -> Unit) {
    val c = HacimTheme.colors
    Column(
        Modifier.verticalScroll(rememberScrollState())
            .padding(start = HacimSpacing.screen, end = HacimSpacing.screen, bottom = HacimSpacing.x2xl),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
    ) {
        Text(
            "Hesap açmadan bir antrenman dene. Kamera tekrarlarını sayar, formunu düzeltir.",
            style = HacimType.bodyM, color = c.textSecondary,
        )
        EXERCISE_OPTIONS.filter { it.id in GUEST_EXERCISES }.forEach { opt ->
            val row = ExerciseRowUi(
                id = opt.id,
                title = stringResource(opt.titleRes),
                needsEquipment = false,
                setupLine = "Yan görüş · ekipman yok",
                lastLine = stringResource(opt.descriptionRes),
            )
            ExerciseRow(row) { onPick(opt.id) }
        }
    }
}

@Composable
private fun GoalStrip(today: Int, goal: Int) {
    val c = HacimTheme.colors
    val left = (goal - today).coerceAtLeast(0)
    val filled = if (goal > 0) ((today.toFloat() / goal) * 16).toInt().coerceIn(0, 16) else 0
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.xl)).background(c.bgBrandSubtle).padding(HacimSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (left > 0) "Bugün $left tekrar kaldı" else "Günün hedefi tamam", style = HacimType.bodyMStrong, color = c.textBrand)
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(16) { i -> Box(Modifier.size(14.dp, 6.dp).clip(RoundedCornerShape(3.dp)).background(c.bgBrand.copy(alpha = if (i < filled) 1f else 0.2f))) }
            }
        }
        Text("$today/$goal", style = HacimType.numericM, color = c.textBrand)
    }
}

@Composable
private fun EntryPill(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = HacimTheme.colors
    Row(
        modifier.clip(RoundedCornerShape(HacimRadius.lg)).background(c.bgSurface).clickable(onClick = onClick).padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = c.iconPrimary)
        Text(label, style = HacimType.bodyMStrong, color = c.textPrimary)
    }
}

@Composable
private fun ExerciseRow(ex: ExerciseRowUi, onClick: () -> Unit) {
    val c = HacimTheme.colors
    Row(
        Modifier.fillMaxWidth().hacimCard(HacimRadius.xl, c.bgSurface).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(52.dp).clip(RoundedCornerShape(HacimRadius.lg)).background(if (ex.needsEquipment) c.bgRewardSubtle else c.bgBrandSubtle),
            contentAlignment = Alignment.Center,
        ) { Icon(HacimIcons.Dumbbell, null, Modifier.size(24.dp), tint = if (ex.needsEquipment) c.textReward else c.iconBrand) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                Text(ex.title, style = HacimType.h3, color = c.textPrimary)
                if (ex.needsEquipment) HacimBadge("Ekipman", HacimTone.Reward)
            }
            Text(ex.setupLine, style = HacimType.caption, color = c.textSecondary)
            Text(ex.lastLine ?: "Henüz yapılmadı", style = HacimType.caption, color = if (ex.lastLine != null) c.textBrand else c.textDisabled)
        }
        Icon(HacimIcons.ChevronRight, null, Modifier.size(20.dp), tint = c.iconSecondary)
    }
}
