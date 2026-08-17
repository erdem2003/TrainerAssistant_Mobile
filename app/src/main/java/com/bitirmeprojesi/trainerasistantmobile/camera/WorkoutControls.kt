package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates

/**
 * Antrenman kontrolleri — Figma "Workout · Canli Antrenman (birlesik)".
 *
 * UC BUTON, TEK SATIR, TAM GENISLIK. Onceden sag kenarda alt alta iki kucuk
 * dugmeydi; kullanici yerde ve telefondan uzakta oldugu icin buyuk ve alt
 * kenarda olmalari gerekiyor.
 *
 * ★ "SET BITIR" VE "YENI SET" AYNI MOTOR CAGRISINI YAPIYOR ★
 * `WorkoutSession.startNewSet()` acik seti kapatip yenisine geciyor — yani iki
 * eylem cekirdek tarafinda ayni. Ayrimi ETKINLIK durumu tasiyor:
 *
 *   acik sette tekrar VAR  -> "Set bitir" etkin, "Yeni set" soluk
 *   acik set BOS           -> "Yeni set" etkin, "Set bitir" soluk
 *
 * Boylece kullanici hangi durumda oldugunu dugmelere bakarak goruyor ve ayni
 * anda iki dugme ayni isi yapiyormus gibi durmuyor.
 *
 * Gercekten AYRI davranmalari icin cekirdekte bir "dinlenme" fazi gerekir
 * (set kapanir ama sayim BASLAMAZ). Bu, `SessionPhase` FSM'ine dokunmak demek
 * ve CV tarafinin karari; simdilik yapilmadi.
 *
 * "Bitir" AYRI BIR SEY: seti degil ANTRENMANI kapatir ve kaydi sunucuya yazar.
 * Bu yuzden tek dolu (birincil) dugme o — geri donusu olmayan eylem, digerlerinden
 * ayirt edilebilir olmali.
 */
@Composable
fun WorkoutControls(
    sessionReps: Int,
    setIndex: Int,
    currentSetReps: Int,
    onFinishSet: () -> Unit,
    onNewSet: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val setInProgress = currentSetReps > 0

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Oturum toplami: sayac yalnizca AKTIF seti gosteriyor. Ikisi farkli
        // sorular — "su an kacinci tekrar" ve "bu antrenmanda toplam kac yaptim".
        if (sessionReps > 0) {
            Text(
                text = stringResource(R.string.workout_session_reps, sessionReps),
                color = Color.White.copy(alpha = 0.75f),
                fontFamily = MontserratAlternates,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ControlButton(
                text = stringResource(R.string.workout_finish_set),
                onClick = onFinishSet,
                enabled = setInProgress,
            )
            ControlButton(
                text = stringResource(R.string.workout_new_set),
                onClick = onNewSet,
                enabled = !setInProgress,
            )
            ControlButton(
                text = stringResource(R.string.workout_finish),
                onClick = onFinish,
                enabled = sessionReps > 0,
                primary = true,
            )
        }
    }
}

/**
 * Tasarimdaki pill buton: h=62, r=31.
 *
 * [primary] dolu beyaz, digerleri cerceveli. Devre disiyken ikisi de soluyor
 * ama GIZLENMIYOR: kaybolan bir dugme, yerini digerlerine kaydirir ve kullanici
 * her durum degisiminde dugmelerin yerini yeniden ogrenmek zorunda kalirdi.
 */
@Composable
private fun RowScope.ControlButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    primary: Boolean = false,
) {
    val alpha = if (enabled) 1f else 0.35f

    Box(
        modifier = Modifier
            .weight(1f)
            .height(62.dp)
            .clip(RoundedCornerShape(31.dp))
            .background(
                if (primary) FigmaColors.OnDark.copy(alpha = alpha)
                else Color.Black.copy(alpha = 0.35f * alpha)
            )
            .then(
                if (primary) Modifier
                else Modifier.border(
                    1.dp,
                    FigmaColors.OnDark.copy(alpha = 0.75f * alpha),
                    RoundedCornerShape(31.dp),
                )
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (primary) {
                FigmaColors.Dark.copy(alpha = alpha)
            } else {
                FigmaColors.OnDark.copy(alpha = alpha)
            },
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
        )
    }
}
