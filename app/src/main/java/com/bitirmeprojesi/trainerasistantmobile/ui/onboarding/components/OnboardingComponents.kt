package com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.OnboardingColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.OnboardingDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.OnboardingText

/**
 * Onboarding ekranlarinin ortak parcalari — Figma Step1-3.
 *
 * Uc ekran da ayni iskeleti paylasiyor: ustte ilerleme cubugu, ortada 24sp
 * baslik, altta geri + "Next". Tekrar yazmak yerine burada toplandi.
 */

/**
 * Ustteki ilerleme gostergesi.
 *
 * Tasarimda UC segment var; akista DORT adim oldugu icin sayi parametre.
 * (Dorduncu adim, Figma'da karsiligi olmayan yas/cinsiyet adimi — tasarim
 * cizildiginde bu alanlar istenmemisti.)
 */
@Composable
fun StepProgress(
    currentStep: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(OnboardingDimens.ProgressGap),
    ) {
        repeat(totalSteps) { index ->
            Box(
                modifier = Modifier
                    .width(OnboardingDimens.ProgressSegmentWidth)
                    .height(OnboardingDimens.ProgressSegmentHeight)
                    .clip(RoundedCornerShape(51.dp))
                    .background(
                        // Tamamlananlar da koyu kaliyor: yalnizca "su an
                        // buradasin" degil, "buraya kadar geldin" de gorunsun.
                        if (index <= currentStep) {
                            OnboardingColors.Primary
                        } else {
                            OnboardingColors.ProgressInactive
                        }
                    ),
            )
        }
    }
}

/** 24sp Montserrat Alternates SemiBold, ortalanmis, satir yuksekligi 1.212. */
@Composable
fun OnboardingTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = OnboardingColors.Primary,
        fontFamily = MontserratAlternates,
        fontWeight = FontWeight.SemiBold,
        fontSize = OnboardingText.TitleSize,
        lineHeight = OnboardingText.TitleLineHeight,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}

/** Baslik altindaki aciklama — Step3'te var (node 3:1599). */
@Composable
fun OnboardingSubtitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = OnboardingColors.Muted,
        fontFamily = MontserratAlternates,
        fontWeight = FontWeight.Medium,
        fontSize = OnboardingText.BodySize,
        lineHeight = 20.sp,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * Iki secenekli pill secici — Figma node 3:1465 (kg/lb, cm/inches).
 *
 * Secili kutu ANIMASYONLA kayiyor. Tasarim statik bir kare ama iki durum
 * arasinda ani sicrama, hangi secenegin secildigini bir an icin belirsiz
 * birakir; kayma hareketin yonunu gosteriyor.
 *
 * Cinsiyet adiminda da AYNI bilesen kullaniliyor (o ekranin tasarimi yok);
 * boylece Figma'da olmayan ekran, olanlarin diliyle konusuyor.
 */
@Composable
fun <T> SegmentedToggle(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    // Dis kutunun ic genisligi 2dp kenarlik payi dusulerek boluntuluyor.
    val thumbWidth = (OnboardingDimens.ToggleWidth - 8.dp) / options.size
    val thumbOffset by animateDpAsState(
        targetValue = 4.dp + thumbWidth * selectedIndex,
        label = "toggle-thumb",
    )

    Box(
        modifier = modifier
            .width(OnboardingDimens.ToggleWidth)
            .height(OnboardingDimens.ToggleHeight)
            .clip(RoundedCornerShape(OnboardingDimens.ToggleRadius))
            .border(
                1.dp,
                OnboardingColors.Stroke,
                RoundedCornerShape(OnboardingDimens.ToggleRadius),
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(thumbWidth)
                .height(OnboardingDimens.ToggleThumbHeight)
                .clip(RoundedCornerShape(OnboardingDimens.ToggleRadius))
                .background(OnboardingColors.Primary),
        )

        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { index, option ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable { onSelect(option) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(option),
                        color = if (index == selectedIndex) {
                            OnboardingColors.OnPrimary
                        } else {
                            OnboardingColors.Stroke
                        },
                        fontFamily = MontserratAlternates,
                        fontWeight = FontWeight.Medium,
                        fontSize = OnboardingText.ToggleSize,
                    )
                }
            }
        }
    }
}

/**
 * Alt kisim: geri butonu + "Next".
 *
 * Geri butonu ILK ADIMDA GORUNMEZ ama yeri korunur (`Spacer`): aksi hâlde
 * "Next" butonu ilk adimda saga kayar, ikinci adimda yerine oturur ve gecis
 * sicrama gibi gorunur.
 */
@Composable
fun OnboardingActions(
    onNext: () -> Unit,
    onBack: (() -> Unit)?,
    nextLabel: String,
    modifier: Modifier = Modifier,
    nextEnabled: Boolean = true,
    loading: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(OnboardingDimens.BackButtonSize)
                    .clip(RoundedCornerShape(OnboardingDimens.NextButtonRadius))
                    .border(
                        1.dp,
                        OnboardingColors.Stroke,
                        RoundedCornerShape(OnboardingDimens.NextButtonRadius),
                    )
                    .clickable(enabled = !loading, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBackIos,
                    contentDescription = "Geri",
                    tint = OnboardingColors.Primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            Spacer(Modifier.size(OnboardingDimens.BackButtonSize))
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(OnboardingDimens.ButtonHeight)
                .clip(RoundedCornerShape(OnboardingDimens.NextButtonRadius))
                .background(
                    if (nextEnabled) {
                        OnboardingColors.Primary
                    } else {
                        OnboardingColors.Primary.copy(alpha = 0.4f)
                    }
                )
                .clickable(enabled = nextEnabled && !loading, onClick = onNext),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    color = OnboardingColors.OnPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(26.dp),
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = nextLabel,
                        color = OnboardingColors.OnPrimary,
                        fontFamily = MontserratAlternates,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = OnboardingText.ButtonSize,
                    )
                    Spacer(Modifier.width(10.dp))
                    // Tasarimdaki uc soluklasan ok (node 3:1510).
                    repeat(3) { index ->
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = null,
                            tint = OnboardingColors.OnPrimary.copy(
                                alpha = 1f - index * 0.3f,
                            ),
                            modifier = Modifier.size(11.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Hata satiri — tasarimda cizilmemis ama backend kritik yolda (ADR 0009). */
@Composable
fun OnboardingError(message: String?, modifier: Modifier = Modifier) {
    if (message == null) return
    Text(
        text = message,
        color = OnboardingColors.Error,
        fontFamily = MontserratAlternates,
        fontWeight = FontWeight.Medium,
        fontSize = OnboardingText.BodySize,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}

/** Ekran iskeleti: zemin + ilerleme + icerik + alt butonlar. */
@Composable
fun OnboardingScaffold(
    currentStep: Int,
    totalSteps: Int,
    onNext: () -> Unit,
    onBack: (() -> Unit)?,
    nextLabel: String,
    modifier: Modifier = Modifier,
    nextEnabled: Boolean = true,
    loading: Boolean = false,
    error: String? = null,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(OnboardingColors.Background)
            .padding(horizontal = 19.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(83.dp))
        StepProgress(currentStep = currentStep, totalSteps = totalSteps)

        Spacer(Modifier.height(30.dp))
        content()

        Spacer(Modifier.weight(1f))
        OnboardingError(error, Modifier.padding(bottom = 12.dp))
        OnboardingActions(
            onNext = onNext,
            onBack = onBack,
            nextLabel = nextLabel,
            nextEnabled = nextEnabled,
            loading = loading,
        )
        Spacer(Modifier.height(50.dp))
    }
}
