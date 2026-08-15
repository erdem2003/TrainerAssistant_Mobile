package com.bitirmeprojesi.trainerasistantmobile.dataset

import android.content.Context
import android.util.Log
import java.io.File

private const val TAG = "DatasetAutoRunner"

/**
 * Veri seti hazirlamayi ELLE DOKUNMADAN calistirir.
 *
 * NEDEN VAR: 173 videonun islenmesi yarim saati bulabiliyor ve ekrandaki dugmelere
 * basacak biri olmayabilir. Bu sinif `adb` uzerinden tetiklenebilen bir giris
 * noktasi sunar:
 *
 * ```
 * adb shell am start -n <paket>/.MainActivity --ez auto_dataset true
 * ```
 *
 * Ilerleme `dataset/status.txt` dosyasina yazilir; disaridan `adb shell cat` ile
 * takip edilebilir. Boylece surec gozetimsiz kosar ve sonunda ne oldugu dosyadan
 * okunur.
 */
class DatasetAutoRunner(private val context: Context) {

    private val builder = DatasetBuilder(context)

    private val statusFile: File
        get() = File(builder.datasetDir, "status.txt").also { it.parentFile?.mkdirs() }

    fun run() {
        try {
            val videos = builder.listVideos()
            write("STAGE=import\nDONE=0\nTOTAL=${videos.size}\n")

            if (videos.isEmpty()) {
                write("STAGE=error\nMESSAGE=video bulunamadi: ${builder.videosDir.absolutePath}\n")
                return
            }

            builder.importVideos { p ->
                // Her karede degil, her videoda bir kez yaziliyor: dosya I/O'sunu
                // isin kendisiyle yaristirmanin anlami yok.
                write("STAGE=import\nDONE=${p.done}\nTOTAL=${p.total}\nCURRENT=${p.current}\n")
            }

            write("STAGE=csv\nDONE=${videos.size}\nTOTAL=${videos.size}\n")
            val summary = builder.buildCsv()

            write("STAGE=done\nDONE=${videos.size}\nTOTAL=${videos.size}\n")
            Log.i(TAG, "bitti\n$summary")
        } catch (e: Throwable) {
            Log.e(TAG, "hata", e)
            write("STAGE=error\nMESSAGE=${e::class.simpleName}: ${e.message}\n")
        }
    }

    private fun write(text: String) {
        runCatching { statusFile.writeText(text) }
    }
}
