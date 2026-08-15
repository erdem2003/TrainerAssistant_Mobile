package com.bitirmeprojesi.trainerasistantmobile.dataset

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.util.Log
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.session.PoseRecording
import com.bitirmeprojesi.trainerasistantmobile.pose.toPoseFrame
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import java.io.File

private const val TAG = "VideoPoseImporter"

/**
 * Video dosyalarini ML Kit'ten gecirip `.poserec` kaydina cevirir.
 *
 * NEDEN TELEFONDA, PC'DE DEGIL:
 * Model cihazda **ML Kit** landmark'i gorecek. Egitimi baska bir detektorun
 * (ornegin MediaPipe Python) ciktisiyla yaparsak, egitim verisi ile calisma verisi
 * farkli dagilimlardan gelir. Ayni detektoru kullanmanin tek yolu ayni platformda
 * calistirmak.
 *
 * NEDEN `.poserec` ARA KATMANI:
 * Landmark cikarimi pahali (video cozme + ML Kit), feature cikarimi ucuz. Feature
 * setini degistirmek istedigimizde videolari TEKRAR islemeyiz — `.poserec`'ten
 * yeniden CSV uretiriz.
 */
class VideoPoseImporter(
    /**
     * Kac FPS'te ornekleme yapilacak.
     *
     * Kaynak videolar 25-30 FPS ama boru hattimiz zaten 15 FPS hedefliyor. Daha
     * yuksek hizda ornekleme hem islem suresini iki katina cikarir hem de birbirinin
     * neredeyse aynisi olan kareler uretir — bagimsiz ornek sayisini artirmaz.
     */
    private val sampleFps: Int = 15,

    /**
     * Cozulen karenin en buyuk kenari. 4K kareyi ML Kit'e vermek gereksiz yavas.
     *
     * EN-BOY ORANI KORUNUR. Sabit bir genislik/yukseklik dayatmak portre videolari
     * (veri setindeki plank/oturma klipleri 1080x1920) ezerdi ve tum acilar bozulurdu.
     * Koordinatlar goruntu yuksekligine bolunerek normalize edildigi icin olcegin
     * kendisi feature'lari etkilemez — ama ORAN etkiler.
     */
    private val maxDimension: Int = 720,
) {

    data class Result(
        val videoName: String,
        val frameCount: Int,
        val detectedCount: Int,
        val outputFile: File?,
        val error: String? = null,
    ) {
        val detectionRatio: Float
            get() = if (frameCount == 0) 0f else detectedCount.toFloat() / frameCount
    }

    /**
     * Tek bir videoyu isler ve `.poserec` yazar.
     *
     * Zaman damgalari GERCEK video zamanindan uretilir (kare indeksinden degil):
     * One-Euro filtresi ve hiz feature'lari `dt`'yi buradan alacak.
     */
    fun import(video: File, outputDir: File): Result {
        val retriever = MediaMetadataRetriever()
        // Her video icin YENI detector: STREAM_MODE onceki kareyi ipucu olarak
        // kullaniyor; videolar arasinda o ipucunu tasimak yanlis olur.
        val detector = PoseDetection.getClient(
            PoseDetectorOptions.Builder()
                .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
                .build()
        )

        return try {
            retriever.setDataSource(video.absolutePath)

            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            if (durationMs <= 0L) return Result(video.name, 0, 0, null, "sure okunamadi")

            // Hedef boyut: en-boy orani korunarak kucultme.
            val sourceWidth = retriever.meta(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            val sourceHeight = retriever.meta(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            val (targetW, targetH) = scaledSize(sourceWidth, sourceHeight)

            val stepUs = 1_000_000L / sampleFps
            val frames = mutableListOf<PoseFrame>()
            var detected = 0
            var total = 0

            var timeUs = 0L
            while (timeUs < durationMs * 1000L) {
                val bitmap = retriever.frameAt(timeUs, targetW, targetH)
                if (bitmap == null) {
                    timeUs += stepUs
                    continue
                }
                total++

                // Bitmap zaten dogru yonde cozuldu -> rotationDegrees = 0.
                val pose = Tasks.await(
                    detector.process(InputImage.fromBitmap(bitmap, 0))
                )
                val frame = pose.toPoseFrame(
                    rotationDegrees = 0,
                    proxyWidth = bitmap.width,
                    proxyHeight = bitmap.height,
                    timestampNanos = timeUs * 1_000L,
                )
                bitmap.recycle()

                if (!frame.isEmpty) detected++
                frames += frame
                timeUs += stepUs
            }

            if (frames.isEmpty()) return Result(video.name, 0, 0, null, "kare cozulemedi")

            outputDir.mkdirs()
            val out = File(outputDir, video.nameWithoutExtension + ".poserec")
            out.writeText(PoseRecording.encode(frames).joinToString("\n"))

            Result(video.name, total, detected, out)
        } catch (e: Exception) {
            Log.e(TAG, "islenemedi: ${video.name}", e)
            Result(video.name, 0, 0, null, e.message ?: e::class.simpleName ?: "bilinmeyen hata")
        } finally {
            detector.close()
            runCatching { retriever.release() }
        }
    }

    private fun MediaMetadataRetriever.frameAt(timeUs: Long, w: Int, h: Int): Bitmap? =
        runCatching {
            getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST, w, h)
        }.getOrNull() ?: runCatching {
            // Olcekli cozum desteklenmiyorsa ham kareyi al — yavas ama dogru.
            getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
        }.getOrNull()

    private fun MediaMetadataRetriever.meta(key: Int): Int =
        extractMetadata(key)?.toIntOrNull() ?: 0

    /** En-boy orani korunarak, en buyuk kenar [maxDimension]'a inecek sekilde. */
    internal fun scaledSize(width: Int, height: Int): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return maxDimension to maxDimension
        val longest = maxOf(width, height)
        if (longest <= maxDimension) return width to height
        val scale = maxDimension.toFloat() / longest
        return (width * scale).toInt().coerceAtLeast(1) to
            (height * scale).toInt().coerceAtLeast(1)
    }
}
