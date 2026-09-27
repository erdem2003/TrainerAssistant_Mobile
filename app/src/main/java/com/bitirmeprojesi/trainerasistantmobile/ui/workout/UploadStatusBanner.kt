package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBanner
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBannerType

/**
 * Antrenman kaydinin akibetini gosteren serit — Figma `Banner` Type=Upload pending /
 * Upload failed.
 *
 * NEDEN AYRI BIR BILESEN VE NEDEN KALICI:
 * Kayit basarisiz olursa kullanici bunu OGRENMEK zorunda. Gecici bir bildirim
 * (snackbar) kacirilabilir ve antrenman verisi sessizce kaybolur. Bu serit
 * hata durumunda kullanici kapatana ya da tekrar deneyip basarili olana kadar
 * ekranda kaliyor.
 *
 * Basari durumu ise gecici — `CameraPreview` birkac saniye sonra temizliyor.
 */
@Composable
fun UploadStatusBanner(
    state: WorkoutUploadViewModel.UploadState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        is WorkoutUploadViewModel.UploadState.Idle -> Unit

        is WorkoutUploadViewModel.UploadState.Sending -> HacimBanner(
            HacimBannerType.UploadPending, "Antrenman kaydediliyor…", modifier = modifier,
        )

        is WorkoutUploadViewModel.UploadState.Saved -> HacimBanner(
            HacimBannerType.Info, "Kaydedildi", "${state.totalSets} set · ${state.totalReps} tekrar", modifier = modifier,
        )

        is WorkoutUploadViewModel.UploadState.Failed -> HacimBanner(
            HacimBannerType.UploadFailed, "Kaydedilemedi", state.message, modifier = modifier,
            actionLabel = if (state.canRetry) "Tekrar dene" else null,
            onAction = if (state.canRetry) onRetry else null,
            onClose = onDismiss,
        )
    }
}
