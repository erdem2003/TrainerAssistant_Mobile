package com.bitirmeprojesi.trainerasistantmobile.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanDay
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.DashboardViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.SectionTitle
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import java.time.format.TextStyle
import java.util.Locale

/**
 * Anasayfa — Nabız (Figma node 42:2).
 *
 * TASINAN YAPI FIGMA'YA GORE DEGISTI: onceki halde haftalik cizgi grafik +
 * ayri hedef karti + ayri "basla" satiri vardi. Nabiz tasariminda tek bir
 * dairesel gostergeli "hero" kart + 2x2 istatistik izgarasi + "bugunun
 * programi" listesi var — bu dosya o yapiyi birebir uyguluyor.
 *
 * SAYILAR UYDURULMUYOR: "ORT. SURE" Figma'da var ama ViewModel'de sureyi
 * hesaplayacak veri yok (workout ozetinde toplam aktif saniye var ama haftalik
 * ortalama turetilmiyor) — bu yuzden o hucre `—` gosteriyor, sahte bir sayi
 * degil. "EN IYI GUN" ve "BU HAFTA TEKRAR" gercek: `viewModel.totals`/`week`.
 */
@Composable
fun HomeScreen(
    onStartWorkout: () -> Unit,
    onEditGoal: () -> Unit,
    onEditPlan: () -> Unit,
    viewModel: DashboardViewModel,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NabizColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = NabizDimens.ScreenPadding),
    ) {
        Spacer(Modifier.height(36.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.home_greeting),
                color = NabizColors.OnDark,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
            )
            if (viewModel.totals.streakDays > 0) {
                StreakBadge(days = viewModel.totals.streakDays)
            }
        }

        Spacer(Modifier.height(20.dp))
        GoalHero(
            todayReps = viewModel.todayReps,
            goalReps = viewModel.dailyGoalReps,
            progress = viewModel.goalProgress,
            exerciseNames = viewModel.todayPlan?.items
                ?.map { exerciseLabel(it.exerciseId) }
                ?.distinct()
                .orEmpty(),
            onClick = onEditGoal,
        )

        Spacer(Modifier.height(12.dp))
        StatGrid(
            weekReps = viewModel.week.sumOf { it.reps },
            streakDays = viewModel.totals.streakDays,
            bestDayLabel = viewModel.totals.bestDay?.date?.dayOfWeek
                ?.getDisplayName(TextStyle.FULL, Locale.getDefault())
                ?.replaceFirstChar { it.titlecase(Locale.getDefault()) },
        )

        Spacer(Modifier.height(28.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionTitle(stringResource(R.string.home_today_program))
            Text(
                text = stringResource(R.string.home_edit_plan),
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                modifier = Modifier.clickable(onClick = onEditPlan),
            )
        }
        Spacer(Modifier.height(10.dp))
        TodayProgramList(plan = viewModel.todayPlan, onStart = onStartWorkout)

        viewModel.error?.let {
            Spacer(Modifier.height(14.dp))
            Text(
                text = it,
                color = NabizColors.Error,
                fontFamily = NabizBody,
                fontSize = 13.sp,
                modifier = Modifier.clickable { viewModel.dismissError() },
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StreakBadge(days: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(NabizColors.Card)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            text = stringResource(R.string.home_streak_badge, days),
            color = NabizColors.Accent,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
        )
    }
}

/** "BUGUNKU HEDEF" hero karti — dairesel gosterge + rakamlar. */
@Composable
private fun GoalHero(
    todayReps: Int,
    goalReps: Int,
    progress: Float,
    exerciseNames: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NabizDimens.PhotoRadius))
            .background(NabizColors.Card)
            .clickable(onClick = onClick)
            .padding(20.dp),
    ) {
        Text(
            text = stringResource(R.string.home_today_goal),
            color = NabizColors.MutedMore,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            letterSpacing = 2.sp,
        )
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GoalRing(progress = progress, modifier = Modifier.size(110.dp))
            Spacer(Modifier.width(20.dp))
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = todayReps.toString(),
                        color = NabizColors.OnDark,
                        fontFamily = NabizDisplay,
                        fontWeight = FontWeight.Black,
                        fontSize = 44.sp,
                    )
                }
                Text(
                    text = stringResource(R.string.home_goal_of_target, goalReps),
                    color = NabizColors.Muted,
                    fontFamily = NabizBody,
                    fontSize = 13.sp,
                )
                if (exerciseNames.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = exerciseNames.joinToString(" + "),
                        color = NabizColors.Accent,
                        fontFamily = NabizBody,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalRing(progress: Float, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.09f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2f, stroke / 2f)
            drawArc(
                color = NabizColors.OnDark.copy(alpha = 0.12f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = NabizColors.Accent,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Text(
            text = "${(progress.coerceIn(0f, 1f) * 100).toInt()}%",
            color = NabizColors.OnDark,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.Black,
            fontSize = 22.sp,
        )
    }
}

/** 2x2 istatistik izgarasi. */
@Composable
private fun StatGrid(
    weekReps: Int,
    streakDays: Int,
    bestDayLabel: String?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeStat(weekReps.toString(), stringResource(R.string.home_stat_week_reps), Modifier.weight(1f))
            HomeStat(streakDays.toString(), stringResource(R.string.home_stat_streak), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeStat(bestDayLabel ?: "—", stringResource(R.string.home_stat_best_day), Modifier.weight(1f))
            HomeStat("—", stringResource(R.string.home_stat_avg_duration), Modifier.weight(1f))
        }
    }
}

