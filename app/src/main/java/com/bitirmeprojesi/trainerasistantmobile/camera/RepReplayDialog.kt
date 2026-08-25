package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.pose.focusLandmarks
import com.bitirmeprojesi.trainerasistant.core.session.RepClip
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.pose.PoseOverlay
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import kotlin.math.roundToInt

/**
 * Hatali bir tekrarin iskeletini yavaslatilmis oynatir.
 *
 * ★ NEDEN VIDEO DEGIL ISKELET ★
 * ADR 0002: goruntu cihazdan cikmaz — ama burada cikmiyor da zaten, sorun baska.
 * Kamera goruntusu HIC SAKLANMIYOR (ne diske ne bellege), yalnizca landmark
 * dizisi tutuluyor. Iskelet oynatmak bu yuzden tek secenek degil, tercih edilen
 * secenek: video 15 saniye icin megabaytlar tutardi, iskelet ~250 KB.
 *
 * ★ NEDEN YAVASLATILMIS ★
 * Hata cogu zaman tekrarin dip noktasinda, birkac yuz milisaniyede oluyor.
 * Gercek hizda oynatmak, kullanicinin canli ekranda goremedigi seyi ikinci kez
 * gostermemek olurdu.
 *
 * ★ NEDEN DONGU HALINDE ★
 * Tek sefer oynayip donan bir kayit, kullaniciyi her seferinde bir dugmeye
 * basmaya zorlar. Hareket bozuklugu genelde ikinci ya da ucuncu izlemede
 * fark ediliyor.
 */
@Composable
fun RepReplayDialog(
    clip: RepClip,
    /** On kamera icin `true` — canli goruntudeki ayna ile AYNI olmali. */
    mirrorX: Boolean,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(NabizColors.Card)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.replay_title, clip.repIndex),
                color = Color.White,
                fontFamily = NabizDisplay,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
            )

            ReplayCanvas(clip = clip, mirrorX = mirrorX)

            // ★ KIRPILMA SESSIZ GECILMIYOR ★
            // Klibin basi tamponun disinda kaldiysa kullanici hareketin
            // tamamini izlediğini sanmamali.
            if (clip.isTruncated) {
                Text(
                    text = stringResource(R.string.replay_truncated),
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
            }

            clip.errors.forEach { error ->
                Text(
                    text = stringResource(replayLabelFor(error)),
                    color = ERROR_RED,
                    fontFamily = NabizBody,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }

            Text(
                text = stringResource(R.string.replay_close),
                color = NabizColors.Accent,
                fontFamily = NabizBody,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 26.dp, vertical = 10.dp),
            )
        }
    }
}

/**
 * Kareleri sirayla cizen tuval.
 *
 * ★ KARE INDEKSI ANIMASYONDAN TURUYOR, SAYACLA DEGIL ★
 * `while (true) { delay(); index++ }` seklinde bir dongu, cihaz yavaslasinca
 * kayar ve kare suresi cihazdan cihaza degisirdi. `animateFloatAsState` ile
 * ilerleme SUREYE bagli: hangi cihazda olursa olsun klip ayni surede oynuyor,
 * yalnizca atlanan kare sayisi degisiyor.
 */
/** `internal`: [ComparisonDialog] (D2) aynı oynatma mantığını iki panelde kullanıyor. */
@Composable
internal fun ReplayCanvas(clip: RepClip, mirrorX: Boolean) {
    val frameCount = clip.frames.size
    // Gercek sure bilinmiyorsa (tek kare) sabit bir sureye dusuluyor.
    val playbackMillis = remember(clip) {
        val real = clip.durationSeconds
        if (real <= 0f) FALLBACK_MILLIS
        else (real * 1000f * SLOWDOWN).roundToInt().coerceAtLeast(FALLBACK_MILLIS)
    }

    // Dongu: 0 -> frameCount, sonra bastan. `key` degisince animasyon yeniden
    // basliyor; sayaci artirarak dongu kuruyoruz.
    var cycle by remember(clip) { mutableFloatStateOf(0f) }
    val progress by animateFloatAsState(
        targetValue = cycle,
        animationSpec = tween(durationMillis = playbackMillis, easing = LinearEasing),
        label = "replay",
    )

    LaunchedEffect(clip, progress) {
        // Hedefe ulasildi: bir tur daha. Kesirli karsilastirma yerine tam sayi
        // esitligi kullaniliyor cunku hedef degeri biz koyuyoruz.
        if (progress == cycle) cycle += 1f
    }

    val frame: State<PoseFrame> = remember(clip, progress) {
        derivedStateOf {
            if (frameCount == 0) return@derivedStateOf PoseFrame.EMPTY
            // Tur icindeki konum: 0.0..1.0
            val within = progress - progress.toInt()
            clip.frames[(within * frameCount).toInt().coerceIn(0, frameCount - 1)]
        }
    }

    val highlight: Set<LandmarkType> = remember(clip) {
        clip.errors.flatMap { it.focusLandmarks }.toSet()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(CANVAS_ASPECT)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black),
    ) {
        PoseOverlay(
            // Lambda olarak: okuma cizim asamasina erteleniyor ve composable
            // agaci her karede yeniden olusmuyor (bkz. PoseOverlay).
            frame = { frame.value },
            mirrorX = mirrorX,
            highlight = highlight,
            modifier = Modifier.fillMaxWidth().aspectRatio(CANVAS_ASPECT),
        )
    }

    // Ilerleme cubugu: kullanici tekrarin neresinde oldugunu gormeli, yoksa
    // donen bir animasyon ile takilmis bir animasyon ayirt edilemez.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(Color.White.copy(alpha = 0.15f)),
    ) {
        val within = (progress - progress.toInt()).coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .fillMaxWidth(within)
                .background(NabizColors.Accent)
                .padding(vertical = 2.dp),
        )
    }
}

private fun replayLabelFor(error: com.bitirmeprojesi.trainerasistant.core.pose.FormError): Int =
    formErrorLabel(error)

/** Hata rengi — [SetSummaryCard] ile ayni konvansiyon. */
private val ERROR_RED = Color(0xFFFF8A80)

/**
 * Oynatma yavaslatma carpani.
 *
 * 3x: 2 saniyelik bir sinav tekrari 6 saniyede oynuyor. Daha yavasi izlemeyi
 * sikici hale getiriyor, daha hizlisi dip noktasindaki sapmayi yine kacirtiyor.
 */
private const val SLOWDOWN = 3f

/** Sure olculemediginde kullanilan oynatma suresi. */
private const val FALLBACK_MILLIS = 1500

/** Dikey cekim orani — telefon yan yatirilmis olsa da kart dikey duruyor. */
private const val CANVAS_ASPECT = 3f / 4f
