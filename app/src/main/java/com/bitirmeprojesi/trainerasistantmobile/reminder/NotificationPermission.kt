package com.bitirmeprojesi.trainerasistantmobile.reminder

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner

/**
 * `POST_NOTIFICATIONS` izin durumu — `CameraPermissionGate`'in izin deseni.
 *
 * Kamera izninin AKSİNE burada bir "kapı" yok: bildirim izni reddedilirse
 * uygulama çalışmaya devam eder, yalnızca hatırlatma sessiz kalır. Bu yüzden
 * bu bir gate değil, Ayarlar ekranındaki anahtarın arkasında duran bir durum
 * okuyucusu + isteyici.
 */
@Composable
fun rememberNotificationPermissionState(): NotificationPermissionState {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(context.isNotificationPermissionGranted()) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { result -> granted = result }

    DisposableEffect(context) {
        val owner = context as? LifecycleOwner
        if (owner == null) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    granted = context.isNotificationPermissionGranted()
                }
            }
            owner.lifecycle.addObserver(observer)
            onDispose { owner.lifecycle.removeObserver(observer) }
        }
    }

    return remember(granted) {
        NotificationPermissionState(
            granted = granted,
            request = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
        )
    }
}

data class NotificationPermissionState(
    val granted: Boolean,
    val request: () -> Unit,
)

private fun Context.isNotificationPermissionGranted(): Boolean {
    // Android 13 oncesi izin kavrami yok — bildirimler varsayilan acik.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
        this, Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
}
