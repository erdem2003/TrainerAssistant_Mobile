package com.bitirmeprojesi.trainerasistantmobile.ui.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/** Onboarding giriş — Figma `05 — Onboarding / Giriş`. */
@Composable
fun OnboardingSplashScreen(onStart: () -> Unit, modifier: Modifier = Modifier) {
    val c = HacimTheme.colors
    HacimScreen(modifier) {
        Column(
            Modifier.weight(1f).padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.xl),
        ) {
            Box(Modifier.fillMaxWidth().height(330.dp)) {
                Box(Modifier.size(280.dp).offset(x = 36.dp, y = 20.dp).clip(CircleShape).background(c.bgRewardSubtle))
                Image(painterResource(R.drawable.ill3d_camera), null, Modifier.size(240.dp).offset(x = 60.dp, y = 40.dp))
                Image(painterResource(R.drawable.ill3d_medal), null, Modifier.size(112.dp).offset(x = 230.dp, y = 190.dp))
            }
            Text("Seni biraz\ntanıyalım.", style = HacimType.displayL.copy(fontSize = 44.sp, lineHeight = 50.sp), color = c.textPrimary)
            Text("Kilo, boy, yaş ve hedefin; eşiklerini ve programını kişiselleştirir. 1 dakika sürer.", style = HacimType.bodyL, color = c.textSecondary)
            Spacer(Modifier.weight(1f))
        }
        HacimButton(
            "Başlayalım", onStart, icon = HacimIcons.ArrowRight,
            modifier = Modifier.fillMaxWidth().padding(start = HacimSpacing.screen, end = HacimSpacing.screen, bottom = HacimSpacing.x3xl),
        )
    }
}
