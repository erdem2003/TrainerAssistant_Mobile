package com.bitirmeprojesi.trainerasistantmobile.ui.coworkout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatarSize
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/**
 * Arkadaşın canlı tekrar sayacı — kamera önizlemesinin üzerinde (ADR 0014,
 * Faz S7 çıkış kriteri). Antrenman ekranının kendi sayacından (`WorkoutControls`)
 * BİLİNÇLİ farklı stilde: bu SANA ait değil, karşılaştırma için orada.
 */
@Composable
fun PeerRepBadge(peerReps: Int, peerJoined: Boolean, modifier: Modifier = Modifier) {
    // Figma `Karşı taraf rozeti` (37:335): mercan hap, baş harf avatarı + sayı.
    // Karşı tarafın adı canlı oturum protokolünde taşınmıyor; "Arkadaşın" yazılıyor.
    val c = HacimTheme.colors
    Row(
        modifier.clip(RoundedCornerShape(HacimRadius.full)).background(c.bgReward)
            .padding(start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HacimAvatar("AR", size = HacimAvatarSize.S)
        Column {
            Text(if (peerJoined) "Arkadaşın · $peerReps" else "Arkadaşın bekleniyor", style = HacimType.bodyMStrong, color = c.textOnBrand)
            Text(if (peerJoined) "canlı" else "davet gönderildi", style = HacimType.caption, color = c.textOnBrand)
        }
    }
}
