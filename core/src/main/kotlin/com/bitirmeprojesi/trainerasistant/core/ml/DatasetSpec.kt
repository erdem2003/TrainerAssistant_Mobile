package com.bitirmeprojesi.trainerasistant.core.ml

/**
 * Bir egzersizin veri seti tanimi: klasor duzeni + etiketleme kurallari.
 *
 * NEDEN `:core`'DA:
 * Ayni esleme iki yerde lazim — PC'deki toplu arac (`DatasetToolTest`) ve cihaz uzerindeki
 * `DatasetBuilder`. Kopyalanmis olsaydi yeni bir egzersiz eklendiginde birinin
 * guncellenip digerinin unutulmasi kacinilmazdi; o durumda arac videoyu sessizce
 * ATLAR ve eksik veri setini fark etmek zor olur.
 *
 * Yeni egzersiz eklemek: buraya bir satir.
 */
enum class DatasetSpec(
    /** `-Dexercise=` ile secilen ad. */
    val key: String,
    /** Bu egzersizin yapildigi kayitlar — form dogru ya da yanlis, ikisi de pozitif. */
    val positiveFolders: Set<String>,
    /** Bu egzersizin yapilmadigi kayitlar. */
    val negativeFolders: Set<String>,
    val config: LabelingConfig,
) {
    PUSH_UP(
        key = "push_up",
        positiveFolders = setOf("push_up_correct", "push_up_wrong"),
        negativeFolders = setOf("not_push_up"),
        config = LabelingConfig.PUSH_UP,
    ),

    SIT_UP(
        key = "sit_up",
        positiveFolders = setOf("sit_up_correct", "sit_up_wrong"),
        negativeFolders = setOf("not_sit_up"),
        config = LabelingConfig.SIT_UP,
    ),

    SQUAT(
        key = "squat",
        positiveFolders = setOf("squat_correct", "squat_wrong"),
        negativeFolders = setOf("not_squat"),
        config = LabelingConfig.SQUAT,
    ),

    BENCH_PRESS(
        key = "bench_press",
        positiveFolders = setOf("bench_press_correct", "bench_press_wrong"),
        negativeFolders = setOf("not_bench_press"),
        config = LabelingConfig.BENCH_PRESS,
    ),

    DEADLIFT(
        key = "deadlift",
        positiveFolders = setOf("deadlift_correct", "deadlift_wrong"),
        negativeFolders = setOf("not_deadlift"),
        config = LabelingConfig.DEADLIFT,
    );

    /**
     * Klasor adi -> sinif. Taninmayan klasor `null` doner ve cagiran taraf ATLAR —
     * sessizce yanlis etiketlemekten iyidir.
     *
     * `*_correct` ve `*_wrong` ayri klasorde durur ama IKISI DE
     * [RecordingClass.IN_EXERCISE]'dir: hatali formda yapilan bir tekrar da o
     * egzersizdir. Faz sinif landiricinin sorusu "bu hangi faz", "form dogru mu" degil.
     * Ayrim `source` sutununda korunuyor — form esiklerini kalibre ederken lazim.
     */
    fun classOf(folder: String): RecordingClass? = when (folder) {
        in positiveFolders -> RecordingClass.IN_EXERCISE
        in negativeFolders -> RecordingClass.NOT_IN_EXERCISE
        else -> null
    }

    companion object {
        fun of(key: String): DatasetSpec = entries.firstOrNull { it.key == key }
            ?: error("bilinmeyen egzersiz: '$key' (secenekler: ${entries.map { it.key }})")
    }
}
