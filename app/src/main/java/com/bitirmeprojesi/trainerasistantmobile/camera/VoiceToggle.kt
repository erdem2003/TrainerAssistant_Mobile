package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Sesli koclugu ac/kapat.
 *
 * Gorunur bir dugme olarak duruyor cunku sesli geri bildirim ORTAK ALANDA
 * rahatsiz edici olabilir (spor salonu, ev). Ayari menuye gommek, kullaniciyi
 * uygulamayi kapatmaya iter.
 */
@Composable
fun VoiceToggle(
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onToggle,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.55f)),
    ) {
        Text(
            text = if (enabled) "🔊" else "🔇",
            fontSize = 22.sp,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}
