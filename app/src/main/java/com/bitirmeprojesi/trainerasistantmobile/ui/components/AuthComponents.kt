package com.bitirmeprojesi.trainerasistantmobile.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaText
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.Urbanist

/**
 * Figma'daki dort kimlik ekraninin ortak parcalari.
 *
 * Dordu de ayni iskeleti paylasiyor: koyu zemin + iki dekoratif isik lekesi,
 * sol ustte geri butonu, 30sp baslik, yuvarlak alanlar, beyaz pill buton,
 * altta vurgulu link. Tekrar yazmak yerine burada toplandi — bir olcu degisince
 * dort ekranda birden degissin diye.
 */

/**
 * Ekran zemini: koyu mor + iki radyal isik lekesi.
 *
 * NEDEN SVG DEGIL, COMPOSE GRADIENT:
 * Tasarimda bunlar iki buyuk elips (`Ellipse 1`, `Ellipse 2`) ve ikisi de duz
 * bir sekil degil, YUMUSAK GECISLI bir isik lekesi. Vektor olarak gomulmesi
 * gereken bir ikonografi degil; radyal gradient ayni gorunumu daha az dosyayla
 * ve olceklenebilir sekilde veriyor.
 *
 * Konumlar tasarimdan: ust leke sol-ust disina tasan 359dp'lik daire
 * (left -98, top -74), alt leke 488x437 (left -76, top 494).
 */
@Composable
fun AuthBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FigmaColors.Background),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Ust-sol leke
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x4D6C5B8A), Color(0x00262135)),
                    center = Offset(x = size.width * 0.13f, y = size.height * 0.06f),
                    radius = size.minDimension * 0.72f,
                ),
                radius = size.minDimension * 0.72f,
                center = Offset(x = size.width * 0.13f, y = size.height * 0.06f),
            )
            // Alt leke
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x40584a75), Color(0x00262135)),
                    center = Offset(x = size.width * 0.42f, y = size.height * 0.84f),
                    radius = size.minDimension * 0.85f,
                ),
                radius = size.minDimension * 0.85f,
                center = Offset(x = size.width * 0.42f, y = size.height * 0.84f),
            )
        }
        content()
    }
}

/** 44x44, r=13, 1dp #D9D9D9 kenarlik — tasarimdan birebir. */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(FigmaDimens.BackButtonSize)
            .clip(RoundedCornerShape(FigmaDimens.BackButtonRadius))
            .border(1.dp, FigmaColors.Stroke, RoundedCornerShape(FigmaDimens.BackButtonRadius))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBackIos,
            contentDescription = "Geri",
            tint = FigmaColors.OnDark,
            modifier = Modifier.size(14.dp),
        )
    }
}

/**
 * Daire icinde fitness ikonu — Figma node 3:1338 (Login/Register) ve 3:1285
 * (Welcome).
 *
 * PNG dogrudan tasarimdan indirildi (`icons8-fitness-100 1`), yeniden cizilmedi.
 *
 * IKI FARKLI BOYUTTA KULLANILIYOR: kimlik ekranlarinda 47dp, Welcome'da 64dp.
 * Ic ikon disariyla ORANTILI olcekleniyor (tasarimda 24.4/46.7 ≈ 0.52); iki
 * boyutu ayri ayri yazmak, birini degistirince digerini unutmak demekti.
 */
@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    size: Dp = FigmaDimens.LogoSize,
) {
    Box(
        modifier = modifier
            .size(size)
            .border(1.dp, FigmaColors.OnDark, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.logo_fitness),
            contentDescription = null,
            modifier = Modifier.size(size * 0.52f),
        )
    }
}

/** 30sp Montserrat Alternates Bold, satir yuksekligi 1.3, harf araligi -0.3. */
@Composable
fun AuthTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = FigmaColors.OnDark,
        fontFamily = MontserratAlternates,
        fontWeight = FontWeight.Bold,
        fontSize = FigmaText.TitleSize,
        lineHeight = FigmaText.TitleLineHeight,
        letterSpacing = FigmaText.TitleTracking,
        modifier = modifier,
    )
}

