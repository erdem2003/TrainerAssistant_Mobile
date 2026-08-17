package com.bitirmeprojesi.trainerasistantmobile.ui.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AuthBackground
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates

/**
 * Kisisellestirme akisinin giris ekrani — Figma node 1:12 ("splash screen").
 *
 * BU BIR ACILIS EKRANI DEGIL: uygulama her acildiginda gorunmuyor. Yalnizca
 * profilini HENUZ DOLDURMAMIS kullaniciya, giristen hemen sonra gosteriliyor.
 * Profil doluysa akis hic baslamiyor ve dogrudan Feed aciliyor.
 *
 * TASARIMDAKI KONUMLAR (390x844 cerceve):
 *   baslik 33sp Bold      (40, 50)   289 genis
 *   aciklama 14sp Regular (40, 152)  289x44
 *   dekoratif ok          (29, 271)  96x120, -90 derece
 *   fotograf              (73, 190)  437x654
 *   bilgi karti           (77, 502)  165x204
 *   "Lets start" butonu   (18, 747)  354x69
 *
 * ZEMIN kimlik ekranlariyla AYNI: tasarimda ayni iki elips duruyor
 * (Ellipse 1 @ -98,-74 359x359 · Ellipse 2 @ -76,494 488x437), o yuzden
 * `AuthBackground` yeniden kullaniliyor.
 *
 * ★ TASARIMDAKI IKINCI FOTOGRAF KATMANI UYGULANMADI ★
 * `image-of-seductive-african-american-woman...` (node 1:23) BOS bir cerceve:
 * ic dolgusu yok, disa aktarimi 1x1 saydam piksel donuyor ve ham gorseli
 * birinci fotografin yari cozunurluklu kopyasi cikiyor. Hicbir sey cizmeyen
 * bir `Image` birakmanin anlami yoktu.
 */
@Composable
fun OnboardingSplashScreen(
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthBackground {
        Box(modifier = modifier.fillMaxSize()) {

            // --- Dekoratif daireler (node 1:25, 1:26, 1:27) ---
            // Tasarimda bulanik, dusuk kontrastli lekeler. SVG olarak indirmek
            // yerine ciziliyor: uc daire, uc dosya bagimliligina degmez.
            DecorCircle(size = 59.dp, x = 257.dp, y = 21.dp, alpha = 0.10f)
            DecorCircle(size = 37.dp, x = 88.dp, y = 76.dp, alpha = 0.08f)
            DecorCircle(size = 21.dp, x = 306.dp, y = 55.dp, alpha = 0.12f)

            // --- Metinler ---
            Column(
                modifier = Modifier
                    .offset(x = 40.dp, y = 50.dp)
                    .width(289.dp),
            ) {
                Text(
                    text = "Start your Fitness Journey",
                    color = FigmaColors.OnDark,
                    fontFamily = MontserratAlternates,
                    fontWeight = FontWeight.Bold,
                    fontSize = 33.sp,
                    lineHeight = 40.sp,          // 33 * 1.212
                )
                // Baslik iki satir (80dp), aciklama 152'de basliyor → 22dp.
                Spacer(Modifier.height(22.dp))
                Text(
                    // Satir sonu TASARIMDA ELLE konmus (`<br>`); metin kendi
                    // akisina birakilsaydi farkli yerden bolunurdu.
                    text = "Start your fitness journey\nwith our app's guidance and support.",
                    color = FigmaColors.OnDark,
                    fontFamily = MontserratAlternates,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,          // 14 * 1.573
                )
            }

            // --- Dekoratif ok (node 1:17) ---
            Image(
                painter = painterResource(R.drawable.splash_arrow),
                contentDescription = null,
                modifier = Modifier
                    .offset(x = 29.dp, y = 271.dp)
                    .size(width = 96.dp, height = 120.dp)
                    .rotate(-90f),
            )

            // --- Fotograf (node 1:16) ---
            // `Crop`: tasarimda `object-cover`. Kaynak 408x612 (oran 0.667),
            // hedef kutu 437x654 (oran 0.668) — pratikte kirpma olmuyor ama
            // olcuyu tasarimdan sapmadan korumak icin kutu birebir veriliyor.
            Image(
                painter = painterResource(R.drawable.splash_woman_front),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .offset(x = 73.dp, y = 190.dp)
                    .size(width = 437.dp, height = 654.dp),
            )

            // --- Yuzen bilgi karti (node 1:30) ---
            HydrationCard(modifier = Modifier.offset(x = 77.dp, y = 502.dp))

            // --- "Lets start" butonu (node 1:18) ---
            StartButton(
                onClick = onStart,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp),
            )
        }
    }
}

