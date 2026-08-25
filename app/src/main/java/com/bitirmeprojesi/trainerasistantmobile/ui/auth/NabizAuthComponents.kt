package com.bitirmeprojesi.trainerasistantmobile.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay

/**
 * "Nabız" kimlik dogrulama ekranlarinin ortak parcalari.
 *
 * Eski `ui/components/AuthComponents.kt`'ye (FigmaColors tabanli) BILEREK
 * dokunulmadi — o dosyayi antrenman/istatistik/ayarlar ekranlari da kullaniyor
 * ve onlar bu turda tasinmiyor. Burasi yalnizca kimlik dogrulama ekranlarina
 * ozel, ayri bir dosya.
 */

@Composable
fun NabizAuthBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NabizColors.Background),
    ) {
        content()
    }
}

/** "‹" — Figma'da bir metin glifi, cerceveli kutu degil. */
@Composable
fun NabizBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text = "‹",
        color = NabizColors.OnDark.copy(alpha = 0.7f),
        fontFamily = NabizBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        modifier = modifier.clickable(onClick = onClick),
    )
}

/** Iki satirlik baslik — Barlow Condensed Black 32sp. */
@Composable
fun NabizAuthTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = NabizColors.OnDark,
        fontFamily = NabizDisplay,
        fontWeight = FontWeight.Black,
        fontSize = 32.sp,
        lineHeight = 34.sp,
        modifier = modifier,
    )
}

/** Baslik alti aciklama — Inter Regular 15sp, rgba(0.6). */
@Composable
fun NabizBodyText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = NabizColors.Muted,
        fontFamily = NabizBody,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        modifier = modifier.fillMaxWidth(),
    )
}

/** "E-POSTA" gibi alan etiketi — Inter SemiBold 11sp, rgba(0.5). */
@Composable
fun NabizFieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = NabizColors.Muted,
        fontFamily = NabizBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        modifier = modifier,
    )
}

/** Kutulu input — h=52, r=14, dolgu kart rengi (#1D2029). */
@Composable
fun NabizTextField(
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
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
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
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
            ),
            cursorBrush = SolidColor(NabizColors.Accent),
            visualTransformation = if (hideText) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = if (isPassword) 44.dp else 16.dp),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = NabizColors.OnDark.copy(alpha = 0.35f),
                        fontFamily = NabizBody,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                    )
                }
                inner()
            },
        )

        if (isPassword) {
            Icon(
                imageVector = if (revealed) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                contentDescription = if (revealed) "Parolayı gizle" else "Parolayı göster",
                tint = NabizColors.OnDark.copy(alpha = 0.35f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp)
                    .size(20.dp)
                    .clickable { revealed = !revealed },
            )
        }
    }
}

/** Birincil buton — lime dolgu, h=56, r=14, metin Barlow ExtraBold 16sp koyu. */
@Composable
fun NabizPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val containerColor = if (enabled) NabizColors.Accent else NabizColors.Accent.copy(alpha = 0.4f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .clickable(enabled = enabled && !loading, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = NabizColors.Background,
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp),
            )
        } else {
            Text(
                text = text,
                color = NabizColors.Background,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
            )
        }
    }
}

/** Alt metin: duz kisim soluk beyaz, vurgulu kisim lime ve tiklanabilir. */
@Composable
fun NabizFooterLink(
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
            color = NabizColors.Muted,
            fontFamily = NabizBody,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
        )
        Text(
            text = action,
            color = NabizColors.Accent,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            modifier = Modifier.clickable(onClick = onClick),
        )
    }
}

@Composable
fun NabizErrorText(message: String?, modifier: Modifier = Modifier) {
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

@Composable
fun NabizInfoText(message: String?, modifier: Modifier = Modifier) {
    if (message == null) return
    Text(
        text = message,
        color = NabizColors.Accent,
        fontFamily = NabizBody,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        modifier = modifier,
    )
}

/**
 * Alti haneli kod girisi — Figma'da dort kutu var (70dp) ama sunucu ALTI
 * haneli kod uretiyor (auth-service `codes.py`); eski `OtpRow` ile ayni
 * bilincli sapma burada da korundu. Odak/yapistirma mantigi da ayni desen:
 * tek seffaf `BasicTextField`, kutular yalnizca deger gosteriyor.
 */
@Composable
fun NabizOtpRow(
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(length) { index ->
                NabizOtpBox(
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
                .fillMaxSize()
                .focusRequester(focusRequester)
                .onFocusChanged { hasFocus = it.isFocused },
        )
    }
}

@Composable
private fun NabizOtpBox(digit: String, focused: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(52.dp)
            .height(60.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(NabizColors.Card)
            .then(
                if (digit.isNotEmpty() || focused) {
                    Modifier.border(1.dp, NabizColors.Accent, RoundedCornerShape(14.dp))
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = digit,
            color = NabizColors.OnDark,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.Black,
            fontSize = 22.sp,
        )
    }
}