/**
 * Baslik altindaki aciklama metni — 13sp Montserrat Alternates,
 * rgba(255,255,255,0.64), satir yuksekligi 1.5.
 * (OTP ve parola sifirlama ekranlarinda var, giris/kayitta yok.)
 */
@Composable
fun AuthBodyText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = FigmaColors.Muted,
        fontFamily = MontserratAlternates,
        fontWeight = FontWeight.Normal,
        fontSize = FigmaText.BodySize,
        lineHeight = FigmaText.BodyLineHeight,
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * Yuvarlak input — h=56, r=27.5, dolgu #494358.
 *
 * `BasicTextField` kullaniliyor, Material `TextField` degil: Material'in kendi
 * dolgu, alt cizgi ve etiket davranisi tasarima uymuyor ve hepsini bastirmak,
 * sifirdan cizmekten daha cok kod olurdu.
 */
@Composable
fun FigmaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    enabled: Boolean = true,
) {
    var revealed by remember { mutableStateOf(false) }
    val hideText = isPassword && !revealed

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(FigmaDimens.FieldHeight)
            .clip(RoundedCornerShape(FigmaDimens.FieldRadius))
            .background(FigmaColors.Surface),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(
                color = FigmaColors.OnDark,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Medium,
                fontSize = FigmaText.PlaceholderSize,
            ),
            cursorBrush = SolidColor(FigmaColors.OnDark),
            visualTransformation = if (hideText) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = if (isPassword) 46.dp else 18.dp),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = FigmaColors.Placeholder,
                        fontFamily = MontserratAlternates,
                        fontWeight = FontWeight.Medium,
                        fontSize = FigmaText.PlaceholderSize,
                    )
                }
                inner()
            },
        )

        if (isPassword) {
            Icon(
                imageVector = if (revealed) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                contentDescription = if (revealed) "Parolayı gizle" else "Parolayı göster",
                tint = FigmaColors.Placeholder,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 18.dp)
                    .size(22.dp)
                    .clickable { revealed = !revealed },
            )
        }
    }
}

/**
 * Buton bicimleri — ikisi de tasarimda VAR, ucuncusu uydurulmadi.
 *
 * [Primary]  beyaz zemin, #1E232C kenarlik ve metin. Login/Register/Verify/
 *            Send Code/Reset Password butonlari ve Welcome'daki "Register".
 * [Secondary] #494358 zemin, kenarliksiz, beyaz metin. Yalnizca Welcome
 *            ekranindaki "Login" butonu (node 3:1282).
 */
enum class PillButtonStyle { Primary, Secondary }

/** Pill buton — h=56, r=27.5, metin 15sp Montserrat Alternates SemiBold. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    style: PillButtonStyle = PillButtonStyle.Primary,
) {
    val primary = style == PillButtonStyle.Primary
    val containerColor = when {
        !primary -> FigmaColors.Surface
        enabled -> FigmaColors.OnDark
        else -> FigmaColors.OnDark.copy(alpha = 0.55f)
    }
    val contentColor = if (primary) FigmaColors.Dark else FigmaColors.OnDark

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(FigmaDimens.FieldHeight)
            .clip(RoundedCornerShape(FigmaDimens.FieldRadius))
            .background(containerColor)
            // Ikincil butonda tasarimda kenarlik YOK; saydam bir kenarlik
            // cizmek yerine modifier hic eklenmiyor.
            .then(
                if (primary) {
                    Modifier.border(
                        1.dp,
                        FigmaColors.Dark,
                        RoundedCornerShape(FigmaDimens.FieldRadius),
                    )
                } else {
                    Modifier
                }
            )
            .clickable(enabled = enabled && !loading, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = contentColor,
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp),
            )
        } else {
            Text(
                text = text,
                color = contentColor,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = FigmaText.ButtonSize,
            )
        }
    }
}

/**
 * Alt metin: duz kisim beyaz, vurgulu kisim #F5F3BC ve tiklanabilir.
 * ("Don't have an account? Register Now" / "Didn't received code? Resend")
 */
@Composable
fun FooterLink(
    prefix: String,
    action: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = prefix,
            color = FigmaColors.OnDark,
            fontFamily = Urbanist,
            fontWeight = FontWeight.Medium,
            fontSize = FigmaText.FooterSize,
        )
        Text(
            text = action,
            color = FigmaColors.Accent,
            fontFamily = Urbanist,
            fontWeight = FontWeight.Bold,
            fontSize = FigmaText.FooterSize,
            modifier = Modifier.clickable(onClick = onClick),
        )
    }
}

