package com.bitirmeprojesi.trainerasistantmobile.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistant.core.health.FitnessGoal
import com.bitirmeprojesi.trainerasistant.core.health.Sex
import com.bitirmeprojesi.trainerasistant.core.health.UnitSystem
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.hacimCard
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Kişiselleştirme adımları — Figma `05 — Onboarding`.
 *
 * Her adım iki katmanlı: ViewModel'e bağlı dış fonksiyon (navigasyon imzası aynı) ve
 * durumsuz `...Content` (debug tasarım galerisi Figma örnek verisiyle açar).
 * Birim seçici (kg/lb, cm/inç) Figma'da var ve ViewModel zaten destekliyor.
 */
const val ONBOARDING_TOTAL_STEPS = 5

// ------------------------------------------------------------------ iskelet

@Composable
private fun StepScaffold(
    step: Int,
    onBack: () -> Unit,
    cta: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = HacimTheme.colors
    HacimScreen {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
        ) {
            HacimIconButton(HacimIcons.ChevronLeft, "Geri", onBack)
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(ONBOARDING_TOTAL_STEPS) { i ->
                    Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(HacimRadius.sm)).background(if (i < step) c.bgBrand else c.borderDefault))
                }
            }
            Text("$step/$ONBOARDING_TOTAL_STEPS", style = HacimType.label, color = c.textSecondary)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
            content = content,
        )
        Column(
            Modifier.fillMaxWidth().padding(start = HacimSpacing.screen, end = HacimSpacing.screen, bottom = HacimSpacing.x3xl),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = cta,
        )
    }
}

/** Figma `ChoiceCard`: seçili = kobalt + parıltı + beyaz radyo. */
@Composable
private fun ChoiceCard(label: String, subtitle: String?, selected: Boolean, onClick: () -> Unit) {
    val c = HacimTheme.colors
    val shape = RoundedCornerShape(HacimRadius.xl)
    Row(
        Modifier
            .fillMaxWidth()
            .then(
                if (selected) Modifier.shadow(12.dp, shape, ambientColor = c.bgBrand, spotColor = c.bgBrand).clip(shape).background(c.bgBrand)
                else Modifier.hacimCard(HacimRadius.xl, c.bgSurface)
            )
            .clickable(onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = HacimType.h3, color = if (selected) c.textOnBrand else c.textPrimary)
            if (subtitle != null) Text(subtitle, style = HacimType.caption, color = if (selected) c.textOnBrand else c.textSecondary)
        }
        Box(
            Modifier.size(22.dp).clip(CircleShape)
                .then(if (selected) Modifier.background(c.bgSurface) else Modifier.border(2.dp, c.borderDefault, CircleShape)),
        )
    }
}

// ------------------------------------------------------------------ 1 · cinsiyet

@Composable
fun SexStep(viewModel: OnboardingViewModel, onNext: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    SexStepContent(viewModel.sex, viewModel::onSexChange, onNext, onBack)
}

@Composable
fun SexStepContent(sex: Sex, onSexChange: (Sex) -> Unit, onNext: () -> Unit, onBack: () -> Unit) {
    val c = HacimTheme.colors
    StepScaffold(1, onBack, cta = { HacimButton("Devam", onNext, Modifier.fillMaxWidth(), icon = HacimIcons.ArrowRight) }) {
        Text("Cinsiyetin?", style = HacimType.h1, color = c.textPrimary)
        Text("Kalori ve eşik hesabında kullanılır.", style = HacimType.bodyM, color = c.textSecondary)
        ChoiceCard("Kadın", null, sex == Sex.FEMALE) { onSexChange(Sex.FEMALE) }
        ChoiceCard("Erkek", null, sex == Sex.MALE) { onSexChange(Sex.MALE) }
        // UNSPECIFIED "soruldu, paylaşmak istemedim" demek — hiç seçmemekten farklı.
        ChoiceCard("Belirtmek istemiyorum", "Ortalama değerler kullanılır", sex == Sex.UNSPECIFIED) { onSexChange(Sex.UNSPECIFIED) }
    }
}

// ------------------------------------------------------------------ 2-3 · kilo / boy

@Composable
fun WeightStep(viewModel: OnboardingViewModel, onNext: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    MeasureStepContent(
        step = 2, title = "Kilon kaç?", value = viewModel.displayedWeight, onValueChange = viewModel::onWeightChange,
        range = viewModel.weightRange, units = "kg" to "lb", metric = viewModel.unitSystem == UnitSystem.METRIC,
        onMetricChange = { viewModel.onUnitSystemChange(if (it) UnitSystem.METRIC else UnitSystem.IMPERIAL) },
        onNext = onNext, onBack = onBack,
    )
}

