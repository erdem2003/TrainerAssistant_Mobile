package com.bitirmeprojesi.trainerasistantmobile.pose

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_ANKLE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_ELBOW
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_FOOT_INDEX
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_HEEL
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_HIP
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_KNEE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_SHOULDER
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_WRIST
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_ANKLE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_ELBOW
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_FOOT_INDEX
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_HEEL
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_HIP
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_KNEE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_SHOULDER
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_WRIST
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.pose.ViewTransform

/**
 * Landmark'lari kamera goruntusunun UZERINE cizer.
 *
 * Kamera goruntusune dokunulmaz — bu ayri, seffaf bir katman. Analiz cikitisi
 * goruntu degil SAYIdir; goruntu islenip geri verilmez.
 *
 * @param frame Lambda olarak aliniyor, deger olarak DEGIL. Sebep asagida.
 * @param mirrorX On kamera icin true.
 */
@Composable
fun PoseOverlay(
    frame: () -> PoseFrame,
    mirrorX: Boolean,
    modifier: Modifier = Modifier,
    /**
     * Vurgulanacak eklemler — tekrar oynatilirken hatanin oldugu yer.
     *
     * Canli oturumda BOS: hareketin ortasinda bir eklemi kirmizi yakmak,
     * kullanicinin zaten goremedigi ekranda bir uyari daha demek. Vurgu yalnizca
     * kullanicinin ekrana BAKTIGI anda, oynatmada anlamli.
     */
    highlight: Set<LandmarkType> = emptySet(),
    /** Renk/kalınlık. Canlı oturum varsayılanı kullanır; oynatıcı Hacim kobaltını. */
    style: PoseStyle = PoseStyle.Live,
) {
    Canvas(modifier = modifier) {
        // State okumasi CIZIM ASAMASINDA yapiliyor.
        //
        // Deger olarak alsaydik, her yeni frame'de bu composable'i CAGIRAN fonksiyon
        // da yeniden calisirdi (saniyede ~20 recomposition). Lambda ile okuma cizim
        // asamasina erteleniyor: sadece Canvas yeniden ciziliyor, composable agaci
        // yeniden olusmuyor.
        val pose = frame()
        if (pose.isEmpty) return@Canvas

        val transform = ViewTransform.fitCenter(
            imageWidth = pose.imageWidth,
            imageHeight = pose.imageHeight,
            viewWidth = size.width,
            viewHeight = size.height,
            mirrorX = mirrorX
        )
        if (transform.scale <= 0f) return@Canvas

        drawBones(pose, transform, style, highlight)
        drawJoints(pose, transform, style)
        if (highlight.isNotEmpty()) drawHighlight(pose, transform, highlight, style)
    }
}

/**
 * Hatanin oldugu eklemlerin uzerine halka.
 *
 * DOLU DAIRE DEGIL HALKA: eklemin kendisi altta duruyor ve gorunmeye devam
 * etmeli. Uzerini boyamak, tam da bakilmasi istenen noktayi kapatirdi.
 */
private fun DrawScope.drawHighlight(
    pose: PoseFrame,
    transform: ViewTransform,
    highlight: Set<LandmarkType>,
    style: PoseStyle,
) {
    val radius = 13.dp.toPx()
    val stroke = 3.dp.toPx()

    highlight.forEach { type ->
        val landmark = pose[type] ?: return@forEach
        drawCircle(
            color = style.highlight,
            radius = radius,
            center = Offset(transform.mapX(landmark.x), transform.mapY(landmark.y)),
            style = Stroke(width = stroke),
        )
    }
}

