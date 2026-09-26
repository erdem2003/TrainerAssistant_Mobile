package com.bitirmeprojesi.trainerasistantmobile.ui.coworkout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay

/**
 * Arkadaşın canlı tekrar sayacı — kamera önizlemesinin üzerinde (ADR 0014,
 * Faz S7 çıkış kriteri). Antrenman ekranının kendi sayacından (`WorkoutControls`)
 * BİLİNÇLİ farklı stilde: bu SANA ait değil, karşılaştırma için orada.
 */
@Composable
fun PeerRepBadge(peerReps: Int, peerJoined: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(NabizColors.Background.copy(alpha = 0.7f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = if (peerJoined) peerReps.toString() else "…",
            color = NabizColors.Accent,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.Black,
            fontSize = 20.sp,
        )
        Text(
            text = if (peerJoined) "ARKADAŞIN" else "BEKLENİYOR",
            color = NabizColors.MutedMore,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 9.sp,
        )
    }
}
