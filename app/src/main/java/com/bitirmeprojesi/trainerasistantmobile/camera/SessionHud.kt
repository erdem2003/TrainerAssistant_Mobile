package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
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
    /** Kurulum talimatinin hangi egzersizi anlatacagini belirler. */
    exerciseId: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (state.phase) {
            SessionPhase.SETUP -> SetupBanner(
                result = state.setup,
                config = setupConfig,
                exerciseId = exerciseId,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp)
                    .padding(bottom = HINT_BOTTOM_INSET)
            )

            SessionPhase.CALIBRATING -> CalibrationPanel(
                completed = state.calibrationProgress?.completedReps ?: 0,
                target = state.calibrationProgress?.targetReps ?: 0,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp)
                    .padding(bottom = HINT_BOTTOM_INSET)
            )

            SessionPhase.COUNTING -> {
                val rest = state.rest

                // ★ DINLENIRKEN EKRAN TAMAMEN DEGISIYOR ★
                // Set kapandiginda tekrar sayaci artik "0" gosterirdi ve faz
                // rozeti kullanicinin sandalyede oturusunu yorumlamaya calisirdi
                // — ikisi de o anda anlamsiz. Dinlenme kendi ekranini hak ediyor.
                if (rest != null) {
                    RestPanel(
                        remainingSeconds = rest.remainingSeconds,
                        progress = rest.progress,
                        isComplete = rest.isComplete,
                        nextSetIndex = state.setIndex,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 40.dp),
                    )
                    return@Box
                }

                // SAYAC VE FAZ ORTADA, ALT ALTA — tasarim boyle (Figma
                // "Workout · Canli Antrenman").
                //
                // Onceden sayac sag ustte, faz sol ustteydi. Kullanici yerde ve
                // telefondan 1-2 metre uzakta; gozu ekranin ORTASINDA oluyor.
                // Bilgiyi iki koseye dagitmak, bakisin iki noktada gezinmesini
                // gerektiriyordu.
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    RepCounter(count = state.repCount)

                    Spacer(Modifier.height(28.dp))

                    // Faz rozeti: modelin o an ne gordugu. Sayac "kac tane" der,
                    // rozet "su an neredesin" der. Sayacin artmadigi anlarda
                    // sistemin gercekten calistigini gosteren sey bu.
                    PhaseBadge(
                        phase = state.displayPhase,
                        confidence = state.classifierOutput?.confidence,
                    )
                }

                // Kurulum sayim sirasinda bozulursa uyari yine one cikmali:
                // o anda sayim durmus durumda ve kullanicinin bunu bilmesi gerekir.
                if (!state.setup.isReady) {
                    SetupBanner(
                        result = state.setup,
                        config = setupConfig,
                        exerciseId = exerciseId,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 24.dp)
                    .padding(bottom = HINT_BOTTOM_INSET)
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
                                .padding(horizontal = 24.dp)
                    .padding(bottom = HINT_BOTTOM_INSET)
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
                                .padding(horizontal = 24.dp)
                    .padding(bottom = HINT_BOTTOM_INSET)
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

    // Metinler egzersizden bagimsiz: hareketteki ROL'u soyluyorlar, yonu degil.
    // "UP"/"DOWN" push-up'a gore yazilmisti ve mekikte ters okunuyordu — orada
    // baslangic noktasi yerde yatmak.
    val (labelRes, accent) = when (phase) {
        PhaseClass.START -> R.string.phase_start to PHASE_UP
        PhaseClass.PEAK -> R.string.phase_peak to PHASE_DOWN
        PhaseClass.OTHER -> R.string.phase_other to PHASE_IDLE
    }
    val label = stringResource(labelRes)

    // Yan yana bir "pill" — tasarimdaki hali. Alt alta iki satir yerine tek
    // satirda durmasi, ortadaki sayacin altinda daha az dikey yer kapliyor.
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(NabizColors.Card.copy(alpha = 0.85f))
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            color = accent,
            fontFamily = NabizDisplay,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
        // Guven degeri gosteriliyor cunku "%51 ile UP" ile "%99 ile UP" arasindaki
        // fark, sayac yanlis saydiginda bakilacak ilk sey.
        confidence?.let {
            Text(
                text = "%${(it * 100).toInt()}",
                color = Color.White.copy(alpha = 0.7f),
                fontFamily = NabizBody,
                fontSize = 15.sp,
            )
        }
    }
}

/**
 * Setler arasi dinlenme paneli.
 *
 * ★ GERI SAYIM SIFIRDA DURMUYOR, EKRAN DEGISIYOR ★
 * Sure dolunca sayac kaybolup yerini "hazir oldugunda basla"ya birakiyor.
 * Sifirda donmus bir "0 sn" hem bilgi tasimaz hem de bitmis bir sayaci
 * bozulmus gibi gosterir.
 *
 * ★ SURE HALKAYLA BIRLIKTE VERILIYOR ★
 * Kullanici telefondan 1-2 metre uzakta ve yorgun. Rakami okumak icin odaklanmak
 * gerekiyor; halkanin ne kadar doldugu tek bakista anlasiliyor. Rakam yine de
 * duruyor cunku "40 saniye mi 20 saniye mi" farki halkadan okunmuyor.
 */
