package com.bitirmeprojesi.trainerasistantmobile.camera

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistant.core.ml.PhaseClass
import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.pose.RepOutcome
import com.bitirmeprojesi.trainerasistant.core.pose.SetupConfig
import com.bitirmeprojesi.trainerasistant.core.session.SessionPhase
import com.bitirmeprojesi.trainerasistant.core.session.SessionState
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import kotlin.math.ceil

/**
 * Oturum arayüzü — Figma `08 — Antrenman / Oturum` (Kurulum kapısı 37:129 · Sayıyor 37:166 ·
 * Form uyarısı 37:210 · Dinlenme 37:259).
 *
 * Karar verilmiyor, yalnız çiziliyor: hangi aşamada olunduğu, tekrarın sayılıp sayılmadığı,
 * kurulumun neyi eksik olduğu — hepsi `:core`'dan geliyor.
 *
 * Oturum modu kuralı (design-system §1): aynı anda en fazla 3 bilgi — üst çubuk (egzersiz/set),
 * sayaç + ilerleme, tek uyarı ([SessionCue]). Sayaç sol üstte: kullanıcı telefondan 1,5 m uzakta
 * ve üst scrim sayacı kamera görüntüsünden ayırıyor.
 *
 * SETUP        → soluk sayaç + "sayım kurulum doğrulanınca başlar" + kobalt kurulum mesajı
 * CALIBRATING  → soluk sayaç + kalibrasyon ilerlemesi + kobalt talimat
 * COUNTING     → sayaç + tekrar şeridi + (sayılmayan tekrar ya da form) mesajı
 * dinlenme     → karartılmış tam ekran geri sayım
 */
@Composable
fun SessionHud(
    state: SessionState,
    setupConfig: SetupConfig,
    /** Kurulum talimatının hangi egzersizi anlatacağını belirler. */
    exerciseId: String,
    modifier: Modifier = Modifier,
    /** Geliştirici modu: modelin faz kararı ve güveni de gösterilir. */
    devMode: Boolean = false,
    /** Alttaki kontrol düğmelerinin kapladığı yükseklik — mesaj onların üstünde durur. */
    bottomInset: Dp = CUE_BOTTOM_INSET,
) {
    val rest = state.rest
    // Yatay: yükseklik ~360dp. Dikey düzen (sayaç 150sp + alttan 108dp uyarı) üst
    // üste biniyordu; sayaç küçülüp sola, uyarı sağ yarıya geçiyor. Telefonu yan
    // koymak şınavda tüm vücudu kadraja sığdırmayı kolaylaştırıyor, bu yüzden
    // kilitlemek yerine destekleniyor.
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    Box(modifier.fillMaxSize()) {
        if (state.phase == SessionPhase.COUNTING && rest != null) {
            RestOverlay(
                remainingSeconds = rest.remainingSeconds,
                isComplete = rest.isComplete,
                nextSetIndex = state.setIndex,
                landscape = landscape,
            )
            return@Box
        }
        Scrims()
        Column(Modifier.padding(start = HacimSpacing.screen, end = HacimSpacing.screen, top = if (landscape) COUNTER_TOP_LANDSCAPE else COUNTER_TOP)) {
            when (state.phase) {
                SessionPhase.SETUP -> {
                    Counter(0, dim = true, landscape)
                    Text("Sayım, kurulum doğrulanınca başlar.", style = HacimType.bodyL, color = HacimTheme.colors.sessionText.copy(alpha = 0.7f))
                }
                SessionPhase.CALIBRATING -> {
                    Counter(state.calibrationProgress?.completedReps ?: 0, dim = true, landscape)
                    Text(
                        stringResource(R.string.calibration_progress, state.calibrationProgress?.completedReps ?: 0, state.calibrationProgress?.targetReps ?: 0),
                        style = HacimType.bodyL, color = HacimTheme.colors.sessionText.copy(alpha = 0.7f),
                    )
                }
                SessionPhase.COUNTING -> {
                    Counter(state.repCount, dim = false, landscape)
                    RepStrip(count = state.repCount, errorReps = state.repClips.map { it.repIndex }.toSet())
                    if (devMode) PhaseBadge(state.displayPhase, state.classifierOutput?.confidence)
                }
            }
        }
        // navigationBarsPadding: kontrol satırı (CameraPreview) sistem gezinme çubuğunun
        // ÜSTÜNDE duruyor; mesaj bunu hesaba katmazsa üç düğmeli gezinmede düğmelere biner.
        val cueModifier = if (landscape) {
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().fillMaxWidth(0.55f).padding(end = HacimSpacing.screen).padding(bottom = bottomInset)
        } else {
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = HacimSpacing.screen).padding(bottom = bottomInset)
        }
        when (state.phase) {
            SessionPhase.SETUP -> SetupBanner(state.setup, setupConfig, exerciseId, cueModifier)
            SessionPhase.CALIBRATING -> SessionCue(stringResource(R.string.calibration_instruction), CueKind.Setup, cueModifier)
            SessionPhase.COUNTING -> when {
                // Kurulum sayım sırasında bozulursa önce o: sayım o anda durmuş durumda.
                !state.setup.isReady -> SetupBanner(state.setup, setupConfig, exerciseId, cueModifier)
                else -> {
                    // Öncelik: sayılmayan tekrarın sebebi > form uyarısı. Tekrar hiç sayılmadıysa
                    // "kollarını tam aç" demek, sayacın neden artmadığını açıklamaz.
                    val notCounted = state.lastRep?.takeIf { !it.isCounted }
                    val form = state.formFindings.firstOrNull()
                    when {
                        notCounted != null -> SessionCue(stringResource(hintFor(notCounted.outcome)), CueKind.Setup, cueModifier)
                        form != null -> SessionCue(stringResource(messageFor(form.error)), CueKind.Form, cueModifier)
                    }
                }
            }
        }
    }
}

