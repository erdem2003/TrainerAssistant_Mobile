package com.bitirmeprojesi.trainerasistantmobile.ui.dashboard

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
 * Gunluk tekrar hedefi duzenleme.
 *
 * KLAVYE YOK, ARTIR/AZALT VAR: hedef bir metin degil bir MIKTAR ve kullanici onu
 * genelde birkac basamak oynatiyor. Klavye acmak, iki dokunusluk bir isi
 * form doldurmaya cevirirdi. Serbest sayi girisi gerekirse hazir ayarlar yaninda
 * ayrica eklenir.
 *
 * ADIM 5: 1'er artirmak 20'den 50'ye cikarken 30 dokunus demek; 10'ar artirmak
 * ise 20-25 arasini erisilemez kilardi.
 */
@Composable
fun DailyGoalDialog(
    current: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember { mutableIntStateOf(current) }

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
                text = stringResource(R.string.goal_dialog_title),
                color = FigmaColors.OnDark,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.goal_dialog_subtitle),
                color = FigmaColors.Muted,
                fontFamily = MontserratAlternates,
                fontSize = 12.sp,
            )

            Spacer(Modifier.height(22.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                StepButton("−") { value = (value - STEP).coerceAtLeast(MIN) }
                Text(
                    text = value.toString(),
                    color = FigmaColors.Accent,
                    fontFamily = MontserratAlternates,
                    fontWeight = FontWeight.Bold,
                    fontSize = 46.sp,
                )
                StepButton("+") { value = (value + STEP).coerceAtMost(MAX) }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.goal_dialog_unit),
                color = FigmaColors.Muted,
                fontFamily = MontserratAlternates,
                fontSize = 12.sp,
            )

            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PRESETS.forEach { preset ->
                    PresetChip(
                        value = preset,
                        selected = value == preset,
                        onClick = { value = preset },
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(FigmaColors.Accent)
                    .clickable { onConfirm(value) }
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
            Text(
                text = stringResource(R.string.action_cancel),
                color = FigmaColors.Muted,
                fontFamily = MontserratAlternates,
                fontSize = 13.sp,
                modifier = Modifier
                    .clickable(onClick = onDismiss)
                    .padding(8.dp),
            )
        }
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(50.dp)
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
            fontSize = 24.sp,
        )
    }
}

@Composable
private fun PresetChip(value: Int, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) FigmaColors.Accent else FigmaColors.Dark)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Text(
            text = value.toString(),
            color = if (selected) FigmaColors.Background else FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
        )
    }
}

private val PRESETS = listOf(10, 20, 30, 50)

/** `profiles_daily_goal_range` ile ayni sinirlar (user-service 001_initial.sql). */
private const val MIN = 1
private const val MAX = 1000
private const val STEP = 5
