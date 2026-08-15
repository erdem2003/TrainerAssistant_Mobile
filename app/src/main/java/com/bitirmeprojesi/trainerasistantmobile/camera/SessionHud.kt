package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistant.core.ml.PhaseClass
import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.pose.FormSeverity
import com.bitirmeprojesi.trainerasistant.core.pose.RepOutcome
import com.bitirmeprojesi.trainerasistant.core.pose.SetupConfig
import com.bitirmeprojesi.trainerasistant.core.session.SessionPhase
import com.bitirmeprojesi.trainerasistant.core.session.SessionState
import com.bitirmeprojesi.trainerasistantmobile.R

/**
 * Oturum arayuzu — ekranda ne gosterilecegini oturumun FAZI belirler.
 *
 * Karar verilmiyor, yalnizca ciziliyor: hangi asamada olundugu, tekrarin sayilip
 * sayilmadigi, kurulumun neyi eksik oldugu — hepsi `:core`'dan geliyor. Bu ayrim
 * sayesinde ayni akis emulator olmadan, kayitli pose sekanslariyla test edilebiliyor.
 *
 * SETUP        -> kurulum koclugu (alt bant)
 * CALIBRATING  -> talimat + ilerleme
 * COUNTING     -> buyuk sayac + son tekrarin sonucu
 */
@Composable
fun SessionHud(
    state: SessionState,
    setupConfig: SetupConfig,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (state.phase) {
            SessionPhase.SETUP -> SetupBanner(
                result = state.setup,
                config = setupConfig,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(24.dp)
            )

            SessionPhase.CALIBRATING -> CalibrationPanel(
                completed = state.calibrationProgress?.completedReps ?: 0,
                target = state.calibrationProgress?.targetReps ?: 0,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(24.dp)
            )

            SessionPhase.COUNTING -> {
                RepCounter(
                    count = state.repCount,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                )

                // Faz rozeti: modelin o an ne gordugu. Sayac "kac tane" der,
                // rozet "su an neredesin" der. Sayacin artmadigi anlarda sistemin
                // gercekten calistigini gosteren sey bu — hata ayiklamada da,
                // kullaniciya guven vermekte de.
                PhaseBadge(
                    phase = state.displayPhase,
                    confidence = state.classifierOutput?.confidence,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                )

                // Kurulum sayim sirasinda bozulursa uyari yine one cikmali:
                // o anda sayim durmus durumda ve kullanicinin bunu bilmesi gerekir.
                if (!state.setup.isReady) {
                    SetupBanner(
                        result = state.setup,
                        config = setupConfig,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(24.dp)
                    )
                } else {
                    // Oncelik: sayilmayan tekrarin sebebi > form uyarisi.
                    // Tekrar hic sayilmadiysa kullaniciya once ONU soylemek gerekir;
                    // "kollarini tam ac" demek, sayacin neden artmadigini aciklamaz.
                    val sayilmayan = state.lastRep?.takeIf { !it.isCounted }
                    val form = state.formFindings.firstOrNull()

                    when {
                        sayilmayan != null -> RepHint(
                            messageRes = hintFor(sayilmayan.outcome),
                            accent = HINT_AMBER,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(24.dp)
                        )

                        form != null -> RepHint(
                            messageRes = messageFor(form.error),
                            // Emniyet hatalari kirmizi: bel ve omuz icin gercek
                            // yaralanma riski, verimsizlikle ayni renkte olmamali.
                            accent = if (form.error.severity == FormSeverity.SAFETY) {
                                HINT_RED
                            } else {
                                HINT_AMBER
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(24.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * `UP` / `DOWN` / `NOT PUSHUP` rozeti.
 *
 * NEDEN INGILIZCE VE CEVRILMIYOR:
 * Bunlar kullaniciya soylenen bir cumle degil, MODELIN SINIF ADLARI. `PhaseClass`
 * enum'unun, egitim CSV'sinin ve `pose_classifier_meta.json`'un tasidigi ayni
 * etiketler. Cevirmek, ekranda gorulen degerle log/rapor/veri seti arasindaki
 * baglantiyi koparirdi. Kullaniciya donuk metinler (kurulum koclugu, tekrar
 * ipuclari) TR birincil olarak `strings.xml`'de duruyor.
 *
 * @param confidence Modelin bu karardaki olasiligi; kural tabanli yolda `null`.
 */
@Composable
private fun PhaseBadge(
    phase: PhaseClass?,
    confidence: Float?,
    modifier: Modifier = Modifier,
) {
    if (phase == null) return

    val (label, accent) = when (phase) {
        PhaseClass.TOP -> "UP" to PHASE_UP
        PhaseClass.BOTTOM -> "DOWN" to PHASE_DOWN
        PhaseClass.NOT_PUSHUP -> "NOT PUSHUP" to PHASE_IDLE
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
        )
        // Guven degeri gosteriliyor cunku "%51 ile UP" ile "%99 ile UP" arasindaki
        // fark, sayac yanlis saydiginda bakilacak ilk sey.
        confidence?.let {
            Text(
                text = "%${(it * 100).toInt()}",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun RepCounter(count: Int, modifier: Modifier = Modifier) {
    Text(
        text = count.toString(),
        color = Color.White,
        fontSize = 72.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 24.dp, vertical = 8.dp)
    )
}

@Composable
private fun CalibrationPanel(
    completed: Int,
    target: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.75f))
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.calibration_title),
            color = CALIBRATION_ACCENT,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.calibration_instruction),
            color = Color.White,
            fontSize = 19.sp,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.calibration_progress, completed, target),
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 16.sp,
        )
    }
}

@Composable
private fun RepHint(
    @StringRes messageRes: Int,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(messageRes),
        color = Color.White,
        fontSize = 18.sp,
        fontWeight = FontWeight.Medium,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.85f))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    )
}

