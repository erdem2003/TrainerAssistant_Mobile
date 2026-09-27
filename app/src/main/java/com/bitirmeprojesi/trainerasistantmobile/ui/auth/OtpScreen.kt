package com.bitirmeprojesi.trainerasistantmobile.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme

/**
 * E-posta bağlantısı ekranı (ADR 0019 — Firebase Auth).
 *
 * Eskiden 6 haneli kod giriliyordu. Firebase doğrulamayı ve parola sıfırlamayı
 * BAĞLANTIYLA yapıyor; bu yüzden ekran "bağlantıya dokun, sonra dön" akışına
 * çevrildi. Rota adı (`otp`) gezinmeyi bozmamak için korundu.
 *
 * - [OtpPurpose.EMAIL_VERIFY]: "Doğruladım" → kullanıcı Firebase'den tazelenir;
 *   doğrulandıysa uygulamaya girilir, değilse uyarı.
 * - [OtpPurpose.PASSWORD_RESET]: yeni parola bağlantıdaki sayfada belirlenir;
 *   burada yalnızca girişe dönülür.
 */
@Composable
fun OtpScreen(
    email: String,
    purpose: OtpPurpose,
    onDone: (code: String) -> Unit,
    onBack: () -> Unit,
    onLoginClick: () -> Unit = {},
    viewModel: OtpViewModel = hiltViewModel(),
) {
    LaunchedEffect(viewModel.verified) {
        if (viewModel.verified) {
            viewModel.consumeVerified()
            onDone("")
        }
    }
    EmailLinkContent(
        email = email,
        purpose = purpose,
        loading = viewModel.loading, error = viewModel.error, info = viewModel.info,
        onConfirm = {
            when (purpose) {
                OtpPurpose.EMAIL_VERIFY -> viewModel.verify(email)
                OtpPurpose.PASSWORD_RESET -> onLoginClick()
            }
        },
        onResend = { viewModel.resend(email, purpose) },
        onLogin = onLoginClick, onBack = onBack,
    )
}

@Composable
fun EmailLinkContent(
    email: String,
    purpose: OtpPurpose,
    loading: Boolean, error: String?, info: String?,
    onConfirm: () -> Unit, onResend: () -> Unit, onLogin: () -> Unit, onBack: () -> Unit,
) {
    val c = HacimTheme.colors
    val verify = purpose == OtpPurpose.EMAIL_VERIFY
    HacimAuthScaffold(
        title = if (verify) "E-postanı doğrula." else "E-postanı kontrol et.",
        subtitle = if (verify) {
            "$email adresine bir doğrulama bağlantısı gönderdik. Bağlantıya dokun, sonra buraya dönüp “Doğruladım”a bas."
        } else {
            "$email adresine parola sıfırlama bağlantısı gönderdik. Yeni parolanı bağlantıdaki sayfada belirle, sonra giriş yap."
        },
        onBack = onBack,
        bottom = {
            HacimButton(if (verify) "Doğruladım" else "Girişe dön", onConfirm, Modifier.fillMaxWidth(), loading = loading)
            if (verify) HacimFooterLink("Bu e-postayla hesabın var mı?", "Giriş yap", onLogin)
        },
    ) {
        Box(
            Modifier.size(88.dp).clip(RoundedCornerShape(HacimRadius.x2xl)).background(c.bgBrandSubtle),
            contentAlignment = Alignment.Center,
        ) { Icon(HacimIcons.Mail, null, Modifier.size(40.dp), tint = c.iconBrand) }
        HacimErrorText(error)
        HacimInfoText(info)
        HacimFooterLink("Bağlantı gelmedi mi?", "Tekrar gönder", onResend)
    }
}