@Composable
fun HeightStep(viewModel: OnboardingViewModel, onNext: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    MeasureStepContent(
        step = 3, title = "Boyun kaç?", value = viewModel.displayedHeight, onValueChange = viewModel::onHeightChange,
        range = viewModel.heightRange, units = "cm" to "inç", metric = viewModel.unitSystem == UnitSystem.METRIC,
        onMetricChange = { viewModel.onUnitSystemChange(if (it) UnitSystem.METRIC else UnitSystem.IMPERIAL) },
        onNext = onNext, onBack = onBack,
    )
}

@Composable
fun MeasureStepContent(
    step: Int, title: String, value: Int, onValueChange: (Int) -> Unit, range: IntRange,
    units: Pair<String, String>, metric: Boolean, onMetricChange: (Boolean) -> Unit,
    onNext: () -> Unit, onBack: () -> Unit,
) {
    val c = HacimTheme.colors
    StepScaffold(step, onBack, cta = { HacimButton("Devam", onNext, Modifier.fillMaxWidth(), icon = HacimIcons.ArrowRight) }) {
        Text(title, style = HacimType.h1, color = c.textPrimary)
        Spacer(Modifier.height(64.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(HacimSpacing.xl)) {
            UnitToggle(units, metric, onMetricChange)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("$value", style = HacimType.displayL, color = c.textPrimary)
                Text(if (metric) units.first else units.second, style = HacimType.h2, color = c.textSecondary, modifier = Modifier.padding(bottom = 8.dp))
            }
            Ruler(value, onValueChange, range)
            Text("Kaydırarak ayarla", style = HacimType.caption, color = c.textSecondary)
        }
    }
}

@Composable
private fun UnitToggle(units: Pair<String, String>, metric: Boolean, onChange: (Boolean) -> Unit) {
    val c = HacimTheme.colors
    Row(Modifier.clip(RoundedCornerShape(HacimRadius.md)).background(c.bgSurface).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((label, isMetric) in listOf(units.first to true, units.second to false)) {
            val on = metric == isMetric
            Text(
                label, style = HacimType.label, color = if (on) c.textInverse else c.textSecondary,
                modifier = Modifier.clip(RoundedCornerShape(HacimRadius.sm)).background(if (on) c.bgInverse else c.bgSurface)
                    .clickable { onChange(isMetric) }.padding(horizontal = HacimSpacing.lg, vertical = HacimSpacing.sm),
            )
        }
    }
}

/** Figma cetveli: 8dp aralıklı çizgiler, her 5'te uzun, ortada kobalt işaretçi. */
@Composable
private fun Ruler(value: Int, onValueChange: (Int) -> Unit, range: IntRange) {
    val c = HacimTheme.colors
    val stepPx = with(LocalDensity.current) { 8.dp.toPx() }
    var remainder by remember { mutableFloatStateOf(0f) }
    val current by rememberUpdatedState(value)
    LaunchedEffect(value) { remainder = 0f }
    androidx.compose.foundation.Canvas(
        Modifier.fillMaxWidth().height(90.dp).pointerInput(range) {
            detectHorizontalDragGestures(onDragEnd = { remainder = 0f }) { ch, drag ->
                ch.consume(); remainder -= drag
                val steps = (remainder / stepPx).toInt()
                if (steps != 0) { remainder -= steps * stepPx; onValueChange((current + steps).coerceIn(range.first, range.last)) }
            }
        },
    ) {
        val mid = size.width / 2
        val shift = remainder % stepPx
        val half = (size.width / 2 / stepPx).toInt() + 1
        for (i in -half..half) {
            val v = current + i
            if (v !in range) continue
            val x = mid + i * stepPx - shift
            val major = v % 5 == 0
            val h = (if (major) 44.dp else 24.dp).toPx()
            val col = c.borderStrong.copy(alpha = if (major) 0.6f else 0.3f)
            drawLine(col, Offset(x, 10.dp.toPx()), Offset(x, 10.dp.toPx() + h), strokeWidth = 2.dp.toPx())
        }
        drawLine(c.bgBrand, Offset(mid, 0f), Offset(mid, 64.dp.toPx()), strokeWidth = 4.dp.toPx())
    }
}

