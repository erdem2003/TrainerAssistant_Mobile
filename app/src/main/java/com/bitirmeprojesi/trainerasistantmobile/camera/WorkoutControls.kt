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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.R

/**
 * Set ve antrenman kontrolleri.
 *
 * NEDEN ELLE BITIRME DUGMESI VAR — OTOMATIK ALGILAMA VARKEN:
 * `SetTracker` 20 saniye tekrar gelmezse seti kendiliginden kapatiyor ve cogu
 * durumda bu yeterli. Ama otomatik algilama her zaman dogru olmaz: kullanici seti
 * bitirip hemen kalkabilir (ozet gec gelir), ya da uzun bir dinlenmeden sonra ayni
 * seti surdurmek isteyebilir (set yanlis bolunur). Kontrolu tamamen otomatige
 * birakmak, yanlis bolunmus bir seti duzeltmenin yolunu kapatirdi.
 *
 * "Antrenmani bitir" AYRI bir eylem: set bitirmek dinlenmeye gecmek, antrenmani
 * bitirmek kaydi yazmak demek. Ikisini tek dugmede birlestirmek, dinlenmek isteyen
 * kullanicinin oturumunu kapatirdi.
 */
@Composable
fun WorkoutControls(
    sessionReps: Int,
    setIndex: Int,
    savedMessage: String?,
    onNewSet: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        savedMessage?.let { message ->
            Text(
                text = message,
                color = Color.White,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(SAVED_GREEN.copy(alpha = 0.9f))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }

        // Oturum toplami: sayac yalnizca AKTIF seti gosteriyor. Ikisi farkli
        // sorular — "su an kacinci tekrar" ve "bugun toplam kac yaptim".
        if (sessionReps > 0) {
            Text(
                text = stringResource(R.string.workout_session_reps, sessionReps),
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }

        Button(
            onClick = onNewSet,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Black.copy(alpha = 0.55f),
                contentColor = Color.White,
            ),
        ) {
            Text(stringResource(R.string.workout_new_set), fontSize = 13.sp)
        }

        Button(
            onClick = onFinish,
            colors = ButtonDefaults.buttonColors(
                containerColor = FINISH_BLUE.copy(alpha = 0.85f),
                contentColor = Color.White,
            ),
        ) {
            Text(stringResource(R.string.workout_finish), fontSize = 13.sp)
        }
    }
}

private val SAVED_GREEN = Color(0xFF1F6B3F)
private val FINISH_BLUE = Color(0xFF1E4B7A)