private fun DrawScope.drawBones(pose: PoseFrame, transform: ViewTransform, style: PoseStyle, highlight: Set<LandmarkType>) {
    val strokeWidth = style.boneWidth.toPx()

    SKELETON_BONES.forEach { (startType, endType) ->
        val start = pose[startType] ?: return@forEach
        val end = pose[endType] ?: return@forEach

        // Iki ucun de guvenilir olmasi gerekiyor. Biri belirsizse cizgi soluk
        // cizilir — kullanici tespitin nerede zayifladigini gorur.
        val reliable = pose.areReliable(startType, endType)

        drawLine(
            // Oynaticida hatali eklemleri birlestiren kemik de vurgu renginde
            // (Figma 40:239: "govde one dustu" -> govde kemigi mercan).
            color = when {
                !reliable -> style.weak
                style.highlightBones && startType in highlight && endType in highlight -> style.highlight
                else -> style.bone
            },
            start = Offset(transform.mapX(start.x), transform.mapY(start.y)),
            end = Offset(transform.mapX(end.x), transform.mapY(end.y)),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawJoints(pose: PoseFrame, transform: ViewTransform, style: PoseStyle) {
    val radius = style.jointRadius.toPx()

    LandmarkType.entries.forEach { type ->
        val landmark = pose[type] ?: return@forEach

        drawCircle(
            color = if (pose.isReliable(type)) style.joint else style.weak,
            radius = radius,
            center = Offset(transform.mapX(landmark.x), transform.mapY(landmark.y))
        )
    }
}

/**
 * Iskelet cizim stili. Canli oturum ([Live]) kamera goruntusu ustunde yesil
 * kemik kullanir; tekrar oynatici ([Replay]) Figma `Sonrasi / Tekrar oynatici`
 * (40:239) kobalt kemik + mercan vurgu ister.
 */
data class PoseStyle(
    val bone: Color,
    val joint: Color,
    val weak: Color,
    val highlight: Color,
    val boneWidth: Dp,
    val jointRadius: Dp,
    /** Iki ucu da vurgulu olan kemigi vurgu renginde ciz. */
    val highlightBones: Boolean = false,
) {
    companion object {
        val Live = PoseStyle(BONE_COLOR, JOINT_COLOR, WEAK_COLOR, HIGHLIGHT_COLOR, 4.dp, 5.dp)
        val Replay = PoseStyle(Color(0xFF2F45FF), Color.White, Color(0x55FFFFFF), Color(0xFFFF6B4A), 16.dp, 5.dp, highlightBones = true)
    }
}

private val BONE_COLOR = Color(0xFF4ADE80)   // yesil
private val JOINT_COLOR = Color(0xFFFFFFFF)  // beyaz
private val WEAK_COLOR = Color(0x55FF6B6B)   // soluk kirmizi — dusuk guven

// Vurgu: DOYGUN kirmizi. Dusuk guvenin soluk kirmizisiyla ayni aile ama
// belirgin olarak parlak — ikisi ayni ekranda goruldugunde karismamali.
private val HIGHLIGHT_COLOR = Color(0xFFFF4D4D)

/**
 * Hangi noktalar cizgiyle birlestirilecek.
 *
 * Cizilecek NOKTALAR icin ayri bir liste yok: [LandmarkType] zaten yalnizca
 * kullandigimiz 17 noktayi iceriyor, hepsi cizilir.
 */
private val SKELETON_BONES: List<Pair<LandmarkType, LandmarkType>> = listOf(
    // Govde
    LEFT_SHOULDER to RIGHT_SHOULDER,
    LEFT_HIP to RIGHT_HIP,
    LEFT_SHOULDER to LEFT_HIP,
    RIGHT_SHOULDER to RIGHT_HIP,

    // Kollar
    LEFT_SHOULDER to LEFT_ELBOW,
    LEFT_ELBOW to LEFT_WRIST,
    RIGHT_SHOULDER to RIGHT_ELBOW,
    RIGHT_ELBOW to RIGHT_WRIST,

    // Bacaklar
    LEFT_HIP to LEFT_KNEE,
    LEFT_KNEE to LEFT_ANKLE,
    RIGHT_HIP to RIGHT_KNEE,
    RIGHT_KNEE to RIGHT_ANKLE,

    // Ayaklar
    LEFT_ANKLE to LEFT_HEEL,
    LEFT_HEEL to LEFT_FOOT_INDEX,
    RIGHT_ANKLE to RIGHT_HEEL,
    RIGHT_HEEL to RIGHT_FOOT_INDEX,
)
