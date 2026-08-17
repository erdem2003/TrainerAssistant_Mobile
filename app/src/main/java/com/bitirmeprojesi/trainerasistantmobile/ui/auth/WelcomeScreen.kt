package com.bitirmeprojesi.trainerasistantmobile.ui.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AppLogo
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AuthBackground
import com.bitirmeprojesi.trainerasistantmobile.ui.components.PillButton
import com.bitirmeprojesi.trainerasistantmobile.ui.components.PillButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates

/**
 * Karsilama ekrani — Figma node 3:1275.
 *
 * TASARIMDAKI DIKEY KONUMLAR (390x844 cerceve):
 *   logo (64x65, merkezi y=421.5)  top 389
 *   baslik 33sp, iki satir         top 485
 *   Login butonu                   top 614
 *   Register butonu                top 688
 *   "Continue as a guest"          top 764
 *
 * Icerik ekranin ALT YARISINDA topluyor. Ust bosluk sabit 389dp yerine
 * `weight(1f)` ile veriliyor: kucuk ekranlarda sabit deger butonlari
 * ekran disina iterdi. Bu ekran kaydirilmadigi icin agirlik burada calisir —
 * kaydirmali diger kimlik ekranlarinda calismazdi.
 *
 * ★ "CONTINUE AS A GUEST" UYGULANMADI ★
 * Tasarimda var ama ADR 0009 anonim kullanimi KALDIRDI: yerel veritabani yok,
 * antrenman kaydi dogrudan PostgreSQL'e yaziliyor ve her istek kimlik
 * dogrulamasindan geciyor. Misafir girisi bu mimaride hicbir sey yapamaz —
 * basildiginda ya hicbir sey olmayan ya da hemen giris ekranina donen bir
 * dugme, kullaniciyi kandirmak olurdu. Tasarim ADR'den once cizildi.
 * Anonim mod geri istenirse once ADR 0009 degismeli.
 */
@Composable
fun WelcomeScreen(
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthBackground {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = FigmaDimens.ScreenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))

            AppLogo(size = 64.dp)

            Spacer(Modifier.height(31.dp))   // 485 - (389 + 65)
            WelcomeTitle()

            Spacer(Modifier.height(49.dp))   // 614 - 565
            PillButton(
                text = "Login",
                onClick = onLoginClick,
                style = PillButtonStyle.Secondary,
            )

            Spacer(Modifier.height(18.dp))   // 688 - (614 + 56)
            PillButton(
                text = "Register",
                onClick = onRegisterClick,
                style = PillButtonStyle.Primary,
            )

            // Tasarimda buton altinda 100dp kaliyor; onun 24dp'si misafir
            // linkinin yeriydi. Link uygulanmadigi icin bosluk kisaltildi,
            // yoksa ekranin dibi bos gorunurdu.
            Spacer(Modifier.height(72.dp))
        }
    }
}

/**
 * "Start your Fitness Journey" — 33sp, iki satir, ortalanmis.
 *
 * "Fitness" kelimesi #F6F3BA → #D6EBEB YATAY GRADYAN ile boyaniyor (tasarimda
 * `bg-clip-text`). Uc ayri `Text`'i yan yana koymak ayni sonucu vermezdi:
 * baslik iki satira boluniyor ve bolunmenin nerede olacagini metnin kendisi
 * belirliyor, satir sonunu elle sabitlemek dar ekranlarda tasmaya yol acardi.
 * `SpanStyle(brush = ...)` gradyani tek bir metin akisi icinde tutuyor.
 */
@Composable
private fun WelcomeTitle(modifier: Modifier = Modifier) {
    val accentGradient = Brush.horizontalGradient(
        colors = listOf(Color(0xFFF6F3BA), Color(0xFFD6EBEB)),
    )

    Text(
        text = buildAnnotatedString {
            append("Start your ")
            withStyle(SpanStyle(brush = accentGradient)) { append("Fitness") }
            append(" Journey")
        },
        color = FigmaColors.OnDark,
        fontFamily = MontserratAlternates,
        fontWeight = FontWeight.Bold,
        fontSize = 33.sp,
        lineHeight = 40.sp,          // 33 * 1.212
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}
