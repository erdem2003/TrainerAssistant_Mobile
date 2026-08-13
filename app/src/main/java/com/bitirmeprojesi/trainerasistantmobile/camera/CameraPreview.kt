package com.bitirmeprojesi.trainerasistantmobile.camera

import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.camera.core.CameraSelector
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
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

private const val TAG = "CameraPreview"

/**
 * Canli kamera goruntusu.
 *
 * Bu composable'in cagrilabilmesi icin kamera izni ALINMIS olmalidir
 * ([CameraPermissionGate] icinde kullanilir).
 *
 * ADIM 4'te buraya ImageAnalysis use case'i eklenecek.
 */
@Composable
fun CameraPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = remember(context) { context.findLifecycleOwner() }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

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

            // Preview use case: kamera goruntusunu PreviewView'e akitir.
            val preview = Preview.Builder().build()
            preview.setSurfaceProvider(previewView.surfaceProvider)

            // Onceki baglantilari temizle. Bu satir olmazsa ekran donusu gibi
            // durumlarda "use case already bound" hatasi alinir ve ekran siyah kalir.
            provider.unbindAll()

            provider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_FRONT_CAMERA,
                preview
            )
            errorMessage = null
        } catch (e: Exception) {
            Log.e(TAG, "Kamera baglanamadi", e)
            errorMessage = "Kamera baslatilamadi: ${e.message}"
        }
    }

    // Composable ekrandan kalkarsa kamerayi birak.
    // bindToLifecycle zaten ON_STOP'ta kamerayi durdurur; bu ek temizlik,
    // Activity ayaktayken bu ekrandan cikilmasi durumu icindir.
    DisposableEffect(Unit) {
        onDispose { cameraProvider?.unbindAll() }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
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
