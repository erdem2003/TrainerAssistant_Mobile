package com.bitirmeprojesi.trainerasistantmobile.pose

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistant.core.pose.ViewTransform

/**
 * Landmark'lari kamera goruntusunun UZERINE cizer.
 *
 * Kamera goruntusune dokunulmaz — bu ayri, seffaf bir katman (bkz. mimari:
 * analiz cikitisi goruntu degil SAYIdir, goruntu islenip geri verilmez).
 *
 * @param pose Lambda olarak aliniyor, deger olarak DEGIL. Sebep asagida.
 * @param mirrorX On kamera icin true.
 */
@Composable
fun PoseOverlay(
    pose: () -> DetectedPose,
    mirrorX: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        // State okumasi CIZIM ASAMASINDA yapiliyor.
        //
        // pose'u parametre olarak alsaydik, her yeni frame'de bu composable'i CAGIRAN
        // fonksiyon da yeniden calisirdi (saniyede ~27 recomposition). Lambda ile
        // okuma cizim asamasina erteleniyor: sadece Canvas yeniden ciziliyor,
        // composable agaci yeniden olusmuyor.
        val currentPose = pose()
        if (currentPose.isEmpty) return@Canvas

        val transform = ViewTransform.fitCenter(
            imageWidth = currentPose.imageWidth,
            imageHeight = currentPose.imageHeight,
            viewWidth = size.width,
            viewHeight = size.height,
            mirrorX = mirrorX
        )
        if (transform.scale <= 0f) return@Canvas

        // Landmark tipine gore hizli erisim (liste sirasi garanti degil)
        val byType = currentPose.landmarks.associateBy { it.type }

        drawBones(byType, transform)
        drawJoints(byType, transform)
    }
}

private fun DrawScope.drawBones(
    byType: Map<Int, Landmark>,
    transform: ViewTransform,
) {
    val strokeWidth = 4.dp.toPx()

    SKELETON_BONES.forEach { (startType, endType) ->
        val start = byType[startType] ?: return@forEach
        val end = byType[endType] ?: return@forEach

        // Iki ucun de guvenilir olmasi gerekiyor. Biri belirsizse cizgi
        // soluk cizilir — kullanici tespitin zayif oldugunu gorur.
        val reliable = start.likelihood >= CONFIDENCE_THRESHOLD &&
                end.likelihood >= CONFIDENCE_THRESHOLD

        drawLine(
            color = if (reliable) BONE_COLOR else WEAK_COLOR,
            start = Offset(transform.mapX(start.x), transform.mapY(start.y)),
            end = Offset(transform.mapX(end.x), transform.mapY(end.y)),
            strokeWidth = strokeWidth,
            cap = Stroke.DefaultCap
        )
    }
}

private fun DrawScope.drawJoints(
    byType: Map<Int, Landmark>,
    transform: ViewTransform,
) {
    val radius = 5.dp.toPx()

    TRACKED_LANDMARKS.forEach { type ->
        val landmark = byType[type] ?: return@forEach
        val reliable = landmark.likelihood >= CONFIDENCE_THRESHOLD

        drawCircle(
            color = if (reliable) JOINT_COLOR else WEAK_COLOR,
            radius = radius,
            center = Offset(transform.mapX(landmark.x), transform.mapY(landmark.y))
        )
    }
}

/**
 * pose-math kuralı: bu esigin altindaki landmark'lar hesaplarda KULLANILMAZ.
 * Cizimde ise siliniyor degil, soluk gosteriliyor — tespit kalitesini gormek icin.
 */
private const val CONFIDENCE_THRESHOLD = 0.5f

private val BONE_COLOR = Color(0xFF4ADE80)   // yesil
private val JOINT_COLOR = Color(0xFFFFFFFF)  // beyaz
private val WEAK_COLOR = Color(0x55FF6B6B)   // soluk kirmizi — dusuk guven

// ML Kit landmark indeksleri (MediaPipe BlazePose siralamasi)
private const val NOSE = 0
private const val LEFT_SHOULDER = 11
private const val RIGHT_SHOULDER = 12
private const val LEFT_ELBOW = 13
private const val RIGHT_ELBOW = 14
private const val LEFT_WRIST = 15
private const val RIGHT_WRIST = 16
private const val LEFT_HIP = 23
private const val RIGHT_HIP = 24
private const val LEFT_KNEE = 25
private const val RIGHT_KNEE = 26
private const val LEFT_ANKLE = 27
private const val RIGHT_ANKLE = 28
private const val LEFT_HEEL = 29
private const val RIGHT_HEEL = 30
private const val LEFT_FOOT_INDEX = 31
private const val RIGHT_FOOT_INDEX = 32

/**
 * Cizilecek landmark'lar. ML Kit 33 nokta veriyor ama yuz detaylari (goz, kulak, agiz)
 * ve el detaylari (bas parmak, serce) bu projede hicbir feature'da kullanilmiyor —
 * cizmek de gorunutu kalabaliklastirmaktan baska ise yaramaz.
 */
private val TRACKED_LANDMARKS = listOf(
    NOSE,
    LEFT_SHOULDER, RIGHT_SHOULDER,
    LEFT_ELBOW, RIGHT_ELBOW,
    LEFT_WRIST, RIGHT_WRIST,
    LEFT_HIP, RIGHT_HIP,
    LEFT_KNEE, RIGHT_KNEE,
    LEFT_ANKLE, RIGHT_ANKLE,
    LEFT_HEEL, RIGHT_HEEL,
    LEFT_FOOT_INDEX, RIGHT_FOOT_INDEX,
)

/** Hangi noktalar cizgiyle birlestirilecek. */
private val SKELETON_BONES = listOf(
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
