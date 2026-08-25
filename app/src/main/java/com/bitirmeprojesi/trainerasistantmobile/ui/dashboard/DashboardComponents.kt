package com.bitirmeprojesi.trainerasistantmobile.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Sekme ekranlarinin paylastigi gorsel parcalar.
 *
 * TEK YERDE TOPLANMASININ SEBEBI: bes sekme ayni kart yaricapini, ayni baslik
 * boyutunu ve ayni satir yuksekligini kullaniyor. Her ekran kendi degerlerini
 * yazsaydi zamanla bes farkli "kart" ortaya cikardi ve hangisinin dogru oldugu
 * belirsizlesirdi.
 */

/** Sekme basligi — her sekmenin en ustunde ayni yerde duruyor. */
@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = NabizColors.OnDark,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.Black,
            fontSize = 28.sp,
        )
        subtitle?.let {
            Spacer(Modifier.height(4.dp))
            Text(
                text = it,
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontSize = 14.sp,
            )
        }
    }
}

/** Bolum basligi — kartlarin ustunde. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = NabizColors.Muted,
        fontFamily = NabizBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        letterSpacing = 1.5.sp,
        modifier = modifier,
    )
}

/** Standart kart kabugu. Tiklanabilirse [onClick] verilir. */
@Composable
fun InfoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CARD_RADIUS))
            .background(NabizColors.Card)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        content = content,
    )
}

/**
 * Tek sayilik kutu — istatistik izgarasinin hucresi.
 *
 * SAYI USTTE, ETIKET ALTTA: goz once buyuk olani okuyor. Etiket ustte olsaydi
 * kullanici her hucrede iki kez okuma yapardi.
 */
@Composable
fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(CARD_RADIUS))
            .background(NabizColors.NavBackground)
            .padding(vertical = 14.dp, horizontal = 16.dp),
    ) {
        Text(
            text = value,
            color = if (highlight) NabizColors.Accent else NabizColors.OnDark,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.Black,
            fontSize = 22.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = NabizColors.MutedMore,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 9.sp,
            letterSpacing = 1.sp,
        )
    }
}

/** Etiket-deger satiri. Ayarlar ekraninin temel yapi tasi. */
@Composable
fun ValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                color = NabizColors.OnDark,
                fontFamily = NabizBody,
                fontSize = 14.sp,
            )
            hint?.let {
                Text(
                    text = it,
                    color = NabizColors.Muted,
                    fontFamily = NabizBody,
                    fontSize = 11.sp,
                )
            }
        }
        Text(
            text = value,
            color = NabizColors.Muted,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
        )
    }
}

/** Ince ilerleme cubugu — hedef kartlarinda ve oran gostergelerinde. */
@Composable
fun ProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 10.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(NabizColors.OnDark.copy(alpha = 0.15f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .clip(CircleShape)
                .background(NabizColors.Accent),
        )
    }
}

/** Bos durum metni — sahte veri yerine ne gelecegini yaziyor. */
@Composable
fun EmptyNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = NabizColors.Muted,
        fontFamily = NabizBody,
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

/**
 * "bugün" / "dün" / "N gün önce".
 *
 * Tarih yazmak yerine gorelilestirmek bilincli: kullanici "12 Agustos"tan cok
 * "3 gun once"yi anliyor, cunku sorulan sey NE ZAMAN degil NE KADAR OLDU.
 */
@Composable
fun relativeDays(date: LocalDate): String {
    val days = ChronoUnit.DAYS.between(date, LocalDate.now()).toInt()
    return when {
        days <= 0 -> stringResource(R.string.relative_today)
        days == 1 -> stringResource(R.string.relative_yesterday)
        else -> stringResource(R.string.relative_days_ago, days)
    }
}

private val CARD_RADIUS = NabizDimens.CardRadius
