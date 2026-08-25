package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors

/**
 * Sesli kocluk kontrolleri: ac/kapat ve konusma hizi.
 *
 * GORUNUR YERDE DURUYORLAR, MENUDE DEGIL:
 *  - Ses ortak alanda (spor salonu, ev) rahatsiz edici olabilir; ayari menuye
 *    gommek kullaniciyi uygulamayi kapatmaya iter.
 *  - Hiz tercihi kisiye gore cok degisiyor ve ancak KOSU SIRASINDA anlasiliyor.
 *    "Sonra ayarlarim" dedigi anda unutulur.
 *
 * Hiz kademeli (1.0 / 1.25 / 1.5 / 1.75), serbest kaydirici degil: kullanici
 * antrenman sirasinda ince ayar yapmak istemiyor, "biraz daha hizli" demek istiyor.
 */
@Composable
fun VoiceToggle(
    enabled: Boolean,
    speechRate: Float,
    onToggle: () -> Unit,
    onCycleRate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TextButton(
            onClick = onToggle,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (enabled) NabizColors.Accent else NabizColors.Card.copy(alpha = 0.6f)),
        ) {
            Text(
                text = if (enabled) "🔊" else "🔇",
                fontSize = 22.sp,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }

        // Ses kapaliyken hiz dugmesi anlamsiz.
        if (enabled) {
            TextButton(
                onClick = onCycleRate,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(NabizColors.Card.copy(alpha = 0.6f)),
            ) {
                Text(
                    text = "${speechRate}×",
                    color = Color.White,
                    fontFamily = NabizBody,
                    fontSize = 13.sp,
                )
            }
        }
    }
}
