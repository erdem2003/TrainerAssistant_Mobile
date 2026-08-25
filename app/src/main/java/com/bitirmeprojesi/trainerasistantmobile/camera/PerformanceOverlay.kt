package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistant.core.perf.FrameStatsSnapshot
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.pose.PushUpFeatures
import com.bitirmeprojesi.trainerasistant.core.pose.SitUpFeatures
import com.bitirmeprojesi.trainerasistant.core.pose.RepState
import com.bitirmeprojesi.trainerasistant.core.pose.SetupCheck
import com.bitirmeprojesi.trainerasistant.core.pose.SetupResult
import com.bitirmeprojesi.trainerasistant.core.session.SessionPhase
import com.bitirmeprojesi.trainerasistant.core.session.SessionState
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import java.util.Locale

/**
 * Gelistirme amacli performans gostergesi.
 *
 * Frame butcesi bu projede bagalayici bir kisit (hedef: 15 FPS analiz, frame basina
 * 66 ms). Her yeni is eklendiginde bu sayilara bakilacak. ADIM 5'te ML Kit girince
 * p95'in ne kadar yukseldigini buradan gorecegiz.
 *
 * Ileride ayarlardan acilip kapanan bir "gelistirici modu" haline gelecek.
 */
@Composable
fun PerformanceOverlay(
    snapshot: FrameStatsSnapshot,
    readout: AnalysisReadout,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(NabizColors.Card.copy(alpha = 0.8f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        StatLine("FPS", format1(snapshot.fps))
        StatLine("p50", "${format1(snapshot.processingP50Ms)} ms")
        StatLine("p95", "${format1(snapshot.processingP95Ms)} ms")
        StatLine("pose", "${readout.session.pose.landmarks.size} landmark")

        val f = readout.session.features

        // HER YERDE ayni kural: null = olculemedi. "0" yazmak yaniltici olurdu,
        // cunku 0 derece de 0 sapma da gecerli olcumlerdir.
        //
        // Satirlar egzersize gore degisiyor: mekikte dirsek acisi olculmuyor bile
        // (eller ensede, bilek kapali) ve "--" gostermek bos yer kaplardi.
        when (f) {
            is PushUpFeatures -> {
                StatLine("elbow", "${degrees(f.elbowAngle)}  [${f.side?.name ?: "--"}]")
                // Isaret tasiyan feature: yonu kelimeyle de yaziyoruz, cunku ekrana
                // bakarken "+0.18" degerinin sarkma mi pike mi oldugunu hatirlamak zor.
                StatLine("hipOff", hipOffsetText(f.hipVerticalOffset))
                StatLine("incl", degrees(f.torsoInclination))
                StatLine("vY", velocityText(f.shoulderVelocityY))
            }

            is SitUpFeatures -> {
                StatLine("hip", "${degrees(f.hipAngle)}  [${f.side?.name ?: "--"}]")
                StatLine("torsoV", degrees(f.torsoAngleVertical))
                StatLine("knee", degrees(f.kneeAngle))
                StatLine("ankleY", if (f.ankleY == null) "--" else format2(f.ankleY!!))
            }

            else -> Unit
        }
        StatLine("torso", if (f.torsoLength == null) "--" else format2(f.torsoLength!!))

        StatLine("conf", "L ${confText(readout.leftConfidence)}  R ${confText(readout.rightConfidence)}")

        // Kurulum: kullaniciya gosterilen mesaj SessionHud'da. Buradakiler ham veri —
        // hangi kontrolun neden dustugunu ekran goruntusunden anlayabilmek icin.
        val setup = readout.session.setup
        StatLine("view", setup.detectedView?.name ?: "--")
        // Bunlar isaretsiz buyuklukler; hipOff/vY'nin aksine "+" oneki gurultu olurdu.
        StatLine("swRatio", if (setup.shoulderWidthRatio == null) "--" else plain2(setup.shoulderWidthRatio!!))
        StatLine("drift", if (setup.cameraDrift == null) "--" else plain2(setup.cameraDrift!!))
        StatLine("setup", if (setup.isReady) "READY" else setup.failed.joinToString(",") { it.short() })

        // Oturum: sayimin neden ilerlemedigini ekran goruntusunden anlamak icin.
        val session = readout.session
        StatLine("phase", session.phase.name)
        StatLine("p", if (session.phaseSignal == null) "--" else plain2(session.phaseSignal!!))
        StatLine("rep", "${session.repCount}  [${session.repState.name}]")
        StatLine("cal", calibrationText(session))
        StatLine("last", lastRepText(session))

        StatLine("drop", snapshot.estimatedDroppedFrames.toString())
        StatLine("n", snapshot.sampleCount.toString())
    }
}

/** Gostergeye aktarilan analiz ozeti. Her frame'de degil, 500 ms'de bir okunur. */
data class AnalysisReadout(
    val session: SessionState = EMPTY_SESSION,
    val leftConfidence: Float? = null,
    val rightConfidence: Float? = null,
)

private val EMPTY_SESSION = SessionState(
    phase = SessionPhase.SETUP,
    pose = PoseFrame.EMPTY,
    setup = SetupResult.NOTHING_DETECTED,
    features = PushUpFeatures.EMPTY,
    calibrationProgress = null,
    calibration = null,
    phaseSignal = null,
    repState = RepState.TOP,
    repCount = 0,
    lastRep = null,
)

private fun calibrationText(state: SessionState): String {
    state.calibration?.let {
        return "${it.elbowAngleTop.toInt()}/${it.elbowAngleBottom.toInt()}°"
    }
    val progress = state.calibrationProgress ?: return "--"
    return "${progress.completedReps}/${progress.targetReps}"
}

/** Son tekrarin sonucu — %98 dogruluk olcumunde en cok bakilacak satir. */
private fun lastRepText(state: SessionState): String {
    val rep = state.lastRep ?: return "--"
    return "${rep.outcome.name} rom ${plain2(rep.rom)}"
}

/** Dar gostergeye sigmasi icin kisaltma: FULL_BODY_VISIBLE -> FBV */
private fun SetupCheck.short(): String =
    name.split('_').joinToString("") { it.first().toString() }

private fun confText(value: Float?): String =
    if (value == null) "--" else String.format(Locale.US, "%.2f", value)

private fun degrees(value: Float?): String =
    if (value == null) "--" else "${format1(value.toDouble())}°"

/** Isaret yonunu kelimeyle acik yaziyoruz: + sarkma, - pike (feature-spec.md). */
private fun hipOffsetText(value: Float?): String = when {
    value == null -> "--"
    value > 0f -> "${format2(value)}  SAG"
    value < 0f -> "${format2(value)}  PIKE"
    else -> format2(value)
}

/** Pozitif = asagi (eccentric), negatif = yukari (concentric). */
private fun velocityText(value: Float?): String = when {
    value == null -> "--"
    value > 0f -> "${format2(value)}  ASAGI"
    value < 0f -> "${format2(value)}  YUKARI"
    else -> format2(value)
}

/** Isaretli: yon bilgisi tasiyan feature'lar icin (+ / -). */
private fun format2(value: Float): String = String.format(Locale.US, "%+.2f", value)

/** Isaretsiz: buyukluk bildiren degerler icin. */
private fun plain2(value: Float): String = String.format(Locale.US, "%.2f", value)

@Composable
private fun StatLine(label: String, value: String) {
    Text(
        text = "${label.padEnd(6)}$value",
        color = Color.White,
        fontSize = 12.sp,
        fontFamily = FontFamily.Monospace
    )
}

/**
 * Tek ondalikli bicimleme.
 * Locale.US acikca veriliyor: Turkce locale'de ondalik ayraci virgul olur
 * ve "30,1" gibi bir cikti bu gostergede istenmez.
 */
private fun format1(value: Double): String = String.format(Locale.US, "%.1f", value)
