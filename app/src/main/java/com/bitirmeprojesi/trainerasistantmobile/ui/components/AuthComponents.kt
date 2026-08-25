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
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay

/**
 * Paylasilan kimlik/genel bilesenler — Nabiz tokenlarina tasindi.
 *
 * BU DOSYA ARTIK SADECE AUTH EKRANLARINA AIT DEGIL: auth ekranlari kendi
 * `ui/auth/NabizAuthComponents.kt` bilesenlerini kullaniyor (izole, o gorev
 * bu dosyaya dokunmadi). Ama workout/stats/settings ekranlarindaki bazi
 * (`PillButton`, `BackButton` vb.) cagrilar HALA burasi — bu yuzden renk/font
 * kimligi Nabiz'a cevrildi, boylece o ekranlardaki butonlar da tutarli olsun.
 */

@Composable
fun AuthBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NabizColors.Background),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x33C6FF3D), Color(0x000E0F14)),
                    center = Offset(x = size.width * 0.13f, y = size.height * 0.06f),
                    radius = size.minDimension * 0.72f,
                ),
                radius = size.minDimension * 0.72f,
                center = Offset(x = size.width * 0.13f, y = size.height * 0.06f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x2A3DE0FF), Color(0x000E0F14)),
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

/** 44x44, r=13, kenarlik — geometri korundu, renk Nabiz'a tasindi. */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(13.dp))
            .border(1.dp, NabizColors.Faint, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBackIos,
            contentDescription = "Geri",
            tint = NabizColors.OnDark,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    size: Dp = 47.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .border(1.dp, NabizColors.OnDark, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.logo_fitness),
            contentDescription = null,
            modifier = Modifier.size(size * 0.52f),
        )
    }
}

/** 30sp Barlow Condensed Bold — geometri korundu, font/renk Nabiz'a tasindi. */
@Composable
fun AuthTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = NabizColors.OnDark,
        fontFamily = NabizDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 39.sp,
        letterSpacing = (-0.3).sp,
        modifier = modifier,
    )
}

@Composable
fun AuthBodyText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = NabizColors.Muted,
        fontFamily = NabizBody,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.5.sp,
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * Yuvarlak input — h=56, r=27.5, dolgu Nabiz kart rengi.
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
            .height(56.dp)
            .clip(RoundedCornerShape(27.5.dp))
            .background(NabizColors.Card),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(
                color = NabizColors.OnDark,
                fontFamily = NabizBody,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
            ),
            cursorBrush = SolidColor(NabizColors.OnDark),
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
                        color = NabizColors.MutedMore,
                        fontFamily = NabizBody,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                    )
                }
                inner()
            },
        )

        if (isPassword) {
            Icon(
                imageVector = if (revealed) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                contentDescription = if (revealed) "Parolayı gizle" else "Parolayı göster",
                tint = NabizColors.MutedMore,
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
 * Buton bicimleri.
 *
 * [Primary]   lime zemin, koyu metin — birincil eylem.
 * [Secondary] kart zemin, beyaz metin — ikincil eylem.
 */
enum class PillButtonStyle { Primary, Secondary }

/** Pill buton — h=56, r=27.5, metin 15sp Nabiz Body SemiBold. */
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
        !primary -> NabizColors.Card
        enabled -> NabizColors.Accent
        else -> NabizColors.Accent.copy(alpha = 0.55f)
    }
    val contentColor = if (primary) NabizColors.Background else NabizColors.OnDark

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(27.5.dp))
            .background(containerColor)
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
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
            )
        }
    }
}

/**
 * Alt metin: duz kisim beyaz, vurgulu kisim lime ve tiklanabilir.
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
            color = NabizColors.OnDark,
            fontFamily = NabizBody,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
        )
        Text(
            text = action,
            color = NabizColors.Accent,
            fontFamily = NabizBody,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            modifier = Modifier.clickable(onClick = onClick),
        )
    }
}

/**
 * Hata satiri.
 *
 * Tasarimda hata durumu CIZILMEMIS — ama backend kritik yolda (ADR 0009) ve
 * her cagri basarisiz olabilir. Kullaniciya ne oldugunu soylememek, ekranin
 * sessizce tepkisiz kalmasi demek olurdu.
 */
@Composable
fun ErrorText(message: String?, modifier: Modifier = Modifier) {
    if (message == null) return
    Text(
        text = message,
        color = NabizColors.Error,
        fontFamily = NabizBody,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        textAlign = TextAlign.Start,
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * Kod giris satiri.
 *
 * ★ TASARIMDAN BILINCLI SAPMA ★
 * Tasarimda DORT kutu var. Sunucu ALTI haneli kod uretiyor (`secrets.randbelow`,
 * auth-service `codes.py`). Dort haneye dusurmek olasilik uzayini 10.000'e
 * indirirdi; alti hane guvenlik tarafinda kaliyor ve degisen yalnizca kutu
 * genisligi oluyor.
 *
 * TEK GIZLI ALAN, ALTI GORSEL KUTU:
 * Kutu basina ayri `TextField` koymak, odagin elle tasinmasini, geri silmede
 * onceki kutuya donmeyi ve yapistirmanin bolunmesini elle yazmayi gerektirir —
 * hepsi hataya acik. Bunun yerine tek bir seffaf `BasicTextField` satirin
 * uzerini kapliyor; kutular yalnizca o alanin degerini gosteriyor.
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

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(length) { index ->
                OtpBox(
                    digit = code.getOrNull(index)?.toString().orEmpty(),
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
            textStyle = LocalTextStyle.current.copy(color = Color.Transparent),
            cursorBrush = SolidColor(Color.Transparent),
            modifier = Modifier
                .matchParentSize()
                .focusRequester(focusRequester)
                .onFocusChanged { hasFocus = it.isFocused },
        )
    }
}

/** OTP kutusu — h=60, r=8, dolgu Nabiz kart rengi, dolu/odakli olanlarda beyaz kenarlik. */
@Composable
private fun OtpBox(digit: String, focused: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(46.dp)
            .height(60.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(NabizColors.Card)
            .then(
                if (digit.isNotEmpty() || focused) {
                    Modifier.border(1.dp, NabizColors.OnDark, RoundedCornerShape(8.dp))
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = digit,
            color = NabizColors.OnDark,
            fontFamily = NabizBody,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
        )
    }
}
