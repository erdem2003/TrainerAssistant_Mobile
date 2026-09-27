package com.bitirmeprojesi.trainerasistantmobile.ui.coworkout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBanner
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBannerType
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing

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
        // Figma `Banner` Type=Co-workout invite (24:327 / Bugün 30:137).
        HacimBanner(
            type = HacimBannerType.CoWorkoutInvite,
            title = "${invite.fromDisplayName} canlı antrenmanda",
            body = "${exerciseLabel(invite.exerciseId)} · seni bekliyor",
            actionLabel = "Katıl",
            onAction = onAccept,
            onClose = onDismiss,
            modifier = Modifier.padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.sm),
        )
    }
}
