package com.bitirmeprojesi.trainerasistantmobile.ui.success

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates

/**
 * Gunun programi tamamlandiginda gosterilen kutlama ekrani.
 *
 * ★ NE ZAMAN ACILIR ★
 * Yalnizca gunun BUTUN kalemleri tamamlandigi anda ve gunde en fazla bir kez.
 * Tetikleyici mantik `CameraPreview`'da: antrenman oncesi ve sonrasi plan durumu
 * karsilastiriliyor. Her antrenman sonunda acilsaydi bir kutlama degil bir
 * kesinti olurdu.
 *
 * ★ GERI TUSU ★
 * Bu ekran gezinme yiginda antrenman oturumunun YERINE geciyor (`popUpTo`), yani
 * geri tusu kamera ekranina donmuyor. Donseydi kullanici bitirdigi antrenmani
 * yeniden basliyormus gibi bir ekranla karsilasirdi.
 */
@Composable
fun SuccessScreen(
    totalReps: Int,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FigmaColors.Background),
    ) {
        // Konfeti EN ALTTA cizilyor ki kartin arkasinda kalsin.
        Confetti(Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            StackedCard(totalReps = totalReps)
            Spacer(Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(FigmaColors.Accent)
                    .clickable(onClick = onContinue)
                    .padding(vertical = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.success_continue),
                    color = FigmaColors.Background,
                    fontFamily = MontserratAlternates,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

/**
 * Ust uste binmis uc kart.
 *
 * Arkadaki iki kart TEK ISLEVI derinlik: referans tasarimda oyle ve tek bir
 * beyaz dikdortgen, bir "kart destesi" hissi vermiyordu. Yukaridan asagi
 * genisleyerek diziliyorlar, boylece en ondeki tam genislikte kaliyor.
 */
@Composable
private fun StackedCard(totalReps: Int) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        // En arkadaki, en dar ve en koyu.
        Box(
            modifier = Modifier
                .fillMaxWidth(0.80f)
                .height(CARD_HEIGHT)
                .clip(RoundedCornerShape(28.dp))
                .background(FigmaColors.Surface.copy(alpha = 0.55f)),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .padding(top = 14.dp)
                .height(CARD_HEIGHT)
                .clip(RoundedCornerShape(28.dp))
                .background(FigmaColors.Surface),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 30.dp)
                .height(CARD_HEIGHT)
                .clip(RoundedCornerShape(28.dp))
                .background(Color.White)
                .padding(horizontal = 26.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Flame()
            Spacer(Modifier.height(26.dp))
            Text(
                text = stringResource(R.string.success_title),
                color = FigmaColors.Background,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.success_subtitle, totalReps),
                color = FigmaColors.Background.copy(alpha = 0.62f),
                fontFamily = MontserratAlternates,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Alev simgesi.
 *
 * Referanstaki gorsel dosya indirilmedi; iki daire yayindan olusan sade bir alev
 * ciziliyor. Emoji de kullanilabilirdi ama emoji gorunumu cihazdan cihaza
 * degisiyor ve kutlama ekraninin ortasindaki tek gorsel ogenin cihaza gore
 * degismesi istenmez.
 */
@Composable
private fun Flame() {
    Canvas(Modifier.size(58.dp)) {
        val w = size.width
        val h = size.height

        // Dis alev — genis ve turuncu.
        drawArc(
            color = FLAME_OUTER,
            startAngle = 40f,
            sweepAngle = 280f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.30f),
            size = Size(w * 0.72f, h * 0.66f),
            style = Stroke(width = w * 0.11f, cap = StrokeCap.Round),
        )
        // Alevin ucu — iki cizgi tepede birlesiyor.
        drawLine(
            color = FLAME_OUTER,
            start = Offset(w * 0.20f, h * 0.52f),
            end = Offset(w * 0.52f, h * 0.06f),
            strokeWidth = w * 0.11f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = FLAME_OUTER,
            start = Offset(w * 0.52f, h * 0.06f),
            end = Offset(w * 0.80f, h * 0.50f),
            strokeWidth = w * 0.11f,
            cap = StrokeCap.Round,
        )
        // Ic alev — kucuk ve sicak sari.
        drawArc(
            color = FLAME_INNER,
            startAngle = 20f,
            sweepAngle = 320f,
            useCenter = false,
            topLeft = Offset(w * 0.34f, h * 0.55f),
            size = Size(w * 0.32f, h * 0.34f),
            style = Stroke(width = w * 0.09f, cap = StrokeCap.Round),
        )
    }
}

/**
 * Saçilmis renkli yaylar.
 *
 * ★ KONUMLAR SABIT, RASTGELE DEGIL ★
 * `Random` kullanilsaydi her recomposition'da (ornegin tema degisimi, dondurme)
 * konfeti yer degistirirdi ve ekran titrek gorunurdu. Liste elle dagitildi;
 * degerler ekran oranina gore, yani her cihazda ayni dagilim.
 */
@Composable
private fun Confetti(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        CONFETTI.forEach { piece ->
            val diameter = size.minDimension * piece.sizeFraction
            drawArc(
                color = piece.color,
                startAngle = piece.startAngle,
                sweepAngle = piece.sweepAngle,
                useCenter = false,
                topLeft = Offset(
                    x = size.width * piece.x - diameter / 2f,
                    y = size.height * piece.y - diameter / 2f,
                ),
                size = Size(diameter, diameter),
                style = Stroke(width = diameter * 0.22f, cap = StrokeCap.Round),
            )
        }
    }
}

private data class ConfettiPiece(
    val x: Float,
    val y: Float,
    val sizeFraction: Float,
    val startAngle: Float,
    val sweepAngle: Float,
    val color: Color,
)

private val CONFETTI_ORANGE = Color(0xFFE8833A)
private val CONFETTI_PURPLE = Color(0xFF7B5CD6)
private val CONFETTI_MAGENTA = Color(0xFFD63384)
private val CONFETTI_LILAC = Color(0xFFA78BFA)

private val FLAME_OUTER = Color(0xFFE8833A)
private val FLAME_INNER = Color(0xFFF5C93A)

/**
 * Yaylarin dagilimi.
 *
 * Kartin arkasinda kalan orta bant (`y` 0.30-0.62, `x` 0.20-0.80) BILINCLI
 * OLARAK BOS: oraya konulan yaylar kartin altinda kaybolur, yani bosa cizilirdi.
 */
private val CONFETTI = listOf(
    ConfettiPiece(0.16f, 0.20f, 0.10f, 200f, 110f, CONFETTI_ORANGE),
    ConfettiPiece(0.40f, 0.15f, 0.09f, 160f, 120f, CONFETTI_LILAC),
    ConfettiPiece(0.62f, 0.11f, 0.07f, 220f, 100f, CONFETTI_PURPLE),
    ConfettiPiece(0.85f, 0.16f, 0.10f, 190f, 120f, CONFETTI_LILAC),
    ConfettiPiece(0.70f, 0.22f, 0.08f, 250f, 110f, CONFETTI_MAGENTA),
    ConfettiPiece(0.09f, 0.33f, 0.08f, 140f, 120f, CONFETTI_ORANGE),
    ConfettiPiece(0.90f, 0.38f, 0.09f, 170f, 110f, CONFETTI_LILAC),
    ConfettiPiece(0.07f, 0.52f, 0.09f, 210f, 120f, CONFETTI_MAGENTA),
    ConfettiPiece(0.93f, 0.55f, 0.08f, 130f, 120f, CONFETTI_PURPLE),
    ConfettiPiece(0.13f, 0.63f, 0.09f, 240f, 110f, CONFETTI_ORANGE),
    ConfettiPiece(0.33f, 0.60f, 0.08f, 180f, 120f, CONFETTI_PURPLE),
    ConfettiPiece(0.88f, 0.66f, 0.10f, 200f, 110f, CONFETTI_MAGENTA),
    ConfettiPiece(0.24f, 0.72f, 0.07f, 150f, 120f, CONFETTI_LILAC),
    ConfettiPiece(0.66f, 0.74f, 0.09f, 230f, 110f, CONFETTI_ORANGE),
)

private val CARD_HEIGHT = 300.dp
