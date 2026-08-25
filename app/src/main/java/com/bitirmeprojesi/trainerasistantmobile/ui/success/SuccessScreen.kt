package com.bitirmeprojesi.trainerasistantmobile.ui.success

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay

/**
 * Gunun programi tamamlandiginda gosterilen kutlama ekrani — Nabız (Figma
 * node 75:110).
 *
 * NOT — PAYLAS BUTONU: Figma'da "PAYLAŞ" + "BİTİR" iki ayri buton var. Bu
 * ekran sadece `totalReps` aliyor (route `success/{totalReps}`), paylasim
 * icin gereken kart verisi (sure, kalori vb. — bkz. mevcut A4 ozelligi
 * `WorkoutSummarySheet`/`ShareCardDialog`) buraya akmiyor ve rota imzasini
 * degistirmek bu gorevin kapsami disinda. Bu yuzden [onShare] OPSIYONEL:
 * `null` ise PAYLAŞ butonu gizlenir, sahte bir dugme koyup hicbir sey
 * yapmamaktansa. SÜRE/TEMİZ ORAN de ayni sebeple bu ekranda YOK — yalnizca
 * gercekten sahip olunan `totalReps` gosteriliyor.
 */
@Composable
fun SuccessScreen(
    totalReps: Int,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    onShare: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NabizColors.Background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = NabizDimens.ScreenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            CheckBadge()
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.success_title),
                color = NabizColors.OnDark,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.Black,
                fontSize = 34.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.success_subtitle_short),
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(30.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTileNabiz(totalReps.toString(), stringResource(R.string.success_stat_reps), highlight = false, modifier = Modifier.weight(1f))
                StatTileNabiz("—", stringResource(R.string.success_stat_duration), highlight = false, modifier = Modifier.weight(1f))
                StatTileNabiz("—", stringResource(R.string.success_stat_clean), highlight = true, modifier = Modifier.weight(1f))
            }

            Spacer(Modifier.weight(1f))

            if (onShare != null) {
                PrimaryPill(text = stringResource(R.string.success_share), onClick = onShare)
                Spacer(Modifier.height(12.dp))
            }
            SecondaryPill(text = stringResource(R.string.success_finish), onClick = onContinue)
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun CheckBadge() {
    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(CircleShape)
            .border(width = 4.dp, color = NabizColors.Accent, shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "✓",
            color = NabizColors.Accent,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.Black,
            fontSize = 36.sp,
        )
    }
}

@Composable
private fun StatTileNabiz(value: String, label: String, highlight: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(NabizDimens.CardRadius))
            .background(NabizColors.Card)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            color = if (highlight) NabizColors.Accent else NabizColors.OnDark,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.Black,
            fontSize = 22.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = NabizColors.MutedMore,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 9.sp,
            letterSpacing = 1.sp,
        )
    }
}

@Composable
private fun PrimaryPill(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NabizDimens.ButtonRadius + 2.dp))
            .background(NabizColors.Accent)
            .clickable(onClick = onClick)
            .padding(vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = NabizColors.Background,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
        )
    }
}

@Composable
private fun SecondaryPill(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NabizDimens.ButtonRadius + 2.dp))
            .background(NabizColors.OnDark.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = NabizColors.OnDark.copy(alpha = 0.8f),
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
        )
    }
}
