package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.DashboardViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.InfoCard
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.ProgressBar
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.ScreenHeader
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.SectionTitle
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.EXERCISE_OPTIONS
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.ExerciseOption
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates

/**
 * Antrenmanlar sekmesi — egzersiz secimi ve antrenman gecmisi.
 *
 * NEDEN AYRI BIR "egzersiz secimi" EKRANI YOK:
 * Onceki halde secim ekrani sekmeli kabuğun DISINDA ayri bir rotaydi ve
 * "Antrenman gecmisi" dugmesi kabuğun UZERINE cizildigi icin BES sekmenin
 * hepsinde gorunuyordu. Ikisi de ayni yere ait: bu sekme. Secimi buraya almak
 * ayni listeyi iki ekranda tutma ihtiyacini da ortadan kaldirdi.
 *
 * Egzersiz listesi [EXERCISE_OPTIONS]'tan geliyor — program duzenleyici ve
 * Istatistik de ayni kaynagi okuyor. Listenin neden sunucudan gelmedigi orada
 * yazili.
 */
@Composable
fun WorkoutsScreen(
    onStart: (String) -> Unit,
    onOpenHistory: () -> Unit,
    viewModel: DashboardViewModel,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FigmaColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FigmaDimens.ScreenPadding),
    ) {
        Spacer(Modifier.height(28.dp))
        ScreenHeader(
            title = stringResource(R.string.exercise_picker_title),
            subtitle = stringResource(R.string.exercise_picker_subtitle),
        )

        Spacer(Modifier.height(20.dp))
        // Hedef, egzersiz secmeden ONCE gosteriliyor: "bugun ne kadar kaldi"
        // bilgisi, hangi egzersizi ne kadar yapacagina karar verdiren sey.
        GoalStrip(
            todayReps = viewModel.todayReps,
            goalReps = viewModel.dailyGoalReps,
            progress = viewModel.goalProgress,
            reached = viewModel.goalReached,
        )

        Spacer(Modifier.height(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EXERCISE_OPTIONS.forEach { option ->
                ExerciseCard(option = option, onClick = { onStart(option.id) })
            }
        }

        Spacer(Modifier.height(24.dp))
        HistoryEntry(onClick = onOpenHistory)

        Spacer(Modifier.height(24.dp))
    }
}

/** Bugunku hedef ilerlemesi — ana ekrandaki kartin daha sade hali. */
@Composable
private fun GoalStrip(
    todayReps: Int,
    goalReps: Int,
    progress: Float,
    reached: Boolean,
    modifier: Modifier = Modifier,
) {
    InfoCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.home_goal_title),
                color = FigmaColors.OnDark,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            Text(
                text = stringResource(R.string.home_goal_progress, todayReps, goalReps),
                color = if (reached) FigmaColors.Accent else FigmaColors.OnDark,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
        }
        Spacer(Modifier.height(10.dp))
        ProgressBar(progress = progress, height = 8.dp)
    }
}

@Composable
private fun ExerciseCard(option: ExerciseOption, onClick: () -> Unit) {
    InfoCard(onClick = onClick) {
        Text(
            text = stringResource(option.titleRes),
            color = FigmaColors.OnDark,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(option.descriptionRes),
            color = FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(option.setupRes),
            color = FigmaColors.Accent,
            fontFamily = MontserratAlternates,
            fontSize = 12.sp,
        )
    }
}

/**
 * Antrenman gecmisine giris.
 *
 * BURAYA TASINDI: onceki halde kabuğun uzerine cizilen buyuk bir dugmeydi ve
 * Ayarlar'da bile gorunuyordu. Gecmis bir ANTRENMAN islevi; yeri bu sekme.
 */
@Composable
private fun HistoryEntry(onClick: () -> Unit) {
    Column {
        SectionTitle(stringResource(R.string.settings_training))
        Spacer(Modifier.height(10.dp))
        InfoCard(onClick = onClick) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.workouts_history),
                        color = FigmaColors.OnDark,
                        fontFamily = MontserratAlternates,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                    )
                    Text(
                        text = stringResource(R.string.workouts_history_desc),
                        color = FigmaColors.Muted,
                        fontFamily = MontserratAlternates,
                        fontSize = 12.sp,
                    )
                }
                Box(
                    modifier = Modifier.size(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(11.dp)) {
                        val w = size.width
                        val h = size.height
                        val stroke = w * 0.22f
                        drawLine(
                            FigmaColors.Muted,
                            Offset(w * 0.28f, 0f),
                            Offset(w * 0.78f, h / 2f),
                            stroke,
                            StrokeCap.Round,
                        )
                        drawLine(
                            FigmaColors.Muted,
                            Offset(w * 0.78f, h / 2f),
                            Offset(w * 0.28f, h),
                            stroke,
                            StrokeCap.Round,
                        )
                    }
                }
            }
        }
    }
}
