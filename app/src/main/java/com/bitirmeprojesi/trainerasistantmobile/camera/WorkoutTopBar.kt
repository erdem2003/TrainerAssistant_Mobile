package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/**
 * Oturum üst çubuğu — Figma `Oturum üst çubuğu` (37:181): solda egzersiz + durum hapı,
 * sağda ses ve kapat (44dp, %20 beyaz zemin).
 *
 * ★ GELİŞTİRİCİ KATMANLARI BURADAN AÇILIYOR ★
 * FPS, gecikme yüzdelikleri ve açı değerleri kullanıcıya gösterilmiyor; HAPIN ÜZERİNE UZUN
 * BASINCA açılıyorlar. Gizli bir hareket çünkü kullanıcının yanlışlıkla bulması istenmiyor.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WorkoutTopBar(
    exerciseTitle: String,
    /** "Set 2", "Hazırlanıyor", "Set 2 tamam" … */
    status: String,
    voiceEnabled: Boolean,
    devMode: Boolean,
    onClose: () -> Unit,
    onToggleVoice: () -> Unit,
    onToggleDevMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = HacimTheme.colors
    Row(
        modifier.fillMaxWidth().height(44.dp).padding(horizontal = HacimSpacing.screen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.clip(RoundedCornerShape(HacimRadius.full))
                .background(if (devMode) c.bgBrand else c.sessionTrack.copy(alpha = 0.2f))
                .combinedClickable(onClick = {}, onLongClick = onToggleDevMode)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(exerciseTitle, style = HacimType.bodyMStrong, color = c.sessionText, maxLines = 1)
            Text(status, style = HacimType.bodyM, color = c.sessionText, modifier = Modifier.alpha(0.65f), maxLines = 1)
        }
        Box(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            SessionIconButton(if (voiceEnabled) HacimIcons.Voice else HacimIcons.VoiceOff, if (voiceEnabled) "Sesi kapat" else "Sesi aç", onToggleVoice)
            SessionIconButton(HacimIcons.Close, "Kapat", onClose)
        }
    }
}

@Composable
private fun SessionIconButton(icon: ImageVector, cd: String, onClick: () -> Unit) {
    val c = HacimTheme.colors
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(HacimRadius.md)).background(c.sessionTrack.copy(alpha = 0.2f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, cd, Modifier.size(22.dp), tint = c.sessionText) }
}
