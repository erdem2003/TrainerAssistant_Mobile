package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.DashboardViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.InfoCard
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.ProgressBar
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.ScreenHeader
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.EXERCISE_OPTIONS
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.ExerciseOption
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay

/**
 * Antrenmanlar sekmesi — Nabız (Figma node 75:2).
 *
 * Egzersiz secimi ve antrenman gecmisi burada (bkz. asagidaki eski not, hala
 * gecerli). Kartlar artik FOTOGRAFLI: [ExerciseOption.photoRes] foundation
 * gorevinde eklendi, sinav/mekik icin dolu, squat'ta `null` (CV destegi yok) —
 * squat karti fotografsiz/harf-rozetli fallback ile cizilir, cokmez.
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
    onOpenTemplates: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NabizColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = NabizDimens.ScreenPadding),
    ) {
        Spacer(Modifier.height(32.dp))
        ScreenHeader(
            title = stringResource(R.string.exercise_picker_title),
            subtitle = stringResource(R.string.exercise_picker_subtitle),
        )

        Spacer(Modifier.height(24.dp))
        // Hedef, egzersiz secmeden ONCE gosteriliyor: "bugun ne kadar kaldi"
        // bilgisi, hangi egzersizi ne kadar yapacagina karar verdiren sey.
        GoalStrip(
            todayReps = viewModel.todayReps,
            goalReps = viewModel.dailyGoalReps,
            progress = viewModel.goalProgress,
            reached = viewModel.goalReached,
        )

        Spacer(Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EXERCISE_OPTIONS.forEach { option ->
                ExerciseCard(option = option, onClick = { onStart(option.id) })
            }
        }

        Spacer(Modifier.height(20.dp))
        EntryRow(
            title = stringResource(R.string.workouts_templates_title),
            onClick = onOpenTemplates,
        )

        Spacer(Modifier.height(12.dp))
        EntryRow(
            title = stringResource(R.string.workouts_history),
            onClick = onOpenHistory,
        )

        Spacer(Modifier.height(24.dp))
    }
}

/** Bugunku hedef ilerlemesi — Figma "Goal strip". */
@Composable
private fun GoalStrip(
    todayReps: Int,
    goalReps: Int,
    progress: Float,
    reached: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NabizDimens.CardRadius))
            .background(NabizColors.Card)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.home_goal_progress_full, todayReps, goalReps),
            color = if (reached) NabizColors.Accent else NabizColors.OnDark.copy(alpha = 0.9f),
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
        )
        Spacer(Modifier.height(10.dp))
        ProgressBar(progress = progress, height = 4.dp)
    }
}

@Composable
private fun ExerciseCard(option: ExerciseOption, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NabizDimens.CardRadiusLarge))
            .background(NabizColors.Card)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExerciseThumb(option)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(option.titleRes),
                color = NabizColors.OnDark,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(option.descriptionRes),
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
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "▶",
                color = NabizColors.Background,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
        }
    }
}

/** Fotografli kucuk resim — [ExerciseOption.photoRes] yoksa (squat) harf rozeti. */
@Composable
private fun ExerciseThumb(option: ExerciseOption, modifier: Modifier = Modifier) {
    val photoRes = option.photoRes
    if (photoRes != null) {
        Image(
            painter = painterResource(photoRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp)),
        )
    } else {
        Box(
            modifier = modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(NabizColors.OnDark.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(option.titleRes).take(1).uppercase(),
                color = NabizColors.Accent,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
            )
        }
    }
}

/**
 * "Hazir program sablonlari" / "Antrenman gecmisi" giris satirlari — Figma
 * "Templates entry" / "History entry": ayni kart, chevron ile.
 */
@Composable
private fun EntryRow(title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NabizDimens.CardRadius))
            .background(NabizColors.Card)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = NabizColors.OnDark.copy(alpha = 0.9f),
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
        )
        Text(
            text = "›",
            color = NabizColors.MutedMore,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
        )
    }
}
