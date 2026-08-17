package com.bitirmeprojesi.trainerasistant.core.ml

import java.util.Locale

/**
 * Etiketli veri setinin CSV bicimi.
 *
 * Python tarafi YALNIZCA bu dosyayi gorur — landmark gormez, feature matematigi
 * bilmez. Sebep projenin parity kurali: feature cikarimi tek yerde (Kotlin) yasar.
 * Ikinci bir Python implementasyonu zamanla ayrisir ve modelin egitildigi veri ile
 * cihazda gordugu veri farklilasir. Bu tur projelerin en sessiz olum sebebi budur.
 *
 * SUTUNLAR:
 * ```
 * source,frame,label,<feature adlari...>
 * ```
 *
 * `source` neden var: train/test ayrimi **kayda gore** yapilmali, kareye gore degil.
 * Ayni tekrarin kareleri birbirinin neredeyse aynisidir; rastgele bolersen ayni
 * hareketin bir karesi egitimde, digeri testte olur — %99 dogruluk cikar ve hicbir
 * sey ifade etmez. Python tarafi bu sutunla gruplayarak bolecek.
 */
object DatasetCsv {

    const val COL_SOURCE = "source"
    const val COL_FRAME = "frame"
    const val COL_LABEL = "label"

    /**
     * @param featureNames Bu veri setinin sutunlari — egzersizin
     *   [LabelingConfig.featureNames] listesi. Artik [PoseFeatures.NAMES]
     *   katalogunun tamami DEGIL: her egzersiz kendi alt kumesiyle egitiliyor.
     */
    fun header(featureNames: List<String>): String =
        (listOf(COL_SOURCE, COL_FRAME, COL_LABEL) + featureNames).joinToString(",")

    /**
     * Bir kaydin satirlari. [FrameLabel.DISCARD] zaten [SequenceLabeler] tarafindan
     * elenmis olarak gelir.
     */
    fun rows(source: String, frames: List<LabeledFrame>): List<String> =
        frames.map { row ->
            buildString {
                append(escape(source)); append(',')
                append(row.frameIndex); append(',')
                append(row.label.name)
                row.features.forEach { value ->
                    append(',')
                    // Locale.US zorunlu: Turkce locale ondalik ayraci olarak virgul
                    // uretir ve CSV'yi bozar.
                    append(String.format(Locale.US, "%.6f", value))
                }
            }
        }

    /** Tam dosya icerigi. */
    fun build(
        results: Map<String, List<LabeledFrame>>,
        featureNames: List<String>,
    ): List<String> =
        listOf(header(featureNames)) + results.flatMap { (source, frames) -> rows(source, frames) }

    /** Virgul veya tirnak iceren kaynak adlari CSV'yi bozmasin. */
    private fun escape(value: String): String =
        if (value.contains(',') || value.contains('"')) {
            '"' + value.replace("\"", "\"\"") + '"'
        } else {
            value
        }
}

/** Toplu isleme ozeti — hangi videonun elendigi, sinif dagilimi nasil. */
data class DatasetSummary(
    val reports: List<RecordingReport>,
) {
    val accepted: List<RecordingReport> get() = reports.filter { it.accepted }
    val rejected: List<RecordingReport> get() = reports.filterNot { it.accepted }

    /** Sinif basina toplam kare — dengesizligi burada goreceğiz. */
    fun labelTotals(): Map<FrameLabel, Int> {
        val totals = mutableMapOf<FrameLabel, Int>()
        accepted.forEach { r ->
            r.labelCounts.forEach { (label, count) ->
                if (label != FrameLabel.DISCARD) {
                    totals[label] = (totals[label] ?: 0) + count
                }
            }
        }
        return totals
    }

    fun print(): String = buildString {
        appendLine("=== KAYIT RAPORU ===")
        reports.forEach { appendLine(it.summary()) }
        appendLine()
        appendLine("kabul: ${accepted.size}   red: ${rejected.size}")
        appendLine()
        appendLine("=== SINIF DAGILIMI ===")
        val totals = labelTotals()
        val sum = totals.values.sum().coerceAtLeast(1)
        totals.entries.sortedByDescending { it.value }.forEach { (label, count) ->
            appendLine("${label.name.padEnd(12)} ${count.toString().padStart(6)}  %${count * 100 / sum}")
        }
        appendLine()
        appendLine("UYARI: kare sayisi bagimsiz ornek sayisi DEGILDIR.")
        appendLine("Ayni tekrarin kareleri birbirinin aynisidir; gercek ornek sayisi kayit sayisidir.")
    }
}
