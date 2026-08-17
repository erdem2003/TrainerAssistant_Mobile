package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates

/**
 * Antrenman ekraninin ust bari — Figma "Workout · Canli Antrenman".
 *
 * Uc oge: geri, oturum suresi, ses ac/kapa. Hepsi kullaniciya donuk.
 *
 * ★ GELISTIRICI KATMANLARI BURADAN ACILIYOR ★
 * FPS, gecikme yuzdelikleri (p50/p95) ve aci degerleri KULLANICIYA
 * GOSTERILMIYOR — antrenman yapan birine hicbir sey ifade etmiyorlar ve
 * ekranin en degerli kosesini kapliyorlardi.
 *
 * Ama silinmediler: bu bilgiler gelistirme sirasinda gercekten gerekli
 * (kare butcesi, siniflandirici guveni, esik ayari). SURENIN UZERINE UZUN
 * BASILINCA aciliyorlar. Gizli bir hareket cunku kullanicinin yanlislikla
 * bulmasi istenmiyor; gelistirici ise nerede oldugunu biliyor.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WorkoutTopBar(
    elapsedSeconds: Long,
    voiceEnabled: Boolean,
    devMode: Boolean,
    onBack: () -> Unit,
    onToggleVoice: () -> Unit,
    onToggleDevMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Color.Black.copy(alpha = 0.35f))
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBackIos,
                contentDescription = "Geri",
                tint = FigmaColors.OnDark,
                modifier = Modifier.size(14.dp),
            )
        }

        Text(
            text = formatElapsed(elapsedSeconds),
            color = if (devMode) FigmaColors.Accent else FigmaColors.OnDark,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(
                    onClick = {},
                    onLongClick = onToggleDevMode,
                )
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )

        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    if (voiceEnabled) FigmaColors.Surface
                    else Color.Black.copy(alpha = 0.35f)
                )
                .clickable(onClick = onToggleVoice),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (voiceEnabled) {
                    Icons.AutoMirrored.Filled.VolumeUp
                } else {
                    Icons.AutoMirrored.Filled.VolumeOff
                },
                contentDescription = if (voiceEnabled) "Sesi kapat" else "Sesi aç",
                tint = if (voiceEnabled) FigmaColors.Accent else FigmaColors.Muted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private fun formatElapsed(seconds: Long): String =
    "%d:%02d".format(seconds / 60, seconds % 60)
