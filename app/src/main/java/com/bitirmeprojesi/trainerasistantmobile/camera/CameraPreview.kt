package com.bitirmeprojesi.trainerasistantmobile.camera

import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.bitirmeprojesi.trainerasistant.core.perf.FrameStats
import com.bitirmeprojesi.trainerasistant.core.perf.FrameStatsSnapshot
import com.bitirmeprojesi.trainerasistant.core.pose.BodySide
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.pose.SideSelector
import com.bitirmeprojesi.trainerasistant.core.pose.elbowAngle
import com.bitirmeprojesi.trainerasistant.core.pose.elbowConfidence
import com.bitirmeprojesi.trainerasistantmobile.pose.PoseAnalyzer
import com.bitirmeprojesi.trainerasistantmobile.pose.PoseOverlay
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

private const val TAG = "CameraPreview"

/** Gostergenin kac ms'de bir tazelenecegi. Her frame'de guncellemek gereksiz recomposition uretir. */
private const val STATS_REFRESH_MS = 500L

/**
 * On kamera mi kullanilacak.
 *
 * Tek bir yerde tanimli olmasi onemli: kamera secimi ve iskeletin aynalanmasi
 * bu degerden turuyor. Ayri ayri yazilsalardi biri degistirilip digeri unutulabilir
 * ve iskelet ters tarafta cizilirdi.
 */
private const val USE_FRONT_CAMERA = true

/**
 * Canli kamera goruntusu + frame analiz hatti.
 *
 * Bu composable'in cagrilabilmesi icin kamera izni ALINMIS olmalidir
 * ([CameraPermissionGate] icinde kullanilir).
 *
 * Su an analyzer BOS: hicbir islem yapmiyor, sadece olcum aliniyor. Bu bilincli —
 * ADIM 5'te ML Kit eklendiginde "ne kadar yavasladik" sorusunu cevaplayabilmek icin
 * once ML Kit'siz referans degerine ihtiyacimiz var.
 */
