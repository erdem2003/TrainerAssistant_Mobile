package com.bitirmeprojesi.trainerasistant.core.session

import com.bitirmeprojesi.trainerasistant.core.pose.BenchPressAnalyzer
import com.bitirmeprojesi.trainerasistant.core.pose.DeadliftFeatureExtractor
import com.bitirmeprojesi.trainerasistant.core.pose.ExerciseAnalyzer
import com.bitirmeprojesi.trainerasistant.core.pose.GluteBridgeFeatureExtractor
import com.bitirmeprojesi.trainerasistant.core.pose.LungeFeatureExtractor
import com.bitirmeprojesi.trainerasistant.core.pose.PushUpAnalyzer
import com.bitirmeprojesi.trainerasistant.core.pose.RepFsmConfig
import com.bitirmeprojesi.trainerasistant.core.pose.SetupConfig
import com.bitirmeprojesi.trainerasistant.core.pose.SitUpFeatureExtractor
import com.bitirmeprojesi.trainerasistant.core.pose.SquatFeatureExtractor
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord

/**
 * Bir egzersizin motora verdigi HER SEY.
 *
 * NEDEN TEK NESNE:
 * Once bu ayarlar [WorkoutSession] constructor'ina tek tek geciyordu ve feature
 * cikarici hic geciremiyordu — sinif icinde `PushUpFeatureExtractor()` diye
 * sabitlenmisti. Yani "egzersiz motoru genel" iddiasi feature katmaninda kiriliyordu.
 * Ayarlarin bir arada durmasi ayrica yanlis eslestirmeyi imkansiz kiliyor: mekik
 * kurulum kapisiyla push-up feature cikaricisini yan yana koymak artik mumkun degil.
 *
 * `exercise-spec` skill'i §9: "Motor kodunda degisiklik gerekiyor mu? Gerekiyorsa dur —
 * format eksik demektir." Eksik olan buydu.
 */
class ExerciseProfile(
    /** `workout-service` katalogundaki kimlik. Kayda bu yazilir. */
    val exerciseId: String,
    val setupConfig: SetupConfig,
    val fsmConfig: RepFsmConfig,
    /**
     * Feature cikarimi + form yorumu.
     *
     * Fabrika (her cagrida yeni nesne) cunku analizciler DURUM tutuyor: taraf secimi
     * histerezisi, hiz gecmisi, tekrar ici uc degerler. Tek bir ornegi paylasmak iki
     * oturumun birbirinin gecmisini okumasi demek olurdu.
     */
    val analyzer: () -> ExerciseAnalyzer,
) {
    companion object {

        val PUSH_UP = ExerciseProfile(
            exerciseId = WorkoutRecord.PUSH_UP,
            setupConfig = SetupConfig.PUSH_UP,
            fsmConfig = RepFsmConfig.PUSH_UP,
            analyzer = { PushUpAnalyzer() },
        )

        /**
         * Mekik.
         *
         * FORM YORUMU ACIK ([SitUpFormAnalyzer]) — dort kural. Besincisi
         * (`NECK_PULL`) uygulanmadi: girdisi olan bilek, eller ensedeyken
         * ML Kit'te olculemiyor.
         */
        val SIT_UP = ExerciseProfile(
            exerciseId = WorkoutRecord.SIT_UP,
            setupConfig = SetupConfig.SIT_UP,
            fsmConfig = RepFsmConfig.SIT_UP,
            analyzer = { SitUpFeatureExtractor() },
        )

        /**
         * Squat.
         *
         * FORM YORUMU ACIK — `squat.md`'nin yedi hatasindan BESI uygulandi
         * ([SquatFormAnalyzer]). Kalan ikisi (`KNEE_VALGUS`, `ASYMMETRY`)
         * `view_required: FRONT` tasiyor; egzersiz ise SIDE'dan cekiliyor ve
         * motorda hata basina gorus kapisi yok.
         */
        val SQUAT = ExerciseProfile(
            exerciseId = WorkoutRecord.SQUAT,
            setupConfig = SetupConfig.SQUAT,
            fsmConfig = RepFsmConfig.SQUAT,
            analyzer = { SquatFeatureExtractor() },
        )

        /** Bench press. FORM YORUMU: `BenchPressAnalyzer` KDoc'unda gerekce. */
        val BENCH_PRESS = ExerciseProfile(
            exerciseId = WorkoutRecord.BENCH_PRESS,
            setupConfig = SetupConfig.BENCH_PRESS,
            fsmConfig = RepFsmConfig.BENCH_PRESS,
            analyzer = { BenchPressAnalyzer() },
        )

        /** Deadlift. FORM YORUMU: `DeadliftFeatureExtractor` KDoc'unda gerekce. */
        val DEADLIFT = ExerciseProfile(
            exerciseId = WorkoutRecord.DEADLIFT,
            setupConfig = SetupConfig.DEADLIFT,
            fsmConfig = RepFsmConfig.DEADLIFT,
            analyzer = { DeadliftFeatureExtractor() },
        )

        /** Lunge. FORM YORUMU v1: yalnız tempo — `LungeFeatureExtractor` KDoc'u. */
        val LUNGE = ExerciseProfile(
            exerciseId = WorkoutRecord.LUNGE,
            setupConfig = SetupConfig.LUNGE,
            fsmConfig = RepFsmConfig.LUNGE,
            analyzer = { LungeFeatureExtractor() },
        )

        /** Glute bridge. FORM YORUMU v1: yalnız tempo — `GluteBridgeFeatureExtractor` KDoc'u. */
        val GLUTE_BRIDGE = ExerciseProfile(
            exerciseId = WorkoutRecord.GLUTE_BRIDGE,
            setupConfig = SetupConfig.GLUTE_BRIDGE,
            fsmConfig = RepFsmConfig.GLUTE_BRIDGE,
            analyzer = { GluteBridgeFeatureExtractor() },
        )

        /** Kimlikten profil. Bilinmeyen kimlikte `null` — cagiran taraf karar verir. */
        fun of(exerciseId: String): ExerciseProfile? =
            listOf(PUSH_UP, SIT_UP, SQUAT, BENCH_PRESS, DEADLIFT, LUNGE, GLUTE_BRIDGE)
                .firstOrNull { it.exerciseId == exerciseId }
    }
}