/**
 * GECICI eslestirme. Gercek kocluk onceligi, cooldown ve "rep basina en fazla bir
 * cue" kurali ADIM 18'deki Feedback Engine'e ait. Burada yalnizca son tekrarin neden
 * sayilmadigi gorunsun diye duruyor.
 */
/**
 * Form hatasi -> metin. Metinler `pushup.md` `errors` bolumundeki `feedback_tr`
 * alanlarindan geliyor; spec tek dogruluk kaynagi.
 *
 * NOT: burada yalnizca GOSTERIM var. Oncelik, cooldown ve "tekrar basina en fazla
 * bir cue" kurallari ADIM 18'deki Feedback Engine'e ait.
 */
@StringRes
private fun messageFor(error: FormError): Int = when (error) {
    FormError.HIP_SAG -> R.string.form_hip_sag
    FormError.HIP_PIKE -> R.string.form_hip_pike
    FormError.INSUFFICIENT_DEPTH -> R.string.form_insufficient_depth
    FormError.PARTIAL_LOCKOUT -> R.string.form_partial_lockout
    FormError.TOO_FAST -> R.string.form_too_fast
}

@StringRes
private fun hintFor(outcome: RepOutcome): Int = when (outcome) {
    RepOutcome.TOO_FAST -> R.string.rep_too_fast
    RepOutcome.INSUFFICIENT_ROM -> R.string.rep_insufficient_rom
    RepOutcome.SIGNAL_LOST -> R.string.rep_signal_lost
    RepOutcome.TIMED_OUT -> R.string.rep_timed_out
    RepOutcome.COUNTED -> R.string.rep_too_fast   // ulasilmaz: cagiran taraf eliyor
}

private val CALIBRATION_ACCENT = Color(0xFF7EC8FF)

// Faz renkleri: yesil = tepede, turuncu = dipte, gri = sinav yapmiyor.
private val PHASE_UP = Color(0xFF5BE07A)
private val PHASE_DOWN = Color(0xFFFFA24D)
private val PHASE_IDLE = Color(0xFFB0B0B0)
private val HINT_AMBER = Color(0xFF8A5A00)
private val HINT_RED = Color(0xFF8C1D18)
