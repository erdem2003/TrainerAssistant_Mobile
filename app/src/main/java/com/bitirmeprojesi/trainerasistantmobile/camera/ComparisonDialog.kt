package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bitirmeprojesi.trainerasistant.core.session.RepClip
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors

private val ERR = Color(0xFFFF8A80)

/**
 * D2 — hatalı tekrar ile setin en temiz tekrarını yan yana oynatır.
 *
 * ★ MEVCUT OYNATMA MOTORUNU YENİDEN KULLANIYOR ★
 * Tekli oynatma (`RepReplayDialog`) neyi nasıl çizeceğini zaten çözmüş; burada
 * aynı [ReplayCanvas]'ı iki kez, yan yana çağırıyoruz. İkinci bir animasyon
 * mantığı yazmak, aynı formülü ikinci kez yazmak olurdu.
 */
@Composable
fun ComparisonDialog(
    errorClip: RepClip,
    cleanClip: RepClip,
    mirrorX: Boolean,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(NabizColors.Card)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                "Karşılaştır",
                color = Color.White,
                fontFamily = NabizDisplay,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
            )

            ComparisonPane(
                label = "Tekrar #${errorClip.repIndex}",
                tagColor = ERR,
                clip = errorClip,
                mirrorX = mirrorX,
            )
            ComparisonPane(
                label = "Tekrar #${cleanClip.repIndex}",
                tagColor = NabizColors.Accent,
                clip = cleanClip,
                mirrorX = mirrorX,
            )

            errorClip.errors.firstOrNull()?.let { error ->
                Text(
                    text = stringResource(formErrorLabel(error)),
                    color = ERR,
                    fontFamily = NabizBody,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }

            Text(
                text = stringResource(R.string.replay_close),
                color = NabizColors.Accent,
                fontFamily = NabizBody,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 26.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun ComparisonPane(label: String, tagColor: Color, clip: RepClip, mirrorX: Boolean) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(NabizColors.Background)
            .padding(16.dp),
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(13.dp))
                .background(tagColor)
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(
                if (clip.errors.isEmpty()) "Temiz" else "Hatalı",
                color = NabizColors.Background,
                fontFamily = NabizBody,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
            )
        }
        Spacer(Modifier.height(6.dp))

        Text(
            label,
            color = Color.White,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
        )
        Spacer(Modifier.height(8.dp))
        ReplayCanvas(clip = clip, mirrorX = mirrorX)
    }
}