/**
 * Hata satiri.
 *
 * Tasarimda hata durumu CIZILMEMIS — ama backend kritik yolda (ADR 0009) ve
 * her cagri basarisiz olabilir. Kullaniciya ne oldugunu soylememek, ekranin
 * sessizce tepkisiz kalmasi demek olurdu. Tasarimin diline uyacak sekilde
 * sade tutuldu.
 */
@Composable
fun ErrorText(message: String?, modifier: Modifier = Modifier) {
    if (message == null) return
    Text(
        text = message,
        color = FigmaColors.Error,
        fontFamily = Urbanist,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        textAlign = TextAlign.Start,
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * Kod giris satiri — Figma node 3:1407.
 *
 * ★ TASARIMDAN BILINCLI SAPMA ★
 * Tasarimda DORT kutu var (70dp genislik, 17dp aralik). Sunucu ALTI haneli kod
 * uretiyor (`secrets.randbelow`, auth-service `codes.py`). Dort haneye dusurmek
 * olasilik uzayini 10.000'e indirirdi; alti hane guvenlik tarafinda kaliyor ve
 * degisen yalnizca kutu genisligi oluyor.
 *
 * Satir genisligi tasarimdakiyle AYNI (331dp): 6*46 + 5*10 = 326. Yukseklik,
 * yaricap, dolgu ve kenarlik rengi birebir korundu.
 *
 * TEK GIZLI ALAN, ALTI GORSEL KUTU:
 * Kutu basina ayri `TextField` koymak, odagin elle tasinmasini, geri silmede
 * onceki kutuya donmeyi ve yapistirmanin bolunmesini elle yazmayi gerektirir —
 * hepsi hataya acik. Bunun yerine tek bir seffaf `BasicTextField` satirin
 * uzerini kapliyor; kutular yalnizca o alanin degerini gosteriyor. Yapistirma,
 * silme ve klavye davranisi bedava geliyor.
 */
@Composable
fun OtpRow(
    code: String,
    onCodeChange: (String) -> Unit,
    length: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val focusRequester = remember { FocusRequester() }
    var hasFocus by remember { mutableStateOf(false) }

    // Ekran acilir acilmaz klavye gelsin: kullanicinin ilk isi zaten kodu girmek.
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(FigmaDimens.OtpGap)) {
            repeat(length) { index ->
                OtpBox(
                    digit = code.getOrNull(index)?.toString().orEmpty(),
                    // Imlecin bulundugu kutu, dolu kutular gibi vurgulanir.
                    focused = hasFocus && index == code.length.coerceAtMost(length - 1),
                )
            }
        }

        BasicTextField(
            value = code,
            onValueChange = { if (enabled) onCodeChange(it) },
            enabled = enabled,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            // Metin ve imlec saydam: gorunen sey kutulardaki rakamlar.
            textStyle = LocalTextStyle.current.copy(color = Color.Transparent),
            cursorBrush = SolidColor(Color.Transparent),
            modifier = Modifier
                .matchParentSize()
                .focusRequester(focusRequester)
                .onFocusChanged { hasFocus = it.isFocused },
        )
    }
}

/** OTP kutusu — h=60, r=8, dolgu #494358, dolu/odakli olanlarda beyaz kenarlik. */
@Composable
private fun OtpBox(digit: String, focused: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(FigmaDimens.OtpBoxWidth)
            .height(FigmaDimens.OtpBoxHeight)
            .clip(RoundedCornerShape(FigmaDimens.OtpBoxRadius))
            .background(FigmaColors.Surface)
            .then(
                if (digit.isNotEmpty() || focused) {
                    Modifier.border(
                        1.dp,
                        FigmaColors.OnDark,
                        RoundedCornerShape(FigmaDimens.OtpBoxRadius),
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = digit,
            color = FigmaColors.OnDark,
            fontFamily = Urbanist,
            fontWeight = FontWeight.Bold,
            fontSize = FigmaText.OtpDigitSize,
        )
    }
}
