package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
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
    onBack: (() -> Unit)? = null,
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

        // Henüz sormadık ya da tekrar sorulabilir -> Figma "Kamera izni" (ön açıklama)
        !hasAsked || (activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)) ->
            CameraPermissionContent(
                denied = false,
                onPrimary = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onSecondary = onBack,
                modifier = modifier,
            )

        // Kalıcı red: sistem diyaloğu artık açılmaz, tek yol ayarlar -> Figma "reddedildi"
        else -> CameraPermissionContent(
            denied = true,
            onPrimary = { context.openAppSettings() },
            onSecondary = onBack,
            modifier = modifier,
        )
    }
}

/** Figma `08 — Antrenman / Kamera izni` ve `Kamera izni reddedildi`. */
@Composable
fun CameraPermissionContent(
    denied: Boolean,
    onPrimary: () -> Unit,
    onSecondary: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val c = HacimTheme.colors
    HacimScreen(modifier) {
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = HacimSpacing.screen),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg, Alignment.CenterVertically),
        ) {
            Image(
                painterResource(R.drawable.ill3d_camera), null,
                Modifier.size(if (denied) 200.dp else 230.dp).alpha(if (denied) 0.55f else 1f),
            )
            Text(
                if (denied) "Kamera izni kapalı." else "Kamerana erişmemiz gerekiyor.",
                style = HacimType.h1, color = c.textPrimary, textAlign = TextAlign.Center,
            )
            Text(
                if (denied) "Kamera olmadan tekrar sayılamaz. Ayarlar → Uygulamalar → nabız → İzinler’den kamerayı açabilirsin."
                else "Tekrarlarını saymak ve formunu görmek için. Görüntü yalnızca telefonunda işlenir; kaydedilmez, hiçbir yere gönderilmez.",
                style = HacimType.bodyL, color = c.textSecondary, textAlign = TextAlign.Center,
            )
            if (!denied) Row(
                Modifier.clip(RoundedCornerShape(HacimRadius.full)).background(c.bgSuccessSubtle).padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm), verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(HacimIcons.Lock, null, Modifier.size(16.dp), tint = c.textSuccess)
                Text("Cihaz içi işleme", style = HacimType.label, color = c.textSuccess)
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(start = HacimSpacing.screen, end = HacimSpacing.screen, bottom = HacimSpacing.x3xl),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        ) {
            HacimButton(if (denied) "Ayarları aç" else "İzin ver", onPrimary, Modifier.fillMaxWidth(), icon = if (denied) HacimIcons.Settings else null)
            if (onSecondary != null) HacimButton(if (denied) "Geri dön" else "Şimdi değil", onSecondary, Modifier.fillMaxWidth(), style = HacimButtonStyle.Ghost)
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
