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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
 * Uyku suresi girisi.
 *
 * ★ SUDAN FARKLI: EKLEME DEGIL AYARLAMA ★
 * Su diyalogunda "+200 ml" dugmeleri var cunku su gun icinde birikiyor. Uyku
 * ise tek bir olcum: kullanici "7,5 saat uyudum" diyor ve gerekirse duzeltiyor.
 * Bu yuzden burada bir DEGER var ve artir/azalt ile ayarlaniyor.
 *
 * ★ ADIM 15 DAKIKA ★
 * Uyku suresini dakika hassasiyetinde bilen yok; "7 saat 23 dakika uyudum"
 * diyen bir kullanici yok. 30 dakika ise 7,5 ile 8 arasini erisilemez kilardi.
 *
 * ★ "KAYDI SIL" AYRI DURUYOR ★
 * 0 saat yazmak "hic uyumadim" demek ve ortalamayi asagi ceker; kaydi silmek
 * "girmedim" demek ve ortalamaya hic girmez. Ikisi farkli sey ve kullanicinin
 * yanlislikla girdigi bir geceyi geri almasi icin ikincisi gerekiyor.
 */
@Composable
fun SleepDialog(
    currentMinutes: Int?,
    saving: Boolean,
    onSave: (Int) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    var minutes by remember { mutableIntStateOf(currentMinutes ?: DEFAULT_MINUTES) }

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
                text = stringResource(R.string.sleep_title),
                color = FigmaColors.OnDark,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.sleep_subtitle),
                color = FigmaColors.Muted,
                fontFamily = MontserratAlternates,
                fontSize = 12.sp,
            )

            Spacer(Modifier.height(24.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                StepButton("−") { minutes = (minutes - STEP).coerceAtLeast(MIN) }
                Text(
                    text = formatSleep(minutes),
                    color = FigmaColors.Accent,
                    fontFamily = MontserratAlternates,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                )
                StepButton("+") { minutes = (minutes + STEP).coerceAtMost(MAX) }
            }

            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PRESET_HOURS.forEach { hours ->
                    val value = hours * 60
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (minutes == value) FigmaColors.Accent else FigmaColors.Dark,
                            )
                            .clickable { minutes = value }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.sleep_preset_hours, hours),
                            color = if (minutes == value) FigmaColors.Background
                            else FigmaColors.Muted,
                            fontFamily = MontserratAlternates,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(
                        if (saving) FigmaColors.Accent.copy(alpha = 0.5f) else FigmaColors.Accent,
                    )
                    .clickable(enabled = !saving) { onSave(minutes) }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    color = FigmaColors.Background,
                    fontFamily = MontserratAlternates,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = FigmaColors.Muted,
                    fontFamily = MontserratAlternates,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(onClick = onDismiss).padding(8.dp),
                )
                // Yalnizca KAYIT VARSA gorunuyor: olmayan bir kaydi silmeyi
                // teklif etmek anlamsiz olurdu.
                if (currentMinutes != null) {
                    Text(
                        text = stringResource(R.string.sleep_clear),
                        color = FigmaColors.Error,
                        fontFamily = MontserratAlternates,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clickable(enabled = !saving, onClick = onClear)
                            .padding(8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(FigmaColors.Dark)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = FigmaColors.OnDark,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
        )
    }
}

/** "7 sa 30 dk" / "8 sa". Tam saatte dakika yazilmiyor. */
fun formatSleep(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return if (rest == 0) "$hours sa" else "$hours sa $rest dk"
}

private val PRESET_HOURS = listOf(6, 7, 8)

private const val DEFAULT_MINUTES = 7 * 60
private const val STEP = 15

/** `sleep_logs_minutes_range` kisitiyla ayni (health-service 002_sleep.sql). */
private const val MIN = 0
private const val MAX = 1440
