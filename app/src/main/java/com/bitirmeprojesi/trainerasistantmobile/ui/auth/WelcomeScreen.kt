package com.bitirmeprojesi.trainerasistantmobile.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/** Karşılama — Figma `04 — Auth / Karşılama`. */
@Composable
fun WelcomeScreen(
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Misafir modu: hesap açmadan bir şınav antrenmanı. */
    onTryClick: () -> Unit = {},
) {
    val c = HacimTheme.colors
    HacimScreen(modifier) {
        Column(
            Modifier.weight(1f).padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
        ) {
            // 3D kompozisyon: yumuşak daire + dambıl + madalya + mesaj balonu
            Box(Modifier.fillMaxWidth().height(250.dp)) {
                Box(Modifier.size(240.dp).offset(x = 26.dp, y = 8.dp).clip(CircleShape).background(c.bgBrandSubtle))
                Image(painterResource(R.drawable.ill3d_dumbbell), null, Modifier.size(230.dp).offset(x = 60.dp, y = 40.dp))
                Image(painterResource(R.drawable.ill3d_medal), null, Modifier.size(128.dp).offset(x = 215.dp, y = (-4).dp))
                Image(painterResource(R.drawable.ill3d_bubble), null, Modifier.size(100.dp).offset(x = 6.dp, y = 168.dp))
            }
            Text("nabız", style = HacimType.h2, color = c.textBrand)
            Text(
                "Formunu gören\nkoç, cebinde.",
                style = HacimType.displayL.copy(fontSize = 36.sp, lineHeight = 42.sp),
                color = c.textPrimary,
            )
            Text("Kamera tekrarlarını sayar, formunu düzeltir, sesle yönlendirir.", style = HacimType.bodyL, color = c.textSecondary)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                Icon(HacimIcons.Lock, null, Modifier.size(16.dp), tint = c.textSuccess)
                Text("Görüntün telefondan hiç çıkmaz.", style = HacimType.caption, color = c.textSecondary)
            }
        }
        Column(
            // Üç buton (misafir modu): aralıklar daraldı, tanıtım metni küçük ekranda kırpılmasın.
            Modifier.fillMaxWidth().padding(start = HacimSpacing.screen, end = HacimSpacing.screen, bottom = HacimSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm),
        ) {
            HacimButton("Hesap oluştur", onRegisterClick, Modifier.fillMaxWidth(), icon = HacimIcons.ArrowRight)
            HacimButton("Giriş yap", onLoginClick, Modifier.fillMaxWidth(), style = HacimButtonStyle.Secondary)
            HacimButton("Hesap açmadan dene", onTryClick, Modifier.fillMaxWidth(), style = HacimButtonStyle.Ghost)
        }
    }
}
