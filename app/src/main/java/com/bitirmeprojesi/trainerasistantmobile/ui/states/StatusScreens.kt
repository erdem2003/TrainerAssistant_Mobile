package com.bitirmeprojesi.trainerasistantmobile.ui.states

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/**
 * Tam ekran durum sayfaları — Figma `13 — Durumlar & İzinler`.
 * Hepsi aynı iskelet: esnek boşluk · görsel · başlık · açıklama · esnek boşluk ·
 * birincil buton · (isteğe bağlı) ghost buton.
 */
@Composable
fun HacimStatusScreen(
    title: String,
    body: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    primaryIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    visual: @Composable ColumnScope.() -> Unit,
) {
    val c = HacimTheme.colors
    HacimScreen(modifier) {
        Column(
            Modifier.weight(1f).fillMaxWidth()
                .padding(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.xs, bottom = HacimSpacing.x3xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
        ) {
            Spacer(Modifier.weight(1f))
            visual()
            Text(title, style = HacimType.h1, color = c.textPrimary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text(body, style = HacimType.bodyL, color = c.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.weight(1f))
            HacimButton(primaryLabel, onPrimary, Modifier.fillMaxWidth(), icon = primaryIcon)
            if (secondaryLabel != null && onSecondary != null) {
                HacimButton(secondaryLabel, onSecondary, Modifier.fillMaxWidth(), style = HacimButtonStyle.Ghost)
            }
        }
    }
}

/** Figma `Durum / Genel hata` (51:82). */
@Composable
fun GeneralErrorContent(onRetry: () -> Unit, onHome: (() -> Unit)?, modifier: Modifier = Modifier) {
    HacimStatusScreen(
        title = "Bir şeyler ters gitti.",
        body = "Sunucu şu an yanıt vermiyor. Verilerin güvende; birkaç dakika sonra tekrar dene.",
        primaryLabel = "Tekrar dene",
        onPrimary = onRetry,
        primaryIcon = HacimIcons.Refresh,
        secondaryLabel = onHome?.let { "Ana sayfaya dön" },
        onSecondary = onHome,
        modifier = modifier,
    ) {
        Image(painterResource(R.drawable.ill3d_cloud_off), null, Modifier.size(176.dp))
    }
}

/** Figma `Durum / Çevrimdışı` (51:56). Antrenman çevrimdışı da başlatılabilir. */
@Composable
fun OfflineContent(onStartWorkout: () -> Unit, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    HacimStatusScreen(
        title = "İnternet bağlantısı yok.",
        body = "Antrenman yine de başlatılabilir; sayım ve form analizi tamamen telefonda çalışır. Kaydı bağlantı gelince yeniden deneyebilirsin.",
        primaryLabel = "Antrenmana başla",
        onPrimary = onStartWorkout,
        primaryIcon = HacimIcons.Dumbbell,
        secondaryLabel = "Tekrar dene",
        onSecondary = onRetry,
        modifier = modifier,
    ) {
        Image(painterResource(R.drawable.ill3d_cloud_off), null, Modifier.size(208.dp))
    }
}

/** Figma `Durum / Oturum süresi doldu` (51:108). */
@Composable
fun SessionExpiredContent(onLogin: () -> Unit, modifier: Modifier = Modifier) {
    val c = HacimTheme.colors
    HacimStatusScreen(
        title = "Güvenlik için tekrar giriş yap.",
        body = "Oturumun 30 gün sonra doldu. Cihazdaki yüklenmemiş antrenmanlar silinmez.",
        primaryLabel = "Giriş yap",
        onPrimary = onLogin,
        modifier = modifier,
    ) {
        Box(
            Modifier.size(120.dp).clip(RoundedCornerShape(HacimRadius.x3xl)).background(c.bgBrandSubtle),
            contentAlignment = Alignment.Center,
        ) { Icon(HacimIcons.LockLarge, null, Modifier.size(56.dp), tint = c.iconBrand) }
    }
}