@Composable
private fun RestPanel(
    remainingSeconds: Float,
    progress: Float,
    isComplete: Boolean,
    nextSetIndex: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(NabizColors.Card.copy(alpha = 0.92f))
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.rest_title),
            color = REST_ACCENT,
            fontFamily = NabizDisplay,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )

        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(REST_RING_SIZE)) {
                val stroke = REST_RING_STROKE.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)

                drawArc(
                    color = Color.White.copy(alpha = 0.18f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                // Tepeden basliyor ve saat yonunde doluyor — analog saatin
                // okunma yonu; ogrenmeyi gerektirmiyor.
                drawArc(
                    color = if (isComplete) REST_DONE else REST_ACCENT,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }

            if (!isComplete) {
                Text(
                    // Yukari yuvarlama: 0.4 saniye kalmisken "0 sn" yazip sonra
                    // bir kare daha beklemek, sayacin takildigi izlenimi verir.
                    text = stringResource(
                        R.string.rest_remaining,
                        ceil(remainingSeconds).toInt(),
                    ),
                    color = Color.White,
                    fontFamily = NabizDisplay,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                Text(
                    text = stringResource(R.string.rest_next_set, nextSetIndex),
                    color = REST_DONE,
                    fontFamily = NabizDisplay,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Text(
            text = if (isComplete) {
                stringResource(R.string.rest_ready)
            } else {
                stringResource(R.string.rest_next_set, nextSetIndex)
            },
            color = Color.White.copy(alpha = 0.75f),
            fontFamily = NabizBody,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Sayac — tasarimda 120sp.
 *
 * 72sp'den buyutuldu: kullanici yerde ve telefondan 1-2 metre uzakta. Normal
 * mobil tipografi bu mesafede okunmuyor; ekranin en buyuk ogesi bu olmali.
 */
@Composable
private fun RepCounter(count: Int, modifier: Modifier = Modifier) {
    Text(
        text = count.toString(),
        color = Color.White,
        fontFamily = NabizDisplay,
        fontSize = 120.sp,
        fontWeight = FontWeight.Black,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(NabizColors.Card.copy(alpha = 0.85f))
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
            .background(NabizColors.Card.copy(alpha = 0.9f))
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.calibration_title),
            color = CALIBRATION_ACCENT,
            fontFamily = NabizDisplay,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.calibration_instruction),
            color = Color.White,
            fontFamily = NabizBody,
            fontSize = 19.sp,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.calibration_progress, completed, target),
            color = Color.White.copy(alpha = 0.75f),
            fontFamily = NabizBody,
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
        fontFamily = NabizBody,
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
    // EKRANDA egzersize gore ayrisma YAPILMIYOR (sesli kanalin aksine):
    // "Daha kontrollu in" yaziyi okuyan kullanici zaten hangi egzersizi
    // yaptigini biliyor. Sesli kanalda ise mekik yapan kullanici ekrani
    // goremiyor ve yon bilgisi tek ipucu — orada ayrisiyor.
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
    RepOutcome.COUNTED -> R.string.rep_too_fast   // ulasilmaz: cagiran taraf eliyor
}

private val CALIBRATION_ACCENT = NabizColors.Cyan

// Faz renkleri: yesil = tepede, turuncu = dipte, gri = sinav yapmiyor.
private val PHASE_UP = Color(0xFF5BE07A)
private val PHASE_DOWN = Color(0xFFFFA24D)
private val PHASE_IDLE = Color(0xFFB0B0B0)
private val HINT_AMBER = Color(0xFF8A5A00)
private val HINT_RED = Color(0xFF8C1D18)

// Dinlenme: mavi = suruyor, yesil = hazir. Yesil, faz rozetindeki "tepede"
// yesiliyle ayni — ikisi de "iyi durumdasin" demek.
private val REST_ACCENT = NabizColors.Cyan
private val REST_DONE = Color(0xFF5BE07A)
private val REST_RING_SIZE = 148.dp
private val REST_RING_STROKE = 10.dp

/**
 * Alt kenara yaslanan tum ipuclarinin (kurulum koclugu, kalibrasyon, tekrar
 * uyarisi) alttan bosluğu.
 *
 * NEDEN BU KADAR BUYUK: kontrol dugmeleri (62dp) + oturum rozeti + alt bosluk
 * ekranin alt ~150dp'sini kapliyor. Onceden bu deger 24dp'ydi ve yazi
 * dugmelerin uzerine biniyordu — ozellikle "govden tam gorunmeli" gibi uzun
 * kurulum metinleri okunmaz haldeydi.
 */
private val HINT_BOTTOM_INSET = 168.dp