// ------------------------------------------------------------------ 4 · yaş

@Composable
fun AgeStep(viewModel: OnboardingViewModel, onNext: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    AgeStepContent(viewModel.age, viewModel::onAgeChange, onNext, onBack)
}

@Composable
fun AgeStepContent(age: Int, onAgeChange: (Int) -> Unit, onNext: () -> Unit, onBack: () -> Unit) {
    val c = HacimTheme.colors
    val range = 13..120 // sunucudaki CHECK kısıtı ile aynı
    val stepPx = with(LocalDensity.current) { 48.dp.toPx() }
    var remainder by remember { mutableFloatStateOf(0f) }
    val current by rememberUpdatedState(age)
    StepScaffold(4, onBack, cta = { HacimButton("Devam", onNext, Modifier.fillMaxWidth(), icon = HacimIcons.ArrowRight) }) {
        Text("Kaç yaşındasın?", style = HacimType.h1, color = c.textPrimary)
        Spacer(Modifier.height(48.dp))
        Column(
            Modifier.fillMaxWidth().pointerInput(Unit) {
                detectVerticalDragGestures(onDragEnd = { remainder = 0f }) { ch, drag ->
                    ch.consume(); remainder -= drag
                    val steps = (remainder / stepPx).toInt()
                    if (steps != 0) { remainder -= steps * stepPx; onAgeChange((current + steps).coerceIn(range.first, range.last)) }
                }
            },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (d in -2..2) {
                val v = age + d
                val style: TextStyle = when (abs(d)) { 0 -> HacimType.displayL; 1 -> HacimType.h2; else -> HacimType.h3 }
                if (d == 0) {
                    Box(Modifier.fillMaxWidth().hacimCard(HacimRadius.x2xl, c.bgSurface).padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                        Text("$v", style = style, color = c.textBrand)
                    }
                } else {
                    Text(if (v in range) "$v" else "", style = style, color = c.textPrimary, modifier = Modifier.alpha(if (abs(d) == 1) 0.5f else 0.25f), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ 5 · hedef

@Composable
fun GoalStep(viewModel: OnboardingViewModel, onFinish: () -> Unit, onBack: () -> Unit, onCompleted: () -> Unit, modifier: Modifier = Modifier) {
    LaunchedEffect(viewModel.completed) { if (viewModel.completed) onCompleted() }
    GoalStepContent(viewModel.goal, viewModel::onGoalChange, viewModel.loading, viewModel.error, onFinish, onBack)
}

private val GOAL_OPTIONS = listOf(
    Triple(FitnessGoal.MUSCLE_GAIN, "Kas ve güç", "Kuvvet antrenmanı · daha az tekrar, daha çok set"),
    Triple(FitnessGoal.FAT_LOSS_HIIT, "Yağ yakımı · HIIT", "Kısa, yoğun setler"),
    Triple(FitnessGoal.FAT_LOSS_CARDIO, "Yağ yakımı · kardiyo", "Uzun, orta tempolu setler"),
    Triple(FitnessGoal.FUNCTIONAL, "Genel form", "Fonksiyonel, dengeli program"),
)

@Composable
fun GoalStepContent(goal: FitnessGoal?, onGoalChange: (FitnessGoal) -> Unit, loading: Boolean, error: String?, onFinish: () -> Unit, onBack: () -> Unit) {
    val c = HacimTheme.colors
    StepScaffold(
        5, onBack,
        cta = {
            if (goal == null) Text("Devam etmek için bir hedef seç.", style = HacimType.caption, color = c.textSecondary)
            if (error != null) Text(error, style = HacimType.caption, color = c.textError)
            // Hedef seçilmeden ilerlenemez: program ve tekrar hedefleri buna göre kuruluyor.
            HacimButton(if (loading) "Kaydediliyor" else "Programımı kur", onFinish, Modifier.fillMaxWidth(), icon = HacimIcons.ArrowRight, enabled = goal != null, loading = loading)
        },
    ) {
        Text("Neyi hedefliyorsun?", style = HacimType.h1, color = c.textPrimary)
        Text("Günlük program ve tekrar hedeflerin buna göre kurulur.", style = HacimType.bodyM, color = c.textSecondary)
        GOAL_OPTIONS.forEach { (g, t, s) -> ChoiceCard(t, s, goal == g) { onGoalChange(g) } }
    }
}