@Composable
private fun HomeStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(NabizDimens.CardRadius))
            .background(NabizColors.NavBackground)
            .padding(vertical = 14.dp, horizontal = 16.dp),
    ) {
        Text(
            text = value,
            color = NabizColors.OnDark,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.Black,
            fontSize = 28.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = NabizColors.MutedMore,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
        )
    }
}

/**
 * Bugunun programi — egzersiz basina bir satir + oynat dugmesi.
 *
 * YUKLENMEMIS ILE BOS AYRI: `plan == null` iken hicbir sey cizilmiyor (henuz
 * gelmedi). `plan.items` bossa "bugun icin plan yok" notu gosteriliyor —
 * Figma'daki ornek iki satir ("Sinav 20 · 07:30", "Mekik 15 · 19:00") burada
 * SABIT DEGIL, gercek `todayPlan`'dan geliyor.
 */
@Composable
private fun TodayProgramList(plan: PlanDay?, onStart: () -> Unit, modifier: Modifier = Modifier) {
    if (plan == null) return

    if (plan.items.isEmpty()) {
        Text(
            text = stringResource(R.string.plan_empty),
            color = NabizColors.Muted,
            fontFamily = NabizBody,
            fontSize = 13.sp,
            modifier = modifier,
        )
        return
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        plan.items.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(NabizDimens.CardRadius))
                    .background(NabizColors.Card)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(NabizColors.OnDark.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = exerciseLabel(item.exerciseId).take(1).uppercase(Locale.getDefault()),
                        color = NabizColors.Accent,
                        fontFamily = NabizDisplay,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = exerciseLabel(item.exerciseId),
                        color = NabizColors.OnDark,
                        fontFamily = NabizDisplay,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                    )
                    Text(
                        text = item.scheduledTime?.let {
                            stringResource(R.string.home_plan_row_scheduled, item.targetReps, it.toString())
                        } ?: stringResource(R.string.home_plan_row_unscheduled, item.targetReps),
                        color = NabizColors.MutedMore,
                        fontFamily = NabizBody,
                        fontSize = 12.sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(NabizColors.Accent)
                        .clickable(onClick = onStart),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "▶",
                        color = NabizColors.Background,
                        fontFamily = NabizDisplay,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
