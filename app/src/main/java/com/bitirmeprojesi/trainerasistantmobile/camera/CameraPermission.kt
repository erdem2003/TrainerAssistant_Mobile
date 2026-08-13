package com.bitirmeprojesi.trainerasistantmobile.camera

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner

/**
 * Kamera iznini yoneten kapi (gate).
 *
 * Izin verilmisse [content] gosterilir; verilmemisse duruma uygun aciklama ekrani.
 * ADIM 3'te kamera preview'i bu kapinin icine girecek.
 *
 * Uc durum ayri ayri ele alinir:
 *  - izin verildi              -> content()
 *  - reddedildi (tekrar sorulabilir) -> aciklama + "Tekrar dene"
 *  - kalici reddedildi         -> aciklama + "Ayarlari ac"
 *
 * Ucuncu durum kritiktir: Android'de kullanici izni birkac kez reddederse sistem
 * diyalogu bir daha HIC gosterilmez. Bu durum ele alinmazsa uygulama sessizce
 * kilitlenir ve kullanici neden calismadigini anlayamaz.
 */
@Composable
fun CameraPermissionGate(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    // Sistem diyalogunu daha once gosterdik mi?
    // rememberSaveable: ekran donunce (rotation) bu bilgi kaybolmamali.
    var hasAsked by rememberSaveable { mutableStateOf(false) }
    var isGranted by remember { mutableStateOf(context.isCameraPermissionGranted()) }

    // Sistem izin diyalogunu acan launcher.
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAsked = true
        isGranted = granted
    }

    // Kullanici ayarlardan izin verip geri donebilir. Uygulama one geldiginde
    // izin durumunu yeniden okumazsak ekran yanlis kalir.
    DisposableEffect(activity) {
        val owner = activity as? LifecycleOwner
        if (owner == null) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    isGranted = context.isCameraPermissionGranted()
                }
            }
            owner.lifecycle.addObserver(observer)
            onDispose { owner.lifecycle.removeObserver(observer) }
        }
    }

    // Ilk acilista bir kez otomatik sor. LaunchedEffect(Unit) sadece composable
    // ilk kez ekrana geldiginde calisir, her yeniden cizimde degil.
    LaunchedEffect(Unit) {
        if (!isGranted && !hasAsked) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    when {
        isGranted -> content()

        // Henuz sormadik -> sistem diyalogu aciliyor, kisa bir ara ekran
        !hasAsked -> MessageScreen(
            message = "Kamera izni isteniyor...",
            modifier = modifier
        )

        // shouldShowRequestPermissionRationale == true -> kullanici reddetti
        // ama sistem hala sormamiza izin veriyor
        activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.CAMERA
        ) -> MessageScreen(
            message = "Egzersizini analiz edebilmek icin kameraya ihtiyacimiz var.\n\n" +
                    "Goruntu telefonundan disari cikmaz, kaydedilmez.",
            actionLabel = "Tekrar dene",
            onAction = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            modifier = modifier
        )

        // Kalici red: sistem diyalogu artik acilmaz, tek yol ayarlar
        else -> MessageScreen(
            message = "Kamera izni kapali.\n\n" +
                    "Uygulamanin calisabilmesi icin ayarlardan kamera iznini acman gerekiyor.",
            actionLabel = "Ayarlari ac",
            onAction = { context.openAppSettings() },
            modifier = modifier
        )
    }
}

@Composable
private fun MessageScreen(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = message, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Button(
                onClick = onAction,
                modifier = Modifier.padding(top = 24.dp)
            ) {
                Text(actionLabel)
            }
        }
    }
}

private fun Context.isCameraPermissionGranted(): Boolean =
    ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

/**
 * Compose'daki Context her zaman Activity degildir (ContextWrapper zinciri olabilir).
 * shouldShowRequestPermissionRationale ve baslatma islemleri Activity ister.
 */
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun Context.openAppSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    )
    startActivity(intent)
}
