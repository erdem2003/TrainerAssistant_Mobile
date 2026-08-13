package com.bitirmeprojesi.trainerasistantmobile.pose

import android.util.Log
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import java.util.Locale

private const val TAG = "PoseAnalyzer"

/**
 * ML Kit pose detection'i saran analyzer.
 *
 * MIMARI KURALI: ML Kit API'si BU DOSYADAN VE [MlKitPoseMapper]'DAN DISARI CIKMAZ.
 * Disariya sadece [PoseFrame] verilir — :core'da tanimli, hicbir pose kutuphanesine
 * bagli olmayan sade veri. Boylece ML Kit degistirilmek istenirse (baska bir
 * kutuphane, kendi modelimiz) sadece bu iki dosya degisir.
 *
 * @param onPose Her basarili tespitten sonra cagrilir (analiz thread'inde).
 * @param onFrameProcessed Olcum icin: frame zaman damgasi + toplam islem suresi.
 */
class PoseAnalyzer(
    private val onPose: (PoseFrame) -> Unit,
    private val onFrameProcessed: (frameTimestampNanos: Long, durationNanos: Long) -> Unit,
) : ImageAnalysis.Analyzer {

    private val detector = PoseDetection.getClient(
        PoseDetectorOptions.Builder()
            // STREAM_MODE: ardisik frame'ler icin optimize. Onceki frame'in sonucunu
            // ipucu olarak kullanir, bu yuzden SINGLE_IMAGE_MODE'dan hizlidir.
            // Video akisi icin dogru olan bu.
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build()
    )

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val startNanos = System.nanoTime()
        val rotationDegrees = imageProxy.imageInfo.rotationDegrees

        // Rotasyonu ML Kit'e ACIKCA soylemek gerekiyor.
        // PreviewView bunu kendisi hallediyordu ama ImageAnalysis'ten gelen ham veri
        // donmemis durumda. Soylenmezse iskelet yan yatar.
        val inputImage = InputImage.fromMediaImage(mediaImage, rotationDegrees)

        detector.process(inputImage)
            .addOnSuccessListener { pose ->
                //pose.allPoseLandmarks = list<Landmark> döndürüyor.
                val frame = pose.toPoseFrame(
                    rotationDegrees = rotationDegrees,
                    proxyWidth = imageProxy.width,
                    proxyHeight = imageProxy.height,
                    timestampNanos = imageProxy.imageInfo.timestamp
                )
                logSample(frame)   // GECICI — ogrenme amacli, kaldirilacak
                onPose(frame)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Pose tespiti basarisiz", e)
            }
            .addOnCompleteListener {
                // close() BURADA cagriliyor, analyze()'in sonunda DEGIL.
                //
                // process() asenkrondur: cagrildigi anda doner, sonucu sonra bildirir.
                // analyze() bitiminde close() cagirsaydik ML Kit hala okumakta oldugu
                // goruntuyu elinden almis olurduk -> cokme.
                //
                // addOnCompleteListener basari ve hata durumlarinin IKISINDE de calisir,
                // yani close() her yolda cagrilir.
                onFrameProcessed(
                    imageProxy.imageInfo.timestamp,
                    System.nanoTime() - startNanos
                )
                imageProxy.close()
            }
    }

    /** Detector bir kaynak tutar; ekran kapanirken serbest birakilmali. */
    fun close() {
        detector.close()
    }

    // ============================================================
    //  GECICI — sadece veri yapisini gormek icin. Bakildiktan sonra
    //  bu blok ve logSample() cagrisi SILINECEK.
    // ============================================================

    private var loggedFrameCount = 0

    private fun logSample(frame: PoseFrame) {
        // Her frame'de loglamak Logcat'i bogar (saniyede ~20 satir).
        if (loggedFrameCount++ % LOG_EVERY_N_FRAMES != 0) return

        if (frame.isEmpty) {
            Log.d(TAG, "kimse yok")
            return
        }

        val sample = SAMPLE_TYPES.joinToString("  ") { type ->
            val lm = frame[type]
            if (lm == null) {
                "$type=YOK"
            } else {
                String.format(
                    Locale.US, "%s(%.0f,%.0f) k=%.2f",
                    type.name.removePrefix("LEFT_"), lm.x, lm.y, lm.likelihood
                )
            }
        }

        Log.d(
            TAG,
            "goruntu=${frame.imageWidth}x${frame.imageHeight}  nokta=${frame.landmarks.size}  $sample"
        )
    }
}

/** Yaklasik 1.5 saniyede bir loglar (20 FPS'te). */
private const val LOG_EVERY_N_FRAMES = 30

/** Log'da gosterilecek ornek noktalar — sol kol ve sol bacak zinciri. */
private val SAMPLE_TYPES = listOf(
    LandmarkType.LEFT_SHOULDER,
    LandmarkType.LEFT_ELBOW,
    LandmarkType.LEFT_WRIST,
    LandmarkType.LEFT_HIP,
    LandmarkType.LEFT_ANKLE,
)
