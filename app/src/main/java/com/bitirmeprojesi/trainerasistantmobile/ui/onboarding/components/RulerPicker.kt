package com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay

/** Cetvel serit yuksekligi — Figma "Tick" node'lari, tabana hizali. */
private val ScaleHeight = 22.dp

/** Ardisik cizgi araligi — Figma'dan olculdu: 345px / 27 aralik = 12.78dp. */
private val TickUnitWidth = 12.78.dp

/**
 * Yatay cetvel secici — Figma node 74:31-74:60 (Kilo/Boy/Yas ekranlarinin
 * ucunde de AYNI bicim: buyuk rakam + zemine dogrudan oturan ince cizgi
 * serit, kart yok).
 *
 * NEDEN `LazyRow` DEGIL, `Canvas` + SURUKLEME: onceki (terk edilmis) tasarimla
 * ayni gerekce — cizgiler icerik degil dekorasyon, tek Canvas cizimi hem daha
 * hizli hem tasarima daha sadik.
 *
 * DEGER TAM SAYI: kilo icin 1 kg, boy icin 1 cm, yas icin 1 yil cozunurluk.
 */
@Composable
fun RulerPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    unitLabel: String,
    modifier: Modifier = Modifier,
) {
    val unitWidthPx = with(LocalDensity.current) { TickUnitWidth.toPx() }

    // Suruklemede biriken KESIRLI mesafe — bkz. onceki tasarimin ayni notu.
    var dragRemainder by remember { mutableFloatStateOf(0f) }
    val currentValue by rememberUpdatedState(value)

    LaunchedEffect(value) { dragRemainder = 0f }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(range, unitWidthPx) {
                detectHorizontalDragGestures(
                    onDragEnd = { dragRemainder = 0f },
                ) { change, dragAmount ->
                    change.consume()
                    dragRemainder -= dragAmount
                    val steps = (dragRemainder / unitWidthPx).toInt()
                    if (steps != 0) {
                        dragRemainder -= steps * unitWidthPx
                        val next = (currentValue + steps).coerceIn(range.first, range.last)
                        if (next != currentValue) onValueChange(next)
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value.toString(),
            color = NabizColors.OnDark,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.Black,
            fontSize = 64.sp,
            textAlign = TextAlign.Center,
        )
        Text(
            text = unitLabel,
            color = NabizColors.MutedMore,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(28.dp))
        RulerScale(value = value, range = range, modifier = Modifier.padding(horizontal = 24.dp))
    }
}

/**
 * Cizgiler — Figma "Tick" node'lari. Her 4'te bir uzun cizgi (22dp), digerleri
 * kisa (12dp); merkez (gecerli deger) lime renkli, 3dp kalin, 12dp uzunlukta —
 * uzunluk DEGIL renk/kalinlik merkezi isaretliyor. Sayi etiketi YOK.
 *
 * Yalnizca GORUNEN aralik ciziliyor — onceki tasarimin ayni gerekcesi.
 */
@Composable
private fun RulerScale(
    value: Int,
    range: IntRange,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(ScaleHeight),
    ) {
        val unitWidth = TickUnitWidth.toPx()
        val centerX = size.width / 2f
        val visibleUnits = (size.width / unitWidth / 2f).toInt() + 2

        for (offset in -visibleUnits..visibleUnits) {
            val tickValue = value + offset
            if (tickValue < range.first || tickValue > range.last) continue

            val x = centerX + offset * unitWidth
            val isCenter = offset == 0
            val isMajor = tickValue % 4 == 0

            val tickHeight = if (isCenter) 12.dp.toPx() else if (isMajor) 22.dp.toPx() else 12.dp.toPx()

            drawLine(
                color = if (isCenter) NabizColors.Accent else NabizColors.OnDark.copy(alpha = 0.25f),
                start = Offset(x, size.height - tickHeight),
                end = Offset(x, size.height),
                strokeWidth = if (isCenter) 3.dp.toPx() else 1.5.dp.toPx(),
            )
        }
    }
}
