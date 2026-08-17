package com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.OnboardingColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.OnboardingDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.OnboardingText
import kotlin.math.roundToInt

/** Cetvel cizgilerinin bulundugu serit yuksekligi. */
private val ScaleHeight = 70.dp

/**
 * Yatay cetvel secici — Figma node 3:1470 (Step1 kilo, Step2 boy).
 *
 * NEDEN `LazyRow` DEGIL, `Canvas` + SURUKLEME:
 * Ilk akla gelen cozum `LazyRow` + snap davranisi. Uc sorun cikariyor:
 *   1. Cizgiler icerik degil DEKORASYON — her biri icin bir composable
 *      olusturmak, 300 birimlik bir aralikta yuzlerce gereksiz dugum demek.
 *   2. Snap sonrasi "hangi degerdeyiz" sorusu kaydirma durumundan geri
 *      hesaplanir; suruklemeyle dogrudan degeri surmek daha az donusum.
 *   3. Cizgiler duzenli bir desen — tek `Canvas` cizimi hem daha hizli hem
 *      tasarima daha sadik.
 *
 * DEGER TAM SAYI: kilo icin 1 kg, boy icin 1 cm cozunurluk. Daha kesin bir sayi
 * (72.4 kg), olcunun kendisinden daha hassas gorunerek yaniltirdi — kullanici
 * zaten tahmini bir deger giriyor.
 */
@Composable
fun RulerPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    unitLabel: String,
    modifier: Modifier = Modifier,
) {
    val unitWidthPx = with(LocalDensity.current) {
        OnboardingDimens.RulerUnitWidth.toPx()
    }

    // Suruklemede biriken KESIRLI mesafe. Tam sayiya yuvarlanan degerle
    // arasindaki fark burada tutulmasaydi, bir birimden kucuk her hareket
    // yutulur ve yavas surukleme hic calismazdi.
    var dragRemainder by remember { mutableFloatStateOf(0f) }
    val currentValue by rememberUpdatedState(value)

    // Deger disaridan degisirse (birim degisimi, sunucudan yukleme) biriken
    // kesir anlamini yitirir.
    LaunchedEffect(value) { dragRemainder = 0f }

    Box(
        modifier = modifier
            .size(OnboardingDimens.CardWidth, OnboardingDimens.CardHeight)
            .clip(RoundedCornerShape(OnboardingDimens.CardRadius))
            .background(OnboardingColors.Card)
            .pointerInput(range, unitWidthPx) {
                detectHorizontalDragGestures(
                    onDragEnd = { dragRemainder = 0f },
                ) { change, dragAmount ->
                    change.consume()
                    // Saga suruklemek KUCUK degerlere gitmeli: serit kullanicinin
                    // parmagiyla birlikte kayiyor, gosterge sabit duruyor.
                    dragRemainder -= dragAmount

                    val steps = (dragRemainder / unitWidthPx).toInt()
                    if (steps != 0) {
                        dragRemainder -= steps * unitWidthPx
                        val next = (currentValue + steps)
                            .coerceIn(range.first, range.last)
                        if (next != currentValue) onValueChange(next)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value.toString(),
                color = OnboardingColors.Tick,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Medium,
                fontSize = OnboardingText.ValueSize,
            )
            Text(
                text = unitLabel,
                color = OnboardingColors.Tick,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Medium,
                fontSize = OnboardingText.ValueUnitSize,
                modifier = Modifier.padding(top = 2.dp),
            )

            Spacer(Modifier.height(18.dp))
            RulerScale(value = value, range = range)
        }
    }
}

/**
 * Cizgiler ve yan sayilar.
 *
 * Yalnizca GORUNEN aralik ciziliyor: gostergeden saga ve sola ekran yarisi
 * kadar. Tum aralik (20-350 kg) cizilseydi ekran disinda kalan yuzlerce cizgi
 * her karede bosuna hesaplanirdi.
 */
@Composable
private fun RulerScale(
    value: Int,
    range: IntRange,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(
        color = OnboardingColors.ScaleLabel,
        fontFamily = MontserratAlternates,
        fontWeight = FontWeight.Medium,
        fontSize = OnboardingText.ScaleLabelSize,
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(ScaleHeight),
    ) {
        val unitWidth = OnboardingDimens.RulerUnitWidth.toPx()
        val centerX = size.width / 2f
        val visibleUnits = (size.width / unitWidth / 2f).roundToInt() + 2

        for (offset in -visibleUnits..visibleUnits) {
            val tickValue = value + offset
            if (tickValue < range.first || tickValue > range.last) continue

            val x = centerX + offset * unitWidth
            val isCenter = offset == 0
            // Her 5'te bir orta boy cizgi, her 10'da bir sayi. Her cizgiye sayi
            // yazmak okunmaz bir duvar olurdu.
            val isMajor = tickValue % 5 == 0
            val hasLabel = tickValue % 10 == 0

            val tickHeight = when {
                isCenter -> OnboardingDimens.TickIndicatorHeight.toPx()
                isMajor -> OnboardingDimens.TickMajorHeight.toPx()
                else -> OnboardingDimens.TickMinorHeight.toPx()
            }

            drawLine(
                color = OnboardingColors.Tick,
                start = Offset(x, size.height - tickHeight),
                end = Offset(x, size.height),
                strokeWidth = when {
                    isCenter -> 4f
                    isMajor -> 2f
                    else -> 1f
                },
            )

            // Merkezdeki sayi yukarida zaten buyuk yaziyor; tekrarlamak
            // gostergeyi kalabaliklastirirdi.
            if (hasLabel && !isCenter) {
                val measured = measurer.measure(tickValue.toString(), labelStyle)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        x = x - measured.size.width / 2f,
                        y = size.height - tickHeight - measured.size.height - 6f,
                    ),
                )
            }
        }
    }
}
