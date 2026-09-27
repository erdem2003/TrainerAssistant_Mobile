package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import androidx.annotation.RawRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.AnimatedWebp
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTopBarBack
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/**
 * Kurulumdan önce doğru formu gösteren rehber (Figma `08 — Antrenman`,
 * `Antrenman / Form rehberi · Squat|Şınav`).
 *
 * Animasyon Blender'da üretildi (`docs/design-assets/exercise-demo`); üstündeki açılar
 * uygulamanın ölçtüğü feature'larla aynı (squat.md / pushup.md). Rehberi olmayan
 * egzersizlerde bu ekran atlanır — bkz. [hasFormGuide].
 */
private data class FormGuide(
    val title: String,
    @RawRes val animation: Int,
    val aspect: Float,
    val rules: List<Pair<String, String>>,
    val cameraTip: String,
)

private fun guideFor(exerciseId: String): FormGuide? = when (exerciseId) {
    WorkoutRecord.SQUAT -> FormGuide(
        title = "Doğru form · Squat",
        animation = R.raw.form_guide_squat,
        aspect = 4f / 5f,
        rules = listOf(
            "Kalça diz hizasına insin" to "Derinlik; uygulama “Biraz daha aşağı in” der",
            "Göğüs yukarıda kalsın" to "Gövde çok öne eğilirse sesli uyarı",
            "Topuklar yerde, dizler ayak ucu yönünde" to "Kalkarken topuklarından it",
        ),
        cameraTip = "Telefonu yan tarafına, diz–kalça yüksekliğine koy (~1,5 m). Derinlik bu açıdan ölçülür.",
    )
    WorkoutRecord.PUSH_UP -> FormGuide(
        title = "Doğru form · Şınav",
        animation = R.raw.form_guide_pushup,
        aspect = 1f,
        rules = listOf(
            "Omuz–kalça–bilek tek çizgi" to "Kalça sarkarsa ya da kalkarsa sesli uyarı",
            "Dirsekler geriye, gövdeye yakın" to "Göğüs yere yaklaşana kadar in",
            "Tam yukarı çık" to "Kollar düz olunca tekrar sayılır",
        ),
        cameraTip = "Telefonu yan tarafına, yere yakın koy (~1,5 m). Vücudun baştan ayağa görünmeli.",
    )
    else -> null
}

fun hasFormGuide(exerciseId: String): Boolean = guideFor(exerciseId) != null

@Composable
fun FormGuideScreen(exerciseId: String, onProceed: () -> Unit, onBack: () -> Unit) {
    val guide = guideFor(exerciseId)
    if (guide == null) {
        LaunchedEffect(exerciseId) { onProceed() }
        return
    }
    val c = HacimTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(c.bgCanvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        HacimTopBarBack(guide.title, onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.xs, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AnimatedWebp(
                resId = guide.animation,
                contentDescription = guide.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(guide.aspect)
                    .clip(RoundedCornerShape(HacimRadius.x3xl))
                    .background(c.bgSurface),
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                guide.rules.forEach { (title, sub) -> RuleRow(title, sub) }
            }
            Spacer(Modifier.weight(1f, fill = false))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(HacimRadius.lg))
                    .background(c.bgBrandSubtle)
                    .padding(horizontal = 14.dp, vertical = HacimSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(HacimIcons.Camera, null, Modifier.size(20.dp), tint = c.iconBrand)
                Text(guide.cameraTip, style = HacimType.caption, color = c.textBrand)
            }
            HacimButton(
                label = "Anladım · kuruluma geç",
                onClick = onProceed,
                icon = HacimIcons.ArrowRight,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun RuleRow(title: String, subtitle: String) {
    val c = HacimTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(26.dp).clip(RoundedCornerShape(HacimRadius.sm)).background(c.bgSuccessSubtle),
            contentAlignment = Alignment.Center,
        ) { Icon(HacimIcons.Check, null, Modifier.size(16.dp), tint = c.textSuccess) }
        Column {
            Text(title, style = HacimType.bodyMStrong, color = c.textPrimary)
            Text(subtitle, style = HacimType.caption, color = c.textSecondary)
        }
    }
}
