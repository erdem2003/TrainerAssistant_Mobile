package com.bitirmeprojesi.trainerasistantmobile.dataset

import android.content.Context
import com.bitirmeprojesi.trainerasistant.core.ml.DatasetCsv
import com.bitirmeprojesi.trainerasistant.core.ml.DatasetSpec
import com.bitirmeprojesi.trainerasistant.core.ml.DatasetSummary
import com.bitirmeprojesi.trainerasistant.core.ml.RecordingClass
import com.bitirmeprojesi.trainerasistant.core.ml.SequenceLabeler
import com.bitirmeprojesi.trainerasistant.core.session.PoseRecording
import java.io.File

/**
 * Video klasorunu uctan uca veri setine cevirir.
 *
 * ```
 * files/videos/<sinif_klasoru>/     mp4 dosyalari (girdi)
 *   -> files/poserec/<sinif_klasoru>/    poserec dosyalari (landmark, ML Kit)
 *   -> files/dataset/features.csv        feature + etiket
 *   -> files/dataset/report.txt          hangi video neden elendi
 * ```
 *
 * NOT: yorumda glob yazmiyoruz. Kotlin blok yorumlari IC ICE GECER; bir yol icindeki
 * `/` ve `*` yan yana gelirse yeni bir yorum acar ve dosyanin geri kalani yutulur.
 *
 * NEDEN DAHILI DEPOLAMA (`filesDir`), HARICI DEGIL:
 * Ilk surum `getExternalFilesDir` kullaniyordu. Android 14'te `adb push` ile oraya
 * yazilan dosyalar FUSE katmani yuzunden UYGULAMAYA GORUNMUYOR — `adb shell` ve
 * `run-as` dosyalari listeleyebiliyor ama uygulamanin kendi `listFiles` cagrisi bos
 * donuyor. Dahili depolamada boyle bir katman yok, izin de gerekmiyor.
 *
 * Disaridan doldurmak icin:
 * ```
 * adb push <klasor> /data/local/tmp/videos
 * adb shell run-as <paket> cp -r /data/local/tmp/videos files/
 * ```
 * Sonuclari almak icin:
 * ```
 * adb exec-out run-as <paket> cat files/dataset/features.csv > features.csv
 * ```
 *
 * SINIF ETIKETI KLASOR ADINDAN GELIR. Bu bilincli: etiket, kuralin urettigi bir sey
 * degil, insanin verdigi bilgi. `push_up_correct` ve `push_up_wrong` ayri klasorde
 * durur ama IKISI DE `PUSH_UP`'tir — hatali formda yapilan sinav da sinavdir. Ayrimi
 * koruyoruz cunku form esiklerini kalibre ederken (ADIM 17) lazim olacak; CSV'nin
 * `source` sutununda klasor adi tasiniyor.
 */
class DatasetBuilder(private val context: Context) {

    data class Progress(
        val done: Int,
        val total: Int,
        val current: String,
        val finished: Boolean = false,
        val summary: String? = null,
    )

    val videosDir: File get() = File(context.filesDir, "videos")
    val poserecDir: File get() = File(context.filesDir, "poserec")
    val datasetDir: File get() = File(context.filesDir, "dataset")

    /**
     * Hangi egzersizin veri seti uretiliyor.
     *
     * Klasor eslemesi ve etiketleme kurallari [DatasetSpec]'ten geliyor — PC'deki
     * toplu aracla (`DatasetToolTest`) ayni kaynak.
     */
    var spec: DatasetSpec = DatasetSpec.PUSH_UP

    private fun classOf(folder: String): RecordingClass? = spec.classOf(folder)

    fun listVideos(): List<Pair<File, RecordingClass>> =
        videosDir.listFiles { f -> f.isDirectory }
            ?.sortedBy { it.name }
            ?.flatMap { dir ->
                val cls = classOf(dir.name) ?: return@flatMap emptyList()
                dir.listFiles { f -> f.extension.equals("mp4", ignoreCase = true) }
                    ?.sortedBy { it.name }
                    ?.map { it to cls }
                    .orEmpty()
            }
            .orEmpty()

    /**
     * 1. asama: videolari ML Kit'ten gecir, `.poserec` yaz.
     *
     * Zaten islenmis videolar ATLANIR — 17 dakikalik bir isi yarida kesip devam
     * edebilmek icin.
     */
    fun importVideos(onProgress: (Progress) -> Unit) {
        val videos = listVideos()
        val importer = VideoPoseImporter()

        videos.forEachIndexed { index, (video, _) ->
            val folder = video.parentFile?.name ?: "?"
            val out = File(poserecDir, folder)
            val expected = File(out, video.nameWithoutExtension + ".poserec")

            onProgress(Progress(index, videos.size, "${folder}/${video.name}"))

            if (!expected.exists()) {
                importer.import(video, out)
            }
        }
        onProgress(Progress(videos.size, videos.size, "", finished = true))
    }

    /**
     * 2. asama: `.poserec` -> etiketli CSV + rapor.
     *
     * Bu asama ML Kit calistirmaz, saniyeler surer. Feature setini degistirdigimizde
     * yalnizca burasi tekrar kosulur.
     */
    fun buildCsv(): String {
        val reports = mutableListOf<com.bitirmeprojesi.trainerasistant.core.ml.RecordingReport>()
        val rows = mutableListOf<String>()
        rows += DatasetCsv.header(spec.config.featureNames)

        poserecDir.listFiles { f -> f.isDirectory }?.sortedBy { it.name }?.forEach { dir ->
            val cls = classOf(dir.name) ?: return@forEach
            dir.listFiles { f -> f.extension == "poserec" }?.sortedBy { it.name }?.forEach { file ->
                val frames = runCatching {
                    PoseRecording.decode(file.readLines())
                }.getOrNull() ?: return@forEach

                // `source` klasor adini da tasiyor: train/test ayrimi kayda gore
                // yapilacak, ve correct/wrong ayrimi form analizinde lazim olacak.
                val source = "${dir.name}/${file.nameWithoutExtension}"
                val result = SequenceLabeler.label(frames, source, cls, spec.config)
                reports += result.report
                rows += DatasetCsv.rows(source, result.frames)
            }
        }

        datasetDir.mkdirs()
        File(datasetDir, "features.csv").writeText(rows.joinToString("\n"))

        val summary = DatasetSummary(reports).print()
        File(datasetDir, "report.txt").writeText(summary)
        return summary
    }
}
