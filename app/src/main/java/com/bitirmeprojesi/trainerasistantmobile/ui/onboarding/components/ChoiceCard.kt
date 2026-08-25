package com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors

/**
 * Secenek karti — Figma "Choice" node (cinsiyet 74:16/74:18, hedef 74:151-157).
 *
 * 345x64 r=16. Secili: lime dolgu + koyu metin. Secili degil: kart rengi
 * dolgu + beyaz metin. Kenarlik/rozet yok — onceki (terk edilmis) tasarimin
 * aksine Nabiz sade bir renk degisimiyle secimi anlatiyor.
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
            .height(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) NabizColors.Accent else NabizColors.Card)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
            color = if (selected) NabizColors.Background else NabizColors.OnDark,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}

/**
 * "Belirtmek istemiyorum" — Figma node 74:20, kart degil, ortalanmis dus metin.
 *
 * KART DEGIL: fotografli/renkli iki secenekle ayni agirlikta gosterilseydi,
 * cevaplamamak bir cevapmis gibi esit agirlik kazanirdi.
 *
 * Yine de SECILEBILIR ve secildigi belli olur — sunucuda `UNSPECIFIED` gercek
 * bir deger; "sordum, paylasmak istemedi" ile "henuz sormadim" ayri seyler.
 */
@Composable
fun SkipAnswerRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = if (selected) NabizColors.Accent else NabizColors.MutedMore,
        fontFamily = NabizBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}
