package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bitirmeprojesi.trainerasistantmobile.camera.CameraPermissionGate
import com.bitirmeprojesi.trainerasistantmobile.camera.CameraPreview

/**
 * Antrenman ekrani — kamera ile canli analiz.
 *
 * Kimlik akisi eklenmeden once uygulamanin acilis ekraniydi; artik gezinme
 * grafiginin bir hedefi ve yalnizca giris yapildiktan sonra erisilebilir.
 *
 * VERI SETI EKRANI BIR GELISTIRME ARACI, urun ekrani degil. Kose dugmesiyle
 * erisiliyor cunku videolari islemek icin baska bir yol yok. Ileride gelistirici
 * moduna tasinacak.
 */
@Composable
fun WorkoutScreen(
    /** Hangi egzersiz — Antrenmanlar sekmesinden geliyor. */
    exerciseId: String,
    onBack: () -> Unit,
    /** Gunun programi bu antrenmanla tamamlandi. */
    onPlanCompleted: (totalReps: Int) -> Unit,
    modifier: Modifier = Modifier,
    /** ADR 0014, Faz S7 — canlı ortak antrenman. İkisi de doluysa (Sosyal
     * sekmesinden "Antrenman" ile ya da davet kabul edilerek girildiyse)
     * `CameraPreview` arkadaşın canlı sayacını gösterir ve kendi sayısını
     * yayınlar. Normal antrenmanda ikisi de `null`. */
    liveSessionId: String? = null,
    livePeerUserId: String? = null,
    /** Misafir modu — bkz. `CameraPreview.onGuestSignUp`. */
    onGuestSignUp: (() -> Unit)? = null,
) {
    // VERI SETI EKRANI ARTIK BURADA DEGIL.
    //
    // O bir GELISTIRME ARACI: 173 videoyu islemek icin yazildi ve kullaniciya
    // gosterilmesi anlamsiz. Kose dugmesi antrenman ekraninin ustunde duruyordu.
    // Erisim yolu duruyor ve degismedi:
    //     adb shell am start -n <paket>/.MainActivity --ez auto_dataset true
    Box(modifier = modifier.fillMaxSize()) {
        CameraPermissionGate {
            CameraPreview(
                exerciseId = exerciseId,
                onBack = onBack,
                onPlanCompleted = onPlanCompleted,
                liveSessionId = liveSessionId,
                livePeerUserId = livePeerUserId,
                onGuestSignUp = onGuestSignUp,
            )
        }
    }
}