/** Figma'daki üst ve alt kontrast scrim'leri — kamera görüntüsü üstünde metin okunur kalsın. */
@Composable
private fun BoxScope.Scrims() {
    val dark = Color(0xFF0A0914)
    Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(400.dp).background(Brush.verticalGradient(listOf(dark.copy(alpha = 0.78f), Color.Transparent))))
    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(260.dp).background(Brush.verticalGradient(listOf(Color.Transparent, dark.copy(alpha = 0.7f)))))
}

/** `Display/Counter` — Unbounded Black 150 (yatayda 104). Kurulum/kalibrasyonda %20 soluk. */
@Composable
private fun Counter(count: Int, dim: Boolean, landscape: Boolean) {
    val style = if (landscape) HacimType.displayCounter.copy(fontSize = 104.sp, lineHeight = 110.sp) else HacimType.displayCounter
    Text(
        count.toString(), style = style, color = HacimTheme.colors.sessionText,
        modifier = Modifier.alpha(if (dim) 0.2f else 1f), maxLines = 1,
    )
}

/**
 * Tekrar şeridi: her SAYILAN tekrar bir parça; hatalı tekrar mercan.
 * Set başına hedef tekrar oturumda tanımlı değil, o yüzden "boş" parçalar çizilmiyor.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RepStrip(count: Int, errorReps: Set<Int>) {
    if (count <= 0) return
    val c = HacimTheme.colors
    FlowRow(Modifier.padding(top = HacimSpacing.md), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        for (i in 1..count) {
            Box(Modifier.size(17.dp, 10.dp).clip(RoundedCornerShape(HacimRadius.sm)).background(if (i in errorReps) c.sessionCue else c.sessionText))
        }
    }
}

/**
 * Modelin faz kararı — yalnız geliştirici modunda (oturum modunda 3 bilgi sınırı).
 * Sınıf adları çevrilmiyor: bunlar kullanıcı cümlesi değil, modelin etiketleri.
 */
