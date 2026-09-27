package com.bitirmeprojesi.trainerasistantmobile.debug

import androidx.compose.runtime.Composable
import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.pose.Landmark
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.session.RepClip
import com.bitirmeprojesi.trainerasistant.core.workout.CompletedRep
import com.bitirmeprojesi.trainerasistant.core.workout.CompletedSet
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.camera.ComparisonContent
import com.bitirmeprojesi.trainerasistantmobile.camera.RepReplayContent
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.WorkoutSummarySheet
import com.bitirmeprojesi.trainerasistantmobile.ui.success.SuccessContent
import com.bitirmeprojesi.trainerasistantmobile.ui.success.SuccessStreak
import kotlin.math.PI
import kotlin.math.sin

/** Yandan squat: ayakta ve dipte iki poz, aralarinda sinusle gecis. `lean` govdeyi one iter (hata). */
private fun squatPose(t: Float, lean: Float, ts: Long): PoseFrame {
    val stand = mapOf(
        NOSE to (250f to 110f), SHOULDER to (240f to 170f), ELBOW to (285f to 230f), WRIST to (330f to 215f),
        HIP to (235f to 320f), KNEE to (240f to 450f), ANKLE to (240f to 580f), HEEL to (222f to 592f), FOOT to (285f to 595f),
    )
    val bottom = mapOf(
        NOSE to (285f + lean * 60f to 250f + lean * 40f), SHOULDER to (265f + lean * 55f to 300f + lean * 35f),
        ELBOW to (325f + lean * 40f to 330f), WRIST to (380f to 315f),
        HIP to (185f to 440f), KNEE to (310f to 455f), ANKLE to (250f to 580f), HEEL to (232f to 592f), FOOT to (295f to 595f),
    )
    val landmarks = mutableMapOf<LandmarkType, Landmark>()
    stand.forEach { (part, a) ->
        val b = bottom.getValue(part)
        val x = a.first + (b.first - a.first) * t
        val y = a.second + (b.second - a.second) * t
        part.types.forEachIndexed { side, type -> landmarks[type] = Landmark(x + side * 4f, y, 0.95f) }
    }
    return PoseFrame(landmarks, 480, 640, ts)
}

private enum class Part(vararg val types: LandmarkType) {
    NOSE_(LandmarkType.NOSE), SHOULDER_(LandmarkType.LEFT_SHOULDER, LandmarkType.RIGHT_SHOULDER), ELBOW_(LandmarkType.LEFT_ELBOW, LandmarkType.RIGHT_ELBOW),
    WRIST_(LandmarkType.LEFT_WRIST, LandmarkType.RIGHT_WRIST), HIP_(LandmarkType.LEFT_HIP, LandmarkType.RIGHT_HIP), KNEE_(LandmarkType.LEFT_KNEE, LandmarkType.RIGHT_KNEE),
    ANKLE_(LandmarkType.LEFT_ANKLE, LandmarkType.RIGHT_ANKLE), HEEL_(LandmarkType.LEFT_HEEL, LandmarkType.RIGHT_HEEL), FOOT_(LandmarkType.LEFT_FOOT_INDEX, LandmarkType.RIGHT_FOOT_INDEX),
}

private val NOSE = Part.NOSE_
private val SHOULDER = Part.SHOULDER_
private val ELBOW = Part.ELBOW_
private val WRIST = Part.WRIST_
private val HIP = Part.HIP_
private val KNEE = Part.KNEE_
private val ANKLE = Part.ANKLE_
private val HEEL = Part.HEEL_
private val FOOT = Part.FOOT_

private fun clip(index: Int, lean: Float, errors: List<FormError>): RepClip {
    val n = 60
    val frames = (0 until n).map { i ->
        val t = sin(PI * i / (n - 1)).toFloat()
        squatPose(t, lean, i * 50_000_000L)
    }
    return RepClip(index, frames, errors)
}

private val ERROR_CLIP = clip(5, lean = 1f, errors = listOf(FormError.EXCESSIVE_FORWARD_LEAN))
private val CLEAN_CLIP = clip(3, lean = 0f, errors = emptyList())

private fun rep(i: Int, err: FormError? = null) = CompletedRep(i, 2f, 1f, 1f, 1f, listOfNotNull(err))

private val SUMMARY_RECORD = WorkoutRecord(
    "g1", WorkoutRecord.SQUAT, 0L, 495_000L,
    listOf(
        CompletedSet(1, 0L, 120_000L, (1..20).map { rep(it) }),
        CompletedSet(2, 180_000L, 300_000L, (1..20).map { rep(it, if (it == 7 || it == 14) FormError.HEEL_LIFT else null) }),
        CompletedSet(3, 360_000L, 495_000L, (1..22).map { rep(it, if (it in setOf(4, 12, 18)) FormError.INSUFFICIENT_DEPTH else null) }),
    ),
)

/** `07 — Antrenman sonrası` */
internal val POST_SCREENS: Map<String, @Composable () -> Unit> = linkedMapOf(
    "post_replay" to { RepReplayContent(ERROR_CLIP, false, {}, "Squat", autoPlay = false, startAt = 0.45f) },          // 40:239
    "post_compare" to { ComparisonContent(ERROR_CLIP, CLEAN_CLIP, false, {}, WorkoutRecord.SQUAT, autoPlay = false, startAt = 0.45f) }, // 40:285
    "post_summary" to { WorkoutSummarySheet(SUMMARY_RECORD, 78f, {}, errorClips = listOf(ERROR_CLIP)) },            // 40:323
    "post_success" to { SuccessContent(45, SuccessStreak(current = 5, best = 5), {}) },                             // 40:392
)
