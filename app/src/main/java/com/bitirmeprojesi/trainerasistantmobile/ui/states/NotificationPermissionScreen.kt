package com.bitirmeprojesi.trainerasistantmobile.ui.states

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/**
 * Bildirim izni — Figma `İzin / Bildirim izni` (51:2) ve `İzin / Bildirim reddedildi` (51:29).
 *
 * Sistem penceresinden ÖNCE neden istendiği anlatılır; reddedilince Android bir
 * daha sormuyor, bu yüzden ikinci hâl kullanıcıyı sistem ayarlarına yönlendirir.
 * Uygulama bildirimsiz de tam çalışır — bu bir kapı değil.
 */
@Composable
fun NotificationPermissionContent(
    denied: Boolean,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = HacimTheme.colors
    Column(
        modifier.fillMaxSize().background(c.bgCanvas).systemBarsPadding().padding(horizontal = HacimSpacing.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
    ) {
        Spacer(Modifier.weight(if (denied) 0.6f else 0.5f))
        Image(painterResource(R.drawable.ill3d_bell), null, Modifier.size(if (denied) 150.dp else 200.dp))
        if (denied) {
            Text("Bildirimler kapalı.", style = HacimType.h1, color = c.textPrimary, textAlign = TextAlign.Center)
            Text(
                "Hatırlatma ve davetleri kaçırabilirsin. İstersen Ayarlar’dan açabilirsin; uygulama bildirimsiz de tam çalışır.",
                style = HacimType.bodyL, color = c.textSecondary, textAlign = TextAlign.Center,
            )
        } else {
            Text("Hatırlatma ister misin?", style = HacimType.h1, color = c.textPrimary, textAlign = TextAlign.Center)
            Text(
                "Programındaki saatte tek bir bildirim; arkadaş isteği ve canlı antrenman davetleri de buradan gelir. Bildirimle reklam gönderilmez.",
                style = HacimType.bodyL, color = c.textSecondary, textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.weight(1f))
        if (denied) {
            HacimButton("Ayarları aç", onOpenSettings, Modifier.fillMaxWidth(), icon = HacimIcons.Settings)
            HacimButton("Tamam", onLater, Modifier.fillMaxWidth().padding(bottom = HacimSpacing.lg), style = HacimButtonStyle.Ghost)
        } else {
            HacimButton("Bildirimlere izin ver", onAllow, Modifier.fillMaxWidth())
            HacimButton("Şimdi değil", onLater, Modifier.fillMaxWidth().padding(bottom = HacimSpacing.lg), style = HacimButtonStyle.Ghost)
        }
    }
}
