package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates

/**
 * Antrenman kaydinin akibetini gosteren serit.
 *
 * NEDEN AYRI BIR BILESEN VE NEDEN KALICI:
 * Kayit basarisiz olursa kullanici bunu OGRENMEK zorunda. Gecici bir bildirim
 * (snackbar) kacirilabilir ve antrenman verisi sessizce kaybolur. Bu serit
 * hata durumunda kullanici kapatana ya da tekrar deneyip basarili olana kadar
 * ekranda kaliyor.
 *
 * Basari durumu ise gecici — `CameraPreview` birkac saniye sonra temizliyor.
 */
@Composable
fun UploadStatusBanner(
    state: WorkoutUploadViewModel.UploadState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        is WorkoutUploadViewModel.UploadState.Idle -> Unit

        is WorkoutUploadViewModel.UploadState.Sending -> Banner(
            background = Color.Black.copy(alpha = 0.55f),
            modifier = modifier,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    color = FigmaColors.OnDark,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Antrenman kaydediliyor…",
                    color = FigmaColors.OnDark,
                    fontFamily = MontserratAlternates,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
        }

        is WorkoutUploadViewModel.UploadState.Saved -> Banner(
            background = FigmaColors.Accent.copy(alpha = 0.22f),
            modifier = modifier,
        ) {
            Text(
                text = "Kaydedildi · ${state.totalSets} set, ${state.totalReps} tekrar",
                color = FigmaColors.Accent,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
            )
        }

        is WorkoutUploadViewModel.UploadState.Failed -> Banner(
            background = FigmaColors.Error.copy(alpha = 0.22f),
            modifier = modifier,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = state.message,
                    color = FigmaColors.Error,
                    fontFamily = MontserratAlternates,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    if (state.canRetry) {
                        Text(
                            text = "Tekrar dene",
                            color = FigmaColors.OnDark,
                            fontFamily = MontserratAlternates,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable(onClick = onRetry),
                        )
                    }
                    Text(
                        text = "Kapat",
                        color = FigmaColors.Muted,
                        fontFamily = MontserratAlternates,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable(onClick = onDismiss),
                    )
                }
            }
        }
    }
}

@Composable
private fun Banner(
    background: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}
