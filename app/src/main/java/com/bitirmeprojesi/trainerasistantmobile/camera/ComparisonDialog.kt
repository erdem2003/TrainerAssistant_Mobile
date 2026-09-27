package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistant.core.session.RepClip
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.formErrorLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.formErrorTip
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimFullScreenDialog
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/**
 * D2 — setin en temiz tekrari ile hatali tekrari ust uste oynatir. Figma
 * `Sonrasi / Karsilastirma` (40:285).
 *
 * ★ MEVCUT OYNATMA MOTORUNU YENIDEN KULLANIYOR ★
 * Tekli oynatici ([RepReplayDialog]) neyi nasil cizecegini zaten cozmus; burada
 * ayni [ReplayPlayer] + [ReplayScene] iki kez cagriliyor.
 *
 * Figma'daki "18° daha öne eğildi" gibi olculmus bir fark HESAPLANMIYOR —
 * karttaki metin hatanin sabit duzeltme ipucu. Uydurma sayi gosterilmez.
 */
@Composable
fun ComparisonDialog(
    errorClip: RepClip,
    cleanClip: RepClip,
    mirrorX: Boolean,
    onDismiss: () -> Unit,
    /** Ipucu metni egzersize gore degisiyor (ör. derinlik). */
    exerciseId: String = "",
) {
    HacimFullScreenDialog(onDismiss, lightBars = false) {
        ComparisonContent(errorClip, cleanClip, mirrorX, onDismiss, exerciseId)
    }
}

@Composable
internal fun ComparisonContent(
    errorClip: RepClip,
    cleanClip: RepClip,
    mirrorX: Boolean,
    onDismiss: () -> Unit,
    exerciseId: String,
    modifier: Modifier = Modifier,
    autoPlay: Boolean = true,
    startAt: Float = 0f,
) {
    val c = HacimTheme.colors
    Column(
        modifier
            .fillMaxSize()
            .background(SESSION_GRADIENT)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HacimSpacing.screen),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.compare_title, errorClip.repIndex),
                style = HacimType.h2, color = c.sessionText, modifier = Modifier.weight(1f),
            )
            HacimIconButton(HacimIcons.Close, stringResource(R.string.replay_close), onDismiss, size = 48.dp)
        }
        Spacer(Modifier.height(16.dp))
        ComparisonPane(stringResource(R.string.compare_clean, cleanClip.repIndex), c.bgBrand, cleanClip, mirrorX, autoPlay, startAt)
        Spacer(Modifier.height(20.dp))
        ComparisonPane(stringResource(R.string.compare_error, errorClip.repIndex), c.bgReward, errorClip, mirrorX, autoPlay, startAt)

        errorClip.errors.firstOrNull()?.let { error ->
            Spacer(Modifier.height(40.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(HacimRadius.xl))
                    .background(c.bgSurface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(HacimIcons.Info, null, Modifier.size(24.dp), tint = c.textBrand)
                Text(
                    "${formErrorLabel(error.name)}: ${formErrorTip(exerciseId, error.name)}",
                    style = HacimType.bodyM, color = c.textPrimary, modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(HacimSpacing.x3xl))
    }
}

@Composable
private fun ComparisonPane(label: String, tagColor: Color, clip: RepClip, mirrorX: Boolean, autoPlay: Boolean, startAt: Float) {
    val player = rememberReplayPlayer(clip, autoPlay = autoPlay, startAt = startAt)
    Box(
        Modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(HacimRadius.x3xl))
            .background(HacimTheme.colors.sessionTrack.copy(alpha = SCENE_ALPHA))
            // Dokunma durdurur/surdurur — iki panelin hatali anini ayni karede yakalamak icin.
            .clickable { player.playing = !player.playing },
    ) {
        ReplayScene(player, mirrorX, Modifier.fillMaxWidth().height(242.dp).padding(top = 12.dp))
        ScenePill(label, tagColor, Modifier.padding(14.dp))
    }
}
