package com.bitirmeprojesi.trainerasistant.core.ml

import com.bitirmeprojesi.trainerasistant.core.session.PoseRecording
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * `.poserec` klasorunu etiketli CSV'ye cevirir. Test degil, ARAC.
 *
 * NEDEN TEST OLARAK PAKETLENDI:
 * Feature cikarimi ve etiketleme `:core`'da yasiyor ve orada kalmali (parity kurali:
 * ikinci bir implementasyon zamanla ayrisir). Bu kodu PC'de calistirmanin en ucuz
 * yolu mevcut JVM test gorevini kullanmak — yeni bir modul, `application` plugin'i
 * ya da dependency gerekmiyor.
 *
 * NORMAL TEST KOSUSUNDA CALISMAZ: sistem ozelligi verilmezse `assumeTrue` testi
 * atlar. `./gradlew :core:test` davranisini degistirmez.
 *
 * KULLANIM:
 * ```
 * ./gradlew :core:test --tests "*DatasetToolTest*" \
 *     -Dposerec.dir=C:/Users/user/Desktop/trainer_ann/poserec \
 *     -Ddataset.out=C:/Users/user/Desktop/trainer_ann/dataset
 * ```
 * Gradle sistem ozelliklerini test JVM'ine kendiliginden gecirmez; `core/build.gradle.kts`
 * icindeki `tasks.test` blogu bunu yapiyor.
 *
 * SINIF ETIKETI KLASOR ADINDAN GELIR — kuraldan degil, insandan. `push_up_correct`
 * ve `push_up_wrong` ayri klasorde durur ama IKISI DE `PUSH_UP`'tir; hatali formda
 * yapilan sinav da sinavdir. Ayrim `source` sutununda korunuyor, ADIM 17'de form
 * esiklerini kalibre ederken lazim olacak.
 */
class DatasetToolTest {

    private fun classOf(folder: String): RecordingClass? = when (folder) {
        "push_up_correct", "push_up_wrong" -> RecordingClass.PUSH_UP
        "not_push_up" -> RecordingClass.NOT_PUSH_UP
        else -> null
    }

    @Test
    fun `poserec klasorunden veri seti uret`() {
        val inputPath = System.getProperty("poserec.dir")
        assumeTrue("poserec.dir verilmedi — arac atlaniyor", inputPath != null)

        val inputDir = File(inputPath!!)
        val outputDir = File(System.getProperty("dataset.out") ?: File(inputDir.parentFile, "dataset").path)
        outputDir.mkdirs()

        val reports = mutableListOf<RecordingReport>()
        val rows = mutableListOf(DatasetCsv.header())

        inputDir.listFiles { f -> f.isDirectory }?.sortedBy { it.name }?.forEach { dir ->
            val cls = classOf(dir.name) ?: return@forEach
            dir.listFiles { f -> f.extension == "poserec" }?.sortedBy { it.name }?.forEach { file ->
                val frames = runCatching { PoseRecording.decode(file.readLines()) }
                    .onFailure { println("BOZUK KAYIT ${dir.name}/${file.name}: ${it.message}") }
                    .getOrNull() ?: return@forEach

                val source = "${dir.name}/${file.nameWithoutExtension}"
                val result = SequenceLabeler.label(frames, source, cls)
                reports += result.report
                rows += DatasetCsv.rows(source, result.frames)
            }
        }

        val summary = DatasetSummary(reports).print()
        File(outputDir, "features.csv").writeText(rows.joinToString("\n"))
        File(outputDir, "report.txt").writeText(summary)

        println(summary)
        println("yazildi: ${outputDir.absolutePath}  (${rows.size - 1} satir)")
    }
}
