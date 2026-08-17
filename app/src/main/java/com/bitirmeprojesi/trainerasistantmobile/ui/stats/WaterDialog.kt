package com.bitirmeprojesi.trainerasistantmobile.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates

/**
 * Su ekleme.
 *
 * ★ SERBEST SAYI GIRISI YOK, HAZIR MIKTARLAR VAR ★
 * Kullanici gunde 6-8 kez su ekliyor; her seferinde klavye acip sayi yazmak bu
 * ozelligi kullanilmaz kilardi. Degerler bardak/sise olculeri: 200 ml bir
 * bardak, 500 ml kucuk sise, 750 ml matara.
 *
 * ★ SIFIRLAMA AYRI DURUYOR ★
 * "Ekle" birikimli ve geri alinamaz bir islem (sunucu tarafinda idempotent
 * degil, bilincli — bkz. health-service water router). Yanlislikla iki kez
 * eklendiginde kullanicinin cikis yolu bu dugme.
 */
@Composable
fun WaterDialog(
    currentMl: Int,
    saving: Boolean,
    onAdd: (Int) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(FigmaColors.Surface)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.water_title),
                color = FigmaColors.OnDark,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.water_subtitle),
                color = FigmaColors.Muted,
                fontFamily = MontserratAlternates,
                fontSize = 12.sp,
            )

            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.unit_ml, currentMl),
                color = FigmaColors.Accent,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Bold,
                fontSize = 40.sp,
            )
            Text(
                text = stringResource(R.string.water_today),
                color = FigmaColors.Muted,
                fontFamily = MontserratAlternates,
                fontSize = 12.sp,
            )

            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PRESETS.forEach { amount ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(FigmaColors.Dark)
                            .clickable(enabled = !saving) { onAdd(amount) }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+$amount",
                            color = FigmaColors.OnDark,
                            fontFamily = MontserratAlternates,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(FigmaColors.Accent)
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.water_done),
                    color = FigmaColors.Background,
                    fontFamily = MontserratAlternates,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.water_reset),
                color = FigmaColors.Error,
                fontFamily = MontserratAlternates,
                fontSize = 12.sp,
                modifier = Modifier
                    .clickable(enabled = !saving, onClick = onReset)
                    .padding(8.dp),
            )
        }
    }
}

/** Bardak (200), kucuk sise (500), matara (750). */
private val PRESETS = listOf(200, 500, 750)
