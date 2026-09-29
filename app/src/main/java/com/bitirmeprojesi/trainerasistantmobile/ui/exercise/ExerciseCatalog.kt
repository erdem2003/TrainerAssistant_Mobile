package com.bitirmeprojesi.trainerasistantmobile.ui.exercise

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.R

/**
 * Cihazin destekledigi egzersizler.
 *
 * ★ NEDEN LISTE SUNUCUDAN GELMIYOR ★
 * `workout-service` `GET /v1/exercises` katalogu tutuyor ama cihaz, spec'i ve
 * profili OLMAYAN bir egzersizi zaten kosturamaz — sunucu yarin bir egzersiz daha
 * eklese uygulama onu analiz edemez, yalnizca secilebilir gosterip hata uretirdi.
 * Bu yuzden liste cihazin GERCEKTEN destekledigi profillerden turuyor.
 * Sunucu katalogu KAYDIN DOGRULANMASI icin var, menu icin degil.
 *
 * ★ NEDEN TEK YERDE ★
 * Ayni liste uc ekranda kullaniliyor: Antrenmanlar sekmesi (secim), program
 * duzenleyici (hedef girme) ve Istatistik (egzersiz adi). Uc kopya olsaydi
 * ucuncu egzersiz eklendiginde biri mutlaka eski kalirdi.
 */
data class ExerciseOption(
    val id: String,
    val titleRes: Int,
    val descriptionRes: Int,
    /** Kurulum talimati — kullanicinin telefonu nereye koyacagini bilmesi icin. */
    val setupRes: Int,
    /**
     * Nabiz redesign — kurulum ekrani ve egzersiz kartinda kullanilan gercek
     * fotograf. `null` olabilir (ör. squat — CV analizi TAM DESTEKLI, yalnizca
     * bu fotograf henuz Figma'da tasarlanmadi): tuketen ekranlar bu durumda
     * placeholder gostermeli.
     */
    val photoRes: Int? = null,
)

val EXERCISE_OPTIONS = listOf(
    ExerciseOption(
        id = WorkoutRecord.PUSH_UP,
        titleRes = R.string.exercise_push_up,
        descriptionRes = R.string.exercise_push_up_desc,
        setupRes = R.string.exercise_side_setup,
        photoRes = R.drawable.exercise_push_up,
    ),
    ExerciseOption(
        id = WorkoutRecord.SIT_UP,
        titleRes = R.string.exercise_sit_up,
        descriptionRes = R.string.exercise_sit_up_desc,
        setupRes = R.string.exercise_side_setup,
        photoRes = R.drawable.exercise_sit_up,
    ),
    ExerciseOption(
        id = WorkoutRecord.SQUAT,
        titleRes = R.string.exercise_squat,
        descriptionRes = R.string.exercise_squat_desc,
        setupRes = R.string.exercise_side_setup,
    ),
    // Ekipmansız, rule-based v1 (`lunge.md`, `glute-bridge.md`) — fotoğraf henüz yok.
    ExerciseOption(
        id = WorkoutRecord.LUNGE,
        titleRes = R.string.exercise_lunge,
        descriptionRes = R.string.exercise_lunge_desc,
        setupRes = R.string.exercise_side_setup,
    ),
    ExerciseOption(
        id = WorkoutRecord.GLUTE_BRIDGE,
        titleRes = R.string.exercise_glute_bridge,
        descriptionRes = R.string.exercise_glute_bridge_desc,
        setupRes = R.string.exercise_side_setup,
    ),
    /** İLK EKİPMANLI EGZERSİZLER — barbell/bench gerekir, `benchpress.md`/`deadlift.md`. */
    ExerciseOption(
        id = WorkoutRecord.BENCH_PRESS,
        titleRes = R.string.exercise_bench_press,
        descriptionRes = R.string.exercise_bench_press_desc,
        setupRes = R.string.exercise_side_setup,
        photoRes = R.drawable.exercise_bench_press,
    ),
    ExerciseOption(
        id = WorkoutRecord.DEADLIFT,
        titleRes = R.string.exercise_deadlift,
        descriptionRes = R.string.exercise_deadlift_desc,
        setupRes = R.string.exercise_side_setup,
        photoRes = R.drawable.exercise_deadlift,
    ),
)

/**
 * `exercise_id` → gorunen ad.
 *
 * BILINMEYEN ID CIPLAK HALIYLE DONER, atlanmaz: sunucuda bir egzersiz varsa ve
 * burada karsiligi yoksa bunun GORUNMESI gerekiyor. Sessizce gizlemek,
 * toplamlarin tutmadigi bir ekran uretirdi.
 */
@Composable
fun exerciseLabel(id: String): String =
    EXERCISE_OPTIONS.firstOrNull { it.id == id }
        ?.let { stringResource(it.titleRes) }
        ?: id
