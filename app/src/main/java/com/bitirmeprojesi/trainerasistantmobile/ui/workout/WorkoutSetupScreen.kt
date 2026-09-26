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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.EXERCISE_OPTIONS
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizText

/**
 * "Kurulum Rehberi" — egzersiz secildikten, kamera acilmadan ONCE gosterilen
 * tam sayfa talimat ekrani.
 *
 * NEDEN CANLI KAMERA UZERINDE OVERLAY DEGIL:
 * Kullanici isteği acikti — telefonu nasil konumlandiracagini once, kamera
 * calismadan gormeli; sonra "Antrenmana Geç" ile canli oturuma gecmeli. Bu
 * ekran [CameraPreview]'in hicbir sey bilmedigi, saf bir yonlendirme adimi —
 * pose/kalibrasyon mantigina dokunmuyor, yalnizca navigasyonda ONCESINDE duruyor.
 *
 * Figma: node 43:2 (Kurulum·Şınav) / 82:2 (Kurulum·Mekik), dosya
 * hOOxyUPp8G1g50ctNlftwB, sayfa "07 · Redesign — Nabız".
 */
@Composable
fun WorkoutSetupScreen(
    exerciseId: String,
    onProceed: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val option = EXERCISE_OPTIONS.firstOrNull { it.id == exerciseId }
    val eyebrow = option?.let { stringResource(it.titleRes) }?.uppercase() ?: exerciseId.uppercase()
    val photoCredit = when (exerciseId) {
        WorkoutRecord.PUSH_UP -> "Abdulrhman Alkady"
        WorkoutRecord.SIT_UP -> "Jonathan Borba"
        WorkoutRecord.DEADLIFT -> "Miguel González"
        WorkoutRecord.BENCH_PRESS -> "Zennis Se"
        else -> null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NabizColors.Background)
            .systemBarsPadding()
            .padding(horizontal = NabizDimens.ScreenPadding),
    ) {
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth()) {
            Text(
                "‹",
                color = NabizColors.OnDark,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .clip(CircleShape)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            Text(
                stringResource(R.string.workout_setup_eyebrow),
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = NabizText.EyebrowSize,
                letterSpacing = 2.sp,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            eyebrow,
            color = NabizColors.Accent,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.Bold,
            fontSize = NabizText.EyebrowSize,
            letterSpacing = 2.sp,
        )

        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.workout_setup_title),
            color = NabizColors.OnDark,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.Black,
            fontSize = NabizText.ScreenTitleSize,
            lineHeight = 34.sp,
        )

        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.workout_setup_subtitle),
            color = NabizColors.Muted,
            fontFamily = NabizBody,
            fontSize = NabizText.BodySize,
            lineHeight = 20.sp,
        )

        Spacer(Modifier.height(20.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(NabizDimens.PhotoRadius)),
        ) {
            if (option?.photoRes != null) {
                Image(
                    painter = painterResource(option.photoRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // Fotografi olmayan egzersiz (ör. squat) icin sade bir yer tutucu —
                // ekran cokmemeli, sadece gorsel bos kalir.
                Box(Modifier.fillMaxSize().background(NabizColors.Card))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xD9141A1A))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(NabizColors.Accent),
                )
                Text(
                    stringResource(R.string.workout_setup_badge),
                    color = NabizColors.OnDark,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    letterSpacing = 0.5.sp,
                )
            }
        }

        if (photoCredit != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.workout_setup_photo_credit, photoCredit),
                color = NabizColors.Faint,
                fontFamily = NabizBody,
                fontSize = 9.sp,
            )
        }

        Spacer(Modifier.height(if (photoCredit != null) 8.dp else 16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            SetupCheckRow(stringResource(R.string.workout_setup_check_full_body))
            SetupCheckRow(stringResource(R.string.workout_setup_check_angle))
            SetupCheckRow(stringResource(R.string.workout_setup_check_light))
        }

        Spacer(Modifier.weight(1f))
        Text(
            stringResource(R.string.workout_setup_proceed).uppercase(),
            color = NabizColors.Background,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.ExtraBold,
            fontSize = NabizText.ButtonSize,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(NabizDimens.ButtonRadius))
                .background(NabizColors.Accent)
                .clickable(onClick = onProceed)
                .padding(vertical = 19.dp),
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SetupCheckRow(label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(NabizColors.Card),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "✓",
                color = NabizColors.Accent,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
            )
        }
        Spacer(Modifier.width(14.dp))
        Text(
            label,
            color = NabizColors.OnDark,
            fontFamily = NabizBody,
            fontWeight = FontWeight.Medium,
            fontSize = NabizText.BodySize,
        )
    }
}