@Composable
private fun PhaseBadge(phase: PhaseClass?, confidence: Float?) {
    if (phase == null) return
    val label = stringResource(
        when (phase) {
            PhaseClass.START -> R.string.phase_start
            PhaseClass.PEAK -> R.string.phase_peak
            PhaseClass.OTHER -> R.string.phase_other
        },
    )
    Text(
        label + (confidence?.let { " · %${(it * 100).toInt()}" } ?: ""),
        style = HacimType.bodyMStrong, color = HacimTheme.colors.sessionText,
        modifier = Modifier.padding(top = HacimSpacing.md).clip(RoundedCornerShape(HacimRadius.full))
            .background(HacimTheme.colors.sessionTrack.copy(alpha = 0.2f)).padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

/**
 * Setler arası dinlenme — Figma 37:259. Karartma %82, büyük geri sayım.
 *
 * Figma'daki "+15 sn" / "Hemen başla" düğmeleri yok: çekirdekte dinlenme pasif bir
 * ölçüm (son sayılan tekrardan beri geçen süre) ve bir sonraki tekrar seti kendiliğinden
 * başlatıyor. Uzatma/atlama olmayan bir işlemi düğmeyle vaat etmiyoruz.
 */
@Composable
private fun RestOverlay(remainingSeconds: Float, isComplete: Boolean, nextSetIndex: Int, landscape: Boolean) {
    val c = HacimTheme.colors
    Box(Modifier.fillMaxSize().background(Color(0xFF0A0914).copy(alpha = 0.82f))) {
        Column(
            Modifier.padding(start = HacimSpacing.screen, end = HacimSpacing.screen, top = if (landscape) 64.dp else 130.dp),
            verticalArrangement = Arrangement.spacedBy(if (landscape) HacimSpacing.xs else HacimSpacing.lg),
        ) {
            Text(if (isComplete) "Hazırsın" else "Dinlen", style = HacimType.h2, color = c.sessionText.copy(alpha = 0.7f))
            val secs = ceil(remainingSeconds).toInt()
            Text(
                if (isComplete) "0:00" else "%d:%02d".format(secs / 60, secs % 60),
                style = if (landscape) HacimType.displayCounter.copy(fontSize = 84.sp, lineHeight = 92.sp)
                else HacimType.displayCounter.copy(fontSize = 120.sp, lineHeight = 130.sp),
                color = c.sessionText, maxLines = 1,
            )
            Column(verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs)) {
                Text("Sıradaki: Set $nextSetIndex", style = HacimType.h3, color = c.sessionText)
                Text(stringResource(R.string.rest_ready), style = HacimType.bodyM, color = c.sessionText.copy(alpha = 0.65f))
            }
        }
        Text(
            "Hazır olduğunda başla; ilk tekrarla yeni set kendiliğinden açılır.",
            style = HacimType.caption, color = c.sessionText.copy(alpha = 0.5f),
            modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(start = HacimSpacing.screen, end = HacimSpacing.screen, bottom = CUE_BOTTOM_INSET),
        )
    }
}

/**
 * Form hatası → metin. Metinler egzersiz spec'lerindeki `feedback_tr` alanlarından.
 * Burada yalnız GÖSTERİM var; öncelik ve cooldown FeedbackEngine'de.
 */
@StringRes
private fun messageFor(error: FormError): Int = when (error) {
    FormError.HIP_SAG -> R.string.form_hip_sag
    FormError.HIP_PIKE -> R.string.form_hip_pike
    FormError.INSUFFICIENT_DEPTH -> R.string.form_insufficient_depth
    FormError.PARTIAL_LOCKOUT -> R.string.form_partial_lockout
    FormError.TOO_FAST -> R.string.form_too_fast
    FormError.INSUFFICIENT_FLEXION -> R.string.form_insufficient_flexion
    FormError.INCOMPLETE_RETURN -> R.string.form_incomplete_return
    FormError.FEET_LIFT -> R.string.form_feet_lift
    FormError.EXCESSIVE_FORWARD_LEAN -> R.string.form_forward_lean
    FormError.HEEL_LIFT -> R.string.form_heel_lift
    FormError.INCOMPLETE_EXTENSION -> R.string.form_incomplete_extension
    FormError.NECK_PULL -> R.string.form_neck_pull
}

@StringRes
private fun hintFor(outcome: RepOutcome): Int = when (outcome) {
    RepOutcome.TOO_FAST -> R.string.rep_too_fast
    RepOutcome.INSUFFICIENT_ROM -> R.string.rep_insufficient_rom
    RepOutcome.SIGNAL_LOST -> R.string.rep_signal_lost
    RepOutcome.TIMED_OUT -> R.string.rep_timed_out
    RepOutcome.COUNTED -> R.string.rep_too_fast   // ulaşılmaz: çağıran taraf eliyor
}

/** Üst çubuğun (52 + 44) altından başlar — Figma'da sayaç y=118. */
private val COUNTER_TOP = 118.dp

/** Yatayda durum çubuğu gizli ve yükseklik dar: üst çubuğun hemen altı. */
private val COUNTER_TOP_LANDSCAPE = 76.dp

/** Alt kontrol satırı: 32dp alt boşluk + M düğme + 16dp nefes payı. Gezinme çubuğu ayrıca eklenir. */
internal val CUE_BOTTOM_INSET = 108.dp
