package com.bitirmeprojesi.trainerasistantmobile.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay

/**
 * Kisisellestirme akisinin giris ekrani — Figma node 74:2 ("Nabiz · 14 —
 * Onboarding·Karsilama"), Nabiz redesign'inin Compose karsiligi.
 *
 * BU BIR ACILIS EKRANI DEGIL: uygulama her acildiginda gorunmuyor. Yalnizca
 * profilini HENUZ DOLDURMAMIS kullaniciya, giristen hemen sonra gosteriliyor.
 * Profil doluysa akis hic baslamiyor ve dogrudan Feed aciliyor.
 *
 * Onceki (Figma'nin eski, terk edilmis tasariminin) fotografli/kart'li halinin
 * yerini aldi — Nabiz sade: eyebrow + baslik + aciklama + tek CTA.
 */
@Composable
fun OnboardingSplashScreen(
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NabizColors.Background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = 320.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "NABIZ",
                color = NabizColors.Accent,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Kamerayla akıllı\nantrenman koçu.",
                color = NabizColors.OnDark,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.Black,
                fontSize = 34.sp,
                lineHeight = 38.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 26.dp),
            )
            Text(
                text = "Şınav ve mekik formunu gerçek zamanlı analiz ediyoruz.",
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
            )
        }

        StartButton(
            onClick = onStart,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 16.dp),
        )
    }
}

/** "BAŞLA" — Figma node 74:6/74:7, 345x56, r=14. */
@Composable
private fun StartButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(NabizColors.Accent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "BAŞLA",
            color = NabizColors.Background,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
        )
    }
}
