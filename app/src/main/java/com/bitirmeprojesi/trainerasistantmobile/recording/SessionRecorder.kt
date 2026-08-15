package com.bitirmeprojesi.trainerasistantmobile.recording

import android.content.Context
import android.util.Log
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.session.PoseRecording
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "SessionRecorder"

/**
 * Gercek bir seti `.poserec` olarak kaydeder.
 *
 * NEDEN GEREKLI:
 * Form esikleri (ADIM 17) `tuning_status: initial` — spec'ten alinan tahminler.
 * Internetten toplanan 173 kayitla dogrulanamadilar ve sebep yapisal: klipler TEK
 * TEKRARLIK ve FARKLI INSANLARA ait. Form kurallari kisinin KENDI referansina
 * dayaniyor (`RollingReference`), o referans ise en az bir onceki tekrar istiyor.
 * Tek tekrarlik bir klipte hicbir zaman olusmaz.
 *
 * Eksik olan tek sey: tek kisinin cok tekrarli gercek bir kaydi. Bu sinif onu
 * uretiyor. Kayit `ReplayToolTest`'e verilip esikler olculebilir hale geliyor.
 *
 * NEDEN GORUNTU DEGIL LANDMARK:
 * ADR 0002 geregi goruntu cihazdan cikmaz. Landmark dizisi analiz icin zaten
 * yeterli, dosya binlerce kat kucuk ve testler ML Kit'i tekrar kosturmadan,
 * saniyeler icinde bitiyor.
 *
 * HANGI KARE KAYDEDILIYOR — HAM OLAN:
 * Smoothing bilincli olarak DISARIDA. Kayit boru hattinin GIRDISI olmali ki
 * oynatirken smoothing parametreleri de degistirilebilsin. Smoothed kare
 * kaydetseydik filtreyi bir daha hic ayarlayamazdik.
 *
 * BELLEK:
 * Kareler bellekte birikiyor, dosyaya `stop()` aninda yaziliyor. Analiz thread'i
 * frame butcesi altinda calisiyor (progress.md'de acik madde); her karede disk
 * I/O yapmak o butceyi riske atardi. 15 FPS'te kare basina ~500 bayt, yani
 * dakikada ~450 KB. [MAX_FRAMES] ile sinirli.
 *
 * THREAD: [record] ANALIZ thread'inden, [start]/[stop] ARAYUZ thread'inden
 * cagriliyor. Bu yuzden tampon `synchronized` ile korunuyor — projedeki diger
 * siniflarin aksine burada iki thread gercekten var.
 */
class SessionRecorder(private val context: Context) {

    private val frames = mutableListOf<PoseFrame>()

    @Volatile
    var isRecording: Boolean = false
        private set

    /** Kaydedilen kare sayisi — arayuz bunu gosteriyor. */
    @Volatile
    var frameCount: Int = 0
        private set

    val outputDir: File get() = File(context.filesDir, "recordings")

    fun start() {
        synchronized(frames) {
            frames.clear()
            frameCount = 0
        }
        isRecording = true
        Log.i(TAG, "kayit basladi")
    }

    /** Analiz thread'inden, her karede. Kayit kapaliyken bedeli bir boolean okumasi. */
    fun record(frame: PoseFrame) {
        if (!isRecording) return
        synchronized(frames) {
            if (frames.size >= MAX_FRAMES) {
                isRecording = false
                Log.w(TAG, "kare siniri asildi, kayit durduruldu")
                return
            }
            frames += frame
            frameCount = frames.size
        }
    }

    /**
     * Kaydi bitirir ve dosyaya yazar.
     *
     * @return Yazilan dosya, ya da kaydedilecek kare yoksa `null`.
     */
    fun stop(): File? {
        isRecording = false

        val snapshot = synchronized(frames) { frames.toList() }
        if (snapshot.isEmpty()) return null

        return runCatching {
            outputDir.mkdirs()
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            File(outputDir, "set_$stamp.poserec").apply {
                writeText(PoseRecording.encode(snapshot).joinToString("\n"))
                Log.i(TAG, "kayit yazildi: $absolutePath (${snapshot.size} kare)")
            }
        }.onFailure { Log.e(TAG, "kayit yazilamadi", it) }.getOrNull()
    }

    private companion object {
        /** ~10 dakika @ 15 FPS. Sinirsiz birikim bellek sorunu olurdu. */
        const val MAX_FRAMES = 9_000
    }
}
