package com.bitirmeprojesi.trainerasistantmobile.camera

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.workout.CompletedSet
import com.bitirmeprojesi.trainerasistantmobile.R
import kotlin.math.roundToInt

/**
 * Set kapandiginda gosterilen ozet.
 *
 * NEDEN SET SONUNDA, TEKRAR SONUNDA DEGIL:
 * Tekrar sirasinda kullanici ekrani goremiyor (yere bakiyor) — o an gorsel bilgi
 * bosa gider, sesli kocluk onun isi. Set bittiginde ise kullanici dogruluyor ve
 * nefesleniyor; DEGERLENDIRME icin dogru an tam burasi.
 *
 * NE GOSTERILIYOR: sayi, sure, ve varsa hangi hatanin kac kez tekrarlandigi.
 * Hata YOKSA bunu acikca soyluyoruz — "hata yok" bilgisi, hata listesi kadar
 * degerli ve kullaniciya dogru yaptigini soylemeyen bir koc eksik kocluk yapar.
 */
@Composable
fun SetSummaryCard(
    set: CompletedSet,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.82f))
            .padding(horizontal = 22.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.set_summary_title, set.index),
            color = SUMMARY_ACCENT,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = set.repCount.toString(),
                color = Color.White,
                fontSize = 46.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.set_summary_reps),
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 16.sp,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        Text(
            text = stringResource(R.string.set_summary_duration, set.durationSeconds.roundToInt()),
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 14.sp,
        )

        val errors = set.errorCounts()
        if (errors.isEmpty()) {
            Text(
                text = stringResource(R.string.set_summary_clean),
                color = SUMMARY_GOOD,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
        } else {
            errors.entries.sortedBy { it.key.priority }.forEach { (error, count) ->
                Text(
                    text = stringResource(labelFor(error), count),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 14.sp,
                )
            }
        }
    }
}

private fun labelFor(error: FormError): Int = when (error) {
    FormError.HIP_SAG -> R.string.set_error_hip_sag
    FormError.HIP_PIKE -> R.string.set_error_hip_pike
    FormError.INSUFFICIENT_DEPTH -> R.string.set_error_depth
    FormError.PARTIAL_LOCKOUT -> R.string.set_error_lockout
    FormError.TOO_FAST -> R.string.set_error_too_fast
}

private val SUMMARY_ACCENT = Color(0xFF7EC8FF)
private val SUMMARY_GOOD = Color(0xFF5BE07A)
