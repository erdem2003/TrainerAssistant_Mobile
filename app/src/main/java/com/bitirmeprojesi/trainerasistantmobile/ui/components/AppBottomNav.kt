package com.bitirmeprojesi.trainerasistantmobile.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizText

/**
 * Alt gezinme sekmeleri. Sira ekranda soldan saga.
 *
 * SIRALAMA KASITLI: gunluk kullanim sikligina gore azalan. Anasayfa her acilista,
 * antrenman her seansta, takvim/istatistik ara ara, ayarlar nadiren. Ayarlar en
 * sagda cunku en az dokunulan sekme parmagin en zor uzandigi yerde olmali.
 */
enum class AppTab { HOME, SCHEDULE, WORKOUTS, STATISTIC, SOCIAL, SETTINGS }

/**
 * Alt gezinme — Nabız redesign.
 *
 * Figma: node 75:2 (Antrenman ekranindaki navbar, "07 · Redesign — Nabız"),
 * dosya hOOxyUPp8G1g50ctNlftwB. Figma tasarimi yalnizca 4 sekme gosteriyor
 * (Ana sayfa/Istatistik/Antrenman/Ayarlar) — redesign turlarinda "Program"
 * (SCHEDULE) es gecildi. Gercek uygulamada 5 sekme oldugu icin SCHEDULE
 * SILINMEDI; takvim ikonu ayni cizgi diliyle (ince stroke, ayni kalinlik
 * orani) burada tasarlandi.
 *
 * RENK KURALI (Figma'dan okundu): etiket rengi secili sekmede lime
 * (`NabizColors.Accent`), pasifte %50 beyaz. Ikon dolgusu secilide lime @
 * %30 (`NabizColors.IconActive`), pasifte beyaz @ %15 (`NabizColors.IconInactive`).
 */
@Composable
fun AppBottomNav(
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
    /** ADR 0014, Faz S8 — SOCIAL sekmesinde okunmamış bildirim var mı. */
    socialHasUnread: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(NabizDimens.NavHeight)
            .background(NabizColors.NavBackground),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppTab.entries.forEach { tab ->
            NavItem(
                tab = tab,
                selected = tab == selected,
                onClick = { onSelect(tab) },
                showBadge = tab == AppTab.SOCIAL && socialHasUnread,
                modifier = Modifier.fillMaxHeight().weight(1f),
            )
        }
    }
}

@Composable
private fun NavItem(
    tab: AppTab,
    selected: Boolean,
    onClick: () -> Unit,
    showBadge: Boolean,
    modifier: Modifier = Modifier,
) {
    val labelColor = if (selected) NabizColors.Accent else NabizColors.MutedMore
    val iconColor = if (selected) NabizColors.IconActive else NabizColors.IconInactive

    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            Canvas(Modifier.size(NabizDimens.NavIconSize)) {
                when (tab) {
                    AppTab.HOME -> drawHome(iconColor)
                    AppTab.SCHEDULE -> drawCalendar(iconColor)
                    AppTab.WORKOUTS -> drawDumbbell(iconColor)
                    AppTab.STATISTIC -> drawBars(iconColor)
                    AppTab.SOCIAL -> drawPeople(iconColor)
                    AppTab.SETTINGS -> drawSliders(iconColor)
                }
            }
            if (showBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(NabizColors.Accent),
                )
            }
        }
        Text(
            text = tabLabel(tab),
            color = labelColor,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = NabizText.NavLabelSize,
        )
    }
}

private fun tabLabel(tab: AppTab): String = when (tab) {
    AppTab.HOME -> "Ana sayfa"
    AppTab.SCHEDULE -> "Program"
    AppTab.WORKOUTS -> "Antrenman"
    AppTab.STATISTIC -> "İstatistik"
    AppTab.SOCIAL -> "Sosyal"
    AppTab.SETTINGS -> "Ayarlar"
}

// --- ikonlar ---------------------------------------------------------------
// Hepsi kare bir kutuya cizilmis varsayiliyor; `size` orani korudugu icin
// olcek DrawScope'tan geliyor.

private fun DrawScope.drawHome(color: Color) {
    val w = size.width
    val h = size.height
    val stroke = w * 0.11f
    val roofTop = Offset(w * 0.5f, 0f)
    val roofLeft = Offset(w * 0.05f, h * 0.46f)
    val roofRight = Offset(w * 0.95f, h * 0.46f)
    val path = Path().apply {
        moveTo(roofLeft.x, h)
        lineTo(roofLeft.x, roofLeft.y)
        lineTo(roofTop.x, roofTop.y)
        lineTo(roofRight.x, roofRight.y)
        lineTo(roofRight.x, h)
    }
    drawPath(path, color, style = Stroke(width = stroke, join = androidx.compose.ui.graphics.StrokeJoin.Round, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    drawLine(color, Offset(roofLeft.x, h - stroke / 2f), Offset(roofRight.x, h - stroke / 2f), stroke)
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

/** Dambil — "Antrenmanlar" sekmesi. */
private fun DrawScope.drawDumbbell(color: Color) {
    val w = size.width
    val h = size.height
    val plateW = w * 0.20f
    val plateH = h * 0.62f
    val barH = h * 0.20f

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

/** İki kişi silueti — "Sosyal" sekmesi (ADR 0014). */
private fun DrawScope.drawPeople(color: Color) {
    val w = size.width
    val h = size.height
    val stroke = w * 0.11f

    // Arka figür: küçük, sağa kaymış — arkadaşlığı ima eden ikili siluet.
    drawCircle(color = color, radius = w * 0.14f, center = Offset(w * 0.68f, h * 0.28f))
    drawArc(
        color = color,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.46f, h * 0.44f),
        size = Size(w * 0.44f, h * 0.5f),
        style = Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
    )

    // Ön figür: büyük, sola — birincil.
    drawCircle(color = color, radius = w * 0.17f, center = Offset(w * 0.34f, h * 0.24f))
    drawArc(
        color = color,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.06f, h * 0.42f),
        size = Size(w * 0.56f, h * 0.58f),
        style = Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
    )
}

private fun DrawScope.drawSliders(color: Color) {
    val w = size.width
    val lineW = w * 0.085f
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
