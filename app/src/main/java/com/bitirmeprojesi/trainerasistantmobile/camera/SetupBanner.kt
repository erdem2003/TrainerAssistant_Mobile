package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistant.core.pose.PositionFeature
import com.bitirmeprojesi.trainerasistant.core.pose.SetupCheck
import com.bitirmeprojesi.trainerasistant.core.pose.SetupConfig
import com.bitirmeprojesi.trainerasistant.core.pose.SetupResult
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors

/**
 * Kurulum koclugu bandi.
 *
 * TEK sorun gosterilir. Ayni anda dort uyari vermek kullaniciyi felc eder; sirayla
 * duzeltmesi gerekir. Hangisinin once gosterilecegini [SetupCheck] enum sirasi belirler.
 *
 * Yazi buyuk: kullanici telefondan 2 metre uzakta ve yerde. Kucuk yazi okunmaz.
 */
@Composable
fun SetupBanner(
    result: SetupResult,
    config: SetupConfig,
    /** Kurulum talimatinin hangi egzersizi anlatacagini belirler. */
    exerciseId: String,
    modifier: Modifier = Modifier,
) {
    val issue = result.primaryIssue

    if (issue == null) {
        Text(
            text = stringResource(R.string.setup_ready),
            color = NabizColors.Background,
            fontFamily = NabizBody,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = modifier
                .clip(RoundedCornerShape(20.dp))
                .background(NabizColors.Accent)
                .padding(horizontal = 20.dp, vertical = 8.dp)
        )
        return
    }

    Text(
        text = stringResource(messageFor(issue, result, config, exerciseId)),
        color = NabizColors.Accent,
        fontFamily = NabizBody,
        fontSize = 20.sp,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(NabizColors.Accent.copy(alpha = 0.16f))
            .padding(horizontal = 18.dp, vertical = 12.dp)
    )
}

/**
 * `CORRECT_DISTANCE` tek bir kontrol ama IKI yonu var: cok uzak ve cok yakin.
 * Tek mesaj kullanmak durumlarin yarisinda kullaniciyi ters yone gonderirdi,
 * o yuzden yon burada [SetupResult.torsoLength] ile ayirt ediliyor.
 */
@StringRes
private fun messageFor(
    check: SetupCheck,
    result: SetupResult,
    config: SetupConfig,
    exerciseId: String,
): Int = when (check) {
    SetupCheck.FULL_BODY_VISIBLE -> R.string.setup_full_body_visible
    SetupCheck.ADEQUATE_LIGHT -> R.string.setup_adequate_light
    SetupCheck.CORRECT_DISTANCE ->
        if ((result.torsoLength ?: 0f) < config.minTorsoLength) {
            R.string.setup_too_far
        } else {
            R.string.setup_too_close
        }

    SetupCheck.CORRECT_ANGLE -> R.string.setup_correct_angle
    // ★ ESLEME KAPIYA DEGIL EGZERSIZ KIMLIGINE BAGLI ★
    //
    // Onceki hali `config.inPositionFeature`'a bakiyordu ve gerekcesi soyleydi:
    // "mesaj kapinin nasil gecilecegini anlatir, dolayisiyla dogru ayrim
    // kapinin kendisidir". Iki egzersizde bu dogruydu. UCUNCUDE KIRILDI:
    // squat da push-up gibi `TORSO_INCLINATION` kullaniyor ama kullaniciya
    // "Sinav pozisyonuna gec" denemez — ayakta durmasi gerekiyor.
    //
    // `:core` kullanici metni uretmez (ADR 0008), o yuzden esleme burada.
    SetupCheck.IN_POSITION -> when (exerciseId) {
        WorkoutRecord.SIT_UP -> R.string.setup_in_position_situp
        WorkoutRecord.SQUAT -> R.string.setup_in_position_squat
        WorkoutRecord.DEADLIFT -> R.string.setup_in_position_deadlift
        WorkoutRecord.BENCH_PRESS -> R.string.setup_in_position_benchpress
        else -> R.string.setup_in_position
    }
    SetupCheck.CAMERA_STABLE -> R.string.setup_camera_stable
}
