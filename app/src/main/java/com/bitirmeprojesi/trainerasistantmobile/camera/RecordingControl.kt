package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors

/**
 * Set kaydi kontrolu — GELISTIRME ARACI, kalici bir urun ekrani degil.
 *
 * NEDEN VAR: form esikleri (ADIM 17) henuz olculmedi. Internetten toplanan veri
 * seti onlari dogrulayamiyor cunku klipler tek tekrarlik ve farkli insanlara ait;
 * form kurallari ise kisinin KENDI referansina dayaniyor. Eksik olan tek sey tek
 * kisinin cok tekrarli gercek bir kaydi — bu dugme onu uretiyor.
 *
 * Kayit bitince dosya adi gosteriliyor ki kullanici hangi dosyayi cekecegini bilsin.
 */
@Composable
fun RecordingControl(
    isRecording: Boolean,
    frameCount: Int,
    savedPath: String?,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        savedPath?.let { name ->
            Text(
                text = stringResource(R.string.recording_saved, name),
                color = Color.White,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(NabizColors.Card.copy(alpha = 0.8f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }

        Button(
            onClick = onToggle,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isRecording) RECORDING_RED else NabizColors.Card.copy(alpha = 0.7f),
                contentColor = Color.White,
            ),
        ) {
            Text(
                text = if (isRecording) {
                    stringResource(R.string.recording_stop, frameCount)
                } else {
                    stringResource(R.string.recording_start)
                },
                fontSize = 14.sp,
            )
        }
    }
}

private val RECORDING_RED = Color(0xFFB3261E)
