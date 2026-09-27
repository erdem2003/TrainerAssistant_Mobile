package com.bitirmeprojesi.trainerasistantmobile.ui.exercise

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import java.util.Locale

/**
 * `FormError` enum adının kısa Türkçe etiketi — İlerleme, Hata dağılımı ve Geçmiş
 * detayı aynı metni göstersin diye tek yerde.
 *
 * BİLİNMEYEN DEĞER ÇÖKERTMEZ: sunucuya yeni bir hata türü eklendiğinde ham ad
 * okunur biçimde gösterilir.
 */
@Composable
fun formErrorLabel(raw: String): String = when (raw) {
    "HIP_SAG" -> stringResource(R.string.set_error_hip_sag_short)
    "HIP_PIKE" -> stringResource(R.string.set_error_hip_pike_short)
    "INSUFFICIENT_DEPTH" -> stringResource(R.string.set_error_depth_short)
    "PARTIAL_LOCKOUT" -> stringResource(R.string.set_error_lockout_short)
    "TOO_FAST" -> stringResource(R.string.set_error_too_fast_short)
    "INSUFFICIENT_FLEXION" -> stringResource(R.string.set_error_flexion_short)
    "INCOMPLETE_RETURN" -> stringResource(R.string.set_error_return_short)
    "FEET_LIFT" -> stringResource(R.string.set_error_feet_lift_short)
    "EXCESSIVE_FORWARD_LEAN" -> stringResource(R.string.set_error_forward_lean_short)
    "HEEL_LIFT" -> stringResource(R.string.set_error_heel_lift_short)
    "INCOMPLETE_EXTENSION" -> stringResource(R.string.set_error_extension_short)
    "NECK_PULL" -> stringResource(R.string.set_error_neck_pull_short)
    else -> raw.lowercase(Locale.ROOT).replace('_', ' ').replaceFirstChar { it.titlecase(Locale("tr")) }
}

/** Hata başına tek cümlelik düzeltme ipucu — Hata dağılımı ve Karşılaştırma aynı metni kullanır. */
fun formErrorTip(exercise: String, name: String): String = when (name) {
    "HIP_SAG" -> "Karnını sık, kalçayı omuz-bilek çizgisinde tut."
    "HIP_PIKE" -> "Vücudunu düz bir tahta gibi tut."
    "INSUFFICIENT_DEPTH" -> when (exercise) {
        WorkoutRecord.PUSH_UP -> "Göğsün yere bir yumruk kalana kadar in."
        WorkoutRecord.SQUAT -> "Kalçan diz hizasına inene kadar çök."
        WorkoutRecord.BENCH_PRESS -> "Barı göğsüne değene kadar indir."
        else -> "Hareketi tam aralıkta yap."
    }
    "PARTIAL_LOCKOUT" -> "Yukarıda kollarını tamamen aç."
    "TOO_FAST" -> "İnişi 2 sayarak yap."
    "INSUFFICIENT_FLEXION" -> "Gövdeni dizlerine doğru tam kaldır."
    "INCOMPLETE_RETURN" -> "Her tekrarda sırtını yere indir."
    "FEET_LIFT" -> "Ayaklarını yerde sabit tut."
    "EXCESSIVE_FORWARD_LEAN" -> "Göğsünü dik tut, kalçayı geriye it."
    "HEEL_LIFT" -> "Ağırlığı topuklarına ver, topuklar yerde kalsın."
    "INCOMPLETE_EXTENSION" -> "Yukarıda kalçanı tamamen aç."
    "NECK_PULL" -> "Başını ellerinle çekme; karnınla kalk."
    else -> "Bu hatada hareketi yavaşlat ve tam aralıkta yap."
}
