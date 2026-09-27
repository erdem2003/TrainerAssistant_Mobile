package com.bitirmeprojesi.trainerasistantmobile.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/**
 * Auth ekranlarının ortak iskeleti (Figma `04 — Auth`): geri butonu, H1 başlık, açıklama,
 * form alanları; alt kısımda birincil eylem ve alt bağlantı.
 */
@Composable
internal fun HacimAuthScaffold(
    title: String,
    subtitle: String?,
    onBack: () -> Unit,
    bottom: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = HacimTheme.colors
    HacimScreen(Modifier.imePadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = HacimSpacing.screen), verticalAlignment = Alignment.CenterVertically) {
            HacimIconButton(HacimIcons.ChevronLeft, "Geri", onBack)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
        ) {
            Text(title, style = HacimType.h1, color = c.textPrimary)
            if (subtitle != null) Text(subtitle, style = HacimType.bodyM, color = c.textSecondary)
            content()
        }
        Column(
            Modifier.fillMaxWidth().padding(start = HacimSpacing.screen, end = HacimSpacing.screen, bottom = HacimSpacing.x3xl, top = HacimSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = bottom,
        )
    }
}

/** "Hesabın yok mu? Kayıt ol" tipi alt bağlantı. */
@Composable
internal fun HacimFooterLink(prefix: String, action: String, onClick: () -> Unit) {
    val c = HacimTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(prefix, style = HacimType.bodyM, color = c.textSecondary)
        Text(action, style = HacimType.bodyMStrong, color = c.textBrand, modifier = Modifier.clickable(onClick = onClick))
    }
}

/** Figma OTP satırı: 6 kutu, odaklı kutu kobalt 2dp çerçeve + imleç. */
@Composable
internal fun HacimOtpRow(code: String, onCodeChange: (String) -> Unit, length: Int, enabled: Boolean = true, autoFocus: Boolean = true) {
    val c = HacimTheme.colors
    val focus = remember { FocusRequester() }
    var hasFocus by remember { mutableStateOf(false) }
    if (autoFocus) LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Box(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            repeat(length) { i ->
                val focused = hasFocus && i == code.length.coerceAtMost(length - 1)
                val shape = RoundedCornerShape(HacimRadius.lg)
                Box(
                    Modifier
                        .size(50.dp, 60.dp)
                        .clip(shape)
                        .background(c.bgSurface)
                        .border(if (focused) 2.dp else 1.dp, if (focused) c.borderBrand else c.borderDefault, shape),
                    contentAlignment = Alignment.Center,
                ) {
                    val d = code.getOrNull(i)?.toString()
                    if (d != null) Text(d, style = HacimType.h1, color = c.textPrimary)
                    else if (focused) Box(Modifier.width(2.dp).height(26.dp).background(c.bgBrand))
                }
            }
        }
        BasicTextField(
            value = code,
            onValueChange = { if (enabled) onCodeChange(it.filter(Char::isDigit).take(length)) },
            enabled = enabled,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            textStyle = TextStyle(color = Color.Transparent),
            cursorBrush = SolidColor(Color.Transparent),
            modifier = Modifier.matchParentSize().focusRequester(focus).onFocusChanged { hasFocus = it.isFocused },
        )
    }
}

@Composable
internal fun HacimInfoText(text: String?) {
    if (!text.isNullOrBlank()) Text(text, style = HacimType.caption, color = HacimTheme.colors.textSuccess)
}

@Composable
internal fun HacimErrorText(text: String?) {
    if (!text.isNullOrBlank()) Text(text, style = HacimType.caption, color = HacimTheme.colors.textError)
}
