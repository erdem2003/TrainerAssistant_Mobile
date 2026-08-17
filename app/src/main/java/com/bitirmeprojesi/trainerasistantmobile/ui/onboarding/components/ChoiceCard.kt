package com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.OnboardingColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.OnboardingText

/**
 * Secenek karti — Figma Step4, node 1:493-1:496.
 *
 * Olculer: 313x72, r=20. Secili olanin kenarligi 2dp #262135, digerlerinin
 * 1dp #D9D9D9. Secili karta sag UST KOSEDE, kartin disina tasan 20dp'lik bir
 * onay rozeti biniyor (node 1:501, kart 273'te baslarken rozet 265'te).
 *
 * KENARLIK KALINLIGI SECILIYKEN DEGISIYOR (1 → 2). Bu, kartin ic olcusunu
 * 2dp kucultur ve metin bir piksel oynayabilir; tasarim boyle oldugu icin
 * korundu. Alternatif (hep 2dp cizip rengi degistirmek) daha durgun olurdu ama
 * secili olmayan kartlari tasarimdakinden kalin gosterirdi.
 */
@Composable
fun ChoiceCard(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) {
                        OnboardingColors.Primary
                    } else {
                        OnboardingColors.Stroke
                    },
                    shape = RoundedCornerShape(20.dp),
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                color = OnboardingColors.Tick,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = OnboardingText.OptionSize,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
            )
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    // Kartin sag ust kosesinden disari tasiyor (tasarimda
                    // kart y=273, rozet y=265 → 8dp yukarida).
                    .offset(x = 8.dp, y = (-8).dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(OnboardingColors.Primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = OnboardingColors.OnPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
