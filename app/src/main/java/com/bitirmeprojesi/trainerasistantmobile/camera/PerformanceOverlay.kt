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
import com.bitirmeprojesi.trainerasistant.core.pose.SideChoice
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
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        StatLine("FPS", format1(snapshot.fps))
        StatLine("p50", "${format1(snapshot.processingP50Ms)} ms")
        StatLine("p95", "${format1(snapshot.processingP95Ms)} ms")
        StatLine("pose", "${readout.landmarkCount} landmark")

        // null = landmark'lardan biri guvenilir degil, aci HESAPLANMADI.
        // "0" yazmak yaniltici olurdu: 0 derece gecerli bir acidir.
        val angle = readout.elbowAngle
        val side = readout.side?.name ?: "--"
        StatLine("elbow", if (angle == null) "--" else "${format1(angle.toDouble())}°  [$side]")

        StatLine("conf", "L ${confText(readout.leftConfidence)}  R ${confText(readout.rightConfidence)}")
        StatLine("drop", snapshot.estimatedDroppedFrames.toString())
        StatLine("n", snapshot.sampleCount.toString())
    }
}

/** Gostergeye aktarilan analiz ozeti. Her frame'de degil, 500 ms'de bir okunur. */
data class AnalysisReadout(
    val landmarkCount: Int = 0,
    val elbowAngle: Float? = null,
    val side: SideChoice? = null,
    val leftConfidence: Float? = null,
    val rightConfidence: Float? = null,
)

private fun confText(value: Float?): String =
    if (value == null) "--" else String.format(Locale.US, "%.2f", value)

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