@Composable
private fun DecorCircle(
    size: androidx.compose.ui.unit.Dp,
    x: androidx.compose.ui.unit.Dp,
    y: androidx.compose.ui.unit.Dp,
    alpha: Float,
) {
    Box(
        modifier = Modifier
            .offset(x = x, y = y)
            .size(size)
            .clip(CircleShape)
            .background(FigmaColors.OnDark.copy(alpha = alpha)),
    )
}

/**
 * "Drink 150 ml" karti — Figma node 1:30.
 *
 * ICERIGI SABIT ve oyle kalmali: bu bir URUN OZELLIGI DEGIL, uygulamanin ne
 * yapabilecegini anlatan gorsel bir ornek. Gercek su takibi yok; dinamik veri
 * baglamak, olmayan bir ozelligi varmis gibi gostermek olurdu.
 *
 * Ic konumlar karta GORE (tasarimdaki mutlak degerden kart baslangici
 * cikarilarak): kart (77,502), ay ikonu (94,522) → (17,20), metinler
 * (173,533) → (96,31).
 */
@Composable
private fun HydrationCard(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(width = 165.dp, height = 204.dp)
            .clip(RoundedCornerShape(37.dp))
            .background(Color(0xFFE8E8E8)),
    ) {
        Box(
            modifier = Modifier
                .offset(x = 17.dp, y = 20.dp)
                .size(57.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.DarkMode,
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(24.dp),
            )
        }

        Column(modifier = Modifier.offset(x = 96.dp, y = 26.dp)) {
            Text(
                text = "Drink",
                color = Color.Black,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
            )
            Text(
                text = "150 ml",
                color = Color.Black,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        BarChart(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 17.dp, y = (-34).dp),
        )
    }
}

/**
 * Karttaki cubuk grafik — Figma node 1:40.
 *
 * Alti cubuk, hepsi ALTTAN HIZALI (tasarimda hepsinin alt kenari 672'de),
 * genislik 18, aralik 4, ust koseleri 3dp yuvarlatilmis. Yukseklikler
 * tasarimdan: 21, 46, 21, 67, 46, 82.
 *
 * Veri temsil ETMIYOR — kartin geri kalani gibi gorsel bir ornek.
 */
@Composable
private fun BarChart(modifier: Modifier = Modifier) {
    val heights = listOf(21.dp, 46.dp, 21.dp, 67.dp, 46.dp, 82.dp)

    Row(
        modifier = modifier.height(82.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        heights.forEach { barHeight ->
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                    .background(Color(0xFFD2D2D2)),
            )
        }
    }
}

/**
 * "Lets start" — Figma node 1:18, 354x69, r=34.5.
 *
 * ZEMIN SAYDAM SIYAH (rgba(0,0,0,0.43)), BEYAZ DEGIL. Tasarimda ustune bir de
 * bulaniklik (backdrop blur 6.95) var; Compose'da zemin bulanikligi API 31+
 * ve pahali bir efekt, o yuzden yalnizca saydamlik uygulaniyor. Butonun
 * arkasinda fotograf oldugu icin saydamlik tek basina da isini goruyor.
 */
@Composable
private fun StartButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(width = 354.dp, height = 69.dp)
            .clip(RoundedCornerShape(34.5.dp))
            .background(Color.Black.copy(alpha = 0.43f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // Soldaki beyaz daire + ok (node 1:28, 1:29).
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 11.dp)
                .size(52.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(16.dp),
            )
        }

        Text(
            text = "Lets start",
            color = FigmaColors.OnDark,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
        )

        // Sagdaki uc chevron (node 1:19, 1:20, 1:21) — sonuncusu en parlak.
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            listOf(0.35f, 0.6f, 1f).forEach { alpha ->
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    tint = FigmaColors.OnDark.copy(alpha = alpha),
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
