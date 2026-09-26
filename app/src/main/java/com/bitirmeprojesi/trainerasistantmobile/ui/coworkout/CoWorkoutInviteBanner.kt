package com.bitirmeprojesi.trainerasistantmobile.ui.coworkout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens

/**
 * "X seninle birlikte antrenman yapmak istiyor" bandı (ADR 0014, Faz S7).
 *
 * `MainShell`'in ÜSTÜNE çizilir (kabuğun içine değil) — hangi sekmede
 * olunursa olunsun görünmesi gerektiği için `AppBottomNav.kt`'nin üstündeki
 * "kabuğun üzerine hiçbir şey çizilmiyor" kuralının BİLİNÇLİ istisnası:
 * bu bant sekmeye ait değil, oturuma ait.
 */
@Composable
fun CoWorkoutInviteBanner(
    invite: PendingCoWorkoutInvite?,
    onAccept: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = invite != null,
        enter = slideInVertically { -it },
        exit = slideOutVertically { -it },
        modifier = modifier,
    ) {
        if (invite == null) return@AnimatedVisibility
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NabizDimens.ScreenPadding, vertical = 8.dp)
                .clip(RoundedCornerShape(NabizDimens.CardRadius))
                .background(NabizColors.Card)
                .padding(14.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${invite.fromDisplayName} birlikte antrenman yapmak istiyor",
                    color = NabizColors.OnDark,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
                Text(
                    text = exerciseLabel(invite.exerciseId),
                    color = NabizColors.Muted,
                    fontFamily = NabizBody,
                    fontSize = 12.sp,
                )
            }
            Spacer(Modifier.width(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "Katıl",
                    color = NabizColors.Accent,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(onClick = onAccept),
                )
                Text(
                    text = "Kapat",
                    color = NabizColors.MutedMore,
                    fontFamily = NabizBody,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(onClick = onDismiss),
                )
            }
        }
    }
}
