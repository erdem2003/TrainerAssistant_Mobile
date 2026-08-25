package com.bitirmeprojesi.trainerasistantmobile.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay

/**
 * Karsilama — Figma "Nabız · 01 — Karşılama" (node 41:3).
 *
 * Tasarimda TEK bir CTA var ("BAŞLA") + alt linki ("Zaten hesabım var").
 * Iki ayri buton yerine: BAŞLA → kayit (yeni yolculuk baslatir), alt link →
 * giris (zaten hesabi olanlar icin). Onceki iki-pill-buton duzeni kaldirildi.
 */
@Composable
fun WelcomeScreen(
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NabizColors.Background)
            .padding(horizontal = NabizDimens.ScreenPadding),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.height(90.dp))
            Text(
                text = "AI FITNESS COACH",
                color = NabizColors.Accent,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                letterSpacing = 3.sp,
            )

            Spacer(Modifier.height(16.dp))
            Text(
                text = "FORMUNU\nTAKİP ET.",
                color = NabizColors.OnDark,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.Black,
                fontSize = 56.sp,
                lineHeight = 53.sp,
            )

            Spacer(Modifier.height(24.dp))
            Text(
                text = "Kamera tekrarını sayar, açını ölçer, hatanı anında sesle söyler. Şınav ve mekik için.",
                color = NabizColors.OnDark.copy(alpha = 0.6f),
                fontFamily = NabizBody,
                fontSize = 15.sp,
                lineHeight = 21.sp,
            )

            Spacer(Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .size(190.dp)
                    .align(Alignment.CenterHorizontally)
                    .border(BorderStroke(1.dp, NabizColors.OnDark.copy(alpha = 0.15f)), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "HAZIR MISIN?",
                    color = NabizColors.OnDark,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }

            Spacer(Modifier.height(80.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NabizColors.Accent)
                    .clickable(onClick = onRegisterClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "BAŞLA",
                    color = NabizColors.Background,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                )
            }

            Spacer(Modifier.height(17.dp))
            Text(
                text = "Zaten hesabım var",
                color = NabizColors.OnDark.copy(alpha = 0.6f),
                fontFamily = NabizBody,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onLoginClick),
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}
