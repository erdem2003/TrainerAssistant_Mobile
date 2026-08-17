package com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.Kurale
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.OnboardingColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.OnboardingText

/** Bir adimin kaydirma mesafesi. Tasarimda satirlar ~85dp araliklarla duruyor. */
private val StepHeight = 85.dp

/**
 * Dikey yas secici — Figma node 1:507.
 *
 * Bes satir gorunuyor: secili olan ortada, iki komsu ve iki uzak. Merkezden
 * uzaklastikca hem kuculuyorlar hem soluyorlar (95 → 55 → 43 sp), secili olan
 * turuncu bir kutunun icinde beyaz.
 *
 * NEDEN `LazyColumn` DEGIL:
 * `RulerPicker` ile ayni gerekce — satirlar icerik degil, secili degerin
 * etrafindaki sabit bir pencere. Her zaman TAM BES tane cizilecek ve hangi
 * degerlerin gorunecegi secili degerden dogrudan hesaplanabiliyor. Kaydirma
 * durumundan degeri geri hesaplamak (snap sonrasi indeks okuma) gereksiz bir
 * dolayim olurdu.
 *
 * ARALIGIN UCLARINDA satirlar CIZILMIYOR (bos birakiliyor), kirpilmiyor: 13
 * yasindaki kullanici ustunde 11-12 gormemeli, ama pencere de kaymamali.
 */
@Composable
fun AgeWheel(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    modifier: Modifier = Modifier,
) {
    val stepHeightPx = with(LocalDensity.current) { StepHeight.toPx() }

    // Suruklemede biriken kesirli mesafe — bir adimdan kucuk hareketler
    // yutulmasin diye tutuluyor (bkz. RulerPicker).
    var dragRemainder by remember { mutableFloatStateOf(0f) }
    val currentValue by rememberUpdatedState(value)

    LaunchedEffect(value) { dragRemainder = 0f }

    Column(
        modifier = modifier
            .width(167.dp)
            .pointerInput(range, stepHeightPx) {
                detectVerticalDragGestures(
                    onDragEnd = { dragRemainder = 0f },
                ) { change, dragAmount ->
                    change.consume()
                    // Asagi suruklemek KUCUK degerlere gitmeli: liste parmakla
                    // birlikte asagi kayiyor, ustteki sayilar merkeze geliyor.
                    dragRemainder -= dragAmount

                    val steps = (dragRemainder / stepHeightPx).toInt()
                    if (steps != 0) {
                        dragRemainder -= steps * stepHeightPx
                        val next = (currentValue + steps).coerceIn(range.first, range.last)
                        if (next != currentValue) onValueChange(next)
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (offset in -2..2) {
            val rowValue = value + offset
            val inRange = rowValue in range

            when (offset) {
                0 -> SelectedRow(text = rowValue.toString())
                -1, 1 -> WheelRow(
                    text = if (inRange) rowValue.toString() else "",
                    size = OnboardingText.WheelNearSize,
                    color = OnboardingColors.WheelNear,
                )

                else -> WheelRow(
                    text = if (inRange) rowValue.toString() else "",
                    size = OnboardingText.WheelFarSize,
                    color = OnboardingColors.WheelFar,
                )
            }
        }
    }
}

/** Secili deger: 137x111 turuncu kutu, r=20, uzerinde 95sp beyaz rakam. */
@Composable
private fun SelectedRow(text: String) {
    Box(
        modifier = Modifier.size(width = 137.dp, height = 140.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 137.dp, height = 111.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(OnboardingColors.AgeSelection),
        )
        Text(
            text = text,
            color = Color.White,
            fontFamily = Kurale,
            fontSize = OnboardingText.WheelCenterSize,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun WheelRow(text: String, size: TextUnit, color: Color) {
    Text(
        text = text,
        color = color,
        fontFamily = Kurale,
        fontSize = size,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}
