package com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.OnboardingColors

/**
 * Fotografli cinsiyet secim karti.
 *
 * Duz metinli [ChoiceCard] yerine gecti. Gerekce gorsel degil islevsel: bu akisin
 * ilk sorusu ve kullanicinin uygulamayla ilk temasi. Duz bir liste, sonraki
 * adimlardaki (yas tekerlegi, cetvel) zengin dille celisiyordu.
 *
 * YERLESIM — referans tasarimin yapisi:
 *   sol ust    : sembol + etiket
 *   sol alt    : radyo dugmesi
 *   sag        : fotograf, karta tasarak, sol kenari zemine karisarak
 *   secili ise : 2dp turuncu kenarlik
 *
 * FOTOGRAF NEDEN SAGA TASIYOR: kart ic bosluguna sigdirilsaydi kucuk bir vesikalik
 * gibi dururdu. Kenara tasip solda yumusak gecisle kaybolmasi, karti "fotografli
 * bir liste satiri" degil "kisiye ait bir alan" haline getiriyor.
 *
 * GECIS ICIN KARTIN KENDI RENGI KULLANILIYOR ([OnboardingColors.CardNeutral]):
 * seffaf bir gecis, altindaki fotografin kenarini keskin birakirdi.
 */
@Composable
fun GenderCard(
    label: String,
    symbol: String,
    photo: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(CARD_HEIGHT)
            .clip(RoundedCornerShape(CARD_RADIUS))
            .background(OnboardingColors.CardNeutral)
            .border(
                width = if (selected) 2.dp else 0.dp,
                color = if (selected) OnboardingColors.AgeSelection else Color.Transparent,
                shape = RoundedCornerShape(CARD_RADIUS),
            )
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(PHOTO_WIDTH),
        ) {
            Image(
                painter = painterResource(photo),
                // Etiket metni zaten "Kadin"/"Erkek" diyor; fotografi ekran
                // okuyucuya ikinci kez tarif etmek gurultu olurdu.
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxHeight().fillMaxWidth(),
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(FADE_WIDTH)
                    .background(
                        Brush.horizontalGradient(
                            listOf(OnboardingColors.CardNeutral, Color.Transparent),
                        )
                    ),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 20.dp, top = 18.dp),
        ) {
            Text(
                text = symbol,
                color = OnboardingColors.Primary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Normal,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                color = OnboardingColors.Primary,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = 19.sp,
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, bottom = 18.dp)
                .size(RADIO_SIZE)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    color = if (selected) OnboardingColors.Primary else OnboardingColors.Stroke,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(RADIO_DOT)
                        .clip(CircleShape)
                        .background(OnboardingColors.Primary),
                )
            }
        }
    }
}

private val CARD_HEIGHT = 132.dp
private val CARD_RADIUS = 20.dp

/**
 * Fotografin kapladigi genislik.
 *
 * Kartin yarisindan biraz fazlasi: yaridan azken kisi kirpilip yalnizca yuzun bir
 * parcasi kaliyordu, tam yariyken sol taraftaki metin fotografin uzerine geliyordu.
 */
private val PHOTO_WIDTH = 186.dp

/** Fotografin sol kenarindaki gecis. Daha darinda kenar cizgi gibi belli oluyor. */
private val FADE_WIDTH = 72.dp

private val RADIO_SIZE = 24.dp
private val RADIO_DOT = 12.dp

/**
 * "Belirtmek istemiyorum" satiri.
 *
 * KART DEGIL: fotografli iki kartla ayni bicimde gosterilseydi, cevaplamamak bir
 * cevapmis gibi esit agirlik kazanirdi. Referans tasarim da bunu ayri, daha sakin
 * bir satir olarak tutuyor.
 *
 * Yine de SECILEBILIR ve secildigi belli olur — cunku sunucuda `UNSPECIFIED`
 * gercek bir deger; "sordum, paylasmak istemedi" ile "henuz sormadim" ayri seyler.
 */
@Composable
fun SkipAnswerRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) OnboardingColors.CardNeutral else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(RADIO_SIZE)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    color = if (selected) OnboardingColors.Primary else OnboardingColors.Stroke,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(RADIO_DOT)
                        .clip(CircleShape)
                        .background(OnboardingColors.Primary),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            color = if (selected) OnboardingColors.Primary else OnboardingColors.Muted,
            fontFamily = MontserratAlternates,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 15.sp,
        )
    }
}
