package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.EXERCISE_OPTIONS
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTopBarBack
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/**
 * Kurulum — Figma `08 — Antrenman / Kurulum · Squat`.
 * Telefonun konumu bir ürün kısıtı (CLAUDE.md §2): yan görüş, ~1,5 m, tüm vücut kadrajda.
 * Squat görseli Blender karakteri (`docs/design-assets/exercise-demo`), diğerleri mevcut fotoğraflar.
 */
@Composable
fun WorkoutSetupScreen(
    exerciseId: String,
    onProceed: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val option = EXERCISE_OPTIONS.firstOrNull { it.id == exerciseId }
    val title = option?.let { stringResource(it.titleRes) } ?: exerciseId
    val photo = if (exerciseId == WorkoutRecord.SQUAT) R.drawable.setup_squat else option?.photoRes
    val credit = when (exerciseId) {
        WorkoutRecord.PUSH_UP -> "Abdulrhman Alkady"
        WorkoutRecord.SIT_UP -> "Jonathan Borba"
        WorkoutRecord.DEADLIFT -> "Miguel González"
        WorkoutRecord.BENCH_PRESS -> "Zennis Se"
        else -> null
    }
    WorkoutSetupContent(title, photo, credit, onProceed, onBack, modifier)
}

@Composable
fun WorkoutSetupContent(title: String, photoRes: Int?, photoCredit: String?, onProceed: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val c = HacimTheme.colors
    HacimScreen(modifier) {
        HacimTopBarBack("Kurulum · $title", onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
        ) {
            Box(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(HacimRadius.x2xl)).background(c.bgSurface)) {
                if (photoRes != null) Image(painterResource(photoRes), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Text(
                    "YAN GÖRÜŞ", style = HacimType.label, color = c.textBrand,
                    modifier = Modifier.align(Alignment.TopStart).padding(14.dp)
                        .clip(RoundedCornerShape(HacimRadius.sm)).background(Color.White.copy(alpha = 0.92f)).padding(horizontal = 10.dp, vertical = 5.dp),
                )
                Row(
                    Modifier.align(Alignment.BottomEnd).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm),
                ) {
                    DashedLine(Modifier.width(110.dp))
                    Text(
                        "~1,5 m", style = HacimType.label, color = c.textReward,
                        modifier = Modifier.clip(RoundedCornerShape(HacimRadius.sm)).background(Color.White.copy(alpha = 0.92f)).padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    Box(Modifier.size(20.dp, 36.dp).clip(RoundedCornerShape(5.dp)).background(c.bgBrand).border(2.dp, Color.White, RoundedCornerShape(5.dp)))
                }
            }
            if (photoCredit != null) Text("Fotoğraf: $photoCredit / Unsplash", style = HacimType.caption, color = c.textDisabled)
            Text("Telefonu yere, yan tarafına koy.", style = HacimType.h2, color = c.textPrimary)
            CheckRow(true, "Telefon dik ve sabit, yere yakın")
            CheckRow(true, "Başından ayağına tüm vücudun görünür")
            CheckRow(true, "Yaklaşık 1,5 metre uzakta")
            CheckRow(false, "Arkada güçlü ışık kaynağı olmasın")
        }
        HacimButton(
            "Kamerayı aç", onProceed, icon = HacimIcons.Camera,
            modifier = Modifier.fillMaxWidth().padding(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.sm, bottom = HacimSpacing.x3xl),
        )
    }
}

@Composable
private fun CheckRow(ok: Boolean, text: String) {
    val c = HacimTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(24.dp).clip(RoundedCornerShape(HacimRadius.sm)).background(if (ok) c.bgSuccessSubtle else c.bgWarningSubtle), contentAlignment = Alignment.Center) {
            Icon(if (ok) HacimIcons.Check else HacimIcons.Info, null, Modifier.size(14.dp), tint = if (ok) c.textSuccess else c.textWarning)
        }
        Text(text, style = HacimType.bodyM, color = c.textPrimary)
    }
}

@Composable
private fun DashedLine(modifier: Modifier) {
    val coral = HacimTheme.colors.bgReward
    androidx.compose.foundation.Canvas(modifier.height(10.dp)) {
        val y = size.height / 2
        drawLine(coral, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = 2.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
    }
}
