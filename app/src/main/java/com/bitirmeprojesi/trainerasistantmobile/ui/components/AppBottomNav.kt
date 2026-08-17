package com.bitirmeprojesi.trainerasistantmobile.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors

/**
 * Alt gezinme sekmeleri. Sira ekranda soldan saga.
 *
 * SIRALAMA KASITLI: gunluk kullanim sikligina gore azalan. Anasayfa her acilista,
 * antrenman her seansta, takvim/istatistik ara ara, ayarlar nadiren. Ayarlar en
 * sagda cunku en az dokunulan sekme parmagin en zor uzandigi yerde olmali.
 */
enum class AppTab { HOME, SCHEDULE, WORKOUTS, STATISTIC, SETTINGS }

/**
 * Alt gezinme — bes yuvarlak sekme.
 *
 * SECILI SEKME BEYAZ DOLGU: referans tasarimin ayirt edici hareketi bu. Renk
 * vurgusu ([FigmaColors.Accent]) yerine beyaz kullaniliyor cunku sari vurgu bu
 * uygulamada EYLEM anlami tasiyor ("Basla" dugmesi, hedef cubugu); ayni rengi
 * "buradasin" bilgisine de vermek, ikisini birbirine karistirirdi.
 *
 * IKONLAR CANVAS ILE CIZILIYOR:
 * `material-icons-extended` bagimliligi projede yok ve cekirdek ikon setinde
 * grafik/dambil ikonu bulunmuyor. Besin ucunu cekirdekten, ikisini elle cizmek
 * karisik bir cizgi dili uretirdi; besi de burada, ayni kalinlik oraniyla.
 *
 * OLCU HESABI: bes sekme 4dp arayla en dar telefonda (360dp) sigmali —
 * 360 - 2*12 (kenar) - 4*4 (ara) = 320, slot basina 64dp. 54dp'lik daire bu
 * slota rahat oturuyor. Dort sekmedeki 62dp burada tasardi.
 */
@Composable
fun AppBottomNav(
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppTab.entries.forEach { tab ->
            NavCircle(
                tab = tab,
                selected = tab == selected,
                onClick = { onSelect(tab) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun NavCircle(
    tab: AppTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(CIRCLE_SIZE)
                .clip(CircleShape)
                .background(if (selected) Color.White else FigmaColors.Surface)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            val tint = if (selected) FigmaColors.Background else FigmaColors.Muted
            Canvas(Modifier.size(ICON_SIZE)) {
                when (tab) {
                    AppTab.HOME -> drawGrid(tint)
                    AppTab.SCHEDULE -> drawCalendar(tint)
                    AppTab.WORKOUTS -> drawDumbbell(tint)
                    AppTab.STATISTIC -> drawBars(tint)
                    AppTab.SETTINGS -> drawSliders(tint)
                }
            }
        }
    }
}

// --- ikonlar ---------------------------------------------------------------
// Hepsi kare bir kutuya cizilmis varsayiliyor; `size` orani korudugu icin
// olcek DrawScope'tan geliyor.

private fun DrawScope.drawGrid(color: Color) {
    val gap = size.width * 0.14f
    val box = (size.width - gap) / 2f
    listOf(0f to 0f, (box + gap) to 0f, 0f to (box + gap), (box + gap) to (box + gap))
        .forEach { (x, y) ->
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(box, box),
                cornerRadius = CornerRadius(box * 0.28f),
            )
        }
}

private fun DrawScope.drawCalendar(color: Color) {
    val w = size.width
    drawRoundRect(
        color = color,
        topLeft = Offset(0f, w * 0.14f),
        size = Size(w, w * 0.86f),
        cornerRadius = CornerRadius(w * 0.16f),
        style = Stroke(width = w * 0.09f),
    )
    // Ust cita — takvimi kutudan ayiran detay.
    drawLine(
        color = color,
        start = Offset(0f, w * 0.40f),
        end = Offset(w, w * 0.40f),
        strokeWidth = w * 0.09f,
    )
    // Halkalar
    listOf(0.28f, 0.72f).forEach { fx ->
        drawLine(
            color = color,
            start = Offset(w * fx, 0f),
            end = Offset(w * fx, w * 0.22f),
            strokeWidth = w * 0.09f,
        )
    }
}

/**
 * Dambil — "Antrenmanlar" sekmesi.
 *
 * Kosan adam / alev gibi bir ikon da olurdu; dambil secildi cunku digerlerinin
 * hepsi GEOMETRIK (kare, cizgi, cubuk) ve figuratif bir ikon aralarinda yabanci
 * durur. Iki ucluk + orta mil ayni cizgi kalinligiyla ciziliyor.
 */
private fun DrawScope.drawDumbbell(color: Color) {
    val w = size.width
    val h = size.height
    val plateW = w * 0.20f
    val plateH = h * 0.62f
    val barH = h * 0.20f

    // Orta mil — once, ki uclukler ustune binsin.
    drawRoundRect(
        color = color,
        topLeft = Offset(plateW * 0.6f, (h - barH) / 2f),
        size = Size(w - plateW * 1.2f, barH),
        cornerRadius = CornerRadius(barH / 2f),
    )
    listOf(0f, w - plateW).forEach { x ->
        drawRoundRect(
            color = color,
            topLeft = Offset(x, (h - plateH) / 2f),
            size = Size(plateW, plateH),
            cornerRadius = CornerRadius(plateW * 0.42f),
        )
    }
}

private fun DrawScope.drawBars(color: Color) {
    val w = size.width
    val barW = w * 0.18f
    // Yukseklikler kasitli olarak esit degil: esit olsalardi ikon "esittir"
    // isaretine benzerdi, grafik oldugu okunmazdi.
    listOf(0.45f, 0.75f, 1.0f).forEachIndexed { i, h ->
        val x = i * (barW + w * 0.14f)
        drawRoundRect(
            color = color,
            topLeft = Offset(x, size.height * (1f - h)),
            size = Size(barW, size.height * h),
            cornerRadius = CornerRadius(barW * 0.4f),
        )
    }
}

private fun DrawScope.drawSliders(color: Color) {
    val w = size.width
    val lineW = w * 0.085f
    // Uc kaydiraci, tutamaklari farkli yerlerde: hizali olsalardi "menu"
    // ikonuyla karisirdi.
    listOf(0.18f to 0.68f, 0.5f to 0.34f, 0.82f to 0.56f).forEach { (y, knobX) ->
        drawLine(
            color = color,
            start = Offset(0f, size.height * y),
            end = Offset(w, size.height * y),
            strokeWidth = lineW,
        )
        drawCircle(
            color = color,
            radius = w * 0.15f,
            center = Offset(w * knobX, size.height * y),
        )
    }
}

private val CIRCLE_SIZE = 54.dp
private val ICON_SIZE = 20.dp
