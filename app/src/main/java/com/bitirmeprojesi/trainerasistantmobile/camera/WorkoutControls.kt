package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonSize
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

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
    // Figma oturum ekranlarında kontrol satırı çizilmemiş (set kapanışı sesle/otomatik
    // varsayılmış); uygulamada seti kapatmanın yolu bu düğmeler, o yüzden oturum moduna
    // uygun, sade bir satır olarak duruyorlar: tek dolu (birincil) düğme "Bitir".
    val setInProgress = currentSetReps > 0
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
        SessionPill(
            if (setInProgress) stringResource(R.string.workout_finish_set) else stringResource(R.string.workout_new_set),
            if (setInProgress) onFinishSet else onNewSet,
            enabled = setInProgress || sessionReps > 0,
            modifier = Modifier.weight(1f),
        )
        HacimButton(
            stringResource(R.string.workout_finish), onFinish,
            Modifier.weight(1f), size = HacimButtonSize.M, enabled = sessionReps > 0 || setInProgress,
        )
    }
}

@Composable
private fun SessionPill(text: String, onClick: () -> Unit, enabled: Boolean, modifier: Modifier) {
    val c = HacimTheme.colors
    Box(
        modifier.height(44.dp).clip(RoundedCornerShape(HacimRadius.lg))
            .background(c.sessionTrack.copy(alpha = if (enabled) 0.2f else 0.1f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = HacimType.bodyMStrong, color = c.sessionText.copy(alpha = if (enabled) 1f else 0.4f)) }
}