@Composable
fun CameraPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = remember(context) { context.findLifecycleOwner() }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var stats by remember { mutableStateOf(FrameStatsSnapshot.EMPTY) }
    var readout by remember { mutableStateOf(AnalysisReadout()) }

    // Olcum nesnesi (:core modulunde, saf Kotlin).
    val frameStats = remember { FrameStats() }

    // Analiz thread'inden yazilir, UI thread'inden okunur -> atomik.
    // Gosterge metnini her frame'de guncellemiyoruz; 500 ms'de bir okuyacagiz.
    val latestReadout = remember { AtomicReference(AnalysisReadout()) }

    // Taraf secimi durum tutar (histerezis) ve SADECE analiz thread'inden
    // cagrilir — senkronizasyon gerekmez.
    val sideSelector = remember { SideSelector() }

    // Iskelet cizimi icin: bu state HER frame'de guncelleniyor.
    // Ama asagida PoseOverlay'e lambda olarak veriliyor, boylece okuma cizim
    // asamasina erteleniyor ve composable agaci yeniden olusmuyor.
    val poseState = remember { mutableStateOf(PoseFrame.EMPTY) }

    val poseAnalyzer = remember {
        PoseAnalyzer(
            onPose = { pose ->
                // Hangi taraf guvenilir? Karar :core'da, histerezisli.
                val left = pose.elbowConfidence(BodySide.LEFT)
                val right = pose.elbowConfidence(BodySide.RIGHT)
                val choice = sideSelector.select(left, right)

                latestReadout.set(
                    AnalysisReadout(
                        landmarkCount = pose.landmarks.size,
                        elbowAngle = choice?.let { pose.elbowAngle(it) },
                        side = choice,
                        leftConfidence = left,
                        rightConfidence = right
                    )
                )
                poseState.value = pose
            },
            onFrameProcessed = { timestampNanos, durationNanos ->
                frameStats.record(timestampNanos, durationNanos)
            }
        )
    }

    // Analiz icin AYRI bir thread. Main thread'de calisirsa arayuz donar (ANR).
    // Tek thread'lik: analiz zincirinin sirali calismasi garanti olsun.
    // Frame'ler sirasiz islenirse state machine sessizce bozulur.
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    // PreviewView'i remember icinde olusturuyoruz: her yeniden cizimde (recomposition)
    // yeni bir View uretmek pahali ve kamerayi bosu bosuna yeniden baglatir.
    val previewView = remember {
        PreviewView(context).apply {
            // FIT_CENTER: goruntunun TAMAMI gorunur, kirpilmaz (kenarlarda siyah bant olabilir).
            //
            // FILL_CENTER daha "dolu" gorunurdu ama iki sebeple FIT_CENTER sectik:
            //  1) Kullanici kurulum yaparken tum vucudunun kadraja girdigini gormeli.
            //  2) ADIM 6'da iskeleti bu goruntunun uzerine cizecegiz. Kirpilmis goruntude
            //     koordinat esleme kirpma miktarini da hesaba katmayi gerektirir; FIT_CENTER'da
            //     basit bir olcekleme + kaydirma yeterli.
            scaleType = PreviewView.ScaleType.FIT_CENTER
        }
    }

    // Kamerayi bagla. LaunchedEffect anahtarlari degismedikce tekrar calismaz —
    // yani her recomposition'da kamera yeniden acilmaz.
    LaunchedEffect(previewView, lifecycleOwner) {
        if (lifecycleOwner == null) {
            errorMessage = "Lifecycle bulunamadi"
            return@LaunchedEffect
        }
        try {
            val provider = context.awaitCameraProvider()
            cameraProvider = provider

            // 1) Preview use case: kamera goruntusunu PreviewView'e akitir.
            val preview = Preview.Builder().build()
            preview.setSurfaceProvider(previewView.surfaceProvider)

            // 2) ImageAnalysis use case: her frame'i koda teslim eder.
            val imageAnalysis = ImageAnalysis.Builder()
                // KEEP_ONLY_LATEST: analiz mesgulken gelen frame'ler ATILIR, kuyruga girmez.
                // Sesli kocluk yapiyoruz — gec gelen bilgi yanlis bilgidir. Kaybolan frame kabul edilebilir, geciken frame edilemez.
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                // ML Kit YUV bekliyor (ADIM 5). Varsayilan zaten bu, acikca yaziyoruz.
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                .build()

            // Olcum ve imageProxy.close() sorumlulugu artik PoseAnalyzer'in icinde.
            // Sebep: ML Kit asenkron calisiyor, close() tespit bitince cagrilmali.
            imageAnalysis.setAnalyzer(analysisExecutor, poseAnalyzer)

            // Onceki baglantilari temizle. Bu satir olmazsa ekran donusu gibi
            // durumlarda "use case already bound" hatasi alinir ve ekran siyah kalir.
            provider.unbindAll()

            provider.bindToLifecycle(
                lifecycleOwner,
                if (USE_FRONT_CAMERA) CameraSelector.DEFAULT_FRONT_CAMERA
                else CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageAnalysis
            )
            errorMessage = null
        } catch (e: Exception) {
            Log.e(TAG, "Kamera baglanamadi", e)
            errorMessage = "Kamera baslatilamadi: ${e.message}"
        }
    }

    // Gostergeyi periyodik tazele. Her frame'de state guncellemek saniyede 30 kez
    // recomposition demek — olcmek istedigimiz seyi olcumun kendisi bozardi.
    LaunchedEffect(Unit) {
        while (true) {
            delay(STATS_REFRESH_MS)
            stats = frameStats.snapshot()
            readout = latestReadout.get()
        }
    }

    // Composable ekrandan kalkarsa kamerayi, detector'u ve thread'i birak.
    DisposableEffect(Unit) {
        onDispose {
            cameraProvider?.unbindAll()
            poseAnalyzer.close()
            analysisExecutor.shutdown()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Iskelet: preview'in UZERINDE ayri, seffaf bir katman.
        // Kamera goruntusune dokunulmuyor.
        PoseOverlay(
            frame = { poseState.value },
            mirrorX = USE_FRONT_CAMERA,
            modifier = Modifier.fillMaxSize()
        )

        PerformanceOverlay(
            snapshot = stats,
            readout = readout,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        )

        errorMessage?.let { message ->
            Text(
                text = message,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            )
        }
    }
}

/**
 * ProcessCameraProvider asenkron gelir (ListenableFuture).
 * suspendCoroutine ile coroutine dunyasina cevriliyor, boylece LaunchedEffect
 * icinde callback ic ice gecmeden yazilabiliyor.
 */
private suspend fun Context.awaitCameraProvider(): ProcessCameraProvider =
    suspendCoroutine { continuation ->
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener(
            {
                try {
                    continuation.resume(future.get())
                } catch (e: Exception) {
                    continuation.resumeWithException(e)
                }
            },
            ContextCompat.getMainExecutor(this)
        )
    }

private tailrec fun Context.findLifecycleOwner(): LifecycleOwner? = when (this) {
    is LifecycleOwner -> this
    is ContextWrapper -> baseContext.findLifecycleOwner()
    else -> null
}
