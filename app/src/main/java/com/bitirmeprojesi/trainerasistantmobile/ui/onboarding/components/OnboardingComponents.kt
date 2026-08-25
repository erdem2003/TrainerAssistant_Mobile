package com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
 * Onboarding ekranlarinin ortak parcalari — Nabiz redesign (Figma node
 * 74:8-74:160, sayfa "07 · Redesign — Nabiz").
 *
 * Bes ekran da ayni iskeleti paylasiyor: ust noktali ilerleme + geri oku,
 * sabit-konumlu baslik, ekrana ozel govde, altta sabit CTA. Konumlar Figma'dan
 * BIREBIR (tum ekranlarda ayni y): ilerleme y=55, geri oku y=78-98, baslik
 * y=130, CTA y=780 yukseklik 56 (852 cerceve - 780 - 56 = 16dp alt bosluk).
 */

/** Ust noktali ilerleme — Figma "Dot" node'lari, 28x4 r=2, aralik 8. */
@Composable
fun StepProgress(
    currentStep: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        repeat(totalSteps) { index ->
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (index <= currentStep) NabizColors.Accent else NabizColors.OnDark.copy(alpha = 0.15f)
                    ),
            )
        }
    }
}

/** Ekran iskeleti — zemin + ilerleme + geri oku. Icerik ve CTA'yi ekran kendi konumlandırır. */
@Composable
fun OnboardingScaffold(
    currentStep: Int,
    totalSteps: Int,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NabizColors.Background),
    ) {
        StepProgress(
            currentStep = currentStep,
            totalSteps = totalSteps,
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = 55.dp),
        )

        if (onBack != null) {
            Text(
                text = "‹",
                color = NabizColors.OnDark.copy(alpha = 0.7f),
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                modifier = Modifier
                    .offset(x = 20.dp, y = 78.dp)
                    .clickable(onClick = onBack),
            )
        }

        content()
    }
}

/** 32sp Barlow Condensed Black, sola dayali — Figma tum adimlarda ayni konum/stil. */
@Composable
fun OnboardingTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = NabizColors.OnDark,
        fontFamily = NabizDisplay,
        fontWeight = FontWeight.Black,
        fontSize = 32.sp,
        lineHeight = 34.sp,
        modifier = modifier
            .offset(x = 24.dp, y = 130.dp)
            .width(320.dp),
    )
}

/**
 * Alt sabit CTA — Figma "CTA" node, 345x56 r=14, y=780. Genislik ekran
 * kenarindan 24dp icerde kaldigi icin cagiran tarafta `align(BottomCenter)` +
 * `padding(horizontal = 24.dp, vertical = 16.dp)` ile kullanilmali.
 */
@Composable
fun OnboardingCta(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) NabizColors.Accent else NabizColors.Accent.copy(alpha = 0.4f))
            .clickable(enabled = enabled && !loading, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = NabizColors.Background,
                strokeWidth = 2.dp,
                modifier = Modifier.height(22.dp).width(22.dp),
            )
        } else {
            Text(
                text = label,
                color = NabizColors.Background,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
            )
        }
    }
}

/** Hata satiri — tasarimda cizilmemis ama backend kritik yolda (ADR 0009). */
@Composable
fun OnboardingError(message: String?, modifier: Modifier = Modifier) {
    if (message == null) return
    Text(
        text = message,
        color = NabizColors.Error,
        fontFamily = NabizBody,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
    )
}
