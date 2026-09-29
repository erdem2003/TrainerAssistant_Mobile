package com.bitirmeprojesi.trainerasistant.core.workout

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Form puanı (0-100).
 *
 * ★ SUNUCUDAKİ KOPYAYLA BİREBİR ★ `workout-service/app/formscore.py`. Burada
 * olmasının sebebi özetin puanı yüklemeyi beklemeden (misafir modunda
 * sunucusuz) göstermesi. Formül değişirse iki taraf birden değişir.
 *
 *   tekrar puanı    = max(0, 100 − 35 · hata türü sayısı) · min(1, rom / 0.85)
 *   antrenman puanı = ortalama, yarım yukarı yuvarlı
 */
object FormScore {
    const val ERROR_PENALTY = 35f
    const val FULL_ROM = 0.85f
    /** Kişisel rekor yalnız bu kadar tekrarlık antrenmanda sayılır (sunucu kuralı). */
    const val MIN_REPS_FOR_RECORD = 5

    fun rep(errorCount: Int, rom: Float): Double =
        max(0.0, 100.0 - ERROR_PENALTY * errorCount) * min(1.0, rom.toDouble() / FULL_ROM)

    /** Tekrar yoksa `null`. */
    fun of(record: WorkoutRecord): Int? {
        val reps = record.sets.flatMap { it.reps }
        if (reps.isEmpty()) return null
        val mean = reps.sumOf { rep(it.formErrors.distinct().size, it.rom) } / reps.size
        return floor(mean + 0.5).toInt()
    }
}
